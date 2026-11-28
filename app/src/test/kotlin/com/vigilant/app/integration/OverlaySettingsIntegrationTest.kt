package com.vigilant.app.integration

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.SettingsRepository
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

    @Test fun fpsIsShownByDefault() = runTest {
        assertThat(settings.settings.first().overlayFps).isTrue()
    }

    @Test fun fpsPreferenceIsPersisted() = runTest {
        settings.update { it.copy(overlayFps = false) }
        assertThat(settings.settings.first().overlayFps).isFalse()
    }
}
