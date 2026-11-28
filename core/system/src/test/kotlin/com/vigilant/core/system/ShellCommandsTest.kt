package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.system.privileged.ShellCommands
import org.junit.Assert.assertThrows
import org.junit.Test

class ShellCommandsTest {
    @Test fun buildsExactCommands() {
        assertThat(ShellCommands.forceStop("com.instagram.android")).isEqualTo("am force-stop com.instagram.android")
        assertThat(ShellCommands.stopService("com.app", "com.app.sync.SyncService"))
            .isEqualTo("am stopservice -n com.app/com.app.sync.SyncService")
        assertThat(ShellCommands.backgroundRestricted("com.app", true)).isEqualTo("cmd appops set com.app RUN_ANY_IN_BACKGROUND ignore")
        assertThat(ShellCommands.backgroundRestricted("com.app", false)).isEqualTo("cmd appops set com.app RUN_ANY_IN_BACKGROUND allow")
        assertThat(ShellCommands.FORCE_IDLE).isEqualTo("dumpsys deviceidle force-idle")
        assertThat(ShellCommands.CPU_INFO).isEqualTo("dumpsys cpuinfo")
        assertThat(ShellCommands.MEM_INFO).isEqualTo("dumpsys meminfo -c")
    }

    @Test fun animationScaleTouchesTheThreeSystemScales() {
        assertThat(ShellCommands.setAnimationScale(0.5f)).containsExactly(
            "settings put global window_animation_scale 0.5",
            "settings put global transition_animation_scale 0.5",
            "settings put global animator_duration_scale 0.5",
        ).inOrder()
        assertThat(ShellCommands.setAnimationScale(0f).first()).endsWith(" 0.0")
    }

    @Test fun cachedAppsFreezer() {
        assertThat(ShellCommands.setCachedAppsFreezer(true)).isEqualTo("settings put global cached_apps_freezer enabled")
        assertThat(ShellCommands.setCachedAppsFreezer(false)).isEqualTo("settings put global cached_apps_freezer disabled")
    }

    @Test fun batterySaverUsesPowerCommandOnAndroid10AndTheSettingBefore() {
        assertThat(ShellCommands.setBatterySaver(true, sdk = 29)).isEqualTo("cmd power set-mode 1")
        assertThat(ShellCommands.setBatterySaver(false, sdk = 35)).isEqualTo("cmd power set-mode 0")
        assertThat(ShellCommands.setBatterySaver(true, sdk = 28)).isEqualTo("settings put global low_power 1")
        assertThat(ShellCommands.setBatterySaver(false, sdk = 26)).isEqualTo("settings put global low_power 0")
    }

    /** Package and class names end up in a shell: anything that is not a plain Java name is refused. */
    @Test fun refusesShellInjection() {
        listOf("com.app; reboot", "com.app && rm -rf /", "com.app\$(id)", "app", "com..app", "com.app ", "-rf").forEach { bad ->
            assertThrows(IllegalArgumentException::class.java) { ShellCommands.forceStop(bad) }
        }
        assertThrows(IllegalArgumentException::class.java) { ShellCommands.stopService("com.app", "Svc;reboot") }
        assertThrows(IllegalArgumentException::class.java) { ShellCommands.setAnimationScale(-1f) }
    }
}
