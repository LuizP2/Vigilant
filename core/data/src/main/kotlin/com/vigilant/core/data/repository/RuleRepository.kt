package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.AppRuleDao
import com.vigilant.core.database.entity.toModel
import com.vigilant.core.model.AppRule
import com.vigilant.core.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface RuleRepository {
    fun observe(packageName: String): Flow<AppRule>
    fun neverKill(): Flow<PagingData<InstalledApp>>
    suspend fun setNeverKill(packageName: String, label: String, value: Boolean)
    suspend fun setRestricted(packageName: String, label: String, value: Boolean)
    suspend fun setStartupBlocked(packageName: String, label: String, value: Boolean)
    suspend fun blockStartup(apps: Map<String, String>)
    suspend fun startupBlocked(): List<String>
    suspend fun restricted(): List<String>
}

@Singleton
internal class DefaultRuleRepository @Inject constructor(
    private val dao: AppRuleDao,
) : RuleRepository {
    override fun observe(packageName: String): Flow<AppRule> =
        dao.observe(packageName).map { it?.toModel() ?: AppRule(packageName) }

    override fun neverKill(): Flow<PagingData<InstalledApp>> =
        Pager(DefaultPagingConfig) { dao.neverKillPage() }.flow
            .map { page -> page.map { InstalledApp(it.packageName, it.label, isSystem = false) } }

    override suspend fun setNeverKill(packageName: String, label: String, value: Boolean) =
        dao.update(packageName, label) { it.copy(neverKill = value) }

    override suspend fun setRestricted(packageName: String, label: String, value: Boolean) =
        dao.update(packageName, label) { it.copy(restrictBackground = value) }

    override suspend fun setStartupBlocked(packageName: String, label: String, value: Boolean) =
        dao.update(packageName, label) { it.copy(startupBlocked = value) }

    override suspend fun blockStartup(apps: Map<String, String>) =
        dao.updateAll(apps) { it.copy(startupBlocked = true) }

    override suspend fun startupBlocked(): List<String> = dao.startupBlockedPackages()
    override suspend fun restricted(): List<String> = dao.restrictedPackages()
}
