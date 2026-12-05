package com.vigilant.app.integration

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.ConsumptionRepository
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.domain.CollectConsumptionUseCase
import com.vigilant.core.domain.RestrictAppsUseCase
import com.vigilant.core.model.ConsumptionMetric
import com.vigilant.core.model.ConsumptionWindow
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.testing.FakeDeviceMetricsSource
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/**
 * Which apps heat the phone, use the most CPU and hold the most RAM, collected a few times an hour
 * (Shizuku) so the rankings cost almost nothing, and restricting the ones the user picks.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class ConsumptionIntegrationTest : IntegrationTest() {
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var sensors: FakeDeviceMetricsSource
    @Inject lateinit var collect: CollectConsumptionUseCase
    @Inject lateinit var consumption: ConsumptionRepository
    @Inject lateinit var restrict: RestrictAppsUseCase
    @Inject lateinit var metrics: MetricsRepository

    private fun phoneReads(cpu: String, mem: String = "") {
        shell.respond("dumpsys cpuinfo", cpu.trimIndent())
        shell.respond("dumpsys meminfo -c", mem.trimIndent())
    }

    private fun typicalReadings() = phoneReads(
        cpu = """
            30% 2/com.zhiliaoapp.musically: 20% user + 10% kernel
            12% 1/com.instagram.android: 8% user + 4% kernel
            1% 3/com.whatsapp: 1% user + 0% kernel
            50% 4/com.google.android.gms: 40% user + 10% kernel
            5% 5/com.vigilant: 4% user + 1% kernel
        """,
        mem = """
            proc,cached,com.instagram.android,1,400000,N/A,e
            proc,cached,com.zhiliaoapp.musically,2,100000,N/A,e
            proc,cached,com.spotify.music,3,900000,N/A,e
            proc,cached,com.google.android.gms,4,800000,N/A,e
        """,
    )

    private suspend fun ranking(metric: ConsumptionMetric, window: ConsumptionWindow = ConsumptionWindow.DAY) =
        consumption.ranking(metric, window).asSnapshot()

    @Test fun eachRankingGoesFromMostToLeast() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        sensors.temperatureC = 45f
        typicalReadings()

        collect()

        // System apps and Vigilant itself never show up: they are not the user's to restrict.
        assertThat(ranking(ConsumptionMetric.HEAT).map { it.label }).containsExactly("TikTok", "Instagram", "WhatsApp").inOrder()
        assertThat(ranking(ConsumptionMetric.CPU).map { it.label }).containsExactly("TikTok", "Instagram", "WhatsApp").inOrder()
        assertThat(ranking(ConsumptionMetric.MEMORY).map { it.label }).containsExactly("Spotify", "Instagram", "TikTok").inOrder()

        val spotify = ranking(ConsumptionMetric.MEMORY).first()
        assertThat(spotify.averageMemoryBytes).isEqualTo(900_000L * 1024)
        val tiktok = ranking(ConsumptionMetric.CPU).first()
        assertThat(tiktok.averageCpuPercent).isEqualTo(30f)
    }

    @Test fun heatOnlyCountsWhatRanWhileThePhoneWasWarm() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        sensors.temperatureC = 30f
        typicalReadings()
        collect()

        assertThat(ranking(ConsumptionMetric.HEAT)).isEmpty()
        assertThat(ranking(ConsumptionMetric.CPU)).isNotEmpty()

        clock.advanceMinutes(10)
        sensors.temperatureC = 46f
        phoneReads(cpu = "40% 3/com.whatsapp: 30% user + 10% kernel")
        collect()

        val heat = ranking(ConsumptionMetric.HEAT)
        assertThat(heat.map { it.label }).containsExactly("WhatsApp")
        assertThat(consumption.heatTotal(ConsumptionWindow.DAY).first()).isEqualTo(heat.single().heat)
    }

    @Test fun theWeekAddsUpWhatTheDayLeavesOut() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        phoneReads(cpu = "20% 3/com.whatsapp: 20% user + 0% kernel")
        collect()

        clock.advanceMinutes(3 * 24 * 60)
        phoneReads(cpu = "10% 1/com.instagram.android: 10% user + 0% kernel")
        collect()

        assertThat(ranking(ConsumptionMetric.CPU, ConsumptionWindow.DAY).map { it.label }).containsExactly("Instagram")
        assertThat(ranking(ConsumptionMetric.CPU, ConsumptionWindow.WEEK).map { it.label }).containsExactly("WhatsApp", "Instagram").inOrder()

        clock.advanceMinutes(5 * 24 * 60)
        consumption.prune(olderThanMs = 7 * 24 * 60 * 60_000L)
        assertThat(ranking(ConsumptionMetric.CPU, ConsumptionWindow.WEEK).map { it.label }).containsExactly("Instagram")
    }

    @Test fun withoutShizukuOnlyTheTemperatureIsRecorded() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.NOT_RUNNING
        sensors.temperatureC = 41f

        collect()

        assertThat(shell.commands).isEmpty()
        assertThat(ranking(ConsumptionMetric.CPU)).isEmpty()
        assertThat(metrics.history(0).first().map { it.temperatureC }).containsExactly(41f)
    }

    @Test fun restrictingTheChosenAppsBlocksThemInTheSystem() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        typicalReadings()
        collect()

        val result = restrict(mapOf("com.zhiliaoapp.musically" to "TikTok", "com.instagram.android" to "Instagram"), restricted = true)

        assertThat(result.count).isEqualTo(2)
        assertThat(result.systemLevel).isTrue()
        assertThat(shell.commands).containsAtLeast(
            "cmd appops set com.zhiliaoapp.musically RUN_ANY_IN_BACKGROUND ignore",
            "cmd appops set com.instagram.android RUN_ANY_IN_BACKGROUND ignore",
        )
        assertThat(ranking(ConsumptionMetric.CPU).filter { it.restricted }.map { it.label }).containsExactly("TikTok", "Instagram")

        restrict(mapOf("com.zhiliaoapp.musically" to "TikTok"), restricted = false)
        assertThat(shell.commands).contains("cmd appops set com.zhiliaoapp.musically RUN_ANY_IN_BACKGROUND allow")
        assertThat(ranking(ConsumptionMetric.CPU).filter { it.restricted }.map { it.label }).containsExactly("Instagram")
    }
}
