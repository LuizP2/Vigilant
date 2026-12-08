package com.vigilant.app.integration

import android.os.Looper
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import com.google.common.truth.Truth.assertThat
import com.vigilant.app.HiltTestActivity
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.domain.CollectConsumptionUseCase
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeDeviceMetricsSource
import com.vigilant.core.testing.FakeShell
import com.vigilant.feature.processes.ConsumptionRoute
import com.vigilant.feature.processes.ProcessesRoute
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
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
class ConsumptionUiIntegrationTest : IntegrationTest() {
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var sensors: FakeDeviceMetricsSource
    @Inject lateinit var collect: CollectConsumptionUseCase
    @Inject lateinit var metrics: MetricsRepository
    @Inject lateinit var self: com.vigilant.core.testing.FakeSelfUsageSource

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(15_000) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
        condition()
    }
    private fun waitForText(text: String) = try {
        waitUntil { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: Throwable) {
        throw AssertionError("'$text' não apareceu\n" + compose.onRoot().printToString(maxDepth = 40).lines().filter { "Text =" in it || "ContentDescription" in it }.joinToString("\n").take(3000))
    }
    private fun top(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    private fun phoneWithReadings() {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        sensors.temperatureC = 45f
        shell.respond(
            "dumpsys cpuinfo",
            """
              30% 2/com.zhiliaoapp.musically: 20% user + 10% kernel
              12% 1/com.instagram.android: 8% user + 4% kernel
            """.trimIndent(),
        )
        shell.respond(
            "dumpsys meminfo -c",
            """
              proc,cached,com.instagram.android,1,400000,N/A,e
              proc,cached,com.spotify.music,3,900000,N/A,e
            """.trimIndent(),
        )
        runBlocking { collect() }
    }

    @Test fun rankingsGoFromMostToLeastAndRestrictTheChosenApps() {
        phoneWithReadings()
        compose.setContent { VigilantTheme { ConsumptionRoute(onBack = {}, onOpenDetails = {}) } }

        waitForText("TikTok")
        assertThat(top("TikTok")).isLessThan(top("Instagram"))

        compose.onNodeWithContentDescription("Selecionar TikTok").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Selecionar Instagram").performScrollTo().performClick()
        compose.onNodeWithText("Restringir 2 apps").performClick()

        waitUntil { shell.commands.containsAll(listOf(
            "cmd appops set com.zhiliaoapp.musically RUN_ANY_IN_BACKGROUND ignore",
            "cmd appops set com.instagram.android RUN_ANY_IN_BACKGROUND ignore",
        )) }
        waitForText("Restrito")
    }

    @Test fun ramRankingPutsTheBiggestFirst() {
        phoneWithReadings()
        compose.setContent { VigilantTheme { ConsumptionRoute(onBack = {}, onOpenDetails = {}) } }
        waitForText("TikTok")

        compose.onNodeWithText("RAM").performClick()
        waitForText("Spotify")
        assertThat(top("Spotify")).isLessThan(top("Instagram"))
    }

    @Test fun temperatureChartShowsTheDaysPeak() {
        sensors.temperatureC = 38f
        runBlocking { metrics.record(metrics.sampleOnce()) }
        clock.advanceMinutes(30)
        sensors.temperatureC = 46f
        runBlocking { metrics.record(metrics.sampleOnce()) }
        clock.advanceMinutes(30)
        sensors.temperatureC = 39f
        runBlocking { metrics.record(metrics.sampleOnce()) }

        compose.setContent { VigilantTheme { ConsumptionRoute(onBack = {}, onOpenDetails = {}) } }
        waitForText("Máx 46 °C")
        waitForText("Agora 39 °C")
    }

    @Test fun showsWhatVigilantItselfCosts() {
        self.cpuTimeMs = 0
        runBlocking { metrics.record(metrics.sampleOnce()) }
        clock.advanceMinutes(1)
        self.cpuTimeMs = 20_000 // 20 s in one minute: heavy
        runBlocking { metrics.record(metrics.sampleOnce()) }

        compose.setContent { VigilantTheme { ConsumptionRoute(onBack = {}, onOpenDetails = {}) } }
        waitForText("O próprio Vigilant")
        waitForText("Pesado")
    }

    @Test fun processesScreenOpensTheRankings() {
        installTypicalPhone()
        var opened = false
        compose.setContent { VigilantTheme { ProcessesRoute(onOpenDetails = {}, onOpenConsumption = { opened = true }) } }
        waitForText("Temperatura e consumo dos apps")
        compose.onNodeWithText("Temperatura e consumo dos apps").performClick()
        assertThat(opened).isTrue()
    }
}
