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

internal val MIGRATION_2_3_SQL = listOf<String>()
