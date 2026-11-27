package com.vigilant.core.system.metrics

/**
 * Parses the aggregated "cpu" line of /proc/stat and computes load between two readings.
 * Pure Kotlin, so it is unit-tested without a device.
 */
internal object CpuStatParser {
    data class Ticks(val idle: Long, val total: Long)

    fun parse(procStatFirstLine: String): Ticks? {
        val parts = procStatFirstLine.trim().split(Regex("\\s+"))
        if (parts.size < 5 || parts[0] != "cpu") return null
        val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 4) return null
        val idle = values[3] + (values.getOrNull(4) ?: 0L) // idle + iowait
        return Ticks(idle = idle, total = values.sum())
    }

    fun loadPercent(previous: Ticks, current: Ticks): Float? {
        val totalDelta = current.total - previous.total
        val idleDelta = current.idle - previous.idle
        if (totalDelta <= 0) return null
        return ((totalDelta - idleDelta).toFloat() / totalDelta * 100f).coerceIn(0f, 100f)
    }

    /** Fallback when /proc/stat is blocked (Android 8+): average cur/max frequency across cores. */
    fun loadFromFrequencies(current: List<Int>, max: List<Int>): Float? {
        val pairs = current.zip(max).filter { (_, m) -> m > 0 }
        if (pairs.isEmpty()) return null
        return (pairs.sumOf { (c, m) -> c.toDouble() / m } / pairs.size * 100).toFloat().coerceIn(0f, 100f)
    }
}
