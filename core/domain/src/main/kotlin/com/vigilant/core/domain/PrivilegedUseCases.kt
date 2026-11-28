package com.vigilant.core.domain

import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.SystemTweaksState
import com.vigilant.core.system.control.PrivilegedController
import javax.inject.Inject

/** [systemLevel] = enforced by Android itself (appops) rather than by Vigilant killing the app. */
data class RestrictionResult(val systemLevel: Boolean)

/**
 * Saves the rule (Vigilant's periodic enforcement keeps working without Shizuku) and, when the
 * privileged shell is available, also blocks background execution in the system.
 */
class SetBackgroundRestrictionUseCase @Inject constructor(
    private val rules: RuleRepository,
    private val privileged: PrivilegedController,
) {
    suspend operator fun invoke(packageName: String, label: String, restricted: Boolean): RestrictionResult {
        rules.setRestricted(packageName, label, restricted)
        val system = privileged.status() == PrivilegeStatus.GRANTED && privileged.setBackgroundRestricted(packageName, restricted)
        return RestrictionResult(systemLevel = system)
    }
}

class StopServiceUseCase @Inject constructor(private val privileged: PrivilegedController) {
    suspend operator fun invoke(packageName: String, className: String): Boolean = privileged.stopService(packageName, className)
}

class SystemTweaksUseCase @Inject constructor(private val privileged: PrivilegedController) {
    suspend fun read(): SystemTweaksState? = privileged.tweaks()
    suspend fun setAnimationScale(scale: Float): Boolean = privileged.setAnimationScale(scale)
    suspend fun setCachedAppsFreezer(enabled: Boolean): Boolean = privileged.setCachedAppsFreezer(enabled)
}

/** The phone's battery saver, for the settings screen: live state and a toggle (Shizuku). */
class BatterySaverUseCase @Inject constructor(
    private val power: com.vigilant.core.system.control.PowerModeSource,
    private val privileged: PrivilegedController,
) {
    val state: kotlinx.coroutines.flow.Flow<Boolean> = power.batterySaverChanges

    /** false without Shizuku: the screen then opens the system battery saver page instead. */
    suspend fun set(enabled: Boolean): Boolean =
        privileged.status() == PrivilegeStatus.GRANTED && privileged.setBatterySaver(enabled)
}
