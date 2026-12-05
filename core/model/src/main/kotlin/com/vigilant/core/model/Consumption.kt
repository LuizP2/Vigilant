package com.vigilant.core.model

enum class ConsumptionMetric { HEAT, CPU, MEMORY }

enum class ConsumptionWindow(val hours: Int) { DAY(24), WEEK(7 * 24) }

/**
 * What one app cost the phone over a window, from readings taken a few times an hour.
 * [heat] is CPU work weighted by how far above 35 °C the phone was at the time: only meaningful
 * relative to the other apps (see the heat total).
 */
data class AppConsumption(
    val packageName: String,
    val label: String,
    /** Minutes of one full core: average load × time it was seen. */
    val cpuMinutes: Float,
    val averageCpuPercent: Float,
    val averageMemoryBytes: Long?,
    val heat: Float,
    val restricted: Boolean,
    val neverKill: Boolean,
)

/** The day's temperature reduced to a chart: one peak per bucket, gaps carry the last reading over. */
data class TemperatureSeries(
    val points: List<Float>,
    val currentC: Float?,
    val maxC: Float?,
    val maxAtMs: Long?,
    val minC: Float?,
) {
    companion object {
        fun of(samples: List<MetricSample>, sinceMs: Long, nowMs: Long, buckets: Int): TemperatureSeries {
            val readings = samples.filter { it.temperatureC != null && it.timestampMs in sinceMs..nowMs }
            if (readings.isEmpty() || buckets <= 0) return TemperatureSeries(emptyList(), null, null, null, null)
            val width = ((nowMs - sinceMs).toDouble() / buckets).coerceAtLeast(1.0)
            val peaks = arrayOfNulls<Float>(buckets)
            readings.forEach { s ->
                val i = ((s.timestampMs - sinceMs) / width).toInt().coerceIn(0, buckets - 1)
                peaks[i] = maxOf(peaks[i] ?: Float.MIN_VALUE, s.temperatureC!!)
            }
            val points = ArrayList<Float>(buckets)
            var last: Float? = null
            peaks.forEach { p ->
                if (p != null) last = p
                last?.let(points::add)
            }
            val hottest = readings.maxBy { it.temperatureC!! }
            return TemperatureSeries(
                points = points,
                currentC = readings.last().temperatureC,
                maxC = hottest.temperatureC,
                maxAtMs = hottest.timestampMs,
                minC = readings.minOf { it.temperatureC!! },
            )
        }
    }
}
