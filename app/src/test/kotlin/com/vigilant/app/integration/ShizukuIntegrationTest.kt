package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.KillAppUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.domain.SetBackgroundRestrictionUseCase
import com.vigilant.core.domain.StopServiceUseCase
import com.vigilant.core.domain.SystemTweaksUseCase
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/** Real privileged controller and use cases over a fake ADB shell that records every command. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class ShizukuIntegrationTest : IntegrationTest() {
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var kill: KillAppUseCase
    @Inject lateinit var stopService: StopServiceUseCase
    @Inject lateinit var restrict: SetBackgroundRestrictionUseCase
    @Inject lateinit var tweaks: SystemTweaksUseCase
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var processes: ProcessRepository
    @Inject lateinit var rules: RuleRepository
    @Inject lateinit var settings: SettingsRepository

    private val ig = "com.instagram.android"

    @Test fun statusIsReportedAsIs() {
        PrivilegeStatus.entries.forEach { s ->
            shell.state = s
            assertThat(settings.permissions().privileged).isEqualTo(s)
        }
    }

    @Test fun grantedForceStopUsesTheShellNotTheBackgroundKill() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED

        assertThat(kill(ig)).isEqualTo(KillResult.Killed(ig))
        assertThat(shell.commands).containsExactly("am force-stop $ig")
        assertThat(device.killed).isEmpty()
    }

    @Test fun withoutShizukuItFallsBackToTheBackgroundKill() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.NOT_RUNNING

        assertThat(kill(ig)).isEqualTo(KillResult.Killed(ig))
        assertThat(device.killed).containsExactly(ig)
        assertThat(shell.commands).isEmpty()
    }

    @Test fun shellFailureIsNotReportedAsSuccess() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        shell.failing = true
        assertThat(kill(ig)).isInstanceOf(KillResult.Unsupported::class.java)
    }

    @Test fun servicesOnlyStopsEveryDeclaredService() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        assertThat(kill(ig, KillMode.SERVICES_ONLY)).isEqualTo(KillResult.Killed(ig))
        assertThat(shell.commands).containsExactly("am stopservice -n $ig/$ig.SyncService")
    }

    @Test fun singleServiceCanBeStopped() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        assertThat(stopService(ig, "$ig.SyncService")).isTrue()
        assertThat(shell.commands).containsExactly("am stopservice -n $ig/$ig.SyncService")

        shell.state = PrivilegeStatus.NOT_GRANTED
        assertThat(stopService(ig, "$ig.SyncService")).isFalse()
    }

    @Test fun backgroundRestrictionIsAppliedInTheSystem() = runTest {
        shell.state = PrivilegeStatus.GRANTED

        assertThat(restrict(ig, "Instagram", true).systemLevel).isTrue()
        assertThat(rules.observe(ig).first().restrictBackground).isTrue()
        restrict(ig, "Instagram", false)
        assertThat(shell.commands).containsExactly(
            "cmd appops set $ig RUN_ANY_IN_BACKGROUND ignore",
            "cmd appops set $ig RUN_ANY_IN_BACKGROUND allow",
        ).inOrder()
        assertThat(rules.observe(ig).first().restrictBackground).isFalse()
    }

    @Test fun withoutShizukuRestrictionIsOnlyARule() = runTest {
        shell.state = PrivilegeStatus.UNAVAILABLE
        assertThat(restrict(ig, "Instagram", true).systemLevel).isFalse()
        assertThat(rules.observe(ig).first().restrictBackground).isTrue()
        assertThat(shell.commands).isEmpty()
    }

    @Test fun processListGainsCpuAndMemoryAndSortsByThem() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        shell.respond(
            "dumpsys cpuinfo",
            """
              12% 1/com.instagram.android: 8% user + 4% kernel
              30% 2/com.zhiliaoapp.musically: 20% user + 10% kernel
              1% 3/com.whatsapp: 1% user + 0% kernel
            """.trimIndent(),
        )
        shell.respond(
            "dumpsys meminfo -c",
            """
              proc,cached,com.instagram.android,1,400000,N/A,e
              proc,cached,com.zhiliaoapp.musically,2,100000,N/A,e
              proc,cached,com.spotify.music,3,900000,N/A,e
            """.trimIndent(),
        )
        processes.refresh()

        val byCpu = processes.paged(ProcessFilter.BACKGROUND, ProcessSort.CPU).asSnapshot()
        assertThat(byCpu.map { it.label }.take(3)).containsExactly("TikTok", "Instagram", "WhatsApp").inOrder()
        assertThat(byCpu.first().cpuPercent).isWithin(0.01f).of(30f)
        assertThat(byCpu.last().cpuPercent).isNull() // no reading: last

        val byMem = processes.paged(ProcessFilter.BACKGROUND, ProcessSort.MEMORY).asSnapshot()
        assertThat(byMem.map { it.label }.take(3)).containsExactly("Spotify", "Instagram", "TikTok").inOrder()
        assertThat(byMem.first().memoryBytes).isEqualTo(900_000L * 1024)
    }

    @Test fun withoutShizukuThereAreNoPerAppReadings() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.NOT_GRANTED
        processes.refresh()
        val all = processes.paged(ProcessFilter.ALL, ProcessSort.RECENT).asSnapshot()
        assertThat(all.all { it.cpuPercent == null && it.memoryBytes == null }).isTrue()
        assertThat(shell.commands).isEmpty()
    }

    @Test fun screenOffForcesDeepDozeWhenEnabled() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        settings.update { it.copy(killOnScreenLock = false, deepDozeOnLock = true) }
        enforce(PolicyTrigger.SCREEN_OFF)
        assertThat(shell.commands).contains("dumpsys deviceidle force-idle")

        shell.commands.clear()
        settings.update { it.copy(deepDozeOnLock = false) }
        enforce(PolicyTrigger.SCREEN_OFF)
        assertThat(shell.commands).isEmpty()
    }

    @Test fun systemTweaksReadAndWriteSettings() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        shell.respond("settings get global animator_duration_scale", "0.5")
        shell.respond("settings get global cached_apps_freezer", "enabled")

        val state = tweaks.read()!!
        assertThat(state.animationScale).isEqualTo(0.5f)
        assertThat(state.cachedAppsFreezer).isTrue()

        assertThat(tweaks.setAnimationScale(1f)).isTrue()
        assertThat(tweaks.setCachedAppsFreezer(false)).isTrue()
        assertThat(shell.commands).containsAtLeast(
            "settings put global window_animation_scale 1.0",
            "settings put global cached_apps_freezer disabled",
        )

        shell.state = PrivilegeStatus.NOT_GRANTED
        assertThat(tweaks.read()).isNull()
    }
}
