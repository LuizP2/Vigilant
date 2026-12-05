package com.vigilant.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TemperatureSeriesTest {
    private val hour = 3_600_000L
    private fun s(atMs: Long, temp: Float?) = MetricSample(atMs, 10f, 0.5f, temp, 80)

    @Test fun oneHotPointPerBucketWithTheGapsCarriedOver() {
        val samples = listOf(
            s(hour / 2, 30f),
            s(hour + hour / 2, 40f),
            s(hour + hour * 6 / 10, 44f),
            s(2 * hour + 1, null), // sensor gave nothing: ignored
            s(3 * hour + hour / 2, 35f),
        )
        val series = TemperatureSeries.of(samples, sinceMs = 0, nowMs = 4 * hour, buckets = 4)

        // Each bucket keeps its peak; the empty third hour repeats the last reading.
        assertThat(series.points).containsExactly(30f, 44f, 44f, 35f).inOrder()
        assertThat(series.currentC).isEqualTo(35f)
        assertThat(series.maxC).isEqualTo(44f)
        assertThat(series.maxAtMs).isEqualTo(hour + hour * 6 / 10)
        assertThat(series.minC).isEqualTo(30f)
    }

    @Test fun nothingRecordedYet() {
        val series = TemperatureSeries.of(emptyList(), sinceMs = 0, nowMs = hour, buckets = 4)
        assertThat(series.points).isEmpty()
        assertThat(series.currentC).isNull()
        assertThat(series.maxC).isNull()
    }
}
