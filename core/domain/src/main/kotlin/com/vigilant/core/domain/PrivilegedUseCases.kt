package com.vigilant.core.domain

import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.model.SystemTweaksState
import com.vigilant.core.system.control.PrivilegedController
import javax.inject.Inject

data class RestrictionResult(val systemLevel: Boolean)

class SetBackgroundRestrictionUseCase @Inject constructor(
    private val rules: RuleRepository,
    private val privileged: PrivilegedController,
) {
    suspend operator fun invoke(packageName: String, label: String, restricted: Boolean): RestrictionResult = TODO()
}

class StopServiceUseCase @Inject constructor(private val privileged: PrivilegedController) {
    suspend operator fun invoke(packageName: String, className: String): Boolean = TODO()
}

class SystemTweaksUseCase @Inject constructor(private val privileged: PrivilegedController) {
    suspend fun read(): SystemTweaksState? = TODO()
    suspend fun setAnimationScale(scale: Float): Boolean = TODO()
    suspend fun setCachedAppsFreezer(enabled: Boolean): Boolean = TODO()
}
