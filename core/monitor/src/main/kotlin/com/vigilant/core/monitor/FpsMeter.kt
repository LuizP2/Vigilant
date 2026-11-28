package com.vigilant.core.monitor

import kotlin.math.roundToInt

/**
 * Frame rate over the last second from frame timestamps (Choreographer `frameTimeNanos`).
 * Fixed-size ring buffer: constant memory no matter how long it runs.
 */
class FpsMeter {
    private val frames = LongArray(MAX_FRAMES)
    private var count = 0
    private var head = 0 // next write position

    val storedFrames: Int get() = count

    fun onFrame(frameTimeNanos: Long) {
        frames[head] = frameTimeNanos
        head = (head + 1) % MAX_FRAMES
        if (count < MAX_FRAMES) count++
    }

    /** Frames per second over the last [WINDOW_NANOS], or null when there is no recent data. */
    fun fps(nowNanos: Long): Int? {
        if (count < 2) return null
        val last = frames[(head - 1 + MAX_FRAMES) % MAX_FRAMES]
        if (nowNanos - last > WINDOW_NANOS) return null
        var first = last
        var inWindow = 0
        for (i in 1..count) {
            val t = frames[(head - i + MAX_FRAMES) % MAX_FRAMES]
            if (last - t > WINDOW_NANOS) break
            first = t
            inWindow++
        }
        if (inWindow < 2 || last == first) return null
        return ((inWindow - 1) * 1_000_000_000.0 / (last - first)).roundToInt()
    }

    fun reset() {
        count = 0
        head = 0
    }

    companion object {
        /** Enough for one second at 240 Hz. */
        const val MAX_FRAMES = 256
        private const val WINDOW_NANOS = 1_000_000_000L
    }
}
