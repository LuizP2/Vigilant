package com.vigilant.core.monitor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OverheatDetectorTest {
    @Test fun alertsOnceAtSeventyAndRearmsOnlyAfterCoolingDown() {
        val d = OverheatDetector()
        assertThat(d.onSample(69.9f)).isFalse()
        assertThat(d.overheated).isFalse()

        assertThat(d.onSample(70f)).isTrue()      // alert
        assertThat(d.overheated).isTrue()
        assertThat(d.onSample(74f)).isFalse()     // no repeat while hot
        assertThat(d.onSample(68f)).isFalse()     // below 70: overlay back to normal…
        assertThat(d.overheated).isFalse()
        assertThat(d.onSample(71f)).isFalse()     // …but no new alert until it really cooled (< 65)
        assertThat(d.overheated).isTrue()

        assertThat(d.onSample(64f)).isFalse()
        assertThat(d.onSample(70.5f)).isTrue()    // re-armed
    }

    @Test fun unknownTemperatureChangesNothing() {
        val d = OverheatDetector()
        d.onSample(72f)
        assertThat(d.onSample(null)).isFalse()
        assertThat(d.overheated).isTrue()
        assertThat(OverheatDetector.THRESHOLD_C).isEqualTo(70f)
    }
}
