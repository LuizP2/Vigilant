package com.vigilant.core.domain

import com.vigilant.core.data.repository.ConsumptionRepository
import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.system.control.PrivilegedController
import javax.inject.Inject

/**
 * One periodic reading (every 30 min, from a background job): a temperature point for the chart,
 * always, and per-app CPU and RAM for the rankings when Shizuku is available.
 */
class CollectConsumptionUseCase @Inject constructor(
    private val metrics: MetricsRepository,
    private val privileged: PrivilegedController,
    private val consumption: ConsumptionRepository,
) {
    /** true when the per-app readings were recorded. */
    suspend operator fun invoke(): Boolean {
        val snapshot = metrics.sampleOnce()
        metrics.record(snapshot)
        if (privileged.status() != PrivilegeStatus.GRANTED) return false
        val stats = privileged.processStats()
        if (stats.isEmpty()) return false
        consumption.record(stats, snapshot.thermal.cpuTemperatureC)
        return true
    }
}

/** [systemLevel] = every app was blocked by Android itself (Shizuku), not only by Vigilant's rule. */
data class RestrictionSummary(val count: Int, val systemLevel: Boolean)

/** Restricts (or frees) several apps at once: package name → label. */
class RestrictAppsUseCase @Inject constructor(private val restrictOne: SetBackgroundRestrictionUseCase) {
    suspend operator fun invoke(apps: Map<String, String>, restricted: Boolean): RestrictionSummary {
        val results = apps.map { (pkg, label) -> restrictOne(pkg, label, restricted) }
        return RestrictionSummary(results.size, results.isNotEmpty() && results.all { it.systemLevel })
    }
}
