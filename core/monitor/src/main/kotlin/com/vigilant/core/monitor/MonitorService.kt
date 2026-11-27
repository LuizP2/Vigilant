package com.vigilant.core.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.vigilant.core.common.Format
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.domain.EnforcePoliciesUseCase
import com.vigilant.core.domain.PolicyTrigger
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.UserSettings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground monitor. Only runs while an automation that needs it is on
 * (see [UserSettings.needsMonitorService]); [MonitorScheduler] starts/stops it.
 */
@AndroidEntryPoint
class MonitorService : LifecycleService() {
    @Inject lateinit var metrics: MetricsRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var enforce: EnforcePoliciesUseCase
    @Inject lateinit var notifications: Notifications

    private val cpuAlert = CpuAlertDetector()
    private lateinit var overlay: FloatingMonitor
    @Volatile private var current = UserSettings()

    private var lockJob: Job? = null

    /** Screen off starts a grace timer; turning the screen back on cancels it. */
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            lockJob?.cancel()
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                lockJob = lifecycleScope.launch {
                    delay(SCREEN_OFF_GRACE_MS)
                    enforce(PolicyTrigger.SCREEN_OFF)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        overlay = FloatingMonitor(this)
        notifications.ensureChannels()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, Notifications.MONITOR_ID, notifications.monitor("Iniciando…"), type)
        ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        lifecycleScope.launch { settings.settings.collectLatest { s -> current = s; sampleLoop(s) } }
    }

    private suspend fun sampleLoop(s: UserSettings) {
        var elapsed = 0L
        while (true) {
            val snap = metrics.sampleOnce()
            metrics.record(snap)
            if (cpuAlert.onSample(snap.timestampMs, snap.cpu.percent, s.cpuAlertPercent)) {
                notifications.alert("Uso alto de CPU", "CPU acima de ${s.cpuAlertPercent}% há mais de 2 min (${Format.percent(snap.cpu.percent)})")
            }
            val line = summaryLine(snap)
            if (s.floatingMonitor) overlay.show(line) else overlay.hide()
            notifications.updateMonitor(line)
            if (elapsed >= ENFORCE_EVERY_MS) {
                enforce(PolicyTrigger.PERIODIC)
                elapsed = 0
            }
            delay(s.profile.samplingIntervalMs)
            elapsed += s.profile.samplingIntervalMs
        }
    }

    private fun summaryLine(s: DeviceSnapshot) =
        "CPU ${Format.percent(s.cpu.percent)} · RAM ${Format.percentInt(s.memory.usedFraction)} · ${Format.celsius(s.thermal.cpuTemperatureC)}"

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        overlay.hide()
        super.onDestroy()
    }

    companion object {
        private const val SCREEN_OFF_GRACE_MS = 5 * 60_000L
        private const val ENFORCE_EVERY_MS = 60_000L

        fun start(context: Context) = ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
        fun stop(context: Context) = context.stopService(Intent(context, MonitorService::class.java))
    }
}
