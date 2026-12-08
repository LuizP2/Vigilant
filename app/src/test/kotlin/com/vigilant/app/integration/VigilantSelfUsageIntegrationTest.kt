package com.vigilant.app.integration

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.VigilantUsageUseCase
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.VigilantWeight
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.testing.FakeSelfUsageSource
import com.vigilant.core.testing.FakeShell
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Inject

/** Vigilant's own CPU, RAM and Shizuku commands ride along with the device samples it already keeps. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
class VigilantSelfUsageIntegrationTest : IntegrationTest() {
    @Inject lateinit var self: FakeSelfUsageSource
    @Inject lateinit var shell: FakeShell
    @Inject lateinit var privileged: PrivilegedController
    @Inject lateinit var metrics: MetricsRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var usage: VigilantUsageUseCase

    @Test fun reportsItsOwnCpuMemoryAndShizukuCommands() = runTest {
        installTypicalPhone()
        shell.state = PrivilegeStatus.GRANTED
        self.cpuTimeMs = 1_000
        self.rssBytes = 90L * 1024 * 1024
        metrics.record(metrics.sampleOnce())

        clock.advanceMinutes(1)
        self.cpuTimeMs = 4_000 // 3 s of CPU in that minute
        self.rssBytes = 120L * 1024 * 1024
        privileged.forceStop("com.instagram.android")
        privileged.forceStop("com.zhiliaoapp.musically")
        metrics.record(metrics.sampleOnce())

        val report = usage.report().first()
        val hour = report.lastHour!!
        assertThat(hour.cpuPercent).isWithin(0.001f).of(0.625f) // 3 s / (60 s × 8 cores)
        assertThat(hour.memoryNowBytes).isEqualTo(120L * 1024 * 1024)
        assertThat(hour.shellCommands).isEqualTo(2)
        assertThat(hour.weight).isEqualTo(VigilantWeight.MODERATE)
    }

    @Test fun tipsFollowTheCurrentSettings() = runTest {
        settings.update { it.copy(floatingMonitor = true, overlayMetrics = setOf(OverlayMetric.CPU, OverlayMetric.FPS)) }
        assertThat(usage.report().first().tips.joinToString()).contains("FPS")

        settings.update { it.copy(overlayMetrics = setOf(OverlayMetric.CPU)) }
        assertThat(usage.report().first().tips.joinToString()).doesNotContain("FPS")
    }
}
