package com.vigilant.core.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.vigilant.core.monitor.work.BootEnforcementWorker
import java.util.concurrent.TimeUnit

/** After boot, give auto-start apps a moment to spin up, then end the ones the user blocked. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        val request = OneTimeWorkRequestBuilder<BootEnforcementWorker>().setInitialDelay(45, TimeUnit.SECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(BootEnforcementWorker.NAME, ExistingWorkPolicy.REPLACE, request)
    }
}
