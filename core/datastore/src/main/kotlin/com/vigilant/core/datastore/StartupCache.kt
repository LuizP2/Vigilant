package com.vigilant.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cold-start cache: the last snapshot + CPU history are persisted so the dashboard paints
 * real numbers on the very first frame, before the first live sample lands.
 */
@Singleton
class StartupCache @Inject constructor(
    @CacheStore private val store: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile private var memory: CachedDashboard? = null

    suspend fun read(): CachedDashboard? = memory ?: runCatching {
        store.data.first()[KEY]?.let { json.decodeFromString<CachedDashboardDto>(it).toModel() }
    }.getOrNull()?.also { memory = it }

    suspend fun write(snapshot: DeviceSnapshot, cpuHistory: List<Float>) {
        val value = CachedDashboard(snapshot, cpuHistory.takeLast(MAX_HISTORY))
        memory = value
        store.edit { it[KEY] = json.encodeToString(CachedDashboardDto.serializer(), CachedDashboardDto.from(value)) }
    }

    companion object {
        const val MAX_HISTORY = 60
        private val KEY = stringPreferencesKey("dashboard_v1")
    }
}

data class CachedDashboard(val snapshot: DeviceSnapshot, val cpuHistory: List<Float>)

@Serializable
private data class CachedDashboardDto(
    val ts: Long,
    val cpu: Float?, val cores: Int,
    val memTotal: Long, val memAvail: Long,
    val battery: Int, val charging: Boolean, val batteryTemp: Float?,
    val cpuTemp: Float?,
    val storageTotal: Long, val storageFree: Long,
    val history: List<Float>,
) {
    fun toModel() = CachedDashboard(
        snapshot = DeviceSnapshot(
            timestampMs = ts,
            cpu = CpuUsage(cpu, cores),
            memory = MemoryUsage(memTotal, memAvail, lowMemory = false),
            battery = BatteryState(battery, charging, batteryTemp),
            thermal = ThermalState(cpuTemp, ThermalStatus.fromCelsius(cpuTemp)),
            storage = StorageUsage(storageTotal, storageFree),
        ),
        cpuHistory = history,
    )

    companion object {
        fun from(c: CachedDashboard) = with(c.snapshot) {
            CachedDashboardDto(
                ts = timestampMs, cpu = cpu.percent, cores = cpu.coreCount,
                memTotal = memory.totalBytes, memAvail = memory.availableBytes,
                battery = battery.levelPercent, charging = battery.isCharging, batteryTemp = battery.temperatureC,
                cpuTemp = thermal.cpuTemperatureC,
                storageTotal = storage.totalBytes, storageFree = storage.freeBytes,
                history = c.cpuHistory,
            )
        }
    }
}
