package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.core.domain.BatterySaverUseCase
import com.vigilant.core.domain.DeactivateModeUseCase
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakePowerModeSource
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/**
 * Vigilant works alongside the phone's own battery saver instead of competing with it:
 * it steps back while the saver is on, can turn it on from a mode, and only undoes what it did.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class NativeModesIntegrationTest : IntegrationTest() {
    @Inject lateinit var power: FakePowerModeSource
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var presets: PresetRepository
    @Inject lateinit var apply: ApplyPresetUseCase
    @Inject lateinit var deactivate: DeactivateModeUseCase
    @Inject lateinit var batterySaver: BatterySaverUseCase

    private suspend fun idOf(name: String): Long {
        presets.ensureDefaults()
        return presets.paged().asSnapshot().single { it.name == name }.id
    }

    @Test fun automaticCleanupsPauseWhileTheBatterySaverIsOn() = runTest {
        installTypicalPhone()
        settings.update { it.copy(killOnScreenLock = true, backgroundLimit = BackgroundLimit.TWO) }
        power.batterySaver = true

        // The system already restricts the background: Vigilant does not pile kills on top.
        assertThat(enforce(PolicyTrigger.SCREEN_OFF)).isEqualTo(0)
        assertThat(enforce(PolicyTrigger.PERIODIC)).isEqualTo(0)
        assertThat(device.killed).isEmpty()

        // A cleanup the user asks for still runs.
        assertThat(enforce(PolicyTrigger.MANUAL_CLEANUP)).isGreaterThan(0)
    }

    @Test fun automaticCleanupsComeBackWhenTheSaverTurnsOff() = runTest {
        installTypicalPhone()
        settings.update { it.copy(killOnScreenLock = true) }
        power.batterySaver = true
        assertThat(enforce(PolicyTrigger.SCREEN_OFF)).isEqualTo(0)

        power.batterySaver = false
        assertThat(enforce(PolicyTrigger.SCREEN_OFF)).isEqualTo(4)
    }

    @Test fun noDeepDozeOnTopOfTheBatterySaver() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        settings.update { it.copy(deepDozeOnLock = true) }
        power.batterySaver = true

        enforce(PolicyTrigger.SCREEN_OFF)
        assertThat(shell.commands).doesNotContain("dumpsys deviceidle force-idle")
    }

    @Test fun builtInBatteryModeTurnsTheSaverOn() = runTest {
        assertThat(presets.get(idOf("Bateria"))!!.batterySaver).isTrue()
        assertThat(presets.get(idOf("Jogo"))!!.batterySaver).isFalse()
    }

    @Test fun batteryModeTurnsTheSaverOnAndOffWithShizuku() = runTest {
        shell.state = PrivilegeStatus.GRANTED

        val result = apply(idOf("Bateria"))!!
        assertThat(power.batterySaver).isTrue()
        assertThat(shell.commands).contains("cmd power set-mode 1")
        assertThat(result.warnings).isEmpty()

        deactivate()
        assertThat(power.batterySaver).isFalse()
        assertThat(shell.commands).contains("cmd power set-mode 0")
    }

    @Test fun saverTheUserTurnedOnStaysOnAfterTheMode() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        power.batterySaver = true

        apply(idOf("Bateria"))
        deactivate()

        assertThat(power.batterySaver).isTrue()
        assertThat(shell.commands.filter { it.startsWith("cmd power") }).isEmpty()
    }

    @Test fun saverTheUserTurnedOffDuringTheModeIsLeftAlone() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        apply(idOf("Bateria"))
        power.batterySaver = false // user flips the quick settings tile
        shell.commands.clear()

        deactivate()
        assertThat(power.batterySaver).isFalse()
        assertThat(shell.commands.filter { it.startsWith("cmd power") }).isEmpty()
    }

    @Test fun withoutShizukuTheModeAsksTheUserInsteadOfFailingSilently() = runTest {
        shell.state = PrivilegeStatus.NOT_RUNNING

        val result = apply(idOf("Bateria"))!!
        assertThat(power.batterySaver).isFalse()
        assertThat(result.warnings).contains("Ligue a economia de energia do Android ou conecte o Shizuku")
    }

    @Test fun gameModeNeverTurnsTheSaverOffButWarns() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        power.batterySaver = true

        val result = apply(idOf("Jogo"))!!
        assertThat(power.batterySaver).isTrue()
        assertThat(shell.commands.filter { it.startsWith("cmd power") }).isEmpty()
        assertThat(result.warnings).contains("A economia de energia do Android está ligada e pode limitar o desempenho")
    }

    @Test fun saverStateAndToggleForTheSettingsScreen() = runTest {
        assertThat(batterySaver.state.first()).isFalse()
        power.batterySaver = true
        assertThat(batterySaver.state.first()).isTrue()

        shell.state = PrivilegeStatus.NOT_RUNNING
        assertThat(batterySaver.set(false)).isFalse() // needs Shizuku: the screen opens the system page instead

        shell.state = PrivilegeStatus.GRANTED
        assertThat(batterySaver.set(false)).isTrue()
        assertThat(power.batterySaver).isFalse()
    }
}
