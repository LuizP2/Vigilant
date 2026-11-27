package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.AppRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rule WHERE package_name = :packageName")
    fun observe(packageName: String): Flow<AppRuleEntity?>

    @Query("SELECT * FROM app_rule WHERE package_name = :packageName")
    suspend fun get(packageName: String): AppRuleEntity?

    @Query("SELECT * FROM app_rule WHERE never_kill = 1 ORDER BY label COLLATE NOCASE")
    fun neverKillPage(): PagingSource<Int, AppRuleEntity>

    @Query("SELECT package_name FROM app_rule WHERE startup_blocked = 1")
    suspend fun startupBlockedPackages(): List<String>

    @Query("SELECT package_name FROM app_rule WHERE restrict_background = 1 AND never_kill = 0")
    suspend fun restrictedPackages(): List<String>

    @Upsert suspend fun upsert(rule: AppRuleEntity)
    @Upsert suspend fun upsertAll(rules: List<AppRuleEntity>)

    @Query("DELETE FROM app_rule WHERE never_kill = 0 AND restrict_background = 0 AND startup_blocked = 0")
    suspend fun pruneEmpty()

    /** Read-modify-write of one rule inside a transaction. */
    @Transaction
    suspend fun update(packageName: String, label: String, transform: (AppRuleEntity) -> AppRuleEntity) {
        val current = get(packageName) ?: AppRuleEntity(packageName, label)
        upsert(transform(current).copy(label = label.ifBlank { current.label }))
        pruneEmpty()
    }

    /** Bulk variant: one SELECT for all packages, one UPSERT batch (no N+1). */
    @Query("SELECT * FROM app_rule WHERE package_name IN (:packageNames)")
    suspend fun getAll(packageNames: List<String>): List<AppRuleEntity>

    @Transaction
    suspend fun updateAll(labels: Map<String, String>, transform: (AppRuleEntity) -> AppRuleEntity) {
        val existing = labels.keys.chunked(MAX_ARGS).flatMap { getAll(it) }.associateBy { it.packageName }
        val updated = labels.map { (pkg, label) -> transform(existing[pkg] ?: AppRuleEntity(pkg, label)) }
        updated.chunked(MAX_ARGS).forEach { upsertAll(it) }
        pruneEmpty()
    }

    companion object { const val MAX_ARGS = 500 }
}
