package com.vigilant.core.system

import com.google.common.truth.Truth.assertThat
import com.vigilant.core.system.metrics.CpuStatParser
import org.junit.Test

class CpuStatParserTest {
    @Test fun parsesAggregatedLine() {
        val t = CpuStatParser.parse("cpu  100 0 50 800 50 0 0 0 0 0")!!
        assertThat(t.idle).isEqualTo(850)
        assertThat(t.total).isEqualTo(1000)
    }

    @Test fun rejectsPerCoreOrGarbage() {
        assertThat(CpuStatParser.parse("cpu0 1 2 3 4")).isNull()
        assertThat(CpuStatParser.parse("")).isNull()
    }

    @Test fun loadBetweenReadings() {
        val a = CpuStatParser.Ticks(idle = 800, total = 1000)
        val b = CpuStatParser.Ticks(idle = 860, total = 1100)
        assertThat(CpuStatParser.loadPercent(a, b)).isWithin(0.01f).of(40f)
        assertThat(CpuStatParser.loadPercent(b, b)).isNull()
    }

    @Test fun frequencyFallback() {
        assertThat(CpuStatParser.loadFromFrequencies(listOf(500, 1000), listOf(1000, 2000))).isWithin(0.01f).of(50f)
        assertThat(CpuStatParser.loadFromFrequencies(listOf(1), listOf(0))).isNull()
    }
}
