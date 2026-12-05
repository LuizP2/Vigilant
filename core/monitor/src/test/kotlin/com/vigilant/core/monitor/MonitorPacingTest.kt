package com.vigilant.core.monitor

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The monitor must stay light: nobody is looking at a locked screen, and notifications are costly to redraw. */
class MonitorPacingTest {
    private val pacing = MonitorPacing()

    @Test fun screenOffSlowsSamplingToOncePerMinute() {
        assertThat(pacing.sampleDelayMs(profileMs = 1_000, screenOn = true)).isEqualTo(1_000)
        assertThat(pacing.sampleDelayMs(profileMs = 1_000, screenOn = false)).isEqualTo(60_000)
        assertThat(pacing.sampleDelayMs(profileMs = 120_000, screenOn = false)).isEqualTo(120_000)
    }

    @Test fun notificationIsRedrawnAtMostEveryTenSeconds() {
        assertThat(pacing.notificationDue(nowMs = 0, screenOn = true)).isTrue()
        assertThat(pacing.notificationDue(nowMs = 5_000, screenOn = true)).isFalse()
        assertThat(pacing.notificationDue(nowMs = 10_000, screenOn = true)).isTrue()
    }

    @Test fun nothingIsRedrawnWhileTheScreenIsOff() {
        assertThat(pacing.notificationDue(nowMs = 0, screenOn = false)).isFalse()
        assertThat(pacing.notificationDue(nowMs = 60_000, screenOn = false)).isFalse()
    }
}
