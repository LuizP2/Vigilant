package com.vigilant.core.domain

import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetResult
import com.vigilant.core.system.control.AppLauncher
import com.vigilant.core.system.control.FocusController
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Turns a preset on: snapshots the current state (only when no mode is active, so switching
 * between modes still restores the original), applies overrides, cleans, then opens the target app.
 */
class ApplyPresetUseCase @Inject constructor(
    private val presets: PresetRepository,
    private val settings: SettingsRepository,
    private val focus: FocusController,
    private val launcher: AppLauncher,
    private val clean: QuickCleanUseCase,
) {
    suspend operator fun invoke(presetId: Long): PresetResult? {
        val preset = presets.get(presetId) ?: return null
        val warnings = mutableListOf<String>()

        val previous = presets.activeMode()
        val current = settings.settings.first()
        presets.setActive(
            ActiveMode(
                presetId = preset.id,
                presetName = preset.name,
                previousSettings = previous?.previousSettings ?: current,
                previousDoNotDisturb = previous?.previousDoNotDisturb ?: focus.isDoNotDisturbOn().takeIf { focus.hasAccess() },
            ),
        )
        settings.update { it.applying(preset) }

        preset.doNotDisturb?.let { wanted ->
            if (!focus.setDoNotDisturb(wanted)) warnings += "Permita o acesso ao Não perturbe em Ajustes"
        }

        val cleanResult = if (preset.cleanBackground) {
            clean(preset.idleMinutes, keep = preset.keepApps.map { it.packageName } + listOfNotNull(preset.launchPackage()))
        } else null

        val launched = preset.launch?.let { target ->
            launcher.launch(target).also { if (!it) warnings += "Não foi possível abrir o app escolhido" }
        } ?: false

        return PresetResult(preset.name, cleanResult, launched, warnings)
    }

    private fun Preset.launchPackage() = (launch as? com.vigilant.core.model.LaunchTarget.App)?.packageName
}

internal fun com.vigilant.core.model.UserSettings.applying(p: Preset) = copy(
    profile = p.profile ?: profile,
    backgroundLimit = p.backgroundLimit ?: backgroundLimit,
    floatingMonitor = p.floatingMonitor ?: floatingMonitor,
)
