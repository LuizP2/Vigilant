package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.AppConsumptionRow
import com.vigilant.core.database.entity.AppUsageStatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppUsageStatDao {
    @Query("SELECT * FROM app_usage_stat WHERE hour = :hour AND package_name IN (:packages)")
    suspend fun inHour(hour: Long, packages: List<String>): List<AppUsageStatEntity>

    @Upsert suspend fun upsert(rows: List<AppUsageStatEntity>)

    /** Adds one reading to the hour's running sums: one read and one write for every app at once. */
    @Transaction
    suspend fun add(hour: Long, rows: List<AppUsageStatEntity>) {
        val existing = inHour(hour, rows.map { it.packageName }).associateBy { it.packageName }
        upsert(rows.map { row -> existing[row.packageName]?.plus(row) ?: row })
    }

    /**
     * Ranking over the hours since [sinceHour], highest first, in SQL. [metric]: 0 heat, 1 CPU,
     * 2 average RAM. Apps with nothing to show for the metric are left out.
     */
    @Query(
        """
        SELECT s.package_name, MAX(s.label) AS label,
               SUM(s.minutes) AS minutes, SUM(s.cpu) AS cpu, SUM(s.heat) AS heat,
               SUM(s.memory) AS memory, SUM(s.memory_minutes) AS memory_minutes,
               COALESCE(r.restrict_background, 0) AS restrict_background,
               COALESCE(r.never_kill, 0) AS never_kill,
               CASE :metric
                   WHEN 0 THEN SUM(s.heat)
                   WHEN 1 THEN SUM(s.cpu)
                   ELSE COALESCE(SUM(s.memory) / NULLIF(SUM(s.memory_minutes), 0), 0)
               END AS score
        FROM app_usage_stat s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE s.hour >= :sinceHour
        GROUP BY s.package_name
        HAVING score > 0
        ORDER BY score DESC, label COLLATE NOCASE
        """,
    )
    fun ranking(metric: Int, sinceHour: Long): PagingSource<Int, AppConsumptionRow>

    @Query("SELECT COALESCE(SUM(heat), 0) FROM app_usage_stat WHERE hour >= :sinceHour")
    fun heatTotal(sinceHour: Long): Flow<Double>

    @Query("DELETE FROM app_usage_stat WHERE hour < :beforeHour")
    suspend fun deleteBefore(beforeHour: Long): Int
}
