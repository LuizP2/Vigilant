package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.StartupCounts
import com.vigilant.core.database.entity.StartupEntryEntity
import com.vigilant.core.database.entity.StartupRow
import com.vigilant.core.model.StartupTrigger
import kotlinx.coroutines.flow.Flow

@Dao
interface StartupDao {
    @Query(
        """
        SELECT e.package_name, e.label, e.trigger, e.trigger_summary, e.receiver_count, e.impact,
               COALESCE(r.startup_blocked, 0) AS startup_blocked
        FROM startup_entry e
        LEFT JOIN app_rule r ON r.package_name = e.package_name
        WHERE e.trigger = :trigger
        ORDER BY CASE e.impact WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END, e.label COLLATE NOCASE
        """,
    )
    fun page(trigger: StartupTrigger): PagingSource<Int, StartupRow>

    @Query(
        """
        SELECT COUNT(*) AS total,
               COALESCE(SUM(CASE WHEN COALESCE(r.startup_blocked, 0) = 0 THEN 1 ELSE 0 END), 0) AS enabled,
               COALESCE(SUM(CASE WHEN COALESCE(r.startup_blocked, 0) = 0 AND e.impact = 'HIGH' THEN 1 ELSE 0 END), 0) AS high_enabled
        FROM startup_entry e
        LEFT JOIN app_rule r ON r.package_name = e.package_name
        """,
    )
    fun counts(): Flow<StartupCounts>

    @Query(
        """
        SELECT e.package_name, e.label FROM startup_entry e
        LEFT JOIN app_rule r ON r.package_name = e.package_name
        WHERE e.impact = 'HIGH' AND COALESCE(r.startup_blocked, 0) = 0
        """,
    )
    suspend fun highImpactEnabled(): List<PackageLabel>

    @Upsert suspend fun upsert(items: List<StartupEntryEntity>)

    @Query("DELETE FROM startup_entry WHERE refreshed_at < :refreshedAt")
    suspend fun deleteStale(refreshedAt: Long)

    @Transaction
    suspend fun replaceAll(items: List<StartupEntryEntity>, refreshedAt: Long) {
        items.chunked(AppSnapshotDao.UPSERT_CHUNK).forEach { upsert(it) }
        deleteStale(refreshedAt)
    }
}

data class PackageLabel(
    @androidx.room.ColumnInfo(name = "package_name") val packageName: String,
    val label: String,
)
