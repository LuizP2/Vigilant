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
import com.vigilant.core.domain.OverlayText
import com.vigilant.core.model.UserSettings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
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

    @Inject lateinit var autoMode: com.vigilant.core.domain.AutoModeUseCase
    @Inject lateinit var presets: com.vigilant.core.data.repository.PresetRepository

    private val cpuAlert = CpuAlertDetector()
    private val overheat = OverheatDetector()
    private val pacing = MonitorPacing()
    @Volatile private var screenOn = true
    /** Wakes the sample loop when the screen turns on, so the overlay does not wait out a slow tick. */
    private val screenOnSignal = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    private lateinit var overlay: FloatingMonitor
    @Volatile private var current = UserSettings()

    private var lockJob: Job? = null

    /** Screen off starts a grace timer; turning the screen back on cancels it. */
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            lockJob?.cancel()
            screenOn = intent.action == Intent.ACTION_SCREEN_ON
            if (screenOn) screenOnSignal.trySend(Unit)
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
        screenOn = getSystemService(android.os.PowerManager::class.java)?.isInteractive ?: true
        notifications.ensureChannels()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, Notifications.MONITOR_ID, notifications.monitor("Iniciando…"), type)
        ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        lifecycleScope.launch { settings.settings.collectLatest { s -> current = s; sampleLoop(s) } }
        lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(settings.settings, presets.hasAppTriggers) { s, t -> s.autoModes && t }
                .distinctUntilChanged()
                .collectLatest { watching -> if (watching) watchForegroundApp() else runCatching { autoMode.tick() } }
        }
    }

    /** Turns presets on/off as their trigger apps come and go. Cheap: one usage-events query. */
    private suspend fun watchForegroundApp() {
        while (true) {
            // With the screen off no app can come to the front: skip the usage-events query.
            val event = if (screenOn) runCatching { autoMode.tick() }.getOrNull() else null
            when (event) {
                is com.vigilant.core.domain.AutoModeEvent.Activated -> notifications.mode("Modo ${event.preset} ativado", "Aberto: ${event.app}")
                is com.vigilant.core.domain.AutoModeEvent.Deactivated -> notifications.mode("Modo ${event.preset} desativado", "Ajustes restaurados")
                null -> Unit
            }
            delay(FOREGROUND_POLL_MS)
        }
    }

    private suspend fun sampleLoop(s: UserSettings) {
        var elapsed = 0L
        while (true) {
            val snap = metrics.sampleOnce()
            metrics.record(snap)
            if (cpuAlert.onSample(snap.timestampMs, snap.cpu.percent, s.cpuAlertPercent)) {
                notifications.alert("Uso alto de CPU", "CPU acima de ${s.cpuAlertPercent}% há mais de 2 min (${Format.percent(snap.cpu.percent)})")
            }
            val temp = snap.thermal.cpuTemperatureC
            if (overheat.onSample(temp)) {
                notifications.alert("Superaquecimento: ${Format.celsius(temp)}", "Acima de 70 °C o desempenho cai. Pause, tire a capa ou pare de carregar até esfriar.")
            }
            // Nobody sees the overlay or the notification with the screen off: no redraws then.
            if (s.floatingMonitor && screenOn) overlay.show(snap, s.overlayMetrics, s.overlayPosition, hot = overheat.overheated) else overlay.hide()
            if (pacing.notificationDue(snap.timestampMs, screenOn)) notifications.updateMonitor(OverlayText.format(snap, fps = null))
            if (elapsed >= ENFORCE_EVERY_MS) {
                enforce(PolicyTrigger.PERIODIC)
                elapsed = 0
            }
            val wait = pacing.sampleDelayMs(s.profile.samplingIntervalMs, screenOn)
            val started = android.os.SystemClock.elapsedRealtime()
            kotlinx.coroutines.withTimeoutOrNull(wait) { screenOnSignal.receive() }
            elapsed += android.os.SystemClock.elapsedRealtime() - started
        }
    }


    override fun onDestroy() {
        unregisterReceiver(screenOff)
        overlay.hide()
        super.onDestroy()
    }

    companion object {
        private const val SCREEN_OFF_GRACE_MS = 5 * 60_000L
        private const val ENFORCE_EVERY_MS = 60_000L
        private const val FOREGROUND_POLL_MS = 2_000L

        fun start(context: Context) = ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
        fun stop(context: Context) = context.stopService(Intent(context, MonitorService::class.java))
    }
}
