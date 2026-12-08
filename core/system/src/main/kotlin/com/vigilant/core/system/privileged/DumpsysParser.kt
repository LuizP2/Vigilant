package com.vigilant.core.system.privileged

/** Reads the textual output of privileged commands. Tolerant: unknown lines are ignored. */
object DumpsysParser {
    /** "  12% 1234/com.app:service: 8% user + 4% kernel" */
    private val CPU_LINE = Regex("^\\s*([\\d.]+)%\\s+\\d+/([^\\s:]+)(?::[^\\s:]*)?:", RegexOption.MULTILINE)

    /** CPU % per package, summing all of its processes (main + ":service" ones). */
    fun cpuByPackage(output: String): Map<String, Float> {
        val out = HashMap<String, Float>()
        CPU_LINE.findAll(output).forEach { m ->
            val pkg = m.groupValues[2]
            val pct = m.groupValues[1].toFloatOrNull() ?: return@forEach
            if (isPackage(pkg)) out.merge(pkg, pct, Float::plus)
        }
        return out
    }

    /** `dumpsys meminfo -c`: "proc,<oom>,<process>,<pid>,<pss_kb>,…" → bytes per package. */
    fun memoryByPackage(output: String): Map<String, Long> {
        val out = HashMap<String, Long>()
        output.lineSequence().filter { it.startsWith("proc,") }.forEach { line ->
            val f = line.split(',')
            if (f.size < 5) return@forEach
            val pkg = f[2].substringBefore(':')
            val kb = f[4].trim().toLongOrNull() ?: return@forEach
            if (isPackage(pkg)) out.merge(pkg, kb * 1024, Long::plus)
        }
        return out
    }

    /** `settings get` prints "null" when unset: Android's default scale is 1. */
    fun animationScale(output: String): Float = output.trim().toFloatOrNull() ?: 1f

    fun cachedAppsFreezer(output: String): Boolean? = when (output.trim()) {
        "enabled" -> true
        "disabled" -> false
        else -> null
    }

    /** `private_dns_mode` + `private_dns_specifier`. Unset ("null") is Android's default: automatic. */
    fun privateDns(mode: String, specifier: String): com.vigilant.core.model.PrivateDns {
        val host = specifier.trim().takeIf { it.isNotEmpty() && it != "null" }
        return when (mode.trim()) {
            "off" -> com.vigilant.core.model.PrivateDns.Off
            "hostname" -> host?.let { com.vigilant.core.model.PrivateDns.hostname(it) } ?: com.vigilant.core.model.PrivateDns.Automatic
            else -> com.vigilant.core.model.PrivateDns.Automatic
        }
    }

    private fun isPackage(name: String) = '.' in name && name.first().isLetter()
}
