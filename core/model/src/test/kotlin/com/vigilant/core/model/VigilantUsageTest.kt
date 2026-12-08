package com.vigilant.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Vigilant measuring itself: what it costs the phone, from the samples it already records. */
class VigilantUsageTest {
    private val min = 60_000L
    private val mb = 1024L * 1024

    private fun s(atMin: Long, cpuMs: Long?, rssMb: Long = 80, shell: Long = 0, shellMs: Long = 0) =
        MetricSample(atMin * min, 20f, 0.5f, 36f, 80, self = cpuMs?.let { SelfUsage(it, rssMb * mb, shell, shellMs) })

    @Test fun cpuIsTheShareOfTheWholeProcessor() {
        // 3 s of CPU in 1 min on an 8-core phone = 3 / (60 × 8) = 0.625 %.
        val u = VigilantUsage.of(listOf(s(0, 1_000), s(1, 4_000)), cores = 8)!!
        assertThat(u.cpuPercent).isWithin(0.001f).of(0.625f)
        assertThat(u.cpuSecondsPerHour).isWithin(0.01f).of(180f)
    }

    @Test fun aRestartedProcessCountsFromZeroAgain() {
        // CPU time is per process: after a restart the counter starts over, it never goes negative.
        val u = VigilantUsage.of(listOf(s(0, 50_000), s(1, 52_000), s(2, 1_000)), cores = 4)!!
        assertThat(u.cpuSeconds).isWithin(0.001f).of(3f)
    }

    @Test fun memoryNowAndPeak() {
        val u = VigilantUsage.of(listOf(s(0, 0, rssMb = 90), s(1, 10, rssMb = 140), s(2, 20, rssMb = 95)), cores = 8)!!
        assertThat(u.memoryNowBytes).isEqualTo(95 * mb)
        assertThat(u.memoryPeakBytes).isEqualTo(140 * mb)
    }

    @Test fun shizukuCommandsItCaused() {
        val u = VigilantUsage.of(listOf(s(0, 0, shell = 10, shellMs = 500), s(1, 10, shell = 14, shellMs = 1_700)), cores = 8)!!
        assertThat(u.shellCommands).isEqualTo(4)
        assertThat(u.shellSeconds).isWithin(0.001f).of(1.2f)
    }

    @Test fun verdictFromTheCpuShare() {
        assertThat(VigilantUsage.of(listOf(s(0, 0), s(60, 10_000)), cores = 8)!!.weight).isEqualTo(VigilantWeight.LIGHT)
        assertThat(VigilantUsage.of(listOf(s(0, 0), s(1, 3_000)), cores = 8)!!.weight).isEqualTo(VigilantWeight.MODERATE)
        assertThat(VigilantUsage.of(listOf(s(0, 0), s(1, 20_000)), cores = 8)!!.weight).isEqualTo(VigilantWeight.HEAVY)
    }

    @Test fun needsTwoReadingsToSayAnything() {
        assertThat(VigilantUsage.of(emptyList(), cores = 8)).isNull()
        assertThat(VigilantUsage.of(listOf(s(0, 1_000)), cores = 8)).isNull()
        // Samples from before this version have no self reading.
        assertThat(VigilantUsage.of(listOf(s(0, null), s(1, null)), cores = 8)).isNull()
    }

    @Test fun tipsPointAtTheSettingsThatCostTheMost() {
        val heavy = UserSettings(
            profile = UsageProfile.PERFORMANCE,
            floatingMonitor = true,
            overlayMetrics = setOf(OverlayMetric.CPU, OverlayMetric.FPS),
        )
        val tips = VigilantTips.of(heavy, hasAppTriggers = true, usage = null)
        assertThat(tips.joinToString()).contains("FPS")
        assertThat(tips.joinToString()).contains("Desempenho")
        assertThat(tips.joinToString()).contains("2 s")

        val light = UserSettings(killOnScreenLock = false, autoModes = false)
        assertThat(VigilantTips.of(light, hasAppTriggers = false, usage = null)).isEmpty()
    }

    @Test fun manyShizukuCommandsBecomeATip() {
        val busy = VigilantUsage.of(listOf(s(0, 0, shell = 0), s(60, 10, shell = 300)), cores = 8)
        assertThat(VigilantTips.of(UserSettings(autoModes = false, killOnScreenLock = false), false, busy).joinToString()).contains("Shizuku")
    }
}
