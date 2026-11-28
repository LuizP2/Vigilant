package com.vigilant.core.model

enum class PresetIcon { GAME, CAMERA, FOCUS, BATTERY, MUSIC, CLEAN }

/** What to open after a preset is applied. */
sealed interface LaunchTarget {
    data object Camera : LaunchTarget
    data class App(val packageName: String, val label: String) : LaunchTarget
}

/** Idle thresholds offered for cleaning (0 = every background app). */
object IdleThresholds {
    val Options = listOf(0, 10, 30, 60)
}

/**
 * A reusable "mode". Nullable overrides mean "leave this setting as it is".
 * Applying a preset snapshots the current settings so it can be reverted.
 */
data class Preset(
    val id: Long = 0,
    val name: String,
    val icon: PresetIcon = PresetIcon.CLEAN,
    val builtIn: Boolean = false,
    val cleanBackground: Boolean = true,
    val idleMinutes: Int = 0,
    val profile: UsageProfile? = null,
    val backgroundLimit: BackgroundLimit? = null,
    val floatingMonitor: Boolean? = null,
    val doNotDisturb: Boolean? = null,
    val launch: LaunchTarget? = null,
    val keepApps: List<InstalledApp> = emptyList(),
    val keepCount: Int = keepApps.size,
    /** Opening one of these apps turns this preset on automatically. */
    val triggerApps: List<InstalledApp> = emptyList(),
    val triggerCount: Int = triggerApps.size,
    /** Booster: pause account sync while active. */
    val pauseSync: Boolean = false,
    /** Booster (Shizuku): animation scale while active; null = leave as is. */
    val animationScale: Float? = null,
    /** Booster: turn on the phone's own battery saver while active (with Shizuku). */
    val batterySaver: Boolean = false,
)

/** Snapshot taken when a mode is turned on, used to restore everything afterwards. */
data class ActiveMode(
    val presetId: Long,
    val presetName: String,
    val previousSettings: UserSettings,
    val previousDoNotDisturb: Boolean?,
    /** Turned on by the automatic game mode (only those are turned off by it). */
    val automatic: Boolean = false,
    val previousMasterSync: Boolean? = null,
    val previousAnimationScale: Float? = null,
    /** Set only when the mode itself changed the phone's battery saver. */
    val previousBatterySaver: Boolean? = null,
)

data class CleanResult(val killed: Int, val freedBytes: Long)

data class PresetResult(
    val presetName: String,
    val clean: CleanResult?,
    val launched: Boolean,
    val warnings: List<String>,
)

object DefaultPresets {
    val All = listOf(
        Preset(
            name = "Jogo", icon = PresetIcon.GAME, builtIn = true,
            cleanBackground = true, idleMinutes = 0,
            profile = UsageProfile.BALANCED, backgroundLimit = BackgroundLimit.TWO,
            floatingMonitor = true, doNotDisturb = true,
        ),
        Preset(
            name = "Foto", icon = PresetIcon.CAMERA, builtIn = true,
            cleanBackground = true, idleMinutes = 0,
            backgroundLimit = BackgroundLimit.FOUR, floatingMonitor = false, doNotDisturb = true,
            launch = LaunchTarget.Camera,
        ),
        Preset(
            name = "Foco", icon = PresetIcon.FOCUS, builtIn = true,
            cleanBackground = true, idleMinutes = 30,
            backgroundLimit = BackgroundLimit.FOUR, doNotDisturb = true,
        ),
        Preset(
            name = "Bateria", icon = PresetIcon.BATTERY, builtIn = true,
            cleanBackground = true, idleMinutes = 10,
            profile = UsageProfile.ECONOMY, backgroundLimit = BackgroundLimit.TWO, floatingMonitor = false,
            batterySaver = true,
        ),
    )
}
