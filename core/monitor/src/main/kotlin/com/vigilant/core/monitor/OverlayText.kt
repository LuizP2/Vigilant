package com.vigilant.core.monitor

import com.vigilant.core.common.Format
import com.vigilant.core.model.DeviceSnapshot

/** The one-line readout of the floating monitor. */
object OverlayText {
    fun format(snapshot: DeviceSnapshot?, fps: Int?, metrics: Set<com.vigilant.core.model.OverlayMetric> = emptySet()): String {
        val parts = buildList {
            snapshot?.let {
                add("CPU ${Format.percent(it.cpu.percent)}")
                add("RAM ${Format.percentInt(it.memory.usedFraction)}")
                add(Format.celsius(it.thermal.cpuTemperatureC))
            }
            fps?.let { add("$it FPS") }
        }
        return parts.joinToString(" · ").ifEmpty { "Vigilant" }
    }
}
