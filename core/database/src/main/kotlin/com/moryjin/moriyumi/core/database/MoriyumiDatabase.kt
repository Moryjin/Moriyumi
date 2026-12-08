package com.moryjin.moriyumi.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val folderId: String?,
    val tagIdsJson: String,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val isTrashed: Boolean,
    val trashedAtMs: Long?,
    val timeSpentSec: Long,
    val attachmentsJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val cachedWordCount: Int = 0,
    val treeId: String? = null,
    val parentNoteId: String? = null,
    val treeWordGoal: Int = 500,
    val treeVisualStyle: String = "ORGANIC_TREE",
    val treeNodeSlot: Int = -1,
    val treeNodePosX: Float? = null,
    val treeNodePosY: Float? = null,
    val treeNodeImageUri: String? = null,
)

data class NoteSummaryRow(
    val id: String,
    val title: String,
    val excerpt: String,
    val cachedWordCount: Int,
    val charCount: Int,
    val folderId: String?,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val timeSpentSec: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val treeId: String? = null,
    val parentNoteId: String? = null,
    val treeNodeImageUri: String? = null,
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val createdAtMs: Long,
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
)

@Entity(tableName = "note_snapshots")
data class NoteSnapshotEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val title: String,
    val content: String,
    val savedAtMs: Long,
)

@Entity(tableName = "diagrams")
data class DiagramEntity(
    @PrimaryKey val id: String,
    val title: String,
    val nodesJson: String,
    val edgesJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isPinned DESC, updatedAtMs DESC")
    fun observeActiveNotes(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT id, title, SUBSTR(content, 1, 240) AS excerpt, cachedWordCount,
               LENGTH(content) AS charCount, folderId, isFavorite, isPinned,
               timeSpentSec, createdAtMs, updatedAtMs, treeId, parentNoteId, treeNodeImageUri
        FROM notes
        WHERE isTrashed = 0
        ORDER BY isPinned DESC, updatedAtMs DESC
        """,
    )
    fun observeActiveSummaries(): Flow<List<NoteSummaryRow>>

    @Query(
        """
        SELECT id FROM notes
        WHERE isTrashed = 0 AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')
        ORDER BY isPinned DESC, updatedAtMs DESC
        LIMIT 200
        """,
    )
    suspend fun searchActiveNoteIds(query: String): List<String>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY trashedAtMs DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY updatedAtMs DESC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteForever(id: String)

    @Query("DELETE FROM notes WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("UPDATE notes SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolderFromNotes(folderId: String)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY createdAtMs ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllOnce(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tags: List<TagEntity>)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NoteSnapshotDao {
    @Query("SELECT * FROM note_snapshots WHERE noteId = :noteId ORDER BY savedAtMs DESC")
    fun observeForNote(noteId: String): Flow<List<NoteSnapshotEntity>>

    @Query("SELECT * FROM note_snapshots WHERE noteId = :noteId ORDER BY savedAtMs DESC")
    suspend fun getForNoteOnce(noteId: String): List<NoteSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: NoteSnapshotEntity)

    @Query("DELETE FROM note_snapshots WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM note_snapshots WHERE noteId = :noteId")
    suspend fun deleteForNote(noteId: String)
}

@Dao
interface DiagramDao {
    @Query("SELECT * FROM diagrams ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<DiagramEntity>>

    @Query("SELECT * FROM diagrams ORDER BY updatedAtMs DESC")
    suspend fun getAllOnce(): List<DiagramEntity>

    @Query("SELECT * FROM diagrams WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DiagramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(diagram: DiagramEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(diagrams: List<DiagramEntity>)

    @Query("DELETE FROM diagrams WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [NoteEntity::class, FolderEntity::class, TagEntity::class, NoteSnapshotEntity::class, DiagramEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class MoriyumiDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun tagDao(): TagDao
    abstract fun noteSnapshotDao(): NoteSnapshotDao
    abstract fun diagramDao(): DiagramDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS chat_messages")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS note_snapshots (
                        id TEXT NOT NULL PRIMARY KEY,
                        noteId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        savedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN cachedWordCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_active_sort ON notes(isTrashed, isPinned, updatedAtMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_folder ON notes(folderId)")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN treeId TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN parentNoteId TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN treeWordGoal INTEGER NOT NULL DEFAULT 500")
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_tree ON notes(treeId)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagrams (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        nodesJson TEXT NOT NULL,
                        edgesJson TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        updatedAtMs INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN treeVisualStyle TEXT NOT NULL DEFAULT 'ORGANIC_TREE'")
                db.execSQL("ALTER TABLE notes ADD COLUMN treeNodeSlot INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE notes ADD COLUMN treeNodePosX REAL")
                db.execSQL("ALTER TABLE notes ADD COLUMN treeNodePosY REAL")
                db.execSQL("ALTER TABLE notes ADD COLUMN treeNodeImageUri TEXT")
            }
        }

        @Volatile
        private var INSTANCE: MoriyumiDatabase? = null

        fun getInstance(context: Context): MoriyumiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoriyumiDatabase::class.java,
                    "moriyumi_studio_v2.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
