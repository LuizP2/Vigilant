package com.vigilant.core.monitor

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus
import org.junit.Test

class OverlayTextTest {
    private val snap = DeviceSnapshot(
        timestampMs = 0,
        cpu = CpuUsage(42.4f, 8),
        memory = MemoryUsage(totalBytes = 100, availableBytes = 37, lowMemory = false),
        battery = BatteryState(80, false, 30f),
        thermal = ThermalState(38.6f, ThermalStatus.NORMAL),
        storage = StorageUsage(1, 1),
    )

    @Test fun includesFpsWhenKnown() {
        assertThat(OverlayText.format(snap, fps = 60)).isEqualTo("CPU 42,4% · RAM 63% · 38 °C · 60 FPS")
    }

    @Test fun omitsFpsWhenUnknownOrDisabled() {
        assertThat(OverlayText.format(snap, fps = null)).isEqualTo("CPU 42,4% · RAM 63% · 38 °C")
    }

    @Test fun fpsOnlyLineBeforeFirstSample() {
        assertThat(OverlayText.format(null, fps = 90)).isEqualTo("90 FPS")
        assertThat(OverlayText.format(null, fps = null)).isEqualTo("Vigilant")
    }

    @Test fun showsOnlyTheChosenMetricsInAFixedOrder() {
        val metrics = setOf(OverlayMetric.FPS, OverlayMetric.CPU)
        assertThat(OverlayText.format(snap, fps = 60, metrics = metrics)).isEqualTo("CPU 42,4% · 60 FPS")
        assertThat(OverlayText.format(snap, fps = 60, metrics = setOf(OverlayMetric.TEMPERATURE))).isEqualTo("38 °C")
    }

    @Test fun batteryCanBeShown() {
        assertThat(OverlayText.format(snap, fps = null, metrics = setOf(OverlayMetric.BATTERY, OverlayMetric.RAM)))
            .isEqualTo("RAM 63% · BAT 80%")
    }

    @Test fun everythingAtOnce() {
        assertThat(OverlayText.format(snap, fps = 120, metrics = OverlayMetric.entries.toSet()))
            .isEqualTo("CPU 42,4% · RAM 63% · 38 °C · BAT 80% · 120 FPS")
    }

    @Test fun unknownFpsIsLeftOutEvenWhenChosen() {
        assertThat(OverlayText.format(snap, fps = null, metrics = setOf(OverlayMetric.FPS, OverlayMetric.CPU))).isEqualTo("CPU 42,4%")
    }
}
