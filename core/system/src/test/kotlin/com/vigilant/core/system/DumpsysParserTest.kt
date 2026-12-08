package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.system.privileged.DumpsysParser
import org.junit.Test

class DumpsysParserTest {
    private val cpuinfo = """
        Load: 4.62 / 4.33 / 4.2
        CPU usage from 61234ms to 1230ms ago (2026-11-28 10:00:00.000 to 2026-11-28 10:01:00.000):
          12% 1234/com.instagram.android: 8.1% user + 4% kernel / faults: 120 minor
          5.5% 2345/com.instagram.android:mqtt: 3% user + 2.5% kernel
          3.2% 999/system_server: 2% user + 1.2% kernel
          0.4% 4567/com.spotify.music: 0.2% user + 0.1% kernel
          1% 88/kswapd0: 0% user + 1% kernel
        21% TOTAL: 14% user + 6% kernel + 0.3% iowait
    """.trimIndent()

    private val meminfo = """
        version,1
        time,123456,789
        oom,native,90000,N/A
        proc,cached,com.instagram.android,12873,421888,N/A,e
        proc,svcb,com.instagram.android:mqtt,12900,30000,N/A,e
        proc,fore,com.android.chrome,333,688128,N/A,e
        proc,native,surfaceflinger,600,90000,N/A,e
        proc,broken
        total,9999999,N/A
    """.trimIndent()

    @Test fun cpuIsSummedPerPackageAcrossItsProcesses() {
        val cpu = DumpsysParser.cpuByPackage(cpuinfo)
        assertThat(cpu.getValue("com.instagram.android")).isWithin(0.01f).of(17.5f)
        assertThat(cpu.getValue("com.spotify.music")).isWithin(0.01f).of(0.4f)
        // Kernel threads, system_server and the TOTAL line are not apps.
        assertThat(cpu.keys).containsExactly("com.instagram.android", "com.spotify.music")
    }

    @Test fun memoryIsSummedPerPackageInBytes() {
        val mem = DumpsysParser.memoryByPackage(meminfo)
        assertThat(mem.getValue("com.instagram.android")).isEqualTo((421_888L + 30_000L) * 1024)
        assertThat(mem.getValue("com.android.chrome")).isEqualTo(688_128L * 1024)
        assertThat(mem.keys).doesNotContain("surfaceflinger")
    }

    @Test fun garbageYieldsNothing() {
        assertThat(DumpsysParser.cpuByPackage("Permission Denial")).isEmpty()
        assertThat(DumpsysParser.memoryByPackage("")).isEmpty()
    }

    @Test fun systemSettings() {
        assertThat(DumpsysParser.animationScale("0.5\n")).isEqualTo(0.5f)
        assertThat(DumpsysParser.animationScale("null")).isEqualTo(1f) // unset = Android default
        assertThat(DumpsysParser.cachedAppsFreezer("enabled")).isTrue()
        assertThat(DumpsysParser.cachedAppsFreezer("disabled\n")).isFalse()
        assertThat(DumpsysParser.cachedAppsFreezer("device_default")).isNull()
    }

    @Test fun privateDnsFromTheTwoGlobalSettings() {
        assertThat(DumpsysParser.privateDns("hostname\n", "dns.adguard-dns.com\n")).isEqualTo(com.vigilant.core.model.PrivateDns.hostname("dns.adguard-dns.com"))
        assertThat(DumpsysParser.privateDns("off", "dns.adguard-dns.com")).isEqualTo(com.vigilant.core.model.PrivateDns.Off)
        assertThat(DumpsysParser.privateDns("opportunistic", "null")).isEqualTo(com.vigilant.core.model.PrivateDns.Automatic)
        // Never set: Android's default is automatic.
        assertThat(DumpsysParser.privateDns("null", "null")).isEqualTo(com.vigilant.core.model.PrivateDns.Automatic)
        // Hostname mode without a host behaves as automatic too.
        assertThat(DumpsysParser.privateDns("hostname", "null")).isEqualTo(com.vigilant.core.model.PrivateDns.Automatic)
    }
}
