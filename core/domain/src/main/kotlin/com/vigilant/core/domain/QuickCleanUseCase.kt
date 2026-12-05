package com.vigilant.core.domain

import com.vigilant.core.data.repository.MetricsRepository
import com.vigilant.core.data.repository.ProcessRepository
import com.vigilant.core.model.CleanResult
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.KillResult
import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * Ends every non-system background app idle for at least [idleMinutes] (system apps, "never kill"
 * exceptions and [keep] are skipped) and reports how much RAM came back.
 */
class QuickCleanUseCase @Inject constructor(
    private val processes: ProcessRepository,
    private val metrics: MetricsRepository,
    private val kill: KillAppUseCase,
) {
    suspend operator fun invoke(idleMinutes: Int, keep: Collection<String> = emptyList()): CleanResult {
        processes.refresh(withStats = false)
        val targets = processes.idleBackground(idleMinutes, keep)
        if (targets.isEmpty()) return CleanResult(0, 0)
        val before = metrics.sampleOnce().memory.availableBytes
        val killed = targets.count { kill(it, KillMode.FORCE_STOP) is KillResult.Killed }
        delay(SETTLE_MS) // let the kernel reclaim memory before measuring
        val after = metrics.sampleOnce().memory.availableBytes
        return CleanResult(killed, (after - before).coerceAtLeast(0))
    }

    private companion object { const val SETTLE_MS = 1_500L }
}
