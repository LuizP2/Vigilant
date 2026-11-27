package com.vigilant.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ModelTest {
    @Test fun impactScalesWithReceiversAndTriggers() {
        assertThat(Impact.estimate(1, 1)).isEqualTo(Impact.LOW)
        assertThat(Impact.estimate(2, 1)).isEqualTo(Impact.MEDIUM)
        assertThat(Impact.estimate(3, 2)).isEqualTo(Impact.HIGH)
    }

    @Test fun memoryFractionNeverNegative() {
        val m = MemoryUsage(totalBytes = 100, availableBytes = 150, lowMemory = false)
        assertThat(m.usedBytes).isEqualTo(0)
        assertThat(MemoryUsage(0, 0, false).usedFraction).isEqualTo(0f)
    }

    @Test fun thermalThresholds() {
        assertThat(ThermalStatus.fromCelsius(38f)).isEqualTo(ThermalStatus.NORMAL)
        assertThat(ThermalStatus.fromCelsius(45f)).isEqualTo(ThermalStatus.HOT)
        assertThat(ThermalStatus.fromCelsius(null)).isEqualTo(ThermalStatus.NORMAL)
    }

    @Test fun systemAppsAndExceptionsCannotBeKilled() {
        val base = AppProcess("a", "A", AppKind.BACKGROUND, 0, 0, 0, AppRule("a"))
        assertThat(base.canKill).isTrue()
        assertThat(base.copy(kind = AppKind.SYSTEM).canKill).isFalse()
        assertThat(base.copy(rule = AppRule("a", neverKill = true)).canKill).isFalse()
    }
}
