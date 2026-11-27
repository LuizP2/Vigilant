package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.StartupRepository
import com.vigilant.core.domain.DisableHighImpactStartupUseCase
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.model.Impact
import com.vigilant.core.model.StartupTrigger
import com.vigilant.core.testing.FakeDevice
import com.vigilant.core.testing.FakeReleaseSource
import com.vigilant.core.update.Release
import com.vigilant.core.update.UpdateRepository
import com.vigilant.core.update.UpdateState
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class StartupAndUpdateIntegrationTest : IntegrationTest() {
    @Inject lateinit var startup: StartupRepository
    @Inject lateinit var rules: RuleRepository
    @Inject lateinit var disableHigh: DisableHighImpactStartupUseCase
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var updates: UpdateRepository
    @Inject lateinit var releases: FakeReleaseSource

    @Test fun bootAppsAreListedByImpact() = runTest {
        installTypicalPhone()
        device.install(FakeDevice.App("com.shopee", "Shopee", wakeTriggers = listOf("Rede conectada")))
        startup.refresh()

        val boot = startup.paged(StartupTrigger.BOOT).asSnapshot()
        assertThat(boot.map { it.label }).containsExactly("Instagram", "TikTok", "WhatsApp", "Spotify").inOrder()
        assertThat(boot.first().impact).isEqualTo(Impact.HIGH)
        assertThat(startup.paged(StartupTrigger.WAKE).asSnapshot().map { it.label }).containsExactly("Shopee")
        assertThat(startup.summary.first().total).isEqualTo(5)
    }

    @Test fun disablingHighImpactBlocksOnlyThoseAndBootEnforcesIt() = runTest {
        installTypicalPhone()
        startup.refresh()

        assertThat(disableHigh()).isEqualTo(2)
        val summary = startup.summary.first()
        assertThat(summary.highImpactEnabled).isEqualTo(0)
        assertThat(summary.enabled).isEqualTo(2)

        enforce(PolicyTrigger.BOOT)
        assertThat(device.killed).containsExactly("com.instagram.android", "com.zhiliaoapp.musically")
    }

    @Test fun toggleIsPersistedAsARule() = runTest {
        installTypicalPhone()
        startup.refresh()
        val spotify = startup.paged(StartupTrigger.BOOT).asSnapshot().single { it.label == "Spotify" }

        rules.setStartupBlocked(spotify.packageName, spotify.label, true)

        assertThat(startup.paged(StartupTrigger.BOOT).asSnapshot().single { it.label == "Spotify" }.enabled).isFalse()
        assertThat(rules.startupBlocked()).containsExactly("com.spotify.music")
    }

    private fun release(version: String) = Release(version, "Novidades", "https://example.invalid/v.apk", 1_000, null, "https://example.invalid")

    @Test fun newerReleaseIsOffered() = runTest {
        releases.release = release("99.0.0")
        assertThat(updates.checkNow()?.version).isEqualTo("99.0.0")
        assertThat(updates.state.value).isInstanceOf(UpdateState.Available::class.java)
    }

    @Test fun sameOrOlderReleaseMeansUpToDate() = runTest {
        releases.release = release("0.0.1")
        assertThat(updates.checkNow()).isNull()
        assertThat(updates.state.value).isInstanceOf(UpdateState.UpToDate::class.java)
    }

    @Test fun failuresSurfaceTheirMessage() = runTest {
        releases.error = "Nenhuma versão publicada"
        updates.checkNow()
        assertThat((updates.state.value as UpdateState.Failed).message).isEqualTo("Nenhuma versão publicada")
    }
}
