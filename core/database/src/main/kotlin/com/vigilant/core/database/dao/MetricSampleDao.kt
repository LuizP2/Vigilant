package com.vigilant.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.vigilant.core.database.entity.MetricSampleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MetricSampleDao {
    @Insert suspend fun insert(sample: MetricSampleEntity)

    /** Time-windowed and hard-capped: charts never pull the whole table. */
    @Query("SELECT * FROM metric_sample WHERE timestamp >= :sinceMs ORDER BY timestamp ASC LIMIT :limit")
    fun since(sinceMs: Long, limit: Int): Flow<List<MetricSampleEntity>>

    @Query("SELECT * FROM metric_sample WHERE timestamp >= :sinceMs ORDER BY timestamp ASC LIMIT :limit")
    suspend fun sinceOnce(sinceMs: Long, limit: Int): List<MetricSampleEntity>

    @Query("DELETE FROM metric_sample WHERE timestamp < :beforeMs")
    suspend fun deleteOlderThan(beforeMs: Long): Int
}
