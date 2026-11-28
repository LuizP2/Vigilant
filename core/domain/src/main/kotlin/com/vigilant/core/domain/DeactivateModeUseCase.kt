package com.vigilant.core.domain

import com.vigilant.core.data.repository.PresetRepository
import javax.inject.Inject

/** Turns the active mode off, restoring everything captured when the chain of modes began. */
class DeactivateModeUseCase @Inject constructor(
    private val presets: PresetRepository,
    private val restore: ModeRestorer,
) {
    suspend operator fun invoke(): Boolean {
        val mode = presets.activeMode() ?: return false
        restore(mode)
        presets.setActive(null)
        return true
    }
}
