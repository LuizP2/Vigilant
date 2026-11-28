package com.vigilant.core.system.apps

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import com.vigilant.core.common.Clock
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.model.UsageBucket
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class UsageRecord(
    val packageName: String,
    val lastUsedAtMs: Long,
    val foregroundTodayMs: Long,
    val inForeground: Boolean,
)

/** Port over UsageStatsManager (requires the "usage access" special permission). */
interface UsageSource {
    fun hasAccess(): Boolean
    suspend fun recentApps(windowMs: Long): List<UsageRecord>
    suspend fun dailyUsage(packageName: String, days: Int): List<UsageBucket>
    /** App currently on screen, or null when it cannot be told. */
    suspend fun foregroundPackage(): String?
}

@Singleton
internal class AndroidUsageSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
) : UsageSource {
    private val usm = context.getSystemService(UsageStatsManager::class.java)

    override fun hasAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override suspend fun recentApps(windowMs: Long): List<UsageRecord> = withContext(io) {
        if (!hasAccess()) return@withContext emptyList()
        val now = clock.nowMs()
        val today = startOfDay(now)
        val stats = usm.queryAndAggregateUsageStats(minOf(today, now - windowMs), now)
        val foreground = currentForegroundPackage(now)
        stats.values
            .filter { it.lastTimeUsed >= now - windowMs || it.packageName == foreground }
            .map {
                UsageRecord(
                    packageName = it.packageName,
                    lastUsedAtMs = it.lastTimeUsed,
                    foregroundTodayMs = if (it.lastTimeUsed >= today) it.totalTimeInForeground else 0L,
                    inForeground = it.packageName == foreground,
                )
            }
    }

    override suspend fun foregroundPackage(): String? = withContext(io) {
        if (!hasAccess()) null else currentForegroundPackage(clock.nowMs())
    }

    override suspend fun dailyUsage(packageName: String, days: Int): List<UsageBucket> = withContext(io) {
        if (!hasAccess()) return@withContext emptyList()
        val now = clock.nowMs()
        val start = startOfDay(now) - (days - 1) * DAY_MS
        // One aggregated query per day bucket would be N calls; INTERVAL_DAILY returns all buckets at once.
        val byDay = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now)
            .filter { it.packageName == packageName }
            .groupBy { startOfDay(it.firstTimeStamp) }
            .mapValues { (_, v) -> v.sumOf { it.totalTimeInForeground } }
        (0 until days).map { i ->
            val dayStart = start + i * DAY_MS
            UsageBucket(dayStart, byDay[dayStart] ?: 0L)
        }
    }

    /**
     * Reads activity events in growing windows: a long session in a single screen (a game, a video)
     * leaves no events in the last minutes, and that must not read as "nothing on screen".
     */
    private fun currentForegroundPackage(now: Long): String? {
        for (window in FOREGROUND_WINDOWS_MS) {
            val state = ForegroundResolver.resolve(activityEvents(now - window, now))
            if (state is ForegroundState.Known) return state.packageName
        }
        return null
    }

    @SuppressLint("InlinedApi") // ACTIVITY_STOPPED (API 29) simply never shows up on older releases.
    private fun activityEvents(from: Long, to: Long): Sequence<ActivityEvent> = sequence {
        val events = usm.queryEvents(from, to)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> ActivityEvent.Type.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> ActivityEvent.Type.PAUSED
                UsageEvents.Event.ACTIVITY_STOPPED -> ActivityEvent.Type.STOPPED
                else -> null
            } ?: continue
            yield(ActivityEvent(type, event.packageName, event.className))
        }
    }

    private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private companion object {
        const val DAY_MS = 86_400_000L
        val FOREGROUND_WINDOWS_MS = longArrayOf(10 * 60_000L, 3 * 3_600_000L, DAY_MS)
    }
}
