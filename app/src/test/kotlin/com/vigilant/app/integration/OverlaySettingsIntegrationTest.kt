package com.vigilant.app.integration

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.datastore.SettingsStore
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.OverlayPosition
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class OverlaySettingsIntegrationTest : IntegrationTest() {
    @Inject lateinit var settings: SettingsRepository
    @Inject @SettingsStore lateinit var store: DataStore<Preferences>

    @Test fun defaultsShowCpuRamTemperatureAndFpsTopRight() = runTest {
        val s = settings.settings.first()
        assertThat(s.overlayMetrics).containsExactly(OverlayMetric.CPU, OverlayMetric.RAM, OverlayMetric.TEMPERATURE, OverlayMetric.FPS)
        assertThat(s.overlayPosition).isEqualTo(OverlayPosition.TOP_END)
    }

    @Test fun chosenMetricsAndPositionArePersisted() = runTest {
        settings.update { it.copy(overlayMetrics = setOf(OverlayMetric.FPS, OverlayMetric.BATTERY), overlayPosition = OverlayPosition.BOTTOM_START) }
        val s = settings.settings.first()
        assertThat(s.overlayMetrics).containsExactly(OverlayMetric.FPS, OverlayMetric.BATTERY)
        assertThat(s.overlayPosition).isEqualTo(OverlayPosition.BOTTOM_START)
    }

    /** 1.3–1.6 had a single "FPS no monitor" switch: whoever turned it off keeps FPS off. */
    @Test fun legacyFpsSwitchIsMigrated() = runTest {
        store.edit { it[booleanPreferencesKey("overlay_fps")] = false }
        assertThat(settings.settings.first().overlayMetrics).containsExactly(OverlayMetric.CPU, OverlayMetric.RAM, OverlayMetric.TEMPERATURE)
    }
}
