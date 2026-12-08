package com.vigilant.core.model

/** One point-in-time reading of every device resource Vigilant tracks. */
data class DeviceSnapshot(
    val timestampMs: Long,
    val cpu: CpuUsage,
    val memory: MemoryUsage,
    val battery: BatteryState,
    val thermal: ThermalState,
    val storage: StorageUsage,
    /** Vigilant's own process; null where it could not be read. */
    val self: SelfUsage? = null,
) {
    companion object {
        val Empty = DeviceSnapshot(
            timestampMs = 0L,
            cpu = CpuUsage(percent = null, coreCount = 0),
            memory = MemoryUsage(totalBytes = 0, availableBytes = 0, lowMemory = false),
            battery = BatteryState(levelPercent = 0, isCharging = false, temperatureC = null),
            thermal = ThermalState(cpuTemperatureC = null, status = ThermalStatus.NORMAL),
            storage = StorageUsage(totalBytes = 0, freeBytes = 0),
        )
    }
}

/** [percent] is null when the platform does not expose a reliable CPU load. */
data class CpuUsage(
    val percent: Float?,
    val coreCount: Int,
    val currentFreqMhz: Int? = null,
    val maxFreqMhz: Int? = null,
)

data class MemoryUsage(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemory: Boolean,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes <= 0) 0f else usedBytes.toFloat() / totalBytes
}

data class BatteryState(
    val levelPercent: Int,
    val isCharging: Boolean,
    val temperatureC: Float?,
    /** Positive = draining. Null until enough samples exist. */
    val drainPercentPerHour: Float? = null,
)

data class ThermalState(
    val cpuTemperatureC: Float?,
    val status: ThermalStatus,
)

enum class ThermalStatus { NORMAL, WARM, HOT, CRITICAL;
    companion object {
        fun fromCelsius(celsius: Float?): ThermalStatus = when {
            celsius == null -> NORMAL
            celsius >= 50f -> CRITICAL
            celsius >= 44f -> HOT
            celsius >= 40f -> WARM
            else -> NORMAL
        }
    }
}

data class StorageUsage(
    val totalBytes: Long,
    val freeBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes <= 0) 0f else usedBytes.toFloat() / totalBytes
}

/** Compact sample persisted for history charts. */
data class MetricSample(
    val timestampMs: Long,
    val cpuPercent: Float?,
    val memoryUsedFraction: Float,
    val temperatureC: Float?,
    val batteryPercent: Int,
    val self: SelfUsage? = null,
)
