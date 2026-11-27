package com.vigilant.core.domain

import com.vigilant.core.data.repository.RuleRepository
import com.vigilant.core.data.repository.StartupRepository
import javax.inject.Inject

/** Blocks every enabled high-impact auto-start app in one batched write. Returns how many. */
class DisableHighImpactStartupUseCase @Inject constructor(
    private val startup: StartupRepository,
    private val rules: RuleRepository,
) {
    suspend operator fun invoke(): Int {
        val apps = startup.highImpactEnabled()
        if (apps.isNotEmpty()) rules.blockStartup(apps)
        return apps.size
    }
}
