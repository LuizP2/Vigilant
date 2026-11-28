package com.vigilant.core.monitor

class OverheatDetector {
    val overheated: Boolean get() = TODO()
    fun onSample(celsius: Float?): Boolean = TODO()
    companion object {
        const val THRESHOLD_C = 70f
        const val REARM_C = 65f
    }
}
