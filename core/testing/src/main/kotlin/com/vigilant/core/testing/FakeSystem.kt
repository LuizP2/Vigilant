package com.vigilant.core.testing

import com.vigilant.core.model.AppComponent
import com.vigilant.core.model.AppStorage
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus
import com.vigilant.core.model.UsageBucket
import com.vigilant.core.system.apps.AppResourceSource
import com.vigilant.core.system.apps.PackageMeta
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.StartupReceivers
import com.vigilant.core.system.apps.UsageRecord
import com.vigilant.core.system.apps.UsageSource
import com.vigilant.core.system.control.AppLauncher
import com.vigilant.core.system.control.FocusController
import com.vigilant.core.system.control.PermissionSource
import com.vigilant.core.system.control.PrivilegedController
import com.vigilant.core.system.control.ProcessController
import com.vigilant.core.system.metrics.DeviceMetricsSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory "phone": one place to describe installed apps, what ran recently and what got killed.
 * Every system port fake reads from it, so a test sets up a scenario once.
 */
@Singleton
class FakeDevice @Inject constructor(private val clock: TestClock) {
    data class App(
        val packageName: String,
        val label: String,
        val isSystem: Boolean = false,
        val lastUsedAgoMin: Long? = null,
        val foregroundTodayMin: Long = 0,
        val inForeground: Boolean = false,
        val bootReceivers: Int = 0,
        val wakeTriggers: List<String> = emptyList(),
        val launchable: Boolean = true,
    )

    val apps = linkedMapOf<String, App>()
    val killed = mutableListOf<String>()
    val launched = mutableListOf<LaunchTarget>()
    var availableMemory = 3L * GB
    /** Memory each successful kill gives back. */
    var memoryPerKill = 200L * MB
    var usageAccess = true

    fun install(vararg list: App) = list.forEach { apps[it.packageName] = it }

    fun usageRecords(windowMs: Long): List<UsageRecord> = apps.values
        .filter { it.lastUsedAgoMin != null && it.lastUsedAgoMin * 60_000 <= windowMs }
        .map { UsageRecord(it.packageName, clock.nowMs() - it.lastUsedAgoMin!! * 60_000, it.foregroundTodayMin * 60_000, it.inForeground) }

    companion object {
        const val MB = 1024L * 1024
        const val GB = 1024L * MB
    }
}

@Singleton
class FakeUsageSource @Inject constructor(private val device: FakeDevice) : UsageSource {
    override fun hasAccess() = device.usageAccess
    override suspend fun recentApps(windowMs: Long) = if (device.usageAccess) device.usageRecords(windowMs) else emptyList()
    override suspend fun dailyUsage(packageName: String, days: Int) = List(days) { UsageBucket(it.toLong(), 0) }
    override suspend fun foregroundPackage(): String? = device.apps.values.firstOrNull { it.inForeground }?.packageName
}

@Singleton
class FakePackageSource @Inject constructor(private val device: FakeDevice) : PackageSource {
    override val selfPackage = "com.vigilant"
    var describeCalls = 0
        private set

    override suspend fun describe(packageNames: Collection<String>): Map<String, InstalledApp> {
        describeCalls++
        return packageNames.mapNotNull { device.apps[it] }.associate { it.packageName to InstalledApp(it.packageName, it.label, it.isSystem) }
    }

    override suspend fun meta(packageName: String) = device.apps[packageName]?.let {
        PackageMeta(it.packageName, it.label, it.isSystem, 10_000, "1.0", 35, 0, 0, listOf(AppComponent("$packageName.SyncService", false)))
    }

    override suspend fun launchableApps() = device.apps.values.filter { it.launchable }
        .map { InstalledApp(it.packageName, it.label, it.isSystem) }.sortedBy { it.label }

    override suspend fun startupReceivers() = device.apps.values.filter { !it.isSystem && (it.bootReceivers > 0 || it.wakeTriggers.isNotEmpty()) }.map {
        val boot = it.bootReceivers > 0
        StartupReceivers(
            packageName = it.packageName,
            label = it.label,
            trigger = if (boot) com.vigilant.core.model.StartupTrigger.BOOT else com.vigilant.core.model.StartupTrigger.WAKE,
            receiverCount = if (boot) it.bootReceivers else it.wakeTriggers.size,
            triggers = if (boot) listOf("Ao ligar") + it.wakeTriggers else it.wakeTriggers,
        )
    }

    override suspend fun bootReceiverCount(packageName: String) = device.apps[packageName]?.bootReceivers ?: 0
}

@Singleton
class FakeProcessController @Inject constructor(private val device: FakeDevice) : ProcessController {
    override fun killBackground(packageName: String): Boolean {
        val app = device.apps[packageName] ?: return false
        device.killed += packageName
        device.apps[packageName] = app.copy(lastUsedAgoMin = null) // gone from "recent"
        device.availableMemory += device.memoryPerKill
        return true
    }
}

/**
 * Fake ADB shell: records every command, answers from canned outputs, can be made to fail.
 * The real ShellPrivilegedController runs on top of it, so the command strings are under test.
 */
@Singleton
class FakeShell @Inject constructor() : com.vigilant.core.system.privileged.ShellExecutor {
    /** Side effects of a successful command on the fake phone (e.g. battery saver toggled). */
    val effects = mutableMapOf<String, () -> Unit>()
    var state = PrivilegeStatus.UNAVAILABLE
    var failing = false
    val commands = mutableListOf<String>()
    private val responses = mutableMapOf<String, String>()

