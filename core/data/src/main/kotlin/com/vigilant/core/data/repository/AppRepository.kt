package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import com.vigilant.core.common.Clock
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.data.paging.ListPagingSource
import com.vigilant.core.database.dao.AppSnapshotDao
import com.vigilant.core.model.AppDetails
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.UsageBucket
import com.vigilant.core.system.apps.AppResourceSource
import com.vigilant.core.system.apps.PackageSource
import com.vigilant.core.system.apps.UsageSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

interface AppRepository {
    /** Static facts loaded once (in parallel), live rule changes merged in. */
    fun details(packageName: String): Flow<AppDetails?>
    suspend fun usageHistory(packageName: String, days: Int): List<UsageBucket>
    fun launchable(excludeSystem: Boolean = true): Flow<PagingData<InstalledApp>>
}

@Singleton
internal class DefaultAppRepository @Inject constructor(
    private val packages: PackageSource,
    private val resources: AppResourceSource,
    private val usage: UsageSource,
    private val snapshots: AppSnapshotDao,
    private val rules: RuleRepository,
    private val clock: Clock,
) : AppRepository {

    override fun details(packageName: String): Flow<AppDetails?> {
        val static = flow { emit(loadStatic(packageName)) }
        return combine(static, rules.observe(packageName)) { details, rule -> details?.copy(rule = rule) }
    }

    private suspend fun loadStatic(packageName: String): AppDetails? = coroutineScope {
        val meta = packages.meta(packageName) ?: return@coroutineScope null
        val storage = async { resources.storage(packageName) }
        val network = async { resources.networkBytes(meta.uid, clock.nowMs() - HOUR_MS) }
        val boot = async { packages.bootReceiverCount(packageName) }
        val snapshot = async { snapshots.get(packageName) }
        val snap = snapshot.await()
        AppDetails(
            packageName = packageName,
            label = meta.label,
            kind = snap?.kind ?: if (meta.isSystem) AppKind.SYSTEM else AppKind.BACKGROUND,
            versionName = meta.versionName,
            uid = meta.uid,
            targetSdk = meta.targetSdk,
            installedAtMs = meta.installedAtMs,
            updatedAtMs = meta.updatedAtMs,
            lastUsedAtMs = snap?.lastUsedAtMs ?: 0L,
            foregroundTodayMs = snap?.foregroundTodayMs ?: 0L,
            storage = storage.await(),
            networkLastHourBytes = network.await(),
            services = meta.services,
            bootReceivers = boot.await(),
            rule = com.vigilant.core.model.AppRule(packageName),
        )
    }

    override suspend fun usageHistory(packageName: String, days: Int): List<UsageBucket> =
        usage.dailyUsage(packageName, days)

    override fun launchable(excludeSystem: Boolean): Flow<PagingData<InstalledApp>> =
        Pager(DefaultPagingConfig) {
            ListPagingSource { packages.launchableApps().filter { !excludeSystem || !it.isSystem } }
        }.flow

    private companion object { const val HOUR_MS = 3_600_000L }
}
