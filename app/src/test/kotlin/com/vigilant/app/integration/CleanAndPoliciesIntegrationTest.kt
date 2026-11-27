package com.vigilant.app.integration

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.domain.QuickCleanUseCase
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.testing.FakeDevice
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class CleanAndPoliciesIntegrationTest : IntegrationTest() {
    @Inject lateinit var clean: QuickCleanUseCase
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var rules: RuleRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var processes: ProcessRepository

    @Test fun quickCleanEndsOnlyUserAppsIdlePastTheThreshold() = runTest {
        installTypicalPhone()
        val result = clean(idleMinutes = 10)

        // Instagram (12 min) and TikTok (40 min); not Spotify (5), WhatsApp (3), Chrome (fg), GMS (system).
        assertThat(device.killed).containsExactly("com.instagram.android", "com.zhiliaoapp.musically")
        assertThat(result.killed).isEqualTo(2)
        assertThat(result.freedBytes).isEqualTo(2 * device.memoryPerKill)
    }

    @Test fun quickCleanAllRespectsExceptionsAndKeepList() = runTest {
        installTypicalPhone()
        rules.setNeverKill("com.whatsapp", "WhatsApp", true)

        val result = clean(idleMinutes = 0, keep = listOf("com.spotify.music"))

        assertThat(device.killed).containsExactly("com.instagram.android", "com.zhiliaoapp.musically")
        assertThat(result.killed).isEqualTo(2)
    }

    @Test fun eligibleCountMatchesWhatCleanWouldKill() = runTest {
        installTypicalPhone()
        processes.refresh()
        assertThat(processes.countIdleBackground(10).first()).isEqualTo(2)
        assertThat(processes.countIdleBackground(0).first()).isEqualTo(4)
    }

    @Test fun nothingToCleanReportsZero() = runTest {
        device.install(FakeDevice.App("com.android.chrome", "Chrome", lastUsedAgoMin = 0, inForeground = true))
        val result = clean(idleMinutes = 0)
        assertThat(result.killed).isEqualTo(0)
        assertThat(device.killed).isEmpty()
    }

    @Test fun screenOffKillsBackgroundOnlyWhenEnabled() = runTest {
        installTypicalPhone()
        settings.update { it.copy(killOnScreenLock = false) }
        assertThat(enforce(PolicyTrigger.SCREEN_OFF)).isEqualTo(0)

        settings.update { it.copy(killOnScreenLock = true) }
        assertThat(enforce(PolicyTrigger.SCREEN_OFF)).isEqualTo(4)
        assertThat(device.killed).containsNoneOf("com.android.chrome", "com.google.android.gms")
    }

    @Test fun backgroundLimitKeepsTheMostRecentApps() = runTest {
        installTypicalPhone()
        settings.update { it.copy(backgroundLimit = BackgroundLimit.TWO) }

        enforce(PolicyTrigger.PERIODIC)

        // Keeps WhatsApp (3 min) and Spotify (5 min); ends the older two.
        assertThat(device.killed).containsExactly("com.instagram.android", "com.zhiliaoapp.musically")
    }

    @Test fun restrictedAppsAreEndedPeriodically() = runTest {
        installTypicalPhone()
        rules.setRestricted("com.spotify.music", "Spotify", true)
        enforce(PolicyTrigger.PERIODIC)
        assertThat(device.killed).containsExactly("com.spotify.music")
    }
}
