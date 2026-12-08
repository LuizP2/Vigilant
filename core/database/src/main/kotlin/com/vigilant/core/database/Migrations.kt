package com.vigilant.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** SQL copied from the exported schema (schemas/…/2.json) so Room's validation matches exactly. */
object Migrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_1_2_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_7_8_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_6_7_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_5_6_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_4_5_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_3_4_SQL.forEach(db::execSQL)
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            MIGRATION_2_3_SQL.forEach(db::execSQL)
        }
    }
}
internal val MIGRATION_1_2_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS `preset` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `built_in` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL, `clean_background` INTEGER NOT NULL, `idle_minutes` INTEGER NOT NULL, `profile` TEXT, `background_limit` TEXT, `floating_monitor` INTEGER, `do_not_disturb` INTEGER, `launch_target` TEXT, `launch_label` TEXT)",
    "CREATE INDEX IF NOT EXISTS `index_preset_sort_order` ON `preset` (`sort_order`)",
    "CREATE TABLE IF NOT EXISTS `preset_keep_app` (`preset_id` INTEGER NOT NULL, `package_name` TEXT NOT NULL, `label` TEXT NOT NULL, PRIMARY KEY(`preset_id`, `package_name`), FOREIGN KEY(`preset_id`) REFERENCES `preset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_preset_keep_app_preset_id` ON `preset_keep_app` (`preset_id`)",
)

internal val MIGRATION_2_3_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS `storage_node` (`scan_id` INTEGER NOT NULL, `path` TEXT NOT NULL, `parent_path` TEXT, `name` TEXT NOT NULL, `is_dir` INTEGER NOT NULL, `size_bytes` INTEGER NOT NULL, `file_count` INTEGER NOT NULL, `modified_at` INTEGER NOT NULL, PRIMARY KEY(`scan_id`, `path`))",
    "CREATE INDEX IF NOT EXISTS `index_storage_node_scan_id_parent_path_size_bytes` ON `storage_node` (`scan_id`, `parent_path`, `size_bytes`)",
    "CREATE INDEX IF NOT EXISTS `index_storage_node_scan_id_is_dir_size_bytes` ON `storage_node` (`scan_id`, `is_dir`, `size_bytes`)",
    "CREATE TABLE IF NOT EXISTS `storage_scan` (`id` INTEGER NOT NULL, `scan_id` INTEGER NOT NULL, `root_path` TEXT NOT NULL, `total_bytes` INTEGER NOT NULL, `file_count` INTEGER NOT NULL, `dir_count` INTEGER NOT NULL, `skipped` INTEGER NOT NULL, `scanned_at` INTEGER NOT NULL, `duration_ms` INTEGER NOT NULL, PRIMARY KEY(`id`))",
)

internal val MIGRATION_3_4_SQL = listOf(
    "ALTER TABLE `app_snapshot` ADD COLUMN `cpu_percent` REAL",
    "ALTER TABLE `app_snapshot` ADD COLUMN `memory_bytes` INTEGER",
)

internal val MIGRATION_4_5_SQL = listOf(
    "ALTER TABLE `preset` ADD COLUMN `pause_sync` INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE `preset` ADD COLUMN `animation_scale` REAL",
    "CREATE TABLE IF NOT EXISTS `preset_trigger_app` (`package_name` TEXT NOT NULL, `preset_id` INTEGER NOT NULL, `label` TEXT NOT NULL, PRIMARY KEY(`package_name`), FOREIGN KEY(`preset_id`) REFERENCES `preset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_preset_trigger_app_preset_id` ON `preset_trigger_app` (`preset_id`)",
)

internal val MIGRATION_5_6_SQL = listOf(
    "ALTER TABLE `preset` ADD COLUMN `battery_saver` INTEGER NOT NULL DEFAULT 0",
    // The built-in battery mode now turns on the phone's own saver too; user presets stay as they were.
    "UPDATE `preset` SET `battery_saver` = 1 WHERE `built_in` = 1 AND `icon` = 'BATTERY'",
)

internal val MIGRATION_6_7_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS `app_usage_stat` (`package_name` TEXT NOT NULL, `hour` INTEGER NOT NULL, `label` TEXT NOT NULL, `minutes` REAL NOT NULL, `cpu` REAL NOT NULL, `heat` REAL NOT NULL, `memory` REAL NOT NULL, `memory_minutes` REAL NOT NULL, PRIMARY KEY(`package_name`, `hour`))",
    "CREATE INDEX IF NOT EXISTS `index_app_usage_stat_hour` ON `app_usage_stat` (`hour`)",
)

internal val MIGRATION_7_8_SQL = listOf("self_cpu_ms", "self_rss_bytes", "self_shell_count", "self_shell_ms")
    .map { "ALTER TABLE `metric_sample` ADD COLUMN `$it` INTEGER" }
