package com.vigilant.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.vigilant.core.database.dao.AppRuleDao
import com.vigilant.core.database.dao.AppSnapshotDao
import com.vigilant.core.database.dao.MetricSampleDao
import com.vigilant.core.database.dao.StartupDao
import com.vigilant.core.database.entity.AppRuleEntity
import com.vigilant.core.database.entity.AppSnapshotEntity
import com.vigilant.core.database.entity.MetricSampleEntity
import com.vigilant.core.database.entity.StartupEntryEntity
import com.vigilant.core.database.entity.PresetEntity
import com.vigilant.core.database.entity.PresetKeepAppEntity
import com.vigilant.core.database.dao.PresetDao
import com.vigilant.core.database.dao.StorageDao
import com.vigilant.core.database.entity.StorageNodeEntity
import com.vigilant.core.database.entity.StorageScanEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        AppSnapshotEntity::class, AppRuleEntity::class, StartupEntryEntity::class, MetricSampleEntity::class,
        PresetEntity::class, PresetKeepAppEntity::class,
        StorageNodeEntity::class, StorageScanEntity::class,
        com.vigilant.core.database.entity.PresetTriggerAppEntity::class,
        com.vigilant.core.database.entity.AppUsageStatEntity::class,
    ],
    version = 8,
    exportSchema = true,
)
abstract class VigilantDatabase : RoomDatabase() {
    abstract fun appSnapshotDao(): AppSnapshotDao
    abstract fun appRuleDao(): AppRuleDao
    abstract fun startupDao(): StartupDao
    abstract fun metricSampleDao(): MetricSampleDao
    abstract fun presetDao(): PresetDao
    abstract fun storageDao(): StorageDao
    abstract fun appUsageStatDao(): com.vigilant.core.database.dao.AppUsageStatDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): VigilantDatabase =
        Room.databaseBuilder(context, VigilantDatabase::class.java, "vigilant.db")
            .addMigrations(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4, Migrations.MIGRATION_4_5, Migrations.MIGRATION_5_6, Migrations.MIGRATION_6_7, Migrations.MIGRATION_7_8)
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()

    @Provides fun appSnapshotDao(db: VigilantDatabase) = db.appSnapshotDao()
    @Provides fun appRuleDao(db: VigilantDatabase) = db.appRuleDao()
    @Provides fun startupDao(db: VigilantDatabase) = db.startupDao()
    @Provides fun metricSampleDao(db: VigilantDatabase) = db.metricSampleDao()
    @Provides fun presetDao(db: VigilantDatabase) = db.presetDao()
    @Provides fun storageDao(db: VigilantDatabase) = db.storageDao()
    @Provides fun appUsageStatDao(db: VigilantDatabase) = db.appUsageStatDao()
}
