package com.vigilant.core.database.entity

import androidx.room.ColumnInfo
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.AppProcess
import com.vigilant.core.model.AppRule
import com.vigilant.core.model.Impact
import com.vigilant.core.model.StartupEntry
import com.vigilant.core.model.StartupTrigger

/** Snapshot LEFT JOIN rule, resolved in one query per page (no per-row rule lookups). */
data class AppProcessRow(
    @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    val kind: AppKind,
    @ColumnInfo(name = "last_used_at") val lastUsedAtMs: Long,
    @ColumnInfo(name = "foreground_today_ms") val foregroundTodayMs: Long,
    @ColumnInfo(name = "declared_services") val declaredServices: Int,
    @ColumnInfo(name = "never_kill") val neverKill: Boolean,
    @ColumnInfo(name = "restrict_background") val restrictBackground: Boolean,
    @ColumnInfo(name = "startup_blocked") val startupBlocked: Boolean,
    @ColumnInfo(name = "cpu_percent") val cpuPercent: Float?,
    @ColumnInfo(name = "memory_bytes") val memoryBytes: Long?,
) {
    fun toModel() = AppProcess(
        packageName = packageName,
        label = label,
        kind = kind,
        lastUsedAtMs = lastUsedAtMs,
        foregroundTodayMs = foregroundTodayMs,
        declaredServices = declaredServices,
        rule = AppRule(packageName, neverKill, restrictBackground, startupBlocked),
        cpuPercent = cpuPercent,
        memoryBytes = memoryBytes,
    )
}

data class StartupRow(
    @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    val trigger: StartupTrigger,
    @ColumnInfo(name = "trigger_summary") val triggerSummary: String,
    @ColumnInfo(name = "receiver_count") val receiverCount: Int,
    val impact: Impact,
    @ColumnInfo(name = "startup_blocked") val blocked: Boolean,
) {
    fun toModel() = StartupEntry(packageName, label, trigger, triggerSummary, receiverCount, impact, blocked)
}

data class StartupCounts(
    val total: Int,
    val enabled: Int,
    @ColumnInfo(name = "high_enabled") val highImpactEnabled: Int,
)

data class ProcessCounts(
    val total: Int,
    val background: Int,
)

fun AppRuleEntity.toModel() = AppRule(packageName, neverKill, restrictBackground, startupBlocked)

data class AppStatRow(
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "cpu_percent") val cpuPercent: Float?,
    @ColumnInfo(name = "memory_bytes") val memoryBytes: Long?,
)
