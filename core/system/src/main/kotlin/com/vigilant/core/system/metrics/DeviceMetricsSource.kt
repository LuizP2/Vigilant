package com.vigilant.core.system.metrics

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.vigilant.core.common.Clock
import com.vigilant.core.common.IoDispatcher
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Port: reads a full [DeviceSnapshot]. */
interface DeviceMetricsSource {
    suspend fun read(): DeviceSnapshot
}

@Singleton
internal class AndroidDeviceMetricsSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
    private val self: com.vigilant.core.system.self.SelfUsageSource,
) : DeviceMetricsSource {

    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val mutex = Mutex()
    private var lastTicks: CpuStatParser.Ticks? = null
    private var batteryAnchor: Pair<Long, Int>? = null
    private val coreCount = Runtime.getRuntime().availableProcessors()

    /** Thermal zone files are resolved once, then only the chosen file is read each tick. */
    private val cpuThermalZone: File? by lazy { findCpuThermalZone() }

    override suspend fun read(): DeviceSnapshot = withContext(io) {
        mutex.withLock {
            val battery = readBattery()
            val cpuTemp = cpuThermalZone?.readMilliCelsius()
            DeviceSnapshot(
                timestampMs = clock.nowMs(),
                cpu = readCpu(),
                memory = readMemory(),
                battery = battery,
                thermal = ThermalState(
                    cpuTemperatureC = cpuTemp ?: battery.temperatureC,
                    status = ThermalStatus.fromCelsius(cpuTemp ?: battery.temperatureC),
                ),
                storage = readStorage(),
                self = runCatching { self.read() }.getOrNull(),
            )
        }
    }

    private fun readCpu(): CpuUsage {
        val ticks = runCatching { File("/proc/stat").useLines { it.firstOrNull() } }
            .getOrNull()?.let(CpuStatParser::parse)
        val fromStat = ticks?.let { current -> lastTicks?.let { CpuStatParser.loadPercent(it, current) } }
        lastTicks = ticks ?: lastTicks

        val cur = (0 until coreCount).map { readInt("/sys/devices/system/cpu/cpu$it/cpufreq/scaling_cur_freq") }
        val max = (0 until coreCount).map { readInt("/sys/devices/system/cpu/cpu$it/cpufreq/cpuinfo_max_freq") }
        val percent = fromStat ?: CpuStatParser.loadFromFrequencies(cur.map { it ?: 0 }, max.map { it ?: 0 })
        return CpuUsage(
            percent = percent,
            coreCount = coreCount,
            currentFreqMhz = cur.filterNotNull().maxOrNull()?.div(1000),
            maxFreqMhz = max.filterNotNull().maxOrNull()?.div(1000),
        )
    }

    private fun readMemory(): MemoryUsage {
        val info = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
        return MemoryUsage(totalBytes = info.totalMem, availableBytes = info.availMem, lowMemory = info.lowMemory)
    }

    private fun readBattery(): BatteryState {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }?.div(10f)
        return BatteryState(percent, charging, temp, drainPerHour(percent, charging))
    }

    /** Drain rate from an anchor reading; reset on charging or when level goes up. */
    private fun drainPerHour(percent: Int, charging: Boolean): Float? {
        val now = clock.nowMs()
        val anchor = batteryAnchor
        if (charging || anchor == null || percent > anchor.second) {
            batteryAnchor = now to percent
            return null
        }
        val hours = (now - anchor.first) / 3_600_000f
        if (hours < 0.1f) return null
        return (anchor.second - percent) / hours
    }

    private fun readStorage(): StorageUsage {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageUsage(totalBytes = stat.totalBytes, freeBytes = stat.availableBytes)
    }

    private fun findCpuThermalZone(): File? {
        val zones = File("/sys/class/thermal").listFiles { f -> f.name.startsWith("thermal_zone") } ?: return null
        val preferred = listOf("cpu", "soc", "tsens", "mtktscpu", "exynos")
        return zones.asSequence()
            .mapNotNull { zone -> runCatching { File(zone, "type").readText().trim().lowercase() to File(zone, "temp") }.getOrNull() }
            .filter { (_, temp) -> temp.canRead() && temp.readMilliCelsius() != null }
            .sortedBy { (type, _) -> preferred.indexOfFirst { type.contains(it) }.let { if (it < 0) Int.MAX_VALUE else it } }
            .firstOrNull { (type, _) -> preferred.any { type.contains(it) } }
            ?.second
    }

    private fun File.readMilliCelsius(): Float? = runCatching { readText().trim().toFloat() }.getOrNull()
        ?.let { if (it > 1000) it / 1000f else it }
        ?.takeIf { it in 5f..120f }

    private fun readInt(path: String): Int? = runCatching { File(path).readText().trim().toInt() }.getOrNull()
}
