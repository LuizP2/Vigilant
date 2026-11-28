package com.vigilant.core.system.privileged

import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.ProcessStat
import com.vigilant.core.model.SystemTweaksState
import com.vigilant.core.system.control.PrivilegedController
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShellPrivilegedController @Inject constructor(private val shell: ShellExecutor) : PrivilegedController {
    override fun status(): PrivilegeStatus = shell.status()
    override val statusChanges: Flow<PrivilegeStatus> get() = shell.statusChanges
    override fun requestAccess() = shell.requestPermission()
    override suspend fun stopService(packageName: String, className: String): Boolean = TODO()
    override suspend fun forceStop(packageName: String): Boolean = TODO()
    override suspend fun setBackgroundRestricted(packageName: String, restricted: Boolean): Boolean = TODO()
    override suspend fun forceDeepIdle(): Boolean = TODO()
    override suspend fun processStats(): Map<String, ProcessStat> = TODO()
    override suspend fun tweaks(): SystemTweaksState? = TODO()
    override suspend fun setAnimationScale(scale: Float): Boolean = TODO()
    override suspend fun setCachedAppsFreezer(enabled: Boolean): Boolean = TODO()
}
