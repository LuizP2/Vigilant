package com.vigilant.core.monitor

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vigilant.core.system.control.PermissionSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Notifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissions: PermissionSource,
) {
    fun ensureChannels() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(MONITOR, context.getString(R.string.monitor_channel_name), NotificationManager.IMPORTANCE_MIN),
                NotificationChannel(ALERTS, context.getString(R.string.alerts_channel_name), NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(SUMMARY, context.getString(R.string.summary_channel_name), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(MODES, context.getString(R.string.modes_channel_name), NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    fun monitor(text: String): Notification = base(MONITOR)
        .setContentTitle("Vigilant ativo")
        .setContentText(text)
        .setOngoing(true)
        .setSilent(true)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .build()

    fun alert(title: String, text: String) = post(ALERT_ID, base(ALERTS).setContentTitle(title).setContentText(text).setAutoCancel(true).build())

    fun summary(title: String, text: String) = post(
        SUMMARY_ID,
        base(SUMMARY).setContentTitle(title).setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text)).setAutoCancel(true).build(),
    )

    /** Short, silent note when a mode turns on/off by itself; disappears after a few seconds. */
    fun mode(title: String, text: String) = post(
        MODE_ID,
        base(MODES).setContentTitle(title).setContentText(text).setSilent(true).setAutoCancel(true).setTimeoutAfter(MODE_TIMEOUT_MS).build(),
    )

    fun updateMonitor(text: String) = post(MONITOR_ID, monitor(text))

    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        if (permissions.status().notifications) NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun base(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
        .setContentIntent(launchIntent())

    private fun launchIntent(): PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        const val MONITOR = "monitor"
        const val ALERTS = "alerts"
        const val SUMMARY = "summary"
        const val MONITOR_ID = 1
        const val ALERT_ID = 2
        const val SUMMARY_ID = 3
        const val MODES = "modes"
        const val MODE_ID = 4
        private const val MODE_TIMEOUT_MS = 6_000L
    }
}
