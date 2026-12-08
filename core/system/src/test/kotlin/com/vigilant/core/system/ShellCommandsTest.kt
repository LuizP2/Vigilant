package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.model.PrivateDns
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

    @Test fun privateDnsSetsTheHostBeforeTurningItOn() {
        assertThat(ShellCommands.setPrivateDns(PrivateDns.hostname("dns.adguard-dns.com"))).containsExactly(
            "settings put global private_dns_specifier dns.adguard-dns.com",
            "settings put global private_dns_mode hostname",
        ).inOrder()
        assertThat(ShellCommands.setPrivateDns(PrivateDns.Automatic)).containsExactly("settings put global private_dns_mode opportunistic")
        assertThat(ShellCommands.setPrivateDns(PrivateDns.Off)).containsExactly("settings put global private_dns_mode off")
    }

    /** The DNS host is typed by the user and ends up in a shell: only a plain hostname passes. */
    @Test fun privateDnsHostMustBeAPlainHostname() {
        listOf("dns.x; reboot", "dns x.com", "-rf", "localhost", "a..b.com", "\$(id).com", "https://dns.com", "dns.com/path", "").forEach { bad ->
            assertThrows(IllegalArgumentException::class.java) { ShellCommands.setPrivateDns(PrivateDns.hostname(bad)) }
        }
        assertThat(ShellCommands.setPrivateDns(PrivateDns.hostname("p2.freedns.controld.com"))).isNotEmpty()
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
