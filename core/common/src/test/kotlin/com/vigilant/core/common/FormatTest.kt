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

    @Test fun ageInHumanUnits() {
        val day = 86_400_000L
        val now = 1_000 * day
        assertThat(Format.age(now, now - 2 * 3_600_000L)).isEqualTo("hoje")
        assertThat(Format.age(now, now - day)).isEqualTo("há 1 dia")
        assertThat(Format.age(now, now - 5 * day)).isEqualTo("há 5 dias")
        assertThat(Format.age(now, now - 31 * day)).isEqualTo("há 1 mês")
        assertThat(Format.age(now, now - 95 * day)).isEqualTo("há 3 meses")
        assertThat(Format.age(now, now - 366 * day)).isEqualTo("há 1 ano")
        assertThat(Format.age(now, now - 800 * day)).isEqualTo("há 2 anos")
    }

    @Test fun compactCounts() {
        assertThat(Format.compactCount(980)).isEqualTo("980")
        assertThat(Format.compactCount(142_300)).isEqualTo("142 mil")
        assertThat(Format.compactCount(1_250_000)).isEqualTo("1,3 mi")
    }
}
