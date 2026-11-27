package com.vigilant.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormatTest {
    @Test fun bytesUsesPtBrDecimal() {
        assertThat(Format.bytes(5L * 1024 * 1024 * 1024 + 300L * 1024 * 1024)).isEqualTo("5,3 GB")
        assertThat(Format.bytes(412L * 1024 * 1024)).isEqualTo("412 MB")
    }

    @Test fun durations() {
        assertThat(Format.duration(134 * 60_000L)).isEqualTo("2 h 14 min")
        assertThat(Format.duration(5 * 60_000L)).isEqualTo("5 min")
        assertThat(Format.duration(120 * 60_000L)).isEqualTo("2 h")
        assertThat(Format.ago(100_000, 90_000)).isEqualTo("agora")
    }

    @Test fun compactDurations() {
        assertThat(Format.compactDuration(74 * 60_000L)).isEqualTo("1h14")
        assertThat(Format.compactDuration(120 * 60_000L)).isEqualTo("2h00")
        assertThat(Format.compactDuration(52 * 60_000L)).isEqualTo("52 min")
        assertThat(Format.compactDuration(0)).isEqualTo("<1 min")
    }

    @Test fun drain() {
        assertThat(Format.signedPerHour(11f)).isEqualTo("−11%/h")
        assertThat(Format.signedPerHour(-4f)).isEqualTo("+4%/h")
    }
}
