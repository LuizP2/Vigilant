package com.vigilant.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ModelTest {
    @Test fun impactScalesWithReceiversAndTriggers() {
        assertThat(Impact.estimate(1, 1)).isEqualTo(Impact.LOW)
        assertThat(Impact.estimate(2, 1)).isEqualTo(Impact.MEDIUM)
        assertThat(Impact.estimate(3, 2)).isEqualTo(Impact.HIGH)
    }

    @Test fun memoryFractionNeverNegative() {
        val m = MemoryUsage(totalBytes = 100, availableBytes = 150, lowMemory = false)
        assertThat(m.usedBytes).isEqualTo(0)
        assertThat(MemoryUsage(0, 0, false).usedFraction).isEqualTo(0f)
    }

    @Test fun thermalThresholds() {
        assertThat(ThermalStatus.fromCelsius(38f)).isEqualTo(ThermalStatus.NORMAL)
        assertThat(ThermalStatus.fromCelsius(45f)).isEqualTo(ThermalStatus.HOT)
        assertThat(ThermalStatus.fromCelsius(null)).isEqualTo(ThermalStatus.NORMAL)
    }

    @Test fun systemAppsAndExceptionsCannotBeKilled() {
        val base = AppProcess("a", "A", AppKind.BACKGROUND, 0, 0, 0, AppRule("a"))
        assertThat(base.canKill).isTrue()
        assertThat(base.copy(kind = AppKind.SYSTEM).canKill).isFalse()
        assertThat(base.copy(rule = AppRule("a", neverKill = true)).canKill).isFalse()
    }

    @Test fun largeAndOldFilesAreFlagged() {
        val day = 86_400_000L
        val now = 3_000 * day
        fun file(gb: Double, ageDays: Long, dir: Boolean = false) = StorageEntry(
            path = "/f", parentPath = "/", name = "f", isDirectory = dir,
            sizeBytes = (gb * StorageInsights.GB).toLong(), fileCount = 1, lastModifiedMs = now - ageDays * day,
        )
        assertThat(StorageInsights.isLargeAndOld(file(5.0, 800), now)).isTrue()
        assertThat(StorageInsights.isLargeAndOld(file(5.0, 30), now)).isFalse()     // recent
        assertThat(StorageInsights.isLargeAndOld(file(0.2, 800), now)).isFalse()    // small
        assertThat(StorageInsights.isLargeAndOld(file(5.0, 800, dir = true), now)).isFalse() // folders never
    }

    @Test fun shareOfParent() {
        val e = StorageEntry("/a", "/", "a", true, 250, 1, 0)
        assertThat(StorageInsights.share(e, parentBytes = 1000)).isWithin(0.001f).of(0.25f)
        assertThat(StorageInsights.share(e, parentBytes = 0)).isEqualTo(0f)
    }

    @Test fun deepDozeNeedsTheMonitorForScreenOffEvents() {
        val idle = UserSettings(killOnScreenLock = false, floatingMonitor = false, backgroundLimit = BackgroundLimit.DEFAULT)
        assertThat(idle.needsMonitorService).isFalse()
        assertThat(idle.copy(deepDozeOnLock = true).needsMonitorService).isTrue()
    }

    @Test fun overlayDefaultsAndAtLeastOneMetric() {
        val d = UserSettings()
        assertThat(d.overlayMetrics).containsExactly(OverlayMetric.CPU, OverlayMetric.RAM, OverlayMetric.TEMPERATURE, OverlayMetric.FPS)
        assertThat(d.overlayPosition).isEqualTo(OverlayPosition.TOP_END)

        val onlyCpu = UserSettings(overlayMetrics = setOf(OverlayMetric.CPU))
        assertThat(onlyCpu.withOverlayMetric(OverlayMetric.CPU, enabled = false).overlayMetrics).containsExactly(OverlayMetric.CPU)
        assertThat(onlyCpu.withOverlayMetric(OverlayMetric.BATTERY, enabled = true).overlayMetrics)
            .containsExactly(OverlayMetric.CPU, OverlayMetric.BATTERY)
        assertThat(d.withOverlayMetric(OverlayMetric.FPS, enabled = false).overlayMetrics).doesNotContain(OverlayMetric.FPS)
    }

    @Test fun appTriggersNeedTheMonitorOnlyWhenEnabled() {
        val idle = UserSettings(killOnScreenLock = false, floatingMonitor = false, backgroundLimit = BackgroundLimit.DEFAULT)
        assertThat(idle.needsMonitorService(hasAppTriggers = false)).isFalse()
        assertThat(idle.needsMonitorService(hasAppTriggers = true)).isTrue()
        assertThat(idle.copy(autoModes = false).needsMonitorService(hasAppTriggers = true)).isFalse()
        assertThat(UserSettings().autoModes).isTrue()
    }
}
