package com.vigilant.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** v1 → v2 keeps existing rules and produces exactly the schema Room expects. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), VigilantDatabase::class.java)

    @Test fun migrate1To2() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO app_rule (package_name, label, never_kill, restrict_background, startup_blocked) VALUES ('com.whatsapp', 'WhatsApp', 1, 0, 0)")
        }
        helper.runMigrationsAndValidate(DB, 2, true, Migrations.MIGRATION_1_2).use { db ->
            db.query("SELECT label FROM app_rule").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("WhatsApp")
            }
            db.query("SELECT COUNT(*) FROM preset").use { c -> c.moveToFirst(); assertThat(c.getInt(0)).isEqualTo(0) }
        }
    }

    @Test fun migrate2To3KeepsPresetsAndAddsTheStorageIndex() {
        helper.createDatabase(DB, 2).use { db ->
            db.execSQL("INSERT INTO preset (id, name, icon, built_in, sort_order, clean_background, idle_minutes) VALUES (1, 'Jogo', 'GAME', 1, 0, 1, 0)")
        }
        helper.runMigrationsAndValidate(DB, 3, true, Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3).use { db ->
            db.query("SELECT name FROM preset").use { c -> c.moveToFirst(); assertThat(c.getString(0)).isEqualTo("Jogo") }
            db.query("SELECT COUNT(*) FROM storage_node").use { c -> c.moveToFirst(); assertThat(c.getInt(0)).isEqualTo(0) }
        }
    }

    @Test fun migrate3To4AddsPerAppCpuAndMemory() {
        helper.createDatabase(DB, 3).use { db ->
            db.execSQL("INSERT INTO app_snapshot (package_name, label, kind, last_used_at, foreground_today_ms, declared_services, refreshed_at) VALUES ('com.a', 'A', 'BACKGROUND', 1, 2, 0, 3)")
        }
        helper.runMigrationsAndValidate(DB, 4, true, Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4).use { db ->
            db.query("SELECT label, cpu_percent, memory_bytes FROM app_snapshot").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0)).isEqualTo("A")
                assertThat(c.isNull(1)).isTrue()
                assertThat(c.isNull(2)).isTrue()
            }
        }
    }

    @Test fun migrate4To5AddsAppTriggersAndBoosters() {
        helper.createDatabase(DB, 4).use { db ->
            db.execSQL("INSERT INTO preset (id, name, icon, built_in, sort_order, clean_background, idle_minutes) VALUES (1, 'Jogo', 'GAME', 1, 0, 1, 0)")
        }
        helper.runMigrationsAndValidate(DB, 5, true, Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4, Migrations.MIGRATION_4_5).use { db ->
            db.query("SELECT name, pause_sync, animation_scale FROM preset").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0)).isEqualTo("Jogo")
                assertThat(c.getInt(1)).isEqualTo(0)
                assertThat(c.isNull(2)).isTrue()
            }
            db.query("SELECT COUNT(*) FROM preset_trigger_app").use { c -> c.moveToFirst(); assertThat(c.getInt(0)).isEqualTo(0) }
        }
    }

    private companion object { const val DB = "migration-test" }

    @Test fun migrate5To6AddsBatterySaverBoosterOnForTheBuiltInBatteryMode() {
        helper.createDatabase(DB, 5).use { db ->
            db.execSQL("INSERT INTO preset (id, name, icon, built_in, sort_order, clean_background, idle_minutes, pause_sync) VALUES (1, 'Jogo', 'GAME', 1, 0, 1, 0, 0)")
            db.execSQL("INSERT INTO preset (id, name, icon, built_in, sort_order, clean_background, idle_minutes, pause_sync) VALUES (2, 'Bateria', 'BATTERY', 1, 3, 1, 10, 0)")
            db.execSQL("INSERT INTO preset (id, name, icon, built_in, sort_order, clean_background, idle_minutes, pause_sync) VALUES (3, 'Minha bateria', 'BATTERY', 0, 4, 1, 10, 0)")
        }
        helper.runMigrationsAndValidate(DB, 6, true, Migrations.MIGRATION_5_6).use { db ->
            db.query("SELECT name, battery_saver FROM preset ORDER BY id").use { c ->
                val rows = buildList { while (c.moveToNext()) add(c.getString(0) to c.getInt(1)) }
                // Only the built-in mode gets it; the user's own presets stay as they were.
                assertThat(rows).containsExactly("Jogo" to 0, "Bateria" to 1, "Minha bateria" to 0).inOrder()
            }
        }
    }

    @Test fun migrate6To7AddsTheHourlyAppConsumptionTable() {
        helper.createDatabase(DB, 6).close()
        helper.runMigrationsAndValidate(DB, 7, true, Migrations.MIGRATION_6_7).use { db ->
            db.execSQL("INSERT INTO app_usage_stat (package_name, hour, label, minutes, cpu, heat, memory, memory_minutes) VALUES ('com.a.b', 10, 'AB', 30, 900, 90, 0, 0)")
            db.query("SELECT label, cpu FROM app_usage_stat").use { c ->
                c.moveToFirst()
                assertThat(c.getString(0) to c.getFloat(1)).isEqualTo("AB" to 900f)
            }
        }
    }

    @Test fun migrate7To8KeepsTheHistoryAndAddsVigilantsOwnReadings() {
        helper.createDatabase(DB, 7).use { db ->
            db.execSQL("INSERT INTO metric_sample (timestamp, cpu_percent, memory_used, temperature_c, battery_percent) VALUES (1000, 20.0, 0.5, 36.0, 80)")
        }
        helper.runMigrationsAndValidate(DB, 8, true, Migrations.MIGRATION_7_8).use { db ->
            db.query("SELECT timestamp, self_cpu_ms, self_rss_bytes FROM metric_sample").use { c ->
                c.moveToFirst()
                assertThat(c.getLong(0)).isEqualTo(1000L)
                // Old rows have no self reading.
                assertThat(c.isNull(1)).isTrue()
                assertThat(c.isNull(2)).isTrue()
            }
        }
    }
}
