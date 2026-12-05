package com.vigilant.core.domain

import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import kotlinx.coroutines.flow.first
import javax.inject.Inject

enum class PolicyTrigger { BOOT, SCREEN_OFF, PERIODIC, MANUAL_CLEANUP }

/**
 * Applies the user's automation rules. Each trigger maps to a bounded set of packages:
 * all lookups are batched queries, never one query per app.
 */
class EnforcePoliciesUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val rules: RuleRepository,
    private val processes: ProcessRepository,
    private val kill: KillAppUseCase,
    private val privileged: com.vigilant.core.system.control.PrivilegedController,
    private val power: com.vigilant.core.system.control.PowerModeSource,
) {
    suspend operator fun invoke(trigger: PolicyTrigger): Int {
        // The phone's battery saver already restricts the background: automatic kills and a forced
        // Doze on top of it would only fight the system. Manual cleanup and boot rules still run.
        if (trigger in AUTOMATIC && power.isBatterySaverOn()) return 0
        val s = settings.settings.first()
        val targets: Set<String> = when (trigger) {
            PolicyTrigger.BOOT -> rules.startupBlocked().toSet()
            PolicyTrigger.SCREEN_OFF -> if (s.killOnScreenLock) refreshed { processes.killableBackground() } else emptySet()
            PolicyTrigger.MANUAL_CLEANUP -> refreshed { processes.killableBackground() }
            PolicyTrigger.PERIODIC -> {
                val limit = s.backgroundLimit.maxCached
                val restricted = rules.restricted().toSet()
                if (limit == null && restricted.isEmpty()) return 0
                processes.refresh(withStats = false)
                val overLimit = if (limit != null) processes.killableBackground(keep = limit).toSet() else emptySet()
                // Restricted apps only while they are actually running: not every app, every minute.
                overLimit + (restricted intersect processes.killableBackground().toSet())
            }
        }
        val killed = targets.count { kill(it, KillMode.FORCE_STOP) is KillResult.Killed }
        // After the kills, so nothing is left to wake the device back up.
        if (trigger == PolicyTrigger.SCREEN_OFF && s.deepDozeOnLock) privileged.forceDeepIdle()
        return killed
    }

    private companion object { val AUTOMATIC = setOf(PolicyTrigger.SCREEN_OFF, PolicyTrigger.PERIODIC) }

    /** Light refresh: the app list only, never the per-app `dumpsys` (it walks every process). */
    private suspend fun refreshed(block: suspend () -> List<String>): Set<String> {
        processes.refresh(withStats = false)
        return block().toSet()
    }
}
