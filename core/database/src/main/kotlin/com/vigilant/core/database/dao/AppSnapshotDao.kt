package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.AppProcessRow
import com.vigilant.core.database.entity.AppSnapshotEntity
import com.vigilant.core.database.entity.ProcessCounts
import com.vigilant.core.model.AppKind
import kotlinx.coroutines.flow.Flow

@Dao
interface AppSnapshotDao {

    /**
     * Paged, filtered, sorted and joined in SQL.
     * [kind] null = all kinds. [sort]: 0 recent, 1 usage today, 2 CPU, 3 memory (missing readings last).
     * The app in use is pinned on top for the time-based sorts only.
     */
    @Query(
        """
        SELECT s.package_name, s.label, s.kind, s.last_used_at, s.foreground_today_ms, s.declared_services,
               s.cpu_percent, s.memory_bytes,
               COALESCE(r.never_kill, 0) AS never_kill,
               COALESCE(r.restrict_background, 0) AS restrict_background,
               COALESCE(r.startup_blocked, 0) AS startup_blocked
        FROM app_snapshot s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE :kind IS NULL OR s.kind = :kind
        ORDER BY
            CASE WHEN :sort < 2 AND s.kind = 'FOREGROUND' THEN 0 ELSE 1 END,
            CASE :sort
                WHEN 1 THEN s.foreground_today_ms
                WHEN 2 THEN COALESCE(s.cpu_percent, -1)
                WHEN 3 THEN COALESCE(s.memory_bytes, -1)
                ELSE s.last_used_at
            END DESC,
            s.label COLLATE NOCASE
        """,
    )
    fun page(kind: AppKind?, sort: Int): PagingSource<Int, AppProcessRow>

    @Query(
        """
        SELECT COUNT(*) AS total,
               COALESCE(SUM(CASE WHEN kind = 'BACKGROUND' THEN 1 ELSE 0 END), 0) AS background
        FROM app_snapshot
        """,
    )
    fun counts(): Flow<ProcessCounts>

    @Query("SELECT * FROM app_snapshot WHERE package_name = :packageName")
    suspend fun get(packageName: String): AppSnapshotEntity?

    /** Background apps ordered oldest-first, for the cached-process limit. Bounded by [limit]. */
    @Query(
        """
        SELECT s.package_name FROM app_snapshot s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE s.kind = 'BACKGROUND' AND COALESCE(r.never_kill, 0) = 0
        ORDER BY s.last_used_at DESC
        LIMIT -1 OFFSET :keep
        """,
    )
    suspend fun killableBackgroundBeyond(keep: Int): List<String>

    @Query(
        """
        SELECT s.package_name FROM app_snapshot s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE s.kind = 'BACKGROUND' AND COALESCE(r.never_kill, 0) = 0
        """,
    )
    suspend fun killableBackground(): List<String>

    /** Non-system, unprotected background apps idle since before [idleBeforeMs], minus [exclude]. */
    @Query(
        """
        SELECT s.package_name FROM app_snapshot s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE s.kind = 'BACKGROUND' AND COALESCE(r.never_kill, 0) = 0
          AND s.last_used_at < :idleBeforeMs AND s.package_name NOT IN (:exclude)
        """,
    )
    suspend fun idleBackground(idleBeforeMs: Long, exclude: List<String>): List<String>

    @Query(
        """
        SELECT COUNT(*) FROM app_snapshot s
        LEFT JOIN app_rule r ON r.package_name = s.package_name
        WHERE s.kind = 'BACKGROUND' AND COALESCE(r.never_kill, 0) = 0 AND s.last_used_at < :idleBeforeMs
        """,
    )
    fun countIdleBackground(idleBeforeMs: Long): Flow<Int>

    /** Last per-app readings, kept across light refreshes (which skip the costly dumpsys). */
    @Query("SELECT package_name, cpu_percent, memory_bytes FROM app_snapshot WHERE cpu_percent IS NOT NULL OR memory_bytes IS NOT NULL")
    suspend fun lastStats(): List<com.vigilant.core.database.entity.AppStatRow>

    @Upsert suspend fun upsert(items: List<AppSnapshotEntity>)

    @Query("DELETE FROM app_snapshot WHERE refreshed_at < :refreshedAt")
    suspend fun deleteStale(refreshedAt: Long)

    @Query("DELETE FROM app_snapshot WHERE package_name = :packageName")
    suspend fun delete(packageName: String)

    /** Atomic swap: readers never see a half-written list. */
    @Transaction
    suspend fun replaceAll(items: List<AppSnapshotEntity>, refreshedAt: Long) {
        items.chunked(UPSERT_CHUNK).forEach { upsert(it) }
        deleteStale(refreshedAt)
    }

    companion object { const val UPSERT_CHUNK = 200 }
}
