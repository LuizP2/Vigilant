package com.vigilant.core.monitor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CpuAlertDetectorTest {
    @Test fun firesOnceAfterSustainedLoadAndRearms() {
        val d = CpuAlertDetector(sustainMs = 100)
        assertThat(d.onSample(0, 80f, 40)).isFalse()
        assertThat(d.onSample(100, 80f, 40)).isTrue()
        assertThat(d.onSample(200, 80f, 40)).isFalse()
        assertThat(d.onSample(300, 10f, 40)).isFalse()
        assertThat(d.onSample(400, 80f, 40)).isFalse()
        assertThat(d.onSample(500, 80f, 40)).isTrue()
    }

    @Test fun ignoresUnknownLoad() {
        val d = CpuAlertDetector(sustainMs = 0)
        assertThat(d.onSample(0, null, 40)).isFalse()
    }
}
