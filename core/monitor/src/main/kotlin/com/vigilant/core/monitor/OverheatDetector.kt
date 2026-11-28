package com.vigilant.core.monitor

/**
 * Overheating at [THRESHOLD_C]: [overheated] follows the live reading (overlay turns red),
 * while the alert fires once and re-arms only after cooling below [REARM_C].
 */
class OverheatDetector {
    var overheated = false
        private set
    private var armed = true

    fun onSample(celsius: Float?): Boolean {
        if (celsius == null) return false
        overheated = celsius >= THRESHOLD_C
        if (celsius < REARM_C) armed = true
        if (overheated && armed) {
            armed = false
            return true
        }
        return false
    }

    companion object {
        const val THRESHOLD_C = 70f
        const val REARM_C = 65f
    }
}
