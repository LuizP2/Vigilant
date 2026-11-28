package com.vigilant.core.system.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.vigilant.core.model.StorageUsage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Port: the shared storage root and whether we may read all of it. */
interface StorageAccess {
    fun hasAccess(): Boolean
    fun root(): File
    fun volume(): StorageUsage
}

@Singleton
internal class AndroidStorageAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) : StorageAccess {
    override fun hasAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    override fun root(): File = Environment.getExternalStorageDirectory()

    override fun volume(): StorageUsage {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageUsage(stat.totalBytes, stat.availableBytes)
    }

    companion object {
        /** Android 11+: "All files access" screen for this app. */
        fun allFilesAccessIntent(packageName: String): Intent =
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
