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
    /** Counts come from indexed correlated subqueries: one SQL statement per page, no N+1. */
    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               p.pause_sync, p.animation_scale, p.battery_saver,
               (SELECT COUNT(*) FROM preset_keep_app k WHERE k.preset_id = p.id) AS keep_count,
               (SELECT COUNT(*) FROM preset_trigger_app t WHERE t.preset_id = p.id) AS trigger_count
        FROM preset p
        ORDER BY p.sort_order, p.id
        """,
    )
    fun page(): PagingSource<Int, PresetRow>

    /** Bounded list for launcher shortcuts. */
    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               p.pause_sync, p.animation_scale, p.battery_saver,
               0 AS keep_count, 0 AS trigger_count
        FROM preset p ORDER BY p.sort_order, p.id LIMIT :limit
        """,
    )
    fun first(limit: Int): kotlinx.coroutines.flow.Flow<List<PresetRow>>

    @Query(
        """
        SELECT p.id, p.name, p.icon, p.built_in, p.clean_background, p.idle_minutes, p.profile,
               p.background_limit, p.floating_monitor, p.do_not_disturb, p.launch_target, p.launch_label,
               p.pause_sync, p.animation_scale, p.battery_saver,
               0 AS keep_count, 0 AS trigger_count
        FROM preset p WHERE p.id = :id
        """,
    )
    suspend fun get(id: Long): PresetRow?

    @Query("SELECT * FROM preset_keep_app WHERE preset_id = :presetId ORDER BY label COLLATE NOCASE")
    suspend fun keepApps(presetId: Long): List<PresetKeepAppEntity>

    @Query("SELECT * FROM preset_trigger_app WHERE preset_id = :presetId ORDER BY label COLLATE NOCASE")
    suspend fun triggerApps(presetId: Long): List<com.vigilant.core.database.entity.PresetTriggerAppEntity>

    @Query("SELECT preset_id FROM preset_trigger_app WHERE package_name = :packageName")
    suspend fun presetIdForApp(packageName: String): Long?

    @Query("SELECT EXISTS(SELECT 1 FROM preset_trigger_app)")
    fun hasTriggers(): kotlinx.coroutines.flow.Flow<Boolean>

    @Query("DELETE FROM preset_trigger_app WHERE preset_id = :presetId")
    suspend fun clearTriggers(presetId: Long)

    /** REPLACE on the package primary key: adding an app here moves it from any other preset. */
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertTriggers(apps: List<com.vigilant.core.database.entity.PresetTriggerAppEntity>)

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
    suspend fun save(
        preset: PresetEntity,
        keep: List<Pair<String, String>>,
        triggers: List<Pair<String, String>> = emptyList(),
    ): Long {
        val sort = if (preset.id == 0L) nextSortOrder() else sortOrderOf(preset.id) ?: nextSortOrder()
        val result = upsert(preset.copy(sortOrder = sort))
        val id = if (preset.id == 0L) result else preset.id
        clearKeep(id)
        if (keep.isNotEmpty()) insertKeep(keep.map { (pkg, label) -> PresetKeepAppEntity(id, pkg, label) })
        clearTriggers(id)
        if (triggers.isNotEmpty()) insertTriggers(triggers.map { (pkg, label) -> com.vigilant.core.database.entity.PresetTriggerAppEntity(pkg, id, label) })
        return id
    }

    @Transaction
    suspend fun seedIfEmpty(presets: List<PresetEntity>) {
        if (count() == 0) insertAll(presets)
    }
}
