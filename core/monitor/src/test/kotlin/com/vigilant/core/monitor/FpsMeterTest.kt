package com.vigilant.core.monitor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FpsMeterTest {
    private val ms = 1_000_000L

    /** Feeds [count] frames spaced [intervalMs] apart starting at [startMs]; returns the last timestamp. */
    private fun FpsMeter.feed(count: Int, intervalMs: Double, startMs: Long = 0): Long {
        var t = startMs * ms
        repeat(count) { i ->
            t = startMs * ms + (i * intervalMs * ms).toLong()
            onFrame(t)
        }
        return t
    }

    @Test fun noFramesMeansUnknown() {
        assertThat(FpsMeter().fps(nowNanos = 5_000 * ms)).isNull()
    }

    @Test fun steady60Hz() {
        val m = FpsMeter()
        val last = m.feed(count = 120, intervalMs = 1000.0 / 60)
        assertThat(m.fps(last)).isEqualTo(60)
    }

    @Test fun steady120Hz() {
        val m = FpsMeter()
        val last = m.feed(count = 240, intervalMs = 1000.0 / 120)
        assertThat(m.fps(last)).isEqualTo(120)
    }

    @Test fun onlyTheLastSecondCounts() {
        val m = FpsMeter()
        m.feed(count = 120, intervalMs = 1000.0 / 120)            // 1 s at 120
        val last = m.feed(count = 60, intervalMs = 1000.0 / 30, startMs = 1_000) // then 2 s at 30
        assertThat(m.fps(last)).isEqualTo(30)
    }

    @Test fun staleReadingsExpire() {
        val m = FpsMeter()
        val last = m.feed(count = 60, intervalMs = 1000.0 / 60)
        assertThat(m.fps(last + 3_000 * ms)).isNull()
    }

    @Test fun resetClearsHistory() {
        val m = FpsMeter()
        val last = m.feed(count = 60, intervalMs = 1000.0 / 60)
        m.reset()
        assertThat(m.fps(last)).isNull()
    }

    @Test fun isBoundedInMemory() {
        val m = FpsMeter()
        m.feed(count = 10_000, intervalMs = 1.0) // 1000 fps for 10 s
        assertThat(m.storedFrames).isAtMost(FpsMeter.MAX_FRAMES)
    }
}
