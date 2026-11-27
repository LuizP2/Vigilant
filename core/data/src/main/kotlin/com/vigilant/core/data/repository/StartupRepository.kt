package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.common.Clock
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.StartupDao
import com.vigilant.core.database.entity.StartupEntryEntity
import com.vigilant.core.model.Impact
import com.vigilant.core.model.StartupEntry
import com.vigilant.core.model.StartupSummary
import com.vigilant.core.model.StartupTrigger
import com.vigilant.core.system.apps.PackageSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface StartupRepository {
    fun paged(trigger: StartupTrigger): Flow<PagingData<StartupEntry>>
    val summary: Flow<StartupSummary>
    suspend fun refresh()
    suspend fun highImpactEnabled(): Map<String, String>
}

@Singleton
internal class DefaultStartupRepository @Inject constructor(
    private val dao: StartupDao,
    private val packages: PackageSource,
    private val clock: Clock,
) : StartupRepository {

    override fun paged(trigger: StartupTrigger): Flow<PagingData<StartupEntry>> =
        Pager(DefaultPagingConfig) { dao.page(trigger) }.flow.map { page -> page.map { it.toModel() } }

    override val summary: Flow<StartupSummary> =
        dao.counts().map { StartupSummary(it.total, it.enabled, it.highImpactEnabled) }

    override suspend fun refresh() {
        val now = clock.nowMs()
        val rows = packages.startupReceivers().map { r ->
            StartupEntryEntity(
                packageName = r.packageName,
                label = r.label,
                trigger = r.trigger,
                triggerSummary = buildString {
                    append(r.triggers.first())
                    if (r.receiverCount > 1) append(" · ${r.receiverCount} receivers")
                    else if (r.triggers.size > 1) append(" · +${r.triggers.size - 1}")
                },
                receiverCount = r.receiverCount,
                impact = Impact.estimate(r.receiverCount, r.triggers.size),
                refreshedAtMs = now,
            )
        }
        dao.replaceAll(rows, now)
    }

    override suspend fun highImpactEnabled(): Map<String, String> =
        dao.highImpactEnabled().associate { it.packageName to it.label }
}
