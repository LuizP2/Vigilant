package com.vigilant.core.data.repository

import com.vigilant.core.common.ApplicationScope
import com.vigilant.core.common.Clock
import com.vigilant.core.database.dao.MetricSampleDao
import com.vigilant.core.database.entity.MetricSampleEntity
import com.vigilant.core.datastore.SettingsDataSource
import com.vigilant.core.datastore.StartupCache
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.MetricSample
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.system.metrics.DeviceMetricsSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton

/** Dashboard = latest snapshot + rolling CPU history for the sparkline. */
data class Dashboard(
    val snapshot: DeviceSnapshot,
    val cpuHistory: List<Float>,
    val isLive: Boolean,
)

interface MetricsRepository {
    /** Emits the cold-start cache first (if any), then live samples. Shared by all collectors. */
    val dashboard: Flow<Dashboard>
    suspend fun sampleOnce(): DeviceSnapshot
    suspend fun record(snapshot: DeviceSnapshot)
    fun history(sinceMs: Long): Flow<List<MetricSample>>
    suspend fun prune(olderThanMs: Long): Int
}

@Singleton
internal class DefaultMetricsRepository @Inject constructor(
    private val source: DeviceMetricsSource,
    private val dao: MetricSampleDao,
    private val cache: StartupCache,
    settings: SettingsDataSource,
    private val clock: Clock,
    @ApplicationScope scope: CoroutineScope,
) : MetricsRepository {

    override val dashboard: Flow<Dashboard> = settings.settings
        .map { uiInterval(it.profile) }
        .distinctUntilChanged()
        .flatMapLatest(::liveDashboard)
        .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

    private fun liveDashboard(intervalMs: Long): Flow<Dashboard> = flow {
        val cached = cache.read()
        val history = ArrayDeque(cached?.cpuHistory.orEmpty())
        cached?.let { emit(Dashboard(it.snapshot, it.cpuHistory, isLive = false)) }
        var tick = 0
        while (true) {
            val snap = source.read()
            snap.cpu.percent?.let {
                history.addLast(it)
                while (history.size > StartupCache.MAX_HISTORY) history.removeFirst()
            }
            emit(Dashboard(snap, history.toList(), isLive = true))
            if (tick++ % CACHE_EVERY_N_TICKS == 0) {
                cache.write(snap, history.toList())
                record(snap) // history keeps filling while the dashboard is open, even without the service
            }
            delay(intervalMs)
        }
    }

    private val lastRecordedMs = java.util.concurrent.atomic.AtomicReference<Long?>(null)

    override suspend fun sampleOnce(): DeviceSnapshot = source.read()

    /** One row per minute at most: the charts need no more, and every write costs battery. */
    override suspend fun record(snapshot: DeviceSnapshot) {
        val last = lastRecordedMs.get()
        if (last != null && snapshot.timestampMs - last < RECORD_EVERY_MS) return
        if (!lastRecordedMs.compareAndSet(last, snapshot.timestampMs)) return
        dao.insert(
            MetricSampleEntity(
                timestamp = snapshot.timestampMs,
                cpuPercent = snapshot.cpu.percent,
                memoryUsedFraction = snapshot.memory.usedFraction,
                temperatureC = snapshot.thermal.cpuTemperatureC,
                batteryPercent = snapshot.battery.levelPercent,
                selfCpuMs = snapshot.self?.cpuTimeMs,
                selfRssBytes = snapshot.self?.rssBytes,
                selfShellCount = snapshot.self?.shellCommands,
                selfShellMs = snapshot.self?.shellTimeMs,
            ),
        )
    }

    override fun history(sinceMs: Long): Flow<List<MetricSample>> =
        dao.since(sinceMs, HISTORY_LIMIT).map { rows ->
            rows.map { r ->
                val cpu = r.selfCpuMs
                val rss = r.selfRssBytes
                val self = if (cpu != null && rss != null) com.vigilant.core.model.SelfUsage(cpu, rss, r.selfShellCount ?: 0, r.selfShellMs ?: 0) else null
                MetricSample(r.timestamp, r.cpuPercent, r.memoryUsedFraction, r.temperatureC, r.batteryPercent, self)
            }
        }

    override suspend fun prune(olderThanMs: Long): Int = dao.deleteOlderThan(clock.nowMs() - olderThanMs)

    private fun uiInterval(profile: UsageProfile) = when (profile) {
        UsageProfile.PERFORMANCE -> 1_000L
        UsageProfile.BALANCED -> 2_000L
        UsageProfile.ECONOMY -> 5_000L
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val CACHE_EVERY_N_TICKS = 5
        const val HISTORY_LIMIT = 2_000
        const val RECORD_EVERY_MS = 60_000L
    }
}
