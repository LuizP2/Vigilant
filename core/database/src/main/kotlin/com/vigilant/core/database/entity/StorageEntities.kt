package com.vigilant.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageScanSummary

/** One row per file/folder of a scan. Rows of older scans are dropped when a new scan finishes. */
@Entity(
    tableName = "storage_node",
    primaryKeys = ["scan_id", "path"],
    indices = [Index("scan_id", "parent_path", "size_bytes"), Index("scan_id", "is_dir", "size_bytes")],
)
data class StorageNodeEntity(
    @ColumnInfo(name = "scan_id") val scanId: Long,
    val path: String,
    @ColumnInfo(name = "parent_path") val parentPath: String?,
    val name: String,
    @ColumnInfo(name = "is_dir") val isDirectory: Boolean,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "file_count") val fileCount: Int,
    @ColumnInfo(name = "modified_at") val lastModifiedMs: Long,
) {
    fun toModel() = StorageEntry(path, parentPath, name, isDirectory, sizeBytes, fileCount, lastModifiedMs)

    companion object {
        fun from(scanId: Long, e: StorageEntry) =
            StorageNodeEntity(scanId, e.path, e.parentPath, e.name, e.isDirectory, e.sizeBytes, e.fileCount, e.lastModifiedMs)
    }
}

/** The finished scan currently shown. Single row (id = 1). */
@Entity(tableName = "storage_scan")
data class StorageScanEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "scan_id") val scanId: Long,
    @ColumnInfo(name = "root_path") val rootPath: String,
    @ColumnInfo(name = "total_bytes") val totalBytes: Long,
    @ColumnInfo(name = "file_count") val fileCount: Int,
    @ColumnInfo(name = "dir_count") val directoryCount: Int,
    val skipped: Int,
    @ColumnInfo(name = "scanned_at") val scannedAtMs: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
) {
    fun toModel() = StorageScanSummary(rootPath, totalBytes, fileCount, directoryCount, skipped, scannedAtMs, durationMs)
}
