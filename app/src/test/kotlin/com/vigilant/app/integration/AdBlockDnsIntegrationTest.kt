package com.vigilant.app.integration

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.domain.AdBlockDnsUseCase
import com.vigilant.core.domain.DnsChange
import com.vigilant.core.model.AdBlockDns
import com.vigilant.core.model.PrivateDns
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/**
 * Ad-blocking DNS through Android's own Private DNS. Whatever was set before is saved the first
 * time Vigilant changes it, and one tap brings it back.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class AdBlockDnsIntegrationTest : IntegrationTest() {
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var dns: AdBlockDnsUseCase

    private val mode get() = shell.globalSettings["private_dns_mode"]
    private val host get() = shell.globalSettings["private_dns_specifier"]

    @Test fun offersKnownAdBlockingServers() {
        assertThat(AdBlockDns.providers.map { it.hostname })
            .containsAtLeast("dns.adguard-dns.com", "adblock.dns.mullvad.net", "p2.freedns.controld.com")
    }

    @Test fun applyingSavesWhatWasThereAndRevertBringsItBack() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        shell.globalSettings["private_dns_mode"] = "opportunistic"

        assertThat(dns.apply("dns.adguard-dns.com")).isEqualTo(DnsChange.Applied)
        assertThat(mode).isEqualTo("hostname")
        assertThat(host).isEqualTo("dns.adguard-dns.com")
        assertThat(dns.state().current).isEqualTo(PrivateDns.hostname("dns.adguard-dns.com"))
        assertThat(dns.state().backup).isEqualTo(PrivateDns.Automatic)

        // Trying another server keeps the original setting as the one to go back to.
        dns.apply("adblock.dns.mullvad.net")
        assertThat(dns.state().backup).isEqualTo(PrivateDns.Automatic)

        assertThat(dns.revert()).isTrue()
        assertThat(mode).isEqualTo("opportunistic")
        assertThat(dns.state().backup).isNull()
        assertThat(dns.state().current).isEqualTo(PrivateDns.Automatic)
    }

    @Test fun revertRestoresTheUsersOwnPrivateDnsExactly() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        shell.globalSettings["private_dns_mode"] = "hostname"
        shell.globalSettings["private_dns_specifier"] = "dns.quad9.net"

        dns.apply("dns.adguard-dns.com")
        dns.revert()

        assertThat(mode).isEqualTo("hostname")
        assertThat(host).isEqualTo("dns.quad9.net")
    }

    @Test fun revertTurnsPrivateDnsBackOffIfItWasOff() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        shell.globalSettings["private_dns_mode"] = "off"

        dns.apply("p2.freedns.controld.com")
        dns.revert()

        assertThat(mode).isEqualTo("off")
    }

    @Test fun withoutShizukuNothingIsTouched() = runTest {
        shell.state = PrivilegeStatus.NOT_RUNNING

        assertThat(dns.apply("dns.adguard-dns.com")).isEqualTo(DnsChange.NeedsManual)
        assertThat(shell.commands).isEmpty()
        assertThat(dns.state().current).isNull()
        assertThat(dns.state().backup).isNull()
    }

    @Test fun aBadHostnameIsRefusedBeforeReachingTheShell() = runTest {
        shell.state = PrivilegeStatus.GRANTED

        assertThat(dns.apply("dns.x; reboot")).isEqualTo(DnsChange.Invalid)
        assertThat(shell.commands.filter { it.startsWith("settings put") }).isEmpty()
        assertThat(dns.state().backup).isNull()
    }

    @Test fun whenTheSystemRefusesNothingIsLeftHalfDone() = runTest {
        shell.state = PrivilegeStatus.GRANTED
        shell.globalSettings["private_dns_mode"] = "opportunistic"
        shell.failing = true

        assertThat(dns.apply("dns.adguard-dns.com")).isEqualTo(DnsChange.Failed)
        assertThat(dns.state().backup).isNull()
    }
}
