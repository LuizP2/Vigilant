package com.vigilant.core.domain

import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.VigilantTips
import com.vigilant.core.model.VigilantUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** [lastHour]/[lastDay] null until two readings exist in the window. */
data class VigilantReport(val lastHour: VigilantUsage?, val lastDay: VigilantUsage?, val tips: List<String>)

/** What Vigilant costs the phone, from the samples it already records, plus the settings that weigh the most. */
class VigilantUsageUseCase @Inject constructor(
    private val metrics: MetricsRepository,
    private val settings: SettingsRepository,
    private val presets: PresetRepository,
    private val clock: Clock,
) {
    fun report(): Flow<VigilantReport> = flow {
        val cores = metrics.sampleOnce().cpu.coreCount.coerceAtLeast(1)
        emitAll(
            combine(metrics.history(clock.nowMs() - DAY_MS), settings.settings, presets.hasAppTriggers) { samples, s, triggers ->
                val hourAgo = clock.nowMs() - HOUR_MS
                val lastHour = VigilantUsage.of(samples.filter { it.timestampMs >= hourAgo }, cores)
                val lastDay = VigilantUsage.of(samples, cores)
                VigilantReport(lastHour, lastDay, VigilantTips.of(s, triggers, lastHour ?: lastDay))
            },
        )
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
        const val DAY_MS = 24 * HOUR_MS
    }
}
