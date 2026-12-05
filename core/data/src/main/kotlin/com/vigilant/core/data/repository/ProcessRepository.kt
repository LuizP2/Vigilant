package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.common.Clock
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.AppSnapshotDao
import com.vigilant.core.database.entity.AppSnapshotEntity
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import com.vigilant.core.model.AppProcess
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.UsageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class ProcessSummary(val total: Int, val background: Int)

interface ProcessRepository {
    fun paged(filter: ProcessFilter, sort: ProcessSort): Flow<PagingData<AppProcess>>
    val summary: Flow<ProcessSummary>
    fun hasUsageAccess(): Boolean
    /**
     * Re-reads the app list. [withStats] also reads per-app CPU and RAM (Shizuku `dumpsys`, costly:
     * only for the screen showing them). Without it the last readings are kept.
     */
    suspend fun refresh(withStats: Boolean = true)
    /** Hides [packageName] from the list until it is used again. */
    suspend fun markKilled(packageName: String)
    suspend fun killableBackground(keep: Int = 0): List<String>
    /** Background, non-system, unprotected apps idle for at least [idleMinutes], minus [exclude]. */
    suspend fun idleBackground(idleMinutes: Int, exclude: Collection<String> = emptyList()): List<String>
    fun countIdleBackground(idleMinutes: Int): Flow<Int>
}

@Singleton
internal class DefaultProcessRepository @Inject constructor(
    private val dao: AppSnapshotDao,
    private val usage: UsageSource,
    private val packages: PackageSource,
    private val clock: Clock,
    private val privileged: com.vigilant.core.system.control.PrivilegedController,
) : ProcessRepository {
    private val refreshMutex = Mutex()
    private val killedAt = ConcurrentHashMap<String, Long>()

    override fun paged(filter: ProcessFilter, sort: ProcessSort): Flow<PagingData<AppProcess>> {
        val kind = when (filter) {
            ProcessFilter.ALL -> null
            ProcessFilter.BACKGROUND -> AppKind.BACKGROUND
            ProcessFilter.SYSTEM -> AppKind.SYSTEM
        }
        return Pager(DefaultPagingConfig) { dao.page(kind, sortKey(sort)) }
            .flow.map { page -> page.map { it.toModel() } }
    }

    override val summary: Flow<ProcessSummary> = dao.counts().map { ProcessSummary(it.total, it.background) }

    override fun hasUsageAccess(): Boolean = usage.hasAccess()

    override suspend fun refresh(withStats: Boolean) = refreshMutex.withLock {
        val now = clock.nowMs()
        val records = usage.recentApps(RECENT_WINDOW_MS)
            .filter { it.packageName != packages.selfPackage }
            .filter { r -> killedAt[r.packageName]?.let { r.lastUsedAtMs > it || r.inForeground } ?: true }
        // Labels for every package in one batched PackageManager pass.
        val apps = packages.describe(records.map { it.packageName })
        // One cpuinfo + one meminfo call for every app (empty without Shizuku).
        val stats = if (withStats) privileged.processStats()
        else dao.lastStats().associate { it.packageName to com.vigilant.core.model.ProcessStat(it.cpuPercent, it.memoryBytes) }
        val rows = records.mapNotNull { r ->
            val app = apps[r.packageName] ?: return@mapNotNull null
            AppSnapshotEntity(
                packageName = r.packageName,
                label = app.label,
                kind = when {
                    app.isSystem -> AppKind.SYSTEM
                    r.inForeground -> AppKind.FOREGROUND
                    else -> AppKind.BACKGROUND
                },
                lastUsedAtMs = r.lastUsedAtMs,
                foregroundTodayMs = r.foregroundTodayMs,
                declaredServices = 0,
                refreshedAtMs = now,
                cpuPercent = stats[r.packageName]?.cpuPercent,
                memoryBytes = stats[r.packageName]?.memoryBytes,
            )
        }
        dao.replaceAll(rows, now)
    }

    override suspend fun markKilled(packageName: String) {
        killedAt[packageName] = clock.nowMs()
        dao.delete(packageName)
    }

    override suspend fun killableBackground(keep: Int): List<String> =
        if (keep <= 0) dao.killableBackground() else dao.killableBackgroundBeyond(keep)

    override suspend fun idleBackground(idleMinutes: Int, exclude: Collection<String>): List<String> =
        dao.idleBackground(idleBefore(idleMinutes), exclude.toList())

    override fun countIdleBackground(idleMinutes: Int): Flow<Int> = dao.countIdleBackground(idleBefore(idleMinutes))

    /** 0 min = everything in background, including apps left a second ago. */
    private fun idleBefore(idleMinutes: Int) = clock.nowMs() - idleMinutes * 60_000L + if (idleMinutes == 0) 1 else 0

    /** Keys understood by AppSnapshotDao.page. */
    private fun sortKey(sort: ProcessSort) = when (sort) {
        ProcessSort.RECENT -> 0
        ProcessSort.USAGE_TODAY -> 1
        ProcessSort.CPU -> 2
        ProcessSort.MEMORY -> 3
    }

    private companion object {
        const val RECENT_WINDOW_MS = 6 * 60 * 60_000L
    }
}