    /** `settings get/put global` on the fake phone (a canned response, if any, wins). */
    val globalSettings = mutableMapOf<String, String>()

    fun respond(command: String, output: String) { responses[command] = output }

    private fun settingsOutput(command: String): String? {
        val parts = command.split(' ')
        if (parts.size < 4 || parts[0] != "settings" || parts[2] != "global") return null
        return when (parts[1]) {
            "get" -> globalSettings[parts[3]] ?: "null"
            "put" -> { if (parts.size >= 5) globalSettings[parts[3]] = parts.drop(4).joinToString(" "); "" }
            else -> null
        }
    }

    override fun status() = state
    override val statusChanges = kotlinx.coroutines.flow.MutableStateFlow(state)
    override fun requestPermission() { if (state == PrivilegeStatus.NOT_GRANTED) state = PrivilegeStatus.GRANTED }
    override suspend fun exec(command: String): com.vigilant.core.system.privileged.ShellResult {
        check(state == PrivilegeStatus.GRANTED) { "shell used without permission: $command" }
        commands += command
        if (!failing) effects[command]?.invoke()
        if (failing) return com.vigilant.core.system.privileged.ShellResult(1, "Error")
        return com.vigilant.core.system.privileged.ShellResult(0, responses[command] ?: settingsOutput(command).orEmpty())
    }
}

/** Vigilant's own process: the test sets CPU time and memory; Shizuku commands are the real count. */
@Singleton
class FakeSelfUsageSource @Inject constructor(private val shell: com.vigilant.core.system.self.ShellStats) : com.vigilant.core.system.self.SelfUsageSource {
    var cpuTimeMs = 0L
    var rssBytes = 80L * FakeDevice.MB
    override fun read() = com.vigilant.core.model.SelfUsage(cpuTimeMs, rssBytes, shell.count, shell.totalMs)
}

@Singleton
class FakeDeviceMetricsSource @Inject constructor(
    private val device: FakeDevice,
    private val clock: TestClock,
    private val self: FakeSelfUsageSource,
) : DeviceMetricsSource {
    var cpuPercent: Float? = 25f
    var temperatureC: Float? = 36f
    override suspend fun read() = DeviceSnapshot(
        timestampMs = clock.nowMs(),
        cpu = CpuUsage(cpuPercent, 8),
        memory = MemoryUsage(8 * FakeDevice.GB, device.availableMemory, lowMemory = false),
        battery = BatteryState(80, false, 30f),
        thermal = ThermalState(temperatureC, ThermalStatus.fromCelsius(temperatureC)),
        storage = StorageUsage(128 * FakeDevice.GB, 64 * FakeDevice.GB),
        self = self.read(),
    )
}

@Singleton
class FakeAppResourceSource @Inject constructor() : AppResourceSource {
    override suspend fun storage(packageName: String) = AppStorage(10 * FakeDevice.MB, 20 * FakeDevice.MB, 5 * FakeDevice.MB)
    override suspend fun networkBytes(uid: Int, sinceMs: Long) = 1 * FakeDevice.MB
}

@Singleton
class FakeFocusController @Inject constructor() : FocusController {
    var access = true
    var doNotDisturb = false
    override fun hasAccess() = access
    override fun isDoNotDisturbOn() = doNotDisturb
    override fun setDoNotDisturb(enabled: Boolean): Boolean {
        if (!access) return false
        doNotDisturb = enabled
        return true
    }
}

@Singleton
class FakeAppLauncher @Inject constructor(private val device: FakeDevice) : AppLauncher {
    override fun launch(target: LaunchTarget): Boolean {
        device.launched += target
        return true
    }
}

@Singleton
class FakePermissionSource @Inject constructor(
    private val device: FakeDevice,
    private val focus: FakeFocusController,
    private val privileged: PrivilegedController,
) : PermissionSource {
    override fun status() = PermissionsStatus(device.usageAccess, true, true, privileged.status(), focus.access)
}

/** Points the storage scanner at a real temp folder built by the test. */
@Singleton
class FakeStorageAccess @Inject constructor() : com.vigilant.core.system.storage.StorageAccess {
    var granted = true
    var root: java.io.File = java.io.File(System.getProperty("java.io.tmpdir"), "vigilant-empty-root").apply { mkdirs() }
    override fun hasAccess() = granted
    override fun root() = root
    override fun volume() = StorageUsage(64 * FakeDevice.GB, 32 * FakeDevice.GB)
}

@Singleton
class FakeSyncController @Inject constructor() : com.vigilant.core.system.control.SyncController {
    var masterSync = true
    override fun isMasterSyncOn() = masterSync
    override fun setMasterSyncEnabled(enabled: Boolean) { masterSync = enabled }
}

/** The phone's battery saver: the test flips it like the user would, the shell commands flip it too. */
@Singleton
class FakePowerModeSource @Inject constructor(shell: FakeShell) : com.vigilant.core.system.control.PowerModeSource {
    private val state = kotlinx.coroutines.flow.MutableStateFlow(false)
    var batterySaver: Boolean
        get() = state.value
        set(value) { state.value = value }

    init {
        listOf(true, false).forEach { on ->
            val v = if (on) "1" else "0"
            shell.effects["cmd power set-mode $v"] = { batterySaver = on }
            shell.effects["settings put global low_power $v"] = { batterySaver = on }
        }
    }

    override fun isBatterySaverOn() = batterySaver
    override val batterySaverChanges: kotlinx.coroutines.flow.Flow<Boolean> = state
}
