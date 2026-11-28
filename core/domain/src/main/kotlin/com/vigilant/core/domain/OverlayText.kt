package com.vigilant.core.domain

import com.vigilant.core.common.Format
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.UserSettings

/** The one-line readout of the floating monitor (also used for the live preview in Settings). */
object OverlayText {
    /** Chosen metrics, always in this order; FPS is left out while it is still unknown. */
    fun format(
        snapshot: DeviceSnapshot?,
        fps: Int?,
        metrics: Set<OverlayMetric> = UserSettings.DEFAULT_OVERLAY_METRICS,
    ): String {
        val parts = buildList {
            snapshot?.let {
                if (OverlayMetric.CPU in metrics) add("CPU ${Format.percent(it.cpu.percent)}")
                if (OverlayMetric.RAM in metrics) add("RAM ${Format.percentInt(it.memory.usedFraction)}")
                if (OverlayMetric.TEMPERATURE in metrics) add(Format.celsius(it.thermal.cpuTemperatureC))
                if (OverlayMetric.BATTERY in metrics) add("BAT ${it.battery.levelPercent}%")
            }
            if (OverlayMetric.FPS in metrics) fps?.let { add("$it FPS") }
        }
        return parts.joinToString(" · ").ifEmpty { "Vigilant" }
    }
}
