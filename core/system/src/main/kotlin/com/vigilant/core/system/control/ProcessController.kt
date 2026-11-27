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
 * Elevated operations (ADB-level, e.g. via Shizuku). Ships with [UnavailablePrivilegedController];
 * a Shizuku adapter can be bound in its place without touching callers.
 */
interface PrivilegedController {
    fun status(): PrivilegeStatus
    suspend fun stopService(packageName: String, className: String): Boolean
    suspend fun forceStop(packageName: String): Boolean
}

@Singleton
internal class UnavailablePrivilegedController @Inject constructor() : PrivilegedController {
    override fun status() = PrivilegeStatus.UNAVAILABLE
    override suspend fun stopService(packageName: String, className: String) = false
    override suspend fun forceStop(packageName: String) = false
}
