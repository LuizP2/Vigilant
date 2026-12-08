package com.vigilant.core.system.control

import android.app.ActivityManager
import android.content.Context
import com.vigilant.core.model.PrivilegeStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Port for actions on other apps' processes.
 * Unprivileged Android only allows killing *background* processes; anything stronger
 * (stopping a single service, force-stop) goes through [PrivilegedController].
 */
interface ProcessController {
    fun killBackground(packageName: String): Boolean
}

@Singleton
internal class AndroidProcessController @Inject constructor(
    @ApplicationContext context: Context,
) : ProcessController {
    private val am = context.getSystemService(ActivityManager::class.java)

    override fun killBackground(packageName: String): Boolean =
        runCatching { am.killBackgroundProcesses(packageName) }.isSuccess
}

/**
 * Elevated (ADB-level) operations. Implemented over a privileged shell (Shizuku); every call
 * degrades to false/empty when the shell is not available, so callers can always fall back.
 */
interface PrivilegedController {
    fun status(): PrivilegeStatus
    val statusChanges: kotlinx.coroutines.flow.Flow<PrivilegeStatus>
    fun requestAccess()
    suspend fun stopService(packageName: String, className: String): Boolean
    suspend fun forceStop(packageName: String): Boolean
    suspend fun setBackgroundRestricted(packageName: String, restricted: Boolean): Boolean
    suspend fun forceDeepIdle(): Boolean
    /** package → CPU/RAM; empty without privilege. */
    suspend fun processStats(): Map<String, com.vigilant.core.model.ProcessStat>
    suspend fun tweaks(): com.vigilant.core.model.SystemTweaksState?
    suspend fun setAnimationScale(scale: Float): Boolean
    suspend fun setCachedAppsFreezer(enabled: Boolean): Boolean
    /** Turns the phone's own battery saver on or off. */
    suspend fun setBatterySaver(enabled: Boolean): Boolean
    /** Android's Private DNS (Android 9+); null without privilege or when it can't be read. */
    suspend fun privateDns(): com.vigilant.core.model.PrivateDns?
    /** false without privilege, on an invalid host, or if any command fails. */
    suspend fun setPrivateDns(dns: com.vigilant.core.model.PrivateDns): Boolean
}
