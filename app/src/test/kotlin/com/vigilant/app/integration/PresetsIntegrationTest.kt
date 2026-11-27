package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.ApplyPresetUseCase
import com.vigilant.core.domain.DeactivateModeUseCase
import com.vigilant.core.model.AppTheme
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.testing.FakeFocusController
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class PresetsIntegrationTest : IntegrationTest() {
    @Inject lateinit var presets: PresetRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var apply: ApplyPresetUseCase
    @Inject lateinit var deactivate: DeactivateModeUseCase
    @Inject lateinit var focus: FakeFocusController

    private suspend fun idOf(name: String) = presets.paged().asSnapshot().single { it.name == name }.id

    @Test fun defaultsAreSeededOnce() = runTest {
        presets.ensureDefaults()
        presets.ensureDefaults()
        assertThat(presets.paged().asSnapshot().map { it.name }).containsExactly("Jogo", "Foto", "Foco", "Bateria").inOrder()
    }

    @Test fun customPresetRoundTripsWithItsKeepList() = runTest {
        val id = presets.save(
            Preset(
                name = "  Treino  ", icon = PresetIcon.MUSIC, idleMinutes = 10, doNotDisturb = true,
                keepApps = listOf(InstalledApp("com.spotify.music", "Spotify", false)),
                launch = LaunchTarget.App("com.mi.health", "Mi Fitness"),
            ),
        )
        val saved = presets.get(id)!!
        assertThat(saved.name).isEqualTo("Treino")
        assertThat(saved.keepApps.map { it.packageName }).containsExactly("com.spotify.music")
        assertThat(saved.launch).isEqualTo(LaunchTarget.App("com.mi.health", "Mi Fitness"))
        assertThat(presets.paged().asSnapshot().single().keepCount).isEqualTo(1)

        // Editing replaces the keep list instead of appending to it.
        presets.save(saved.copy(keepApps = listOf(InstalledApp("com.whatsapp", "WhatsApp", false))))
        assertThat(presets.get(id)!!.keepApps.map { it.label }).containsExactly("WhatsApp")
    }

    @Test fun deletingCascadesAndClearsTheActiveMode() = runTest {
        val id = presets.save(Preset(name = "Temp", keepApps = listOf(InstalledApp("a", "A", false))))
        apply(id)
        assertThat(presets.activeMode()?.presetId).isEqualTo(id)

        presets.delete(id)
        assertThat(presets.get(id)).isNull()
        assertThat(presets.activeMode()).isNull()
    }

    @Test fun gameModeAppliesAndDeactivateRestoresEverything() = runTest {
        installTypicalPhone()
        presets.ensureDefaults()
        settings.update { it.copy(profile = UsageProfile.PERFORMANCE, backgroundLimit = BackgroundLimit.DEFAULT, floatingMonitor = false) }

        val result = apply(idOf("Jogo"))!!

        val during = settings.settings.first()
        assertThat(during.floatingMonitor).isTrue()
        assertThat(during.backgroundLimit).isEqualTo(BackgroundLimit.TWO)
        assertThat(during.profile).isEqualTo(UsageProfile.BALANCED)
        assertThat(focus.doNotDisturb).isTrue()
        assertThat(result.clean!!.killed).isEqualTo(4)
        assertThat(result.warnings).isEmpty()

        // A theme change while the mode is on must survive deactivation.
        settings.update { it.copy(theme = AppTheme.ROXO) }
        assertThat(deactivate()).isTrue()

        val after = settings.settings.first()
        assertThat(after.floatingMonitor).isFalse()
        assertThat(after.backgroundLimit).isEqualTo(BackgroundLimit.DEFAULT)
        assertThat(after.profile).isEqualTo(UsageProfile.PERFORMANCE)
        assertThat(after.theme).isEqualTo(AppTheme.ROXO)
        assertThat(focus.doNotDisturb).isFalse()
        assertThat(presets.activeMode()).isNull()
    }

    @Test fun switchingModesStillRestoresTheOriginalState() = runTest {
        presets.ensureDefaults()
        settings.update { it.copy(floatingMonitor = false, profile = UsageProfile.PERFORMANCE) }

        apply(idOf("Jogo"))
        apply(idOf("Bateria"))
        assertThat(settings.settings.first().profile).isEqualTo(UsageProfile.ECONOMY)

        deactivate()
        assertThat(settings.settings.first().profile).isEqualTo(UsageProfile.PERFORMANCE)
        assertThat(settings.settings.first().floatingMonitor).isFalse()
    }

    @Test fun photoModeOpensCameraAndKeepsTheLaunchedApp() = runTest {
        installTypicalPhone()
        presets.ensureDefaults()
        apply(idOf("Foto"))
        assertThat(device.launched).containsExactly(LaunchTarget.Camera)

        val id = presets.save(Preset(name = "Música", idleMinutes = 0, launch = LaunchTarget.App("com.spotify.music", "Spotify")))
        device.killed.clear()
        installTypicalPhone()
        apply(id)
        assertThat(device.killed).doesNotContain("com.spotify.music")
    }

    @Test fun missingDoNotDisturbAccessBecomesAWarning() = runTest {
        presets.ensureDefaults()
        focus.access = false
        val result = apply(idOf("Foco"))!!
        assertThat(result.warnings.single()).contains("Não perturbe")
    }

    @Test fun deactivateWithoutActiveModeIsANoOp() = runTest {
        assertThat(deactivate()).isFalse()
    }
}
