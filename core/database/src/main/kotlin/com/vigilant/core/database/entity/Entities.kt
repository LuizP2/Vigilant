package com.vigilant.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.Impact
import com.vigilant.core.model.StartupTrigger

/** Cached process list. Also the startup cache: the list renders from here before the first refresh. */
@Entity(
    tableName = "app_snapshot",
    indices = [Index("kind", "last_used_at"), Index("kind", "foreground_today_ms")],
)
data class AppSnapshotEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    val kind: AppKind,
    @ColumnInfo(name = "last_used_at") val lastUsedAtMs: Long,
    @ColumnInfo(name = "foreground_today_ms") val foregroundTodayMs: Long,
    @ColumnInfo(name = "declared_services") val declaredServices: Int,
    @ColumnInfo(name = "refreshed_at") val refreshedAtMs: Long,
    /** Shizuku readings; null without privilege. */
    @ColumnInfo(name = "cpu_percent") val cpuPercent: Float? = null,
    @ColumnInfo(name = "memory_bytes") val memoryBytes: Long? = null,
)

@Entity(
    tableName = "app_rule",
    indices = [Index("never_kill"), Index("startup_blocked"), Index("restrict_background")],
)
data class AppRuleEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    @ColumnInfo(name = "never_kill") val neverKill: Boolean = false,
    @ColumnInfo(name = "restrict_background") val restrictBackground: Boolean = false,
    @ColumnInfo(name = "startup_blocked") val startupBlocked: Boolean = false,
)

@Entity(tableName = "startup_entry", indices = [Index("trigger", "impact")])
data class StartupEntryEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    val trigger: StartupTrigger,
    @ColumnInfo(name = "trigger_summary") val triggerSummary: String,
    @ColumnInfo(name = "receiver_count") val receiverCount: Int,
    val impact: Impact,
    @ColumnInfo(name = "refreshed_at") val refreshedAtMs: Long,
)

@Entity(tableName = "metric_sample", indices = [Index("timestamp")])
data class MetricSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    @ColumnInfo(name = "cpu_percent") val cpuPercent: Float?,
    @ColumnInfo(name = "memory_used") val memoryUsedFraction: Float,
    @ColumnInfo(name = "temperature_c") val temperatureC: Float?,
    @ColumnInfo(name = "battery_percent") val batteryPercent: Int,
    /** Vigilant's own process (cumulative since it started); null on rows from before v8. */
    @ColumnInfo(name = "self_cpu_ms") val selfCpuMs: Long? = null,
    @ColumnInfo(name = "self_rss_bytes") val selfRssBytes: Long? = null,
    @ColumnInfo(name = "self_shell_count") val selfShellCount: Long? = null,
    @ColumnInfo(name = "self_shell_ms") val selfShellMs: Long? = null,
)
