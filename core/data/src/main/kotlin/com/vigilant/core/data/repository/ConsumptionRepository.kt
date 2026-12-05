package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.common.Clock
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.AppUsageStatDao
import com.vigilant.core.database.entity.AppUsageStatEntity
import com.vigilant.core.model.AppConsumption
import com.vigilant.core.model.ConsumptionMetric
import com.vigilant.core.model.ConsumptionWindow
import com.vigilant.core.model.ProcessStat
import com.vigilant.core.system.apps.PackageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/** Which apps heat the phone, use the CPU and hold RAM: hourly sums of periodic readings. */
interface ConsumptionRepository {
    fun ranking(metric: ConsumptionMetric, window: ConsumptionWindow): Flow<PagingData<AppConsumption>>
    /** Sum of every app's heat in the window, to show each one's share. */
    fun heatTotal(window: ConsumptionWindow): Flow<Float>
    /** Adds one reading. Each counts for the time since the previous one (capped). */
    suspend fun record(stats: Map<String, ProcessStat>, temperatureC: Float?)
    suspend fun prune(olderThanMs: Long): Int
}

@Singleton
internal class DefaultConsumptionRepository @Inject constructor(
    private val dao: AppUsageStatDao,
    private val packages: PackageSource,
    private val clock: Clock,
) : ConsumptionRepository {
    private val lastReadingMs = AtomicReference<Long?>(null)

    override fun ranking(metric: ConsumptionMetric, window: ConsumptionWindow): Flow<PagingData<AppConsumption>> {
        val since = sinceHour(window)
        return Pager(DefaultPagingConfig) { dao.ranking(metric.ordinal, since) }
            .flow.map { page -> page.map { it.toModel() } }
    }

    override fun heatTotal(window: ConsumptionWindow): Flow<Float> = dao.heatTotal(sinceHour(window)).map { it.toFloat() }

    override suspend fun record(stats: Map<String, ProcessStat>, temperatureC: Float?) {
        val now = clock.nowMs()
        val minutes = lastReadingMs.getAndSet(now)
            ?.let { ((now - it) / 60_000.0).coerceIn(1.0, MAX_WEIGHT_MIN) } ?: MAX_WEIGHT_MIN
        // Only the user's own apps: system ones and Vigilant are not theirs to restrict.
        val apps = packages.describe(stats.keys).filterValues { !it.isSystem && it.packageName != packages.selfPackage }
        val heatFactor = ((temperatureC ?: 0f) - HEAT_BASELINE_C).coerceAtLeast(0f).toDouble()
        val hour = now / HOUR_MS
        val rows = apps.values.map { app ->
            val stat = stats.getValue(app.packageName)
            val cpu = (stat.cpuPercent ?: 0f) * minutes
            val memory = stat.memoryBytes
            AppUsageStatEntity(
                packageName = app.packageName,
                hour = hour,
                label = app.label,
                minutes = minutes,
                cpu = cpu,
                heat = cpu * heatFactor,
                memory = memory?.let { it * minutes } ?: 0.0,
                memoryMinutes = if (memory != null) minutes else 0.0,
            )
        }
        if (rows.isNotEmpty()) dao.add(hour, rows)
    }

    override suspend fun prune(olderThanMs: Long): Int = dao.deleteBefore((clock.nowMs() - olderThanMs) / HOUR_MS)

    private fun sinceHour(window: ConsumptionWindow) = (clock.nowMs() - window.hours * HOUR_MS) / HOUR_MS

    private companion object {
        const val HOUR_MS = 3_600_000L
        /** Readings are taken every 30 min; a gap longer than that (phone off) is not counted. */
        const val MAX_WEIGHT_MIN = 30.0
        /** Below this a phone is not warm: CPU use then does not count as heating. */
        const val HEAT_BASELINE_C = 35f
    }
}
