package com.vigilant.core.monitor

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.vigilant.core.common.ApplicationScope
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.UserSettings
import com.vigilant.core.monitor.work.DailySummaryWorker
import com.vigilant.core.monitor.work.HistoryPruneWorker
import com.vigilant.core.monitor.work.UpdateCheckWorker
import androidx.work.NetworkType
import com.vigilant.core.monitor.work.WeeklyCleanupWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Reconciles background work with the user's settings. Call [start] once from Application. */
@Singleton
class MonitorScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val presets: com.vigilant.core.data.repository.PresetRepository,
    private val notifications: Notifications,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val work get() = WorkManager.getInstance(context)

    fun start() {
        notifications.ensureChannels()
        work.enqueueUniquePeriodicWork(
            HistoryPruneWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<HistoryPruneWorker>(1, TimeUnit.DAYS).build(),
        )
        work.enqueueUniquePeriodicWork(
            com.vigilant.core.monitor.work.ConsumptionWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<com.vigilant.core.monitor.work.ConsumptionWorker>(30, TimeUnit.MINUTES).build(),
        )
        kotlinx.coroutines.flow.combine(settings.settings, presets.hasAppTriggers) { s, triggers -> s to triggers }
            .distinctUntilChanged()
            .onEach { (s, triggers) -> apply(s, triggers) }
            .launchIn(scope)
    }

    private fun apply(s: UserSettings, hasAppTriggers: Boolean) {
        if (s.needsMonitorService(hasAppTriggers)) runCatching { MonitorService.start(context) } else MonitorService.stop(context)
        toggle(s.dailySummary, DailySummaryWorker.NAME) {
            PeriodicWorkRequestBuilder<DailySummaryWorker>(1, TimeUnit.DAYS).build()
        }
        scheduleUpdates(s.autoUpdateCheck)
        toggle(s.weeklyCleanup, WeeklyCleanupWorker.NAME) {
            PeriodicWorkRequestBuilder<WeeklyCleanupWorker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiresCharging(true).build())
                .build()
        }
    }

    private fun scheduleUpdates(enabled: Boolean) = toggle(enabled, UpdateCheckWorker.NAME) {
        PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
    }

    private fun toggle(enabled: Boolean, name: String, request: () -> androidx.work.PeriodicWorkRequest) {
        if (enabled) work.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.KEEP, request())
        else work.cancelUniqueWork(name)
    }
}
