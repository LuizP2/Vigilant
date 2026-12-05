package com.vigilant.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import com.vigilant.core.model.AppConsumption

/**
 * Per app, per hour: running sums from the periodic readings. Hourly rows keep both windows
 * (24 h and 7 days) exact and the table small (pruned after a week).
 */
@Entity(tableName = "app_usage_stat", primaryKeys = ["package_name", "hour"], indices = [Index("hour")])
data class AppUsageStatEntity(
    @ColumnInfo(name = "package_name") val packageName: String,
    /** Epoch hour (timestamp / 1 h). */
    val hour: Long,
    val label: String,
    /** Minutes the app was seen in the readings. */
    val minutes: Double,
    /** Σ CPU % × minutes. */
    val cpu: Double,
    /** Σ CPU % × minutes × degrees above 35 °C. */
    val heat: Double,
    /** Σ bytes × minutes, over [memoryMinutes] (minutes with a memory reading). */
    val memory: Double,
    @ColumnInfo(name = "memory_minutes") val memoryMinutes: Double,
) {
    operator fun plus(other: AppUsageStatEntity) = copy(
        label = other.label,
        minutes = minutes + other.minutes,
        cpu = cpu + other.cpu,
        heat = heat + other.heat,
        memory = memory + other.memory,
        memoryMinutes = memoryMinutes + other.memoryMinutes,
    )
}

/** Hourly rows summed over a window, joined with the app's rule. */
data class AppConsumptionRow(
    @ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
    val minutes: Double,
    val cpu: Double,
    val heat: Double,
    val memory: Double,
    @ColumnInfo(name = "memory_minutes") val memoryMinutes: Double,
    @ColumnInfo(name = "restrict_background") val restrictBackground: Boolean,
    @ColumnInfo(name = "never_kill") val neverKill: Boolean,
    val score: Double,
) {
    fun toModel() = AppConsumption(
        packageName = packageName,
        label = label,
        cpuMinutes = (cpu / 100).toFloat(),
        averageCpuPercent = if (minutes > 0) (cpu / minutes).toFloat() else 0f,
        averageMemoryBytes = if (memoryMinutes > 0) (memory / memoryMinutes).toLong() else null,
        heat = heat.toFloat(),
        restricted = restrictBackground,
        neverKill = neverKill,
    )
}
