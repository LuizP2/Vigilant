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

    private companion object { const val DB = "migration-test" }
}
