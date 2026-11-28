package com.vigilant.core.domain

import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.UsageSource
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.ProcessController
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Single entry point for ending an app. Enforces protection rules before touching the system. */
class KillAppUseCase @Inject constructor(
    private val controller: ProcessController,
    private val privileged: PrivilegedController,
    private val rules: RuleRepository,
    private val processes: ProcessRepository,
    private val packages: PackageSource,
    private val usage: UsageSource,
) {
    suspend operator fun invoke(packageName: String, mode: KillMode = KillMode.FORCE_STOP): KillResult {
        if (packageName == packages.selfPackage || rules.observe(packageName).first().neverKill) {
            return KillResult.Protected(packageName)
        }
        // Last line of defence: the snapshot behind every cleanup can be stale, the live check is not.
        if (usage.foregroundPackage() == packageName) return KillResult.Protected(packageName)
        val hasPrivilege = privileged.status() == PrivilegeStatus.GRANTED
        val ok = when (mode) {
            KillMode.SERVICES_ONLY -> if (hasPrivilege) {
                packages.meta(packageName)?.services.orEmpty().all { privileged.stopService(packageName, it.className) }
            } else return KillResult.Unsupported("Requer Shizuku (ADB) para parar só os serviços")
            KillMode.FORCE_STOP -> if (hasPrivilege) privileged.forceStop(packageName) else controller.killBackground(packageName)
        }
        if (!ok) return KillResult.Unsupported("O sistema recusou encerrar $packageName")
        if (mode == KillMode.FORCE_STOP) processes.markKilled(packageName)
        return KillResult.Killed(packageName)
    }
}
