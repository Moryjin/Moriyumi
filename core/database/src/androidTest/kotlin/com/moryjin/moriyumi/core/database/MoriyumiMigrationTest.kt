package com.moryjin.moriyumi.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MoriyumiMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MoriyumiDatabase::class.java,
    )

    @Test
    fun migrate1To6PreservesUserDataAndPassesRealRoomSchemaValidation() {
        val dbName = "moriyumi_migration_1_to_6_test.db"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        // Create authentic v1 SQLite database matching commit c123d1d
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 1
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS notes (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    content TEXT NOT NULL,
                    folderId TEXT,
                    tagIdsJson TEXT NOT NULL,
                    isFavorite INTEGER NOT NULL,
                    isPinned INTEGER NOT NULL,
                    isTrashed INTEGER NOT NULL,
                    trashedAtMs INTEGER,
                    timeSpentSec INTEGER NOT NULL,
                    attachmentsJson TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    updatedAtMs INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS folders (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    colorHex TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tags (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    colorHex TEXT NOT NULL
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS chat_messages (
                    id TEXT NOT NULL PRIMARY KEY,
                    role TEXT NOT NULL,
                    content TEXT NOT NULL,
                    providerLabel TEXT NOT NULL,
                    timestampMs INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                """
                INSERT INTO notes (
                    id, title, content, folderId, tagIdsJson,
                    isFavorite, isPinned, isTrashed, trashedAtMs,
                    timeSpentSec, attachmentsJson, createdAtMs, updatedAtMs
                ) VALUES (
                    'note-v1-1', 'ملاحظة قديمة', 'محتوى يجب أن يبقى بعد الترقية', NULL, '[]',
                    1, 1, 0, NULL,
                    120, '[]', 1700000000000, 1700000001000
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                "INSERT INTO folders (id, name, colorHex, createdAtMs) VALUES ('f1', 'أفكار', '#A78BFA', 1700000000000)",
            )
            sqlite.execSQL(
                "INSERT INTO tags (id, name, colorHex) VALUES ('t1', 'رواية', '#D9D7E2')",
            )
        }

        // Run real Room migrations 1 -> 6 and validate against exported 6.json schema
        helper.runMigrationsAndValidate(
            dbName,
            6,
            true,
            MoriyumiDatabase.MIGRATION_1_2,
            MoriyumiDatabase.MIGRATION_2_3,
            MoriyumiDatabase.MIGRATION_3_4,
            MoriyumiDatabase.MIGRATION_4_5,
            MoriyumiDatabase.MIGRATION_5_6,
        ).close()

        // Also open through real RoomDatabase to verify full runtime open & query integrity
        val migratedDb = Room.databaseBuilder(context, MoriyumiDatabase::class.java, dbName)
            .addMigrations(
                MoriyumiDatabase.MIGRATION_1_2,
                MoriyumiDatabase.MIGRATION_2_3,
                MoriyumiDatabase.MIGRATION_3_4,
                MoriyumiDatabase.MIGRATION_4_5,
                MoriyumiDatabase.MIGRATION_5_6,
            )
            .allowMainThreadQueries()
            .build()
        try {
            val cursor = migratedDb.openHelper.readableDatabase.query("SELECT id, title, content, planetId FROM notes WHERE id = 'note-v1-1'")
            cursor.use {
                assertEquals(1, it.count)
                it.moveToFirst()
                assertEquals("note-v1-1", it.getString(0))
                assertEquals("ملاحظة قديمة", it.getString(1))
                assertEquals("محتوى يجب أن يبقى بعد الترقية", it.getString(2))
                assertEquals("earth", it.getString(3))
            }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrate5To6WithLegacyUndeclaredIndicesDoesNotCrashRoomValidation() {
        val dbName = "moriyumi_migration_5_to_6_indices_test.db"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 5
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS notes (
                    id TEXT NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    content TEXT NOT NULL,
                    folderId TEXT,
                    tagIdsJson TEXT NOT NULL,
                    isFavorite INTEGER NOT NULL,
                    isPinned INTEGER NOT NULL,
                    isTrashed INTEGER NOT NULL,
                    trashedAtMs INTEGER,
                    timeSpentSec INTEGER NOT NULL,
                    attachmentsJson TEXT NOT NULL,
                    createdAtMs INTEGER NOT NULL,
                    updatedAtMs INTEGER NOT NULL,
                    cachedWordCount INTEGER NOT NULL DEFAULT 0,
                    treeId TEXT,
                    parentNoteId TEXT,
                    treeWordGoal INTEGER NOT NULL DEFAULT 500,
                    treeVisualStyle TEXT NOT NULL DEFAULT 'ORGANIC_TREE',
                    treeNodeSlot INTEGER NOT NULL DEFAULT -1,
                    treeNodePosX REAL,
                    treeNodePosY REAL,
                    treeNodeImageUri TEXT
                )
                """.trimIndent(),
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS folders (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL, createdAtMs INTEGER NOT NULL)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS tags (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS note_snapshots (id TEXT NOT NULL PRIMARY KEY, noteId TEXT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, savedAtMs INTEGER NOT NULL)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS diagrams (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, nodesJson TEXT NOT NULL, edgesJson TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL)",
            )
            // Simulate legacy undeclared indices that caused the v7.0.0 startup crash
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_active_sort ON notes (isTrashed, isPinned, updatedAtMs)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_folder ON notes (folderId)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_tree ON notes (treeId)")
        }

        val migrated = helper.runMigrationsAndValidate(
            dbName,
            6,
            true,
            MoriyumiDatabase.MIGRATION_5_6,
        )
        assertNotNull(migrated)
        migrated.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun createFreshV6DatabaseFromExportedSchemaSucceeds() {
        val dbName = "moriyumi_v6_schema_test.db"
        val db = helper.createDatabase(dbName, 6)
        assertNotNull(db)
        db.close()
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }
}
