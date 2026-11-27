package com.vigilant.core.system.control

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.system.apps.UsageSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface PermissionSource {
    fun status(): PermissionsStatus
}

@Singleton
internal class AndroidPermissionSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val usage: UsageSource,
    private val privileged: PrivilegedController,
    private val focus: FocusController,
) : PermissionSource {
    override fun status() = PermissionsStatus(
        usageAccess = usage.hasAccess(),
        notifications = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        overlay = Settings.canDrawOverlays(context),
        privileged = privileged.status(),
        doNotDisturb = focus.hasAccess(),
    )
}

