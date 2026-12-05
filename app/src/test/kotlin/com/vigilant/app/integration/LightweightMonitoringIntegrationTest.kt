package com.vigilant.app.integration

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/** What the app does on its own has to stay cheap: it must not be what slows the phone down. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class LightweightMonitoringIntegrationTest : IntegrationTest() {
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var rules: RuleRepository
    @Inject lateinit var metrics: MetricsRepository

    @Test fun automaticCleanupsSkipTheHeavyPerAppReadings() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        settings.update { it.copy(killOnScreenLock = true, backgroundLimit = BackgroundLimit.TWO) }

        enforce(PolicyTrigger.PERIODIC)
        enforce(PolicyTrigger.SCREEN_OFF)

        // `dumpsys meminfo` walks every process on the phone: never once a minute.
        assertThat(shell.commands.filter { it.startsWith("dumpsys cpuinfo") || it.startsWith("dumpsys meminfo") }).isEmpty()
        // The cleanups themselves still happen (with Shizuku they are real force-stops).
        assertThat(shell.commands.filter { it.startsWith("am force-stop") }).isNotEmpty()
    }

    @Test fun restrictedAppsAreOnlyEndedWhenTheyAreActuallyRunning() = runTest {
        installTypicalPhone()
        rules.setRestricted("com.spotify.music", "Spotify", true)
        rules.setRestricted("com.old.app", "Antigo", true) // not run in hours

        enforce(PolicyTrigger.PERIODIC)
        enforce(PolicyTrigger.PERIODIC)

        // Spotify once; nothing re-killed every minute, nothing killed that wasn't running.
        assertThat(device.killed).containsExactly("com.spotify.music")
    }

    @Test fun historyKeepsOnePointPerMinute() = runTest {
        repeat(30) {
            metrics.record(metrics.sampleOnce())
            clock.now += 2_000
        }
        assertThat(metrics.history(0).first()).hasSize(1)

        clock.advanceMinutes(1)
        metrics.record(metrics.sampleOnce())
        assertThat(metrics.history(0).first()).hasSize(2)
    }
}
