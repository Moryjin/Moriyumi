package com.moryjin.moriyumi.core.database

import androidx.room.Entity
import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * Automated contract test guarding against Room onValidateSchema() crashes on app upgrades:
 * 1. Forbids CREATE INDEX in migrations when @Entity(indices) does not declare those indices.
 * 2. Verifies every column added to NoteEntity since v1 exists in MIGRATION_2_3..MIGRATION_5_6.
 * 3. Verifies every field on InkNotebookEntity, FlashcardEntity, and CustomPlanetEntity
 *    exists in MIGRATION_5_6 CREATE TABLE DDL.
 */
class MoriyumiMigrationContractTest {

    private fun recordMigrationSql(vararg migrations: androidx.room.migration.Migration): List<String> {
        val statements = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                statements += args[0] as String
            }
            when (method.returnType) {
                java.lang.Boolean.TYPE -> false
                java.lang.Integer.TYPE -> 0
                java.lang.Long.TYPE -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase
        migrations.forEach { it.migrate(db) }
        return statements
    }

    @Test
    fun migrationsNeverCreateUndeclaredIndicesThatCrashRoomValidation() {
        val entityAnn = NoteEntity::class.java.getAnnotation(Entity::class.java)
        val declaredIndexCount = entityAnn?.indices?.size ?: 0
        val sql = recordMigrationSql(
            MoriyumiDatabase.MIGRATION_1_2,
            MoriyumiDatabase.MIGRATION_2_3,
            MoriyumiDatabase.MIGRATION_3_4,
            MoriyumiDatabase.MIGRATION_4_5,
            MoriyumiDatabase.MIGRATION_5_6,
        )
        if (declaredIndexCount == 0) {
            val badCreateIndex = sql.filter { it.trim().uppercase().startsWith("CREATE INDEX") || it.trim().uppercase().startsWith("CREATE UNIQUE INDEX") }
            assertTrue(
                "Migrations must NOT execute CREATE INDEX when @Entity declares no indices! Found: $badCreateIndex",
                badCreateIndex.isEmpty(),
            )
        }
        val joined = sql.joinToString("\n")
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_calendar"))
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_planet"))
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_country"))
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_active_sort"))
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_folder"))
        assertTrue(joined.contains("DROP INDEX IF EXISTS idx_notes_tree"))
    }

    @Test
    fun migration5To6CoversEveryNewNoteColumnAndEveryV7TableField() {
        val sqlAll = recordMigrationSql(
            MoriyumiDatabase.MIGRATION_2_3,
            MoriyumiDatabase.MIGRATION_3_4,
            MoriyumiDatabase.MIGRATION_4_5,
            MoriyumiDatabase.MIGRATION_5_6,
        ).joinToString("\n")

        val v1NoteColumns = setOf(
            "id", "title", "content", "folderId", "tagIdsJson",
            "isFavorite", "isPinned", "isTrashed", "trashedAtMs",
            "timeSpentSec", "attachmentsJson", "createdAtMs", "updatedAtMs",
        )
        val currentNoteFields = NoteEntity::class.java.declaredFields
            .map { it.name }
            .filterNot { it.startsWith("$") || it == "Companion" }
            .toSet()

        (currentNoteFields - v1NoteColumns).forEach { col ->
            assertTrue(
                "Missing ALTER TABLE notes ADD COLUMN $col in migrations!",
                sqlAll.contains("ADD COLUMN $col "),
            )
        }

        val sql56 = recordMigrationSql(MoriyumiDatabase.MIGRATION_5_6).joinToString("\n")
        listOf(
            InkNotebookEntity::class.java to "ink_notebooks",
            FlashcardEntity::class.java to "flashcards",
            CustomPlanetEntity::class.java to "custom_planets",
        ).forEach { (clazz, tableName) ->
            assertTrue("Missing CREATE TABLE for $tableName", sql56.contains("CREATE TABLE IF NOT EXISTS $tableName"))
            val fields = clazz.declaredFields.map { it.name }.filterNot { it.startsWith("$") || it == "Companion" }
            assertFalse("Entity $tableName should have fields", fields.isEmpty())
            fields.forEach { field ->
                assertTrue("Missing column '$field' in CREATE TABLE $tableName DDL", sql56.contains("$field "))
            }
        }
    }
}
