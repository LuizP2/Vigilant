package com.vigilant.core.system.privileged

import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.ProcessStat
import com.vigilant.core.model.SystemTweaksState
import com.vigilant.core.system.control.PrivilegedController
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Privileged operations over an ADB-level shell. Every call returns false/empty/null when the
 * shell is not authorised, a command is rejected or it exits non-zero: callers always fall back.
 */
@Singleton
class ShellPrivilegedController @Inject constructor(
    private val shell: ShellExecutor,
    private val stats: com.vigilant.core.system.self.ShellStats,
) : PrivilegedController {
    override fun status(): PrivilegeStatus = shell.status()
    override val statusChanges: Flow<PrivilegeStatus> get() = shell.statusChanges
    override fun requestAccess() = shell.requestPermission()

    override suspend fun forceStop(packageName: String) = ok { ShellCommands.forceStop(packageName) }

    override suspend fun stopService(packageName: String, className: String) =
        ok { ShellCommands.stopService(packageName, className) }

    override suspend fun setBackgroundRestricted(packageName: String, restricted: Boolean) =
        ok { ShellCommands.backgroundRestricted(packageName, restricted) }

    override suspend fun forceDeepIdle() = ok { ShellCommands.FORCE_IDLE }

    override suspend fun processStats(): Map<String, ProcessStat> {
        if (!granted()) return emptyMap()
        val cpu = output(ShellCommands.CPU_INFO)?.let(DumpsysParser::cpuByPackage).orEmpty()
        val mem = output(ShellCommands.MEM_INFO)?.let(DumpsysParser::memoryByPackage).orEmpty()
        return (cpu.keys + mem.keys).associateWith { ProcessStat(cpu[it], mem[it]) }
    }

    override suspend fun tweaks(): SystemTweaksState? {
        if (!granted()) return null
        val scale = output(ShellCommands.GET_ANIMATION_SCALE) ?: return null
        val freezer = output(ShellCommands.GET_CACHED_APPS_FREEZER)
        return SystemTweaksState(DumpsysParser.animationScale(scale), freezer?.let(DumpsysParser::cachedAppsFreezer))
    }

    override suspend fun setAnimationScale(scale: Float): Boolean {
        val commands = runCatching { ShellCommands.setAnimationScale(scale) }.getOrNull() ?: return false
        return commands.all { cmd -> ok { cmd } }
    }

    override suspend fun setCachedAppsFreezer(enabled: Boolean) = ok { ShellCommands.setCachedAppsFreezer(enabled) }

    override suspend fun setBatterySaver(enabled: Boolean) =
        ok { ShellCommands.setBatterySaver(enabled, android.os.Build.VERSION.SDK_INT) }

    override suspend fun privateDns(): com.vigilant.core.model.PrivateDns? {
        if (!granted() || android.os.Build.VERSION.SDK_INT < 28) return null
        val mode = output(ShellCommands.GET_PRIVATE_DNS_MODE) ?: return null
        val host = output(ShellCommands.GET_PRIVATE_DNS_HOST) ?: return null
        return DumpsysParser.privateDns(mode, host)
    }

    override suspend fun setPrivateDns(dns: com.vigilant.core.model.PrivateDns): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 28) return false
        val commands = runCatching { ShellCommands.setPrivateDns(dns) }.getOrNull() ?: return false
        return commands.all { cmd -> ok { cmd } }
    }

    private fun granted() = shell.status() == PrivilegeStatus.GRANTED

    /** Builds (may reject invalid names) and runs a command; true only on exit code 0. */
    private suspend fun ok(build: () -> String): Boolean {
        if (!granted()) return false
        val command = runCatching(build).getOrNull() ?: return false
        return runCatching { timed(command).ok }.getOrDefault(false)
    }

    private suspend fun output(command: String): String? =
        runCatching { timed(command) }.getOrNull()?.takeIf { it.ok }?.output

    /** Every command is counted: the Shizuku work Vigilant causes shows up in its own usage. */
    private suspend fun timed(command: String): ShellResult {
        val start = System.nanoTime()
        try {
            return shell.exec(command)
        } finally {
            stats.record((System.nanoTime() - start) / 1_000_000)
        }
    }
}
