package com.vigilant.core.monitor.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vigilant.core.common.Format
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.monitor.Notifications
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class BootEnforcementWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val enforce: EnforcePoliciesUseCase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        enforce(PolicyTrigger.BOOT)
        return Result.success()
    }
    companion object { const val NAME = "boot-enforcement" }
}

/** Weekly: ends cached background apps (while charging) so their memory and cache are released. */
@HiltWorker
class WeeklyCleanupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val enforce: EnforcePoliciesUseCase,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val count = enforce(PolicyTrigger.MANUAL_CLEANUP)
        applicationContext.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        notifications.summary("Limpeza semanal concluída", Format.plural(count, "app em segundo plano encerrado", "apps em segundo plano encerrados"))
        return Result.success()
    }
    companion object { const val NAME = "weekly-cleanup" }
}

/** Daily digest of the most used apps and the day's peak readings. */
@HiltWorker
class DailySummaryWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processes: ProcessRepository,
    private val metrics: MetricsRepository,
    private val notifications: Notifications,
    private val usage: com.vigilant.core.system.apps.UsageSource,
    private val packages: com.vigilant.core.system.apps.PackageSource,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        processes.refresh(withStats = false)
        val top = usage.recentApps(DAY_MS).sortedByDescending { it.foregroundTodayMs }.take(TOP_N)
        val labels = packages.describe(top.map { it.packageName })
        val snap = metrics.sampleOnce()
        val lines = top.joinToString("\n") { "${labels[it.packageName]?.label ?: it.packageName}: ${Format.duration(it.foregroundTodayMs)}" }
        notifications.summary(
            "Resumo do dia",
            "Bateria ${snap.battery.levelPercent}% · RAM ${Format.percentInt(snap.memory.usedFraction)}\n$lines",
        )
        return Result.success()
    }
    companion object {
        const val NAME = "daily-summary"
        private const val DAY_MS = 86_400_000L
        private const val TOP_N = 3
    }
}

/** Daily: asks GitHub for a newer release and notifies once per version. */
@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val updates: com.vigilant.core.update.UpdateRepository,
    private val notifications: Notifications,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val release = updates.checkNow() ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_NOTIFIED, null) != release.version) {
            notifications.summary("Vigilant ${release.version} disponível", "Abra Ajustes › Atualizações para baixar e instalar.")
            prefs.edit().putString(KEY_NOTIFIED, release.version).apply()
        }
        return Result.success()
    }
    companion object {
        const val NAME = "update-check"
        private const val PREFS = "update_check"
        private const val KEY_NOTIFIED = "notified_version"
    }
}

/** Keeps the history tables bounded: 24 h of device samples, 7 days of per-app consumption. */
@HiltWorker
class HistoryPruneWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val metrics: MetricsRepository,
    private val consumption: com.vigilant.core.data.repository.ConsumptionRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        metrics.prune(olderThanMs = 24 * 60 * 60_000L)
        consumption.prune(olderThanMs = 7 * 24 * 60 * 60_000L)
        return Result.success()
    }
    companion object { const val NAME = "history-prune" }
}

/** Every 30 min: a temperature point and, with Shizuku, one reading of each app's CPU and RAM. */
@HiltWorker
class ConsumptionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val collect: com.vigilant.core.domain.CollectConsumptionUseCase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { collect() }
        return Result.success()
    }
    companion object { const val NAME = "consumption" }
}
