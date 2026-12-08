package com.vigilant.core.system.self

import com.vigilant.core.model.SelfUsage
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/** Counts the privileged commands Vigilant sends to Shizuku and how long they take. */
@Singleton
class ShellStats @Inject constructor() {
    private val commands = AtomicLong()
    private val timeMs = AtomicLong()
    val count: Long get() = commands.get()
    val totalMs: Long get() = timeMs.get()

    fun record(durationMs: Long) {
        commands.incrementAndGet()
        timeMs.addAndGet(durationMs.coerceAtLeast(0))
    }
}

/** Port: Vigilant's own process (CPU time, resident memory) plus the Shizuku work it caused. */
interface SelfUsageSource {
    fun read(): SelfUsage
}

@Singleton
internal class AndroidSelfUsageSource @Inject constructor(private val shell: ShellStats) : SelfUsageSource {
    private val pageSize: Long by lazy {
        runCatching { android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE) }.getOrDefault(4096L)
    }

    /** CPU from the kernel's per-process accounting; memory from /proc/self/statm (cheap, no smaps walk). */
    override fun read() = SelfUsage(
        cpuTimeMs = android.os.Process.getElapsedCpuTime(),
        rssBytes = runCatching { File("/proc/self/statm").readText().trim().split(' ')[1].toLong() * pageSize }.getOrDefault(0L),
        shellCommands = shell.count,
        shellTimeMs = shell.totalMs,
    )
}
