package com.vigilant.core.model

enum class UsageProfile(val samplingIntervalMs: Long) {
    ECONOMY(30_000L),
    BALANCED(10_000L),
    PERFORMANCE(3_000L),
}

enum class BackgroundLimit(val maxCached: Int?) {
    DEFAULT(null), FOUR(4), TWO(2), NONE(0)
}

enum class OverlayMetric(val label: String) { CPU("CPU"), RAM("RAM"), TEMPERATURE("Temperatura"), BATTERY("Bateria"), FPS("FPS") }

/** Where the floating monitor sits: the 3×3 grid of the screen minus its center. */
enum class OverlayPosition(val label: String) {
    TOP_START("superior esquerda"), TOP_CENTER("superior central"), TOP_END("superior direita"),
    MIDDLE_START("meio esquerda"), MIDDLE_END("meio direita"),
    BOTTOM_START("inferior esquerda"), BOTTOM_CENTER("inferior central"), BOTTOM_END("inferior direita"),
}

/** Palettes from the design canvas. */
enum class AppTheme(val label: String, val isLight: Boolean = false) {
    VERDE("Verde Android"),
    AZUL("Azul original"),
    ROXO("Roxo neon"),
    CIANO("Ciano tech"),
    AMBAR("Âmbar"),
    MAGENTA("Magenta synthwave"),
    CLARO("Claro", isLight = true),
}

data class UserSettings(
    val profile: UsageProfile = UsageProfile.BALANCED,
    val killOnScreenLock: Boolean = true,
    val weeklyCleanup: Boolean = false,
    val floatingMonitor: Boolean = false,
    val dailySummary: Boolean = false,
    val backgroundLimit: BackgroundLimit = BackgroundLimit.DEFAULT,
    val cpuAlertPercent: Int = 40,
    val theme: AppTheme = AppTheme.VERDE,
    val autoUpdateCheck: Boolean = true,
    /** Shizuku: enter Doze right after the screen turns off. */
    val deepDozeOnLock: Boolean = false,
    /** What the floating monitor shows, chosen one by one. Never empty. */
    val overlayMetrics: Set<OverlayMetric> = DEFAULT_OVERLAY_METRICS,
    val overlayPosition: OverlayPosition = OverlayPosition.TOP_END,
    /** Master switch: presets turn on by themselves when one of their apps opens. */
    val autoModes: Boolean = true,
) {
    /** Watching for trigger apps also needs the monitor running. */
    fun needsMonitorService(hasAppTriggers: Boolean): Boolean = needsMonitorService || (autoModes && hasAppTriggers)

    /** Turning off the last remaining metric is ignored: an empty monitor would be useless. */
    fun withOverlayMetric(metric: OverlayMetric, enabled: Boolean): UserSettings {
        val next = if (enabled) overlayMetrics + metric else overlayMetrics - metric
        return if (next.isEmpty()) this else copy(overlayMetrics = next)
    }

    /** The foreground monitor only needs to run when an automation depends on it. */
    val needsMonitorService: Boolean
        get() = killOnScreenLock || floatingMonitor || deepDozeOnLock || backgroundLimit != BackgroundLimit.DEFAULT

    companion object {
        const val CPU_ALERT_MIN = 10
        const val CPU_ALERT_MAX = 90
        const val CPU_ALERT_STEP = 10
        val DEFAULT_OVERLAY_METRICS = setOf(OverlayMetric.CPU, OverlayMetric.RAM, OverlayMetric.TEMPERATURE, OverlayMetric.FPS)
    }
}

/** Shizuku: not installed → installed but not started → started but not authorised → ready. */
enum class PrivilegeStatus { UNAVAILABLE, NOT_RUNNING, NOT_GRANTED, GRANTED }

/** Per-process readings that only a privileged (ADB) shell can take. */
data class ProcessStat(val cpuPercent: Float?, val memoryBytes: Long?)

data class SystemTweaksState(val animationScale: Float, val cachedAppsFreezer: Boolean?)

data class PermissionsStatus(
    val usageAccess: Boolean,
    val notifications: Boolean,
    val overlay: Boolean,
    val privileged: PrivilegeStatus,
    val doNotDisturb: Boolean = false,
)

enum class KillMode { FORCE_STOP, SERVICES_ONLY }

sealed interface KillResult {
    data class Killed(val packageName: String) : KillResult
    data class Protected(val packageName: String) : KillResult
    data class Unsupported(val reason: String) : KillResult
}
