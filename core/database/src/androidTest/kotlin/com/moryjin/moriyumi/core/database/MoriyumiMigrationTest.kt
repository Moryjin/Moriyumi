package com.moryjin.moriyumi.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moryjin.moriyumi.core.model.FlashcardItem
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.TagItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Unified RC1 MigrationTestHelper Suite (v1 -> v7, v5 -> v7, v6 -> v7, 10k-note v6 -> v7, DATA-03 atomicity).
 * Runs on real Android SQLite with Room's full onValidateSchema() verification against exported 6.json & 7.json.
 */
@RunWith(AndroidJUnit4::class)
class MoriyumiMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MoriyumiDatabase::class.java,
    )

    private val allMigrations = arrayOf(
        MoriyumiDatabase.MIGRATION_1_2,
        MoriyumiDatabase.MIGRATION_2_3,
        MoriyumiDatabase.MIGRATION_3_4,
        MoriyumiDatabase.MIGRATION_4_5,
        MoriyumiDatabase.MIGRATION_5_6,
        MoriyumiDatabase.MIGRATION_6_7,
    )

    @Test
    fun migrate1To7PreservesUserDataAndPassesRealRoomSchemaValidation() {
        val dbName = "moriyumi_migration_1_to_7_test.db"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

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
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS folders (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL, createdAtMs INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS tags (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS chat_messages (id TEXT NOT NULL PRIMARY KEY, role TEXT NOT NULL, content TEXT NOT NULL, providerLabel TEXT NOT NULL, timestampMs INTEGER NOT NULL)")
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
        }

        helper.runMigrationsAndValidate(dbName, 7, true, *allMigrations).close()

        val migratedDb = Room.databaseBuilder(context, MoriyumiDatabase::class.java, dbName)
            .addMigrations(*allMigrations)
            .allowMainThreadQueries()
            .build()
        try {
            migratedDb.openHelper.readableDatabase
                .query("SELECT id, title, content, planetId, encryptionVersion, cachedWikiLinksCount FROM notes WHERE id = 'note-v1-1'")
                .use {
                    assertEquals(1, it.count)
                    it.moveToFirst()
                    assertEquals("note-v1-1", it.getString(0))
                    assertEquals("ملاحظة قديمة", it.getString(1))
                    assertEquals("محتوى يجب أن يبقى بعد الترقية", it.getString(2))
                    assertEquals("earth", it.getString(3))
                    assertEquals(0, it.getInt(4))
                    assertEquals(0, it.getInt(5))
                }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migrate5To7WithLegacyUndeclaredIndicesDoesNotCrashRoomValidation() {
        val dbName = "moriyumi_migration_5_to_7_indices_test.db"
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
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS folders (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL, createdAtMs INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS tags (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, colorHex TEXT NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS note_snapshots (id TEXT NOT NULL PRIMARY KEY, noteId TEXT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, savedAtMs INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS diagrams (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, nodesJson TEXT NOT NULL, edgesJson TEXT NOT NULL, createdAtMs INTEGER NOT NULL, updatedAtMs INTEGER NOT NULL)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_active_sort ON notes (isTrashed, isPinned, updatedAtMs)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_folder ON notes (folderId)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_tree ON notes (treeId)")
        }

        val migrated = helper.runMigrationsAndValidate(
            dbName,
            7,
            true,
            MoriyumiDatabase.MIGRATION_5_6,
            MoriyumiDatabase.MIGRATION_6_7,
        )
        assertNotNull(migrated)
        migrated.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migrate6To7PreservesCountryCodeAnd10kSeededRows() {
        val dbName = "moriyumi_migration_6_to_7_10k_test.db"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        // Create authentic v6 database from exported 6.json and seed 10,000 realistic notes
        val v6Db = helper.createDatabase(dbName, 6)
        v6Db.beginTransaction()
        try {
            val stmt = v6Db.compileStatement(
                """
                INSERT INTO notes (
                    id, title, content, folderId, tagIdsJson,
                    isFavorite, isPinned, isTrashed, trashedAtMs,
                    timeSpentSec, attachmentsJson, createdAtMs, updatedAtMs,
                    cachedWordCount, treeId, parentNoteId, treeWordGoal, treeVisualStyle,
                    treeNodeSlot, treeNodePosX, treeNodePosY, treeNodeImageUri,
                    colorHex, noteKind, checklistJson, moodEmoji, kanbanStatus,
                    reminderAtMs, reminderRepeat, isStatusBarPinned, calendarDateKey,
                    planetId, moonId, countryCode, geoLat, geoLon,
                    isSecretLocked, timeCapsuleUnlockAtMs, sourcePdfUri, sourcePdfPage
                ) VALUES (
                    ?, ?, ?, NULL, '[]',
                    0, 0, 0, NULL,
                    10, '[]', 1700000000000, ?,
                    25, NULL, NULL, 500, 'SKILL_TREE_RPG',
                    -1, NULL, NULL, NULL,
                    NULL, 'TEXT', '[]', NULL, 'IDEA',
                    NULL, 'NONE', 0, '2026-12-12',
                    'earth', NULL, ?, ?, ?,
                    0, NULL, NULL, NULL
                )
                """.trimIndent(),
            )
            for (i in 0 until 10_000) {
                stmt.clearBindings()
                stmt.bindString(1, "n10k-$i")
                stmt.bindString(2, "ملاحظة $i")
                stmt.bindString(3, "محتوى اختبار ترحيل 10k رقم $i مع [[رابط]] #وسم")
                stmt.bindLong(4, 1700000000000L + i)
                if (i == 0) {
                    stmt.bindString(5, "TN")
                    stmt.bindDouble(6, 36.8)
                    stmt.bindDouble(7, 10.18)
                } else {
                    stmt.bindNull(5)
                    stmt.bindNull(6)
                    stmt.bindNull(7)
                }
                stmt.executeInsert()
            }
            v6Db.setTransactionSuccessful()
        } finally {
            v6Db.endTransaction()
            v6Db.close()
        }

        // Run single unified RC1 migration v6 -> v7 and validate strictly against 7.json
        val v7Db = helper.runMigrationsAndValidate(dbName, 7, true, MoriyumiDatabase.MIGRATION_6_7)
        try {
            v7Db.query("SELECT COUNT(*) FROM notes").use {
                assertTrue(it.moveToFirst())
                assertEquals(10_000, it.getInt(0))
            }
            // Verify countryCode + coordinates survived untouched
            v7Db.query("SELECT countryCode, geoLat, geoLon, planetId FROM notes WHERE id = 'n10k-0'").use {
                assertTrue(it.moveToFirst())
                assertEquals("TN", it.getString(0))
                assertEquals(36.8, it.getDouble(1), 0.01)
                assertEquals(10.18, it.getDouble(2), 0.01)
                assertEquals("earth", it.getString(3))
            }
        } finally {
            v7Db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun createFreshV7DatabaseFromExportedSchemaSucceeds() {
        val dbName = "moriyumi_v7_schema_test.db"
        val db = helper.createDatabase(dbName, 7)
        assertNotNull(db)
        db.close()
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    @Test
    fun data03AtomicDeletionsCleanSnapshotsFlashcardsAndTags() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = MoriyumiStorage(context)

        val tagId = "data03-tag-1"
        val noteId = "data03-trashed-note"
        val activeNoteId = "data03-active-note"
        storage.saveTag(TagItem(tagId, "وسم اختبار", "#A78BFA"))
        storage.saveNote(
            NoteItem(id = noteId, title = "محذوفة", content = "نص", tagIds = listOf(tagId), isTrashed = true, trashedAtMs = 1000L),
        )
        storage.saveNote(
            NoteItem(id = activeNoteId, title = "نشطة", content = "نص", tagIds = listOf(tagId), isTrashed = false),
        )
        storage.recordSnapshot(noteId, "محذوفة", "لقطة")
        storage.saveFlashcard(FlashcardItem(id = "data03-fc-1", noteId = noteId, front = "س", back = "ج"))

        // 1. emptyTrash removes trashed note + its snapshots + its flashcards atomically
        val deletedIds = storage.emptyTrash()
        assertTrue(noteId in deletedIds)
        assertEquals(0, storage.db.noteSnapshotDao().getForNoteOnce(noteId).size)
        assertEquals(0, storage.db.flashcardDao().getForNoteOnce(noteId).size)

        // 2. deleteTag scrubs tagId from active notes' tagIdsJson
        storage.deleteTag(tagId)
        val reloaded = storage.getNoteById(activeNoteId)
        assertNotNull(reloaded)
        assertFalse(tagId in reloaded!!.tagIds)

        storage.deleteNoteForever(activeNoteId)
    }
}
