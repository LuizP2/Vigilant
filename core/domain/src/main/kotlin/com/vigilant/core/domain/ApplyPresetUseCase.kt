package com.vigilant.core.domain

import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.core.model.PresetResult
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.system.control.AppLauncher
import com.vigilant.core.system.control.FocusController
import com.vigilant.core.system.control.PowerModeSource
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.SyncController
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Turns a preset on. The original state is captured once (the first mode in a chain), so
 * switching modes and finally turning off always lands back where the user started.
 * Switching first undoes the previous mode, so a preset never inherits another one's changes.
 */
class ApplyPresetUseCase @Inject constructor(
    private val presets: PresetRepository,
    private val settings: SettingsRepository,
    private val focus: FocusController,
    private val launcher: AppLauncher,
    private val clean: QuickCleanUseCase,
    private val sync: SyncController,
    private val privileged: PrivilegedController,
    private val restore: ModeRestorer,
    private val power: PowerModeSource,
) {
    /**
     * @param launch open the preset's target app (never when triggered automatically by another app).
     * @param automatic turned on by an app trigger; only such modes are turned off automatically.
     */
    suspend operator fun invoke(presetId: Long, launch: Boolean = true, automatic: Boolean = false): PresetResult? {
        val preset = presets.get(presetId) ?: return null
        val warnings = mutableListOf<String>()

        val previous = presets.activeMode()
        if (previous != null) restore(previous, keepSnapshot = true)

        val shizuku = privileged.status() == PrivilegeStatus.GRANTED
        // The phone's battery saver: turned on only when it is off, never turned off by a mode.
        val saverOn = power.isBatterySaverOn()
        val turnedSaverOn = preset.batterySaver && !saverOn && shizuku && privileged.setBatterySaver(true)
        if (preset.batterySaver && !saverOn && !turnedSaverOn) warnings += "Ligue a economia de energia do Android ou conecte o Shizuku"
        if (saverOn && !preset.batterySaver && preset.icon == PresetIcon.GAME) {
            warnings += "A economia de energia do Android está ligada e pode limitar o desempenho"
        }
        val snapshot = ActiveMode(
            presetId = preset.id,
            presetName = preset.name,
            previousSettings = previous?.previousSettings ?: settings.settings.first(),
            previousDoNotDisturb = previous?.previousDoNotDisturb ?: focus.isDoNotDisturbOn().takeIf { focus.hasAccess() },
            automatic = automatic,
            previousMasterSync = previous?.previousMasterSync ?: sync.isMasterSyncOn().takeIf { preset.pauseSync },
            previousAnimationScale = previous?.previousAnimationScale
                ?: if (preset.animationScale != null && shizuku) privileged.tweaks()?.animationScale else null,
            previousBatterySaver = previous?.previousBatterySaver ?: false.takeIf { turnedSaverOn },
        )
        presets.setActive(snapshot)
        settings.update { it.applying(preset) }

        preset.doNotDisturb?.let { wanted ->
            if (!focus.setDoNotDisturb(wanted)) warnings += "Permita o acesso ao Não perturbe em Ajustes"
        }
        if (preset.pauseSync) runCatching { sync.setMasterSyncEnabled(false) }
            .onFailure { warnings += "Não foi possível pausar a sincronização" }
        preset.animationScale?.let { scale ->
            if (!shizuku || !privileged.setAnimationScale(scale)) warnings += "Animações rápidas exigem o Shizuku conectado"
        }

        val cleanResult = if (preset.cleanBackground) {
            clean(preset.idleMinutes, keep = preset.keepApps.map { it.packageName } + listOfNotNull(preset.launchPackage()))
        } else null

        val launched = if (launch) preset.launch?.let { target ->
            launcher.launch(target).also { if (!it) warnings += "Não foi possível abrir o app escolhido" }
        } ?: false else false

        return PresetResult(preset.name, cleanResult, launched, warnings)
    }

    private fun Preset.launchPackage() = (launch as? LaunchTarget.App)?.packageName
}

/** Puts back everything a mode changed: settings it controls, Do Not Disturb, sync, animations and battery saver. */
class ModeRestorer @Inject constructor(
    private val settings: SettingsRepository,
    private val focus: FocusController,
    private val sync: SyncController,
    private val privileged: PrivilegedController,
    private val power: PowerModeSource,
) {
    suspend operator fun invoke(mode: ActiveMode, keepSnapshot: Boolean = false) {
        val prev = mode.previousSettings
        // Only the fields a preset can change; theme or toggles changed meanwhile stay.
        settings.update { it.copy(profile = prev.profile, backgroundLimit = prev.backgroundLimit, floatingMonitor = prev.floatingMonitor) }
        mode.previousDoNotDisturb?.let { focus.setDoNotDisturb(it) }
        mode.previousMasterSync?.let { runCatching { sync.setMasterSyncEnabled(it) } }
        mode.previousAnimationScale?.let { privileged.setAnimationScale(it) }
        // Only what the mode changed, and only if the user has not already put it back themselves.
        mode.previousBatterySaver?.let { prev -> if (power.isBatterySaverOn() != prev) privileged.setBatterySaver(prev) }
    }
}

internal fun com.vigilant.core.model.UserSettings.applying(p: Preset) = copy(
    profile = p.profile ?: profile,
    backgroundLimit = p.backgroundLimit ?: backgroundLimit,
    floatingMonitor = p.floatingMonitor ?: floatingMonitor,
)
