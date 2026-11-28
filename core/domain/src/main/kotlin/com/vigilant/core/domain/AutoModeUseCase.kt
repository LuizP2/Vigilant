package com.vigilant.core.domain

import com.vigilant.core.common.Clock
import com.vigilant.core.data.repository.PresetRepository
import com.vigilant.core.data.repository.SettingsRepository
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.system.apps.UsageSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AutoModeEvent {
    data class Activated(val app: String, val preset: String) : AutoModeEvent
    data class Deactivated(val preset: String) : AutoModeEvent
}

/**
 * Called every couple of seconds by the monitor. Opening an app that belongs to a preset turns
 * that preset on; leaving it for [GRACE_MS] restores everything. Modes the user turned on by
 * hand are never touched, and an unknown foreground never changes anything.
 */
@Singleton
class AutoModeUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val presets: PresetRepository,
    private val usage: UsageSource,
    private val apply: ApplyPresetUseCase,
    private val deactivate: DeactivateModeUseCase,
    private val clock: Clock,
) {
    private var lastSeenTriggerAt = 0L

    suspend fun tick(): AutoModeEvent? {
        val active = presets.activeMode()
        if (!settings.settings.first().autoModes) return if (active?.automatic == true) end(active) else null

        val foreground = usage.foregroundPackage() ?: return null
        val target = presets.presetForApp(foreground)
        if (target != null) {
            lastSeenTriggerAt = clock.nowMs()
            val switch = active == null || (active.automatic && active.presetId != target.id)
            if (!switch) return null
            apply(target.id, launch = false, automatic = true)
            val app = target.triggerApps.firstOrNull { it.packageName == foreground }?.label ?: foreground
            return AutoModeEvent.Activated(app, target.name)
        }
        if (active?.automatic == true && clock.nowMs() - lastSeenTriggerAt >= GRACE_MS) return end(active)
        return null
    }

    private suspend fun end(active: ActiveMode): AutoModeEvent {
        deactivate()
        return AutoModeEvent.Deactivated(active.presetName)
    }

    companion object { const val GRACE_MS = 10_000L }
}
