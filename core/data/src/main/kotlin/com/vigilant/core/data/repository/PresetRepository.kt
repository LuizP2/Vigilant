package com.vigilant.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import com.vigilant.core.data.paging.DefaultPagingConfig
import com.vigilant.core.database.dao.PresetDao
import com.vigilant.core.database.entity.PresetEntity
import com.vigilant.core.datastore.ActiveModeDataSource
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.DefaultPresets
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.Preset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface PresetRepository {
    fun paged(): Flow<PagingData<Preset>>
    /** Small bounded list (launcher shortcuts). */
    fun shortcuts(limit: Int = 4): Flow<List<Preset>>
    /** Preset + its keep list: two queries total, regardless of list size. */
    suspend fun get(id: Long): Preset?
    suspend fun save(preset: Preset): Long
    suspend fun delete(id: Long)
    suspend fun ensureDefaults()

    /** True when any preset has trigger apps (the monitor must watch the foreground app). */
    val hasAppTriggers: Flow<Boolean>
    /** The preset an app turns on, if any. */
    suspend fun presetForApp(packageName: String): Preset?

    val active: Flow<ActiveMode?>
    suspend fun activeMode(): ActiveMode?
    suspend fun setActive(mode: ActiveMode?)
}

@Singleton
internal class DefaultPresetRepository @Inject constructor(
    private val dao: PresetDao,
    private val activeMode: ActiveModeDataSource,
) : PresetRepository {

    override fun paged(): Flow<PagingData<Preset>> =
        Pager(DefaultPagingConfig) { dao.page() }.flow.map { page -> page.map { it.toModel() } }

    override fun shortcuts(limit: Int): Flow<List<Preset>> = dao.first(limit).map { rows -> rows.map { it.toModel() } }

    override suspend fun get(id: Long): Preset? {
        val row = dao.get(id) ?: return null
        val keep = dao.keepApps(id).map { InstalledApp(it.packageName, it.label, isSystem = false) }
        val triggers = dao.triggerApps(id).map { InstalledApp(it.packageName, it.label, isSystem = false) }
        return row.toModel(keep, triggers)
    }

    override suspend fun save(preset: Preset): Long =
        dao.save(
            PresetEntity.from(preset, sortOrder = 0),
            keep = preset.keepApps.map { it.packageName to it.label },
            triggers = preset.triggerApps.map { it.packageName to it.label },
        )

    override suspend fun delete(id: Long) {
        dao.delete(id)
        if (activeMode.current()?.presetId == id) activeMode.set(null)
    }

    override suspend fun ensureDefaults() =
        dao.seedIfEmpty(DefaultPresets.All.mapIndexed { i, p -> PresetEntity.from(p, sortOrder = i) })

    override val hasAppTriggers: Flow<Boolean> = dao.hasTriggers()
    override suspend fun presetForApp(packageName: String): Preset? = dao.presetIdForApp(packageName)?.let { get(it) }

    override val active: Flow<ActiveMode?> = activeMode.active
    override suspend fun activeMode(): ActiveMode? = activeMode.current()
    override suspend fun setActive(mode: ActiveMode?) = activeMode.set(mode)
}
