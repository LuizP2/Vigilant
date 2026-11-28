package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.OverlayPosition
import com.vigilant.feature.settings.SettingsRoute
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h2400dp")
class OverlayUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var settings: SettingsRepository

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun current() = runBlocking { settings.settings.first() }

    @Test fun eachMetricAndThePositionAreChosenInSettings() {
        compose.setContent { VigilantTheme { SettingsRoute() } }
        waitUntil { compose.onAllNodes(hasText("Monitor flutuante")).fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithContentDescription("Mostrar RAM no monitor").performScrollTo().performClick()
        waitUntil { OverlayMetric.RAM !in current().overlayMetrics }

        compose.onNodeWithContentDescription("Mostrar Bateria no monitor").performScrollTo().performClick()
        waitUntil { OverlayMetric.BATTERY in current().overlayMetrics }

        compose.onNodeWithContentDescription("Posição: inferior esquerda").performScrollTo().performClick()
        waitUntil { current().overlayPosition == OverlayPosition.BOTTOM_START }

        // Live preview reflects the choice (sample values).
        waitUntil { compose.onAllNodes(hasText("BAT", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }
}
