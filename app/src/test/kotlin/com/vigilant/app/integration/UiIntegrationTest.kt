package com.vigilant.app.integration

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import com.google.common.truth.Truth.assertThat
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.testing.FakeFocusController
import com.vigilant.feature.presets.PresetsRoute
import com.vigilant.feature.processes.ProcessesRoute
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import dagger.hilt.android.testing.HiltTestApplication
import android.os.Looper
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import javax.inject.Inject

/** Real routes + real ViewModels + real data layer, driven through the UI. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h2000dp") // tall: lazy lists only compose what is on screen
class UiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var focus: FakeFocusController

    /** On timeout, fails with the texts actually on screen: intermittent failures stay diagnosable. */
    private fun waitForText(text: String) = try {
        waitAdvancingMainLooper { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        throw AssertionError("'$text' não apareceu. killed=${device.killed}\n" + compose.onRoot().printToString(maxDepth = 40).lines().filter { "Text =" in it || "ContentDescription" in it }.joinToString("\n").take(3000))
    }

    /** ViewModel delays run on the main looper, whose clock only moves when advanced. */
    private fun waitAdvancingMainLooper(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }

    @Test fun processesScreenShowsTheDeviceAndFilters() {
        installTypicalPhone()
        compose.setContent { VigilantTheme { ProcessesRoute(onOpenDetails = {}) } }

        waitForText("Instagram")
        compose.onNodeWithText("Instagram").assertIsDisplayed()

        compose.onNodeWithText("Sistema").performClick()
        waitForText("Google Play Services")
        waitAdvancingMainLooper { compose.onAllNodes(hasText("Instagram")).fetchSemanticsNodes().isEmpty() }
    }

    @Test fun killFlowAsksThenEndsTheAppAfterTheUndoWindow() {
        installTypicalPhone()
        compose.setContent { VigilantTheme { ProcessesRoute(onOpenDetails = {}) } }
        waitForText("TikTok")

        compose.onNodeWithContentDescription("Encerrar TikTok").performClick()
        waitForText("Encerrar TikTok?")
        compose.onNodeWithText("Encerrar").performClick()
        waitForText("Encerrando TikTok…")

        // The kill waits out the 4 s undo window on the main looper.
        waitAdvancingMainLooper { device.killed.contains("com.zhiliaoapp.musically") }
        waitForText("TikTok encerrado")
    }

    @Test fun applyingGameModeFromTheModesScreen() {
        installTypicalPhone()
        compose.setContent { VigilantTheme { PresetsRoute(onEdit = {}) } }

        waitForText("Jogo")
        compose.onAllNodes(hasText("Aplicar"))[0].performClick()

        waitAdvancingMainLooper { focus.doNotDisturb }
        waitForText("Modo Jogo ativo")
        waitAdvancingMainLooper { device.killed.containsAll(listOf("com.instagram.android", "com.zhiliaoapp.musically")) }
        assertThat(device.killed).containsNoneOf("com.android.chrome", "com.google.android.gms")
    }
}
