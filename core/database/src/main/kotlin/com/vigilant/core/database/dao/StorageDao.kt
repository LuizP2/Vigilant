package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.StorageNodeEntity
import com.vigilant.core.database.entity.StorageScanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StorageDao {
    @Query("SELECT * FROM storage_scan WHERE id = 1")
    fun summary(): Flow<StorageScanEntity?>

    /** Direct children of a folder, heaviest first. Served by (scan_id, parent_path, size_bytes). */
    @Query("SELECT * FROM storage_node WHERE scan_id = :scanId AND parent_path = :parentPath ORDER BY size_bytes DESC, name COLLATE NOCASE")
    fun children(scanId: Long, parentPath: String): PagingSource<Int, StorageNodeEntity>

    /** Files only, heaviest first. Served by (scan_id, is_dir, size_bytes). */
    @Query("SELECT * FROM storage_node WHERE scan_id = :scanId AND is_dir = 0 AND size_bytes >= :minBytes ORDER BY size_bytes DESC")
    fun largestFiles(scanId: Long, minBytes: Long): PagingSource<Int, StorageNodeEntity>

    @Query("SELECT * FROM storage_node WHERE scan_id = :scanId AND path = :path")
    fun node(scanId: Long, path: String): Flow<StorageNodeEntity?>

    /** Blocking on purpose: called from the scanner's IO thread, batch by batch. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBlocking(nodes: List<StorageNodeEntity>)

    @Upsert suspend fun upsertSummary(summary: StorageScanEntity)

    @Query("DELETE FROM storage_node WHERE scan_id != :keepScanId")
    suspend fun deleteOtherScans(keepScanId: Long)

    @Query("DELETE FROM storage_node WHERE scan_id = :scanId")
    suspend fun deleteScan(scanId: Long)

    /** Publishes a finished scan and drops every older one atomically. */
    @Transaction
    suspend fun publish(summary: StorageScanEntity) {
        upsertSummary(summary)
        deleteOtherScans(summary.scanId)
    }
}
