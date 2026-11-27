package com.vigilant.core.domain

import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.system.control.FocusController
import javax.inject.Inject

/** Restores the settings and Do Not Disturb state captured when the mode was turned on. */
class DeactivateModeUseCase @Inject constructor(
    private val presets: PresetRepository,
    private val settings: SettingsRepository,
    private val focus: FocusController,
) {
    suspend operator fun invoke(): Boolean {
        val mode = presets.activeMode() ?: return false
        val prev = mode.previousSettings
        // Only the fields a preset can change are restored; theme or toggles changed meanwhile stay.
        settings.update { it.copy(profile = prev.profile, backgroundLimit = prev.backgroundLimit, floatingMonitor = prev.floatingMonitor) }
        mode.previousDoNotDisturb?.let { focus.setDoNotDisturb(it) }
        presets.setActive(null)
        return true
    }
}
