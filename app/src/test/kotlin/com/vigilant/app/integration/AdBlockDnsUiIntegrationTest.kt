package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.PrivilegeStatus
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
@Config(application = HiltTestApplication::class, sdk = [34], qualifiers = "w411dp-h4000dp")
class AdBlockDnsUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var shell: FakeShell

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun waitForText(text: String) = try {
        waitUntil { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        throw AssertionError("'$text' não apareceu\n" + compose.onRoot().printToString(maxDepth = 40).lines().filter { "Text =" in it || "ContentDescription" in it }.joinToString("\n").take(3000))
    }

    @Test fun pickAnAdBlockingDnsThenRevertIt() {
        shell.state = PrivilegeStatus.GRANTED
        shell.globalSettings["private_dns_mode"] = "opportunistic"
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForText("DNS sem anúncios")
        waitForText("Agora: Automático")
        compose.onNodeWithText("AdGuard DNS").performScrollTo().performClick()
        compose.onNodeWithText("Aplicar").performScrollTo().performClick()

        waitUntil { shell.globalSettings["private_dns_specifier"] == "dns.adguard-dns.com" && shell.globalSettings["private_dns_mode"] == "hostname" }
        waitForText("Agora: dns.adguard-dns.com")
        waitForText("Antes: Automático")

        compose.onNodeWithText("Reverter").performScrollTo().performClick()
        waitUntil { shell.globalSettings["private_dns_mode"] == "opportunistic" }
        waitForText("Agora: Automático")
    }

    @Test fun withoutShizukuItExplainsHowToDoItByHand() {
        shell.state = PrivilegeStatus.NOT_RUNNING
        compose.setContent { VigilantTheme { SettingsRoute() } }

        waitForText("DNS sem anúncios")
        waitForText("DNS privado")
        waitForText("Copiar endereço")
    }
}
