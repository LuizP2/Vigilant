package com.vigilant.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.vigilant.core.database.entity.PresetEntity
import com.vigilant.core.database.entity.PresetKeepAppEntity
import com.vigilant.core.database.entity.PresetRow

@Dao
interface PresetDao {
    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               COUNT(k.package_name) AS keep_count
        FROM preset p
        LEFT JOIN preset_keep_app k ON k.preset_id = p.id
        GROUP BY p.id
        ORDER BY p.sort_order, p.id
        """,
    )
    fun page(): PagingSource<Int, PresetRow>

    /** Bounded list for launcher shortcuts. */
    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               0 AS keep_count
        FROM preset p ORDER BY p.sort_order, p.id LIMIT :limit
        """,
    )
    fun first(limit: Int): kotlinx.coroutines.flow.Flow<List<PresetRow>>

    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               0 AS keep_count
        FROM preset p WHERE p.id = :id
        """,
    )
    suspend fun get(id: Long): PresetRow?

    @Query("SELECT * FROM preset_keep_app WHERE preset_id = :presetId ORDER BY label COLLATE NOCASE")
    suspend fun keepApps(presetId: Long): List<PresetKeepAppEntity>

    @Query("SELECT COUNT(*) FROM preset")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM preset")
    suspend fun nextSortOrder(): Int

    @Query("SELECT sort_order FROM preset WHERE id = :id")
    suspend fun sortOrderOf(id: Long): Int?

    @Upsert suspend fun upsert(preset: PresetEntity): Long
    @Insert suspend fun insertAll(presets: List<PresetEntity>): List<Long>
    @Insert suspend fun insertKeep(apps: List<PresetKeepAppEntity>)

    @Query("DELETE FROM preset_keep_app WHERE preset_id = :presetId")
    suspend fun clearKeep(presetId: Long)

    @Query("DELETE FROM preset WHERE id = :id")
    suspend fun delete(id: Long)

    /** Saves the preset and replaces its keep list atomically. Returns the preset id. */
    @Transaction
    suspend fun save(preset: PresetEntity, keep: List<Pair<String, String>>): Long {
        val sort = if (preset.id == 0L) nextSortOrder() else sortOrderOf(preset.id) ?: nextSortOrder()
        val result = upsert(preset.copy(sortOrder = sort))
        val id = if (preset.id == 0L) result else preset.id
        clearKeep(id)
        if (keep.isNotEmpty()) insertKeep(keep.map { (pkg, label) -> PresetKeepAppEntity(id, pkg, label) })
        return id
    }

    @Transaction
    suspend fun seedIfEmpty(presets: List<PresetEntity>) {
        if (count() == 0) insertAll(presets)
    }
}
