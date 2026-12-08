package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.google.common.truth.Truth.assertThat
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeShell
import com.vigilant.feature.details.DetailsDestination
import com.vigilant.feature.details.detailsScreen
import com.vigilant.feature.processes.ProcessesRoute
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
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h4000dp") // tall: Ajustes is long and lazy lists only compose what is on screen
class ShizukuUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var shell: FakeShell

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun waitForText(text: String) = waitUntil { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    private fun waitForTextContaining(text: String) =
        waitUntil { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test fun settingsAsksShizukuForPermission() {
        shell.state = PrivilegeStatus.NOT_GRANTED
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForText("Shizuku (ADB)")
        compose.onNodeWithText("Autorizar").performScrollTo().performClick()
        waitUntil { shell.state == PrivilegeStatus.GRANTED }
        waitForText("Economia profunda ao bloquear")
    }

    /** Users who never heard of Shizuku get a plain-language guide right next to it. */
    @Test fun infoButtonExplainsShizukuAndHowToSetItUp() {
        shell.state = PrivilegeStatus.UNAVAILABLE
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForText("Shizuku (ADB)")
        compose.onNodeWithContentDescription("O que é o Shizuku?").performScrollTo().performClick()

        waitForText("O que é o Shizuku?")
        waitForTextContaining("Como ativar")
        waitForTextContaining("Depuração sem fio")
        waitForText("É seguro?")
        compose.onNodeWithText("Entendi").performScrollTo().performClick()
        waitUntil { compose.onAllNodes(hasText("Como ativar", substring = true)).fetchSemanticsNodes().isEmpty() }
    }

    @Test fun detailsStopsASingleServiceWhenAuthorised() {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        compose.setContent {
            VigilantTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = DetailsDestination("com.instagram.android")) { detailsScreen(onBack = {}) }
            }
        }

        waitForText("SyncService")
        compose.onNodeWithText("Parar").performScrollTo().performClick()
        waitUntil { "am stopservice -n com.instagram.android/com.instagram.android.SyncService" in shell.commands }
    }

    @Test fun processListShowsCpuAndMemory() {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        shell.respond("dumpsys cpuinfo", "  30% 2/com.zhiliaoapp.musically: 20% user + 10% kernel")
        shell.respond("dumpsys meminfo -c", "proc,cached,com.zhiliaoapp.musically,2,540672,N/A,e")
        compose.setContent { VigilantTheme { ProcessesRoute(onOpenDetails = {}) } }

        waitForText("30,0% CPU")
        waitForText("528 MB")
        assertThat(shell.commands).contains("dumpsys cpuinfo")
    }
}
