package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.core.domain.AutoModeEvent
import com.vigilant.core.domain.AutoModeUseCase
import com.vigilant.core.domain.DeactivateModeUseCase
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeDevice.App
import com.vigilant.core.testing.FakeFocusController
import com.vigilant.core.testing.FakeShell
import com.vigilant.core.testing.FakeSyncController
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/** Presets that turn on by themselves when one of their apps opens, with boosters restored afterwards. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class AutoModeIntegrationTest : IntegrationTest() {
    @Inject lateinit var auto: AutoModeUseCase
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var presets: PresetRepository
    @Inject lateinit var apply: ApplyPresetUseCase
    @Inject lateinit var deactivate: DeactivateModeUseCase
    @Inject lateinit var focus: FakeFocusController
    @Inject lateinit var sync: FakeSyncController
    @Inject lateinit var shell: FakeShell

    private val freeFire = InstalledApp("com.dts.freefireth", "Free Fire", false)
    private val camera = InstalledApp("com.adobe.lrmobile", "Lightroom", false)

    private suspend fun preset(name: String) = presets.paged().asSnapshot().single { it.name == name }.let { presets.get(it.id)!! }

    private suspend fun setUp() {
        installTypicalPhone()
        device.install(App(freeFire.packageName, freeFire.label, lastUsedAgoMin = 30), App(camera.packageName, camera.label, lastUsedAgoMin = 30))
        presets.ensureDefaults()
        settings.update { it.copy(floatingMonitor = false) }
        presets.save(preset("Jogo").copy(triggerApps = listOf(freeFire), pauseSync = true))
        presets.save(preset("Foto").copy(triggerApps = listOf(camera)))
    }

    private fun foreground(pkg: String?) = device.apps.replaceAll { _, a -> a.copy(inForeground = a.packageName == pkg) }

    @Test fun openingAnAppTurnsItsModeOn() = runTest {
        setUp()
        foreground(freeFire.packageName)

        assertThat(auto.tick()).isEqualTo(AutoModeEvent.Activated("Free Fire", "Jogo"))
        val mode = presets.activeMode()!!
        assertThat(mode.presetName).isEqualTo("Jogo")
        assertThat(mode.automatic).isTrue()
        assertThat(focus.doNotDisturb).isTrue()
        assertThat(settings.settings.first().floatingMonitor).isTrue()
        assertThat(device.killed).doesNotContain(freeFire.packageName)
        assertThat(auto.tick()).isNull()
    }

    @Test fun eachModeHasItsOwnAppsAndSwitchingBetweenThemRestoresTheOriginal() = runTest {
        setUp()
        foreground(freeFire.packageName); auto.tick()
        foreground(camera.packageName)
        assertThat(auto.tick()).isEqualTo(AutoModeEvent.Activated("Lightroom", "Foto"))
        assertThat(sync.masterSync).isTrue() // Foto does not pause sync: Jogo's pause was undone

        foreground("com.android.chrome"); auto.tick()
        clock.now += AutoModeUseCase.GRACE_MS
        assertThat(auto.tick()).isEqualTo(AutoModeEvent.Deactivated("Foto"))
        assertThat(settings.settings.first().floatingMonitor).isFalse()
        assertThat(focus.doNotDisturb).isFalse()
    }

    @Test fun leavingRestoresAfterTheGracePeriodAndAQuickPeekDoesNotFlicker() = runTest {
        setUp()
        foreground(freeFire.packageName); auto.tick()
        foreground("com.whatsapp"); assertThat(auto.tick()).isNull()
        clock.now += AutoModeUseCase.GRACE_MS / 2
        foreground(freeFire.packageName); auto.tick()
        clock.now += AutoModeUseCase.GRACE_MS
        assertThat(auto.tick()).isNull()

        foreground("com.android.chrome"); auto.tick()
        clock.now += AutoModeUseCase.GRACE_MS
        assertThat(auto.tick()).isEqualTo(AutoModeEvent.Deactivated("Jogo"))
        assertThat(presets.activeMode()).isNull()
    }

    @Test fun unknownForegroundChangesNothing() = runTest {
        setUp()
        foreground(freeFire.packageName); auto.tick()
        foreground(null)
        clock.now += AutoModeUseCase.GRACE_MS * 3
        assertThat(auto.tick()).isNull()
        assertThat(presets.activeMode()).isNotNull()
    }

    @Test fun aModeTheUserTurnedOnIsNeverTouched() = runTest {
        setUp()
        apply(preset("Foco").id)
        foreground(freeFire.packageName)
        assertThat(auto.tick()).isNull()
        foreground("com.android.chrome"); clock.now += AutoModeUseCase.GRACE_MS * 2
        assertThat(auto.tick()).isNull()
        assertThat(presets.activeMode()!!.presetName).isEqualTo("Foco")
    }

    @Test fun masterSwitchOffMeansNothingAndTurningItOffEndsTheAutomaticMode() = runTest {
        setUp()
        settings.update { it.copy(autoModes = false) }
        foreground(freeFire.packageName)
        assertThat(auto.tick()).isNull()

        settings.update { it.copy(autoModes = true) }
        auto.tick()
        settings.update { it.copy(autoModes = false) }
        assertThat(auto.tick()).isEqualTo(AutoModeEvent.Deactivated("Jogo"))
        assertThat(presets.activeMode()).isNull()
    }

    @Test fun automaticActivationNeverLaunchesApps() = runTest {
        setUp()
        presets.save(preset("Foto").copy(launch = LaunchTarget.Camera))
        foreground(camera.packageName)
        auto.tick()
        assertThat(device.launched).isEmpty()
    }

    @Test fun anAppBelongsToOneModeOnly() = runTest {
        setUp()
        presets.save(preset("Foco").copy(triggerApps = listOf(freeFire)))
        assertThat(preset("Jogo").triggerApps).isEmpty()
        assertThat(preset("Foco").triggerApps).containsExactly(freeFire)
        assertThat(presets.hasAppTriggers.first()).isTrue()
    }

    @Test fun pausingSyncIsRestoredWhenTheModeEnds() = runTest {
        setUp()
        sync.masterSync = true
        foreground(freeFire.packageName); auto.tick()
        assertThat(sync.masterSync).isFalse()

        deactivate()
        assertThat(sync.masterSync).isTrue()
    }

    @Test fun animationBoosterUsesShizukuAndIsRestored() = runTest {
        setUp()
        shell.state = PrivilegeStatus.GRANTED
        shell.respond("settings get global animator_duration_scale", "1.0")
        presets.save(preset("Jogo").copy(animationScale = 0.5f))

        foreground(freeFire.packageName); auto.tick()
        assertThat(shell.commands).contains("settings put global animator_duration_scale 0.5")

        deactivate()
        assertThat(shell.commands.last()).isEqualTo("settings put global animator_duration_scale 1.0")
    }

    @Test fun animationBoosterWithoutShizukuIsAWarningNotAFailure() = runTest {
        setUp()
        presets.save(preset("Jogo").copy(animationScale = 0f))
        val result = apply(preset("Jogo").id)!!
        assertThat(result.warnings.joinToString()).contains("Shizuku")
        assertThat(presets.activeMode()).isNotNull()
    }

    @Test fun triggersAndBoostersArePersisted() = runTest {
        setUp()
        val jogo = preset("Jogo")
        assertThat(jogo.triggerApps).containsExactly(freeFire)
        assertThat(jogo.pauseSync).isTrue()
        assertThat(presets.paged().asSnapshot().single { it.name == "Jogo" }.triggerCount).isEqualTo(1)
    }
}
