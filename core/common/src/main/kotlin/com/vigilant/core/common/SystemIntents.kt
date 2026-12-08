package com.vigilant.core.common

import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** System screens the UI can open. Pure intent factories: no Context leaks into callers. */
object SystemIntents {
    fun usageAccess() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).newTask()

    fun overlay(selfPackage: String) =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$selfPackage")).newTask()

    fun appDetails(packageName: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")).newTask()

    fun notifications(selfPackage: String) =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, selfPackage).newTask()

    fun doNotDisturbAccess() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).newTask()

    /** Android 11+: "All files access" for this app (needed to size every folder). */
    fun allFilesAccess(selfPackage: String) =
        Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$selfPackage")).newTask()

    /** Opens Developer options (only works once they are enabled). */
    /** "Rede e internet", where Private DNS lives (there is no public intent for that page itself). */
    fun network() = Intent(Settings.ACTION_WIRELESS_SETTINGS).newTask()

    fun batterySaver() = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).newTask()

    fun developerOptions() = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).newTask()

    fun url(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url)).newTask()

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_DOWNLOAD = "https://shizuku.rikka.app/download/"

    private fun Intent.newTask() = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
