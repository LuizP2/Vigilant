package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakePowerModeSource
import com.vigilant.core.testing.FakeShell
import com.vigilant.feature.settings.SettingsRoute
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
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
class NativeModesUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var power: FakePowerModeSource

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun waitForTextContaining(text: String) =
        waitUntil { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun settingsShowsThePhoneBatterySaverAndWhatVigilantDoesAboutIt() {
        power.batterySaver = true
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForTextContaining("Economia de energia do Android")
        waitForTextContaining("limpezas automáticas pausadas")

        // Turned off from the quick settings tile: the screen follows.
        power.batterySaver = false
        waitForTextContaining("Desligada")
    }

    @Test fun withShizukuTheSwitchTogglesTheSystemSaver() {
        shell.state = PrivilegeStatus.GRANTED
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForTextContaining("Economia de energia do Android")
        compose.onNodeWithContentDescription("Economia de energia do Android").performScrollTo().performClick()
        waitUntil { power.batterySaver }
        waitForTextContaining("limpezas automáticas pausadas")
    }
}
