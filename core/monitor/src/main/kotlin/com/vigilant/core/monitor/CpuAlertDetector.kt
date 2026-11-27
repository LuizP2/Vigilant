package com.vigilant.core.monitor

/**
 * Fires once when CPU stays above the threshold for [sustainMs], then re-arms only after it
 * drops back below. Pure logic, unit-tested.
 */
class CpuAlertDetector(private val sustainMs: Long = 2 * 60_000L) {
    private var aboveSince: Long? = null
    private var fired = false

    fun onSample(nowMs: Long, cpuPercent: Float?, thresholdPercent: Int): Boolean {
        if (cpuPercent == null || cpuPercent < thresholdPercent) {
            aboveSince = null
            fired = false
            return false
        }
        val since = aboveSince ?: nowMs.also { aboveSince = it }
        if (!fired && nowMs - since >= sustainMs) {
            fired = true
            return true
        }
        return false
    }
}
