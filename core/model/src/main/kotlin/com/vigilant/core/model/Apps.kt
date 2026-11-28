package com.vigilant.core.model

enum class AppKind { FOREGROUND, BACKGROUND, SYSTEM }

enum class ProcessFilter { ALL, BACKGROUND, SYSTEM }

enum class ProcessSort { RECENT, USAGE_TODAY, CPU, MEMORY }

/** A row in the process list. Rules are joined in the same query (no N+1). */
data class AppProcess(
    val packageName: String,
    val label: String,
    val kind: AppKind,
    val lastUsedAtMs: Long,
    val foregroundTodayMs: Long,
    val declaredServices: Int,
    val rule: AppRule,
    /** Only with Shizuku; null otherwise. */
    val cpuPercent: Float? = null,
    val memoryBytes: Long? = null,
) {
    val isSystem: Boolean get() = kind == AppKind.SYSTEM
    val canKill: Boolean get() = !isSystem && !rule.neverKill
}

/** User-defined policy for a package. Defaults = no policy. */
data class AppRule(
    val packageName: String,
    val neverKill: Boolean = false,
    val restrictBackground: Boolean = false,
    val startupBlocked: Boolean = false,
)

data class AppStorage(val appBytes: Long, val dataBytes: Long, val cacheBytes: Long) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

data class AppComponent(val className: String, val exported: Boolean) {
    val simpleName: String get() = className.substringAfterLast('.')
}

data class UsageBucket(val startMs: Long, val foregroundMs: Long)

data class AppDetails(
    val packageName: String,
    val label: String,
    val kind: AppKind,
    val versionName: String?,
    val uid: Int,
    val targetSdk: Int,
    val installedAtMs: Long,
    val updatedAtMs: Long,
    val lastUsedAtMs: Long,
    val foregroundTodayMs: Long,
    val storage: AppStorage?,
    val networkLastHourBytes: Long?,
    val services: List<AppComponent>,
    val bootReceivers: Int,
    val rule: AppRule,
) {
    val isSystem: Boolean get() = kind == AppKind.SYSTEM
}

/** Minimal app reference used by pickers. */
data class InstalledApp(val packageName: String, val label: String, val isSystem: Boolean)
