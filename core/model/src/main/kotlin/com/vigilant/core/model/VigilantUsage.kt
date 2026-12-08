package com.vigilant.core.model

/**
 * Vigilant's own process at one moment. Counters are cumulative since the process started
 * (they restart from zero when Android recreates it).
 */
data class SelfUsage(
    val cpuTimeMs: Long,
    val rssBytes: Long,
    /** Privileged commands Vigilant sent to Shizuku (they run in Shizuku's process, on Vigilant's behalf). */
    val shellCommands: Long,
    val shellTimeMs: Long,
)

enum class VigilantWeight { LIGHT, MODERATE, HEAVY }

data class VigilantUsage(
    val cpuSeconds: Float,
    /** Share of the whole processor (all cores) over the window. */
    val cpuPercent: Float,
    val cpuSecondsPerHour: Float,
    val memoryNowBytes: Long,
    val memoryPeakBytes: Long,
    val shellCommands: Long,
    val shellSeconds: Float,
    val windowMs: Long,
    val weight: VigilantWeight,
) {
    companion object {
        /** Below this share of the processor Vigilant is light; from [HEAVY_PERCENT] on, it is heavy. */
        const val LIGHT_PERCENT = 0.5f
        const val HEAVY_PERCENT = 2f

        fun of(samples: List<MetricSample>, cores: Int): VigilantUsage? {
            val points = samples.filter { it.self != null }.sortedBy { it.timestampMs }
            if (points.size < 2) return null
            val windowMs = points.last().timestampMs - points.first().timestampMs
            if (windowMs <= 0) return null
            var cpuMs = 0L
            var shell = 0L
            var shellMs = 0L
            points.zipWithNext { a, b ->
                val x = a.self!!
                val y = b.self!!
                cpuMs += delta(x.cpuTimeMs, y.cpuTimeMs)
                shell += delta(x.shellCommands, y.shellCommands)
                shellMs += delta(x.shellTimeMs, y.shellTimeMs)
            }
            val percent = cpuMs * 100f / (windowMs * cores.coerceAtLeast(1))
            return VigilantUsage(
                cpuSeconds = cpuMs / 1000f,
                cpuPercent = percent,
                cpuSecondsPerHour = cpuMs / 1000f * HOUR_MS / windowMs,
                memoryNowBytes = points.last().self!!.rssBytes,
                memoryPeakBytes = points.maxOf { it.self!!.rssBytes },
                shellCommands = shell,
                shellSeconds = shellMs / 1000f,
                windowMs = windowMs,
                weight = when {
                    percent < LIGHT_PERCENT -> VigilantWeight.LIGHT
                    percent < HEAVY_PERCENT -> VigilantWeight.MODERATE
                    else -> VigilantWeight.HEAVY
                },
            )
        }

        /** Counters restart with the process: a drop means "started again from zero". */
        private fun delta(before: Long, after: Long) = if (after >= before) after - before else after

        private const val HOUR_MS = 3_600_000f
    }
}

/** The settings that make Vigilant itself cost more, in plain words, so the user can trade them off. */
object VigilantTips {
    private const val BUSY_SHELL_PER_HOUR = 60

    fun of(settings: UserSettings, hasAppTriggers: Boolean, usage: VigilantUsage?): List<String> = buildList {
        val monitorOn = settings.needsMonitorService(hasAppTriggers)
        if (settings.floatingMonitor && OverlayMetric.FPS in settings.overlayMetrics) {
            add("O FPS no monitor flutuante acorda o Vigilant a cada quadro da tela (60 a 120 vezes por segundo). Tire o FPS se não precisar dele.")
        }
        if (monitorOn && settings.profile == UsageProfile.PERFORMANCE) {
            add("Perfil Desempenho: o monitor lê tudo a cada 3 s com a tela ligada. No Equilibrado são 10 s.")
        }
        if (settings.autoModes && hasAppTriggers) {
            add("Modos automáticos por app: o Vigilant confere o app aberto a cada 2 s com a tela ligada.")
        }
        if (usage != null) {
            val perHour = usage.shellCommands * 3_600_000.0 / usage.windowMs
            if (perHour > BUSY_SHELL_PER_HOUR) {
                add("${perHour.toInt()} comandos por hora ao Shizuku: eles rodam no processo do Shizuku e também gastam bateria. Limite de apps em cache e apps restritos são o que mais pede comandos.")
            }
        }
    }
}
