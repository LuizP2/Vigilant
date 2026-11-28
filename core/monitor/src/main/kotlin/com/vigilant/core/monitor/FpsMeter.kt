package com.vigilant.core.monitor

class FpsMeter {
    val storedFrames: Int get() = 0
    fun onFrame(frameTimeNanos: Long) = Unit
    fun fps(nowNanos: Long): Int? = TODO()
    fun reset() = Unit
    companion object { const val MAX_FRAMES = 256 }
}
