package com.vigilant.core.system.control

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import com.vigilant.core.model.LaunchTarget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Port over Do Not Disturb (needs "notification policy access" granted in system settings). */
interface FocusController {
    fun hasAccess(): Boolean
    fun isDoNotDisturbOn(): Boolean
    fun setDoNotDisturb(enabled: Boolean): Boolean
}

@Singleton
internal class AndroidFocusController @Inject constructor(
    @ApplicationContext context: Context,
) : FocusController {
    private val nm = context.getSystemService(NotificationManager::class.java)

    override fun hasAccess() = nm.isNotificationPolicyAccessGranted

    override fun isDoNotDisturbOn() = nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL

    override fun setDoNotDisturb(enabled: Boolean): Boolean {
        if (!hasAccess()) return false
        nm.setInterruptionFilter(if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
        return true
    }
}

/** Port: opens another app (or the default camera) after a preset is applied. */
interface AppLauncher {
    fun launch(target: LaunchTarget): Boolean
}

@Singleton
internal class AndroidAppLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
) : AppLauncher {
    override fun launch(target: LaunchTarget): Boolean {
        val intent = when (target) {
            LaunchTarget.Camera -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            is LaunchTarget.App -> context.packageManager.getLaunchIntentForPackage(target.packageName)
        } ?: return false
        return runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}
