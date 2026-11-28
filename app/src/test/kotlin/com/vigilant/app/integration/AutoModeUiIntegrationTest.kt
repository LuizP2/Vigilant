package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.paging.testing.asSnapshot
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.testing.FakeDevice.App
import com.vigilant.feature.presets.PresetEditorDestination
import com.vigilant.feature.presets.PresetsRoute
import com.vigilant.feature.presets.presetEditorScreen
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
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h2600dp")
class AutoModeUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var presets: PresetRepository

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun waitForText(text: String) = waitUntil { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun theEditorChoosesTheAppsAndBoostersOfAMode() {
        device.install(App("com.dts.freefireth", "Free Fire"))
        val gameId = runBlocking { presets.ensureDefaults(); presets.paged().asSnapshot().single { it.name == "Jogo" }.id }
        compose.setContent {
            VigilantTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = PresetEditorDestination(gameId)) { presetEditorScreen(onDone = {}) }
            }
        }

        waitForText("+ Adicionar app de ativação") // section titles render in caps, so wait on its own button
        compose.onNodeWithText("+ Adicionar app de ativação").performScrollTo().performClick()
        waitForText("Free Fire")
        compose.onNodeWithText("Free Fire").performClick()
        waitForText("Free Fire")
        compose.onNodeWithContentDescription("Pausar sincronização de contas").performScrollTo().performClick()
        compose.onNodeWithText("Salvar modo").performClick()

        waitUntil {
            runBlocking { presets.get(gameId) }.let { p -> p!!.pauseSync && p.triggerApps.any { it.packageName == "com.dts.freefireth" } }
        }
    }

    @Test fun theModesScreenHasTheMasterSwitch() {
        compose.setContent { VigilantTheme { PresetsRoute(onEdit = {}) } }
        waitForText("Ativar modos ao abrir apps")
        compose.onNodeWithContentDescription("Ativar modos ao abrir apps").performScrollTo().performClick()
        waitUntil { !runBlocking { settings.settings.first() }.autoModes }
    }
}
