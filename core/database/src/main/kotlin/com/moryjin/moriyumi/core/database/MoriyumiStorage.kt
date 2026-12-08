package com.moryjin.moriyumi.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moryjin.moriyumi.core.model.DiagramDocument
import com.moryjin.moriyumi.core.model.DiagramEdge
import com.moryjin.moriyumi.core.model.DiagramNode
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MoriyumiSettings
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.NoteSnapshot
import com.moryjin.moriyumi.core.model.NoteSummary
import com.moryjin.moriyumi.core.model.TagItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.moriyumiDataStore: DataStore<Preferences> by preferencesDataStore(name = "moriyumi_prefs_v2")

class MoriyumiStorage(context: Context) {
    private val appContext = context.applicationContext
    val db: MoriyumiDatabase = MoriyumiDatabase.getInstance(appContext)
    private val dataStore = appContext.moriyumiDataStore
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val settings: Flow<MoriyumiSettings> = dataStore.data.map { p ->
        val openTabs = runCatching {
            json.decodeFromString<List<String>>(p[KEY_OPEN_TABS] ?: "[]")
        }.getOrDefault(emptyList())
        MoriyumiSettings(
            themeMode = runCatching {
                MoriyumiThemeMode.valueOf(p[KEY_THEME] ?: MoriyumiThemeMode.DARK.name)
            }.getOrDefault(MoriyumiThemeMode.DARK),
            fontSizeSp = (p[KEY_FONT_SIZE] ?: 17f).coerceIn(13f, 28f),
            vaultName = (p[KEY_VAULT_NAME] ?: "خزنة موريومي").ifBlank { "خزنة موريومي" },
            pinnedEmblemId = p[KEY_PINNED_EMBLEM].orEmpty(),
            reduceMotion = p[KEY_REDUCE_MOTION] ?: false,
            securityEnabled = p[KEY_SEC_ENABLED] ?: false,
            biometricEnabled = p[KEY_BIO_ENABLED] ?: false,
            autoLockMinutes = (p[KEY_AUTOLOCK_MIN] ?: 5).coerceIn(0, 60),
            pinSaltHex = p[KEY_PIN_SALT].orEmpty(),
            pinHashHex = p[KEY_PIN_HASH].orEmpty(),
            openTabIds = openTabs,
            lastDriveBackupAtMs = p[KEY_LAST_DRIVE_BACKUP] ?: 0L,
        )
    }

    val gamification: Flow<GamificationState> = dataStore.data.map { p ->
        val stickersRaw = p[KEY_STICKERS_JSON] ?: "[]"
        val stickers = runCatching { json.decodeFromString<List<String>>(stickersRaw) }.getOrDefault(emptyList())
        val treesRaw = p[KEY_COMPLETED_TREES_JSON] ?: "[]"
        val completedTrees = runCatching { json.decodeFromString<List<String>>(treesRaw) }.getOrDefault(emptyList())
        GamificationState(
            totalXp = p[KEY_XP] ?: 0,
            totalWords = p[KEY_TOTAL_WORDS] ?: 0,
            currentStreak = p[KEY_CUR_STREAK] ?: 0,
            longestStreak = p[KEY_MAX_STREAK] ?: 0,
            lastActiveDate = p[KEY_LAST_ACTIVE].orEmpty(),
            unlockedStickerIds = stickers,
            completedTreeIds = completedTrees,
        )
    }

    val activeNotes: Flow<List<NoteItem>> = db.noteDao().observeActiveNotes().map { list -> list.map { it.toModel() } }
    val activeSummaries: Flow<List<NoteSummary>> = db.noteDao().observeActiveSummaries().map { list ->
        list.map {
            NoteSummary(
                id = it.id,
                title = it.title,
                excerpt = it.excerpt,
                cachedWordCount = it.cachedWordCount,
                charCount = it.charCount,
                folderId = it.folderId,
                isFavorite = it.isFavorite,
                isPinned = it.isPinned,
                timeSpentSec = it.timeSpentSec,
                createdAtMs = it.createdAtMs,
                updatedAtMs = it.updatedAtMs,
                treeId = it.treeId,
                parentNoteId = it.parentNoteId,
            )
        }
    }
    val trashedNotes: Flow<List<NoteItem>> = db.noteDao().observeTrashedNotes().map { list -> list.map { it.toModel() } }
    val folders: Flow<List<FolderItem>> = db.folderDao().observeAll().map { list ->
        list.map { FolderItem(it.id, it.name, it.colorHex, it.createdAtMs) }
    }
    val tags: Flow<List<TagItem>> = db.tagDao().observeAll().map { list ->
        list.map { TagItem(it.id, it.name, it.colorHex) }
    }
    val diagrams: Flow<List<DiagramDocument>> = db.diagramDao().observeAll().map { list ->
        list.map { it.toModel() }
    }

    suspend fun searchActiveNoteIds(query: String): List<String> = db.noteDao().searchActiveNoteIds(query)

    fun observeSnapshots(noteId: String): Flow<List<NoteSnapshot>> =
        db.noteSnapshotDao().observeForNote(noteId).map { list ->
            list.map { NoteSnapshot(it.id, it.noteId, it.title, it.content, it.savedAtMs) }
        }

    suspend fun recordSnapshot(noteId: String, title: String, content: String) {
        val trimmedContent = content.trim()
        if (title.isBlank() && trimmedContent.isBlank()) return
        val existing = db.noteSnapshotDao().getForNoteOnce(noteId)
        val latest = existing.firstOrNull()
        if (latest != null && latest.title == title && latest.content == content) return
        // Cap snapshot size for ultra-massive notes so Room stays lean
        val safeSnapshotContent = if (content.length > 250_000) content.take(250_000) else content
        db.noteSnapshotDao().insert(
            NoteSnapshotEntity(
                id = UUID.randomUUID().toString(),
                noteId = noteId,
                title = title,
                content = safeSnapshotContent,
                savedAtMs = System.currentTimeMillis(),
            ),
        )
        val updated = db.noteSnapshotDao().getForNoteOnce(noteId)
        if (updated.size > MAX_SNAPSHOTS_PER_NOTE) {
            val staleIds = updated.drop(MAX_SNAPSHOTS_PER_NOTE).map { it.id }
            db.noteSnapshotDao().deleteByIds(staleIds)
        }
    }

    suspend fun updateSettings(transform: (MoriyumiSettings) -> MoriyumiSettings) {
        dataStore.edit { p ->
            val openTabs = runCatching {
                json.decodeFromString<List<String>>(p[KEY_OPEN_TABS] ?: "[]")
            }.getOrDefault(emptyList())
            val cur = MoriyumiSettings(
                themeMode = runCatching { MoriyumiThemeMode.valueOf(p[KEY_THEME] ?: MoriyumiThemeMode.DARK.name) }.getOrDefault(MoriyumiThemeMode.DARK),
                fontSizeSp = p[KEY_FONT_SIZE] ?: 17f,
                vaultName = (p[KEY_VAULT_NAME] ?: "خزنة موريومي").ifBlank { "خزنة موريومي" },
                pinnedEmblemId = p[KEY_PINNED_EMBLEM].orEmpty(),
                reduceMotion = p[KEY_REDUCE_MOTION] ?: false,
                securityEnabled = p[KEY_SEC_ENABLED] ?: false,
                biometricEnabled = p[KEY_BIO_ENABLED] ?: false,
                autoLockMinutes = p[KEY_AUTOLOCK_MIN] ?: 5,
                pinSaltHex = p[KEY_PIN_SALT].orEmpty(),
                pinHashHex = p[KEY_PIN_HASH].orEmpty(),
                openTabIds = openTabs,
                lastDriveBackupAtMs = p[KEY_LAST_DRIVE_BACKUP] ?: 0L,
            )
            val next = transform(cur)
            p[KEY_THEME] = next.themeMode.name
            p[KEY_FONT_SIZE] = next.fontSizeSp.coerceIn(13f, 28f)
            p[KEY_VAULT_NAME] = next.vaultName.trim().ifBlank { "خزنة موريومي" }
            p[KEY_PINNED_EMBLEM] = next.pinnedEmblemId
            p[KEY_REDUCE_MOTION] = next.reduceMotion
            p[KEY_SEC_ENABLED] = next.securityEnabled
            p[KEY_BIO_ENABLED] = next.biometricEnabled
            p[KEY_AUTOLOCK_MIN] = next.autoLockMinutes.coerceIn(0, 60)
            p[KEY_PIN_SALT] = next.pinSaltHex
            p[KEY_PIN_HASH] = next.pinHashHex
            p[KEY_OPEN_TABS] = json.encodeToString(next.openTabIds.distinct().take(6))
            p[KEY_LAST_DRIVE_BACKUP] = next.lastDriveBackupAtMs
        }
    }

    suspend fun updateGamification(transform: (GamificationState) -> GamificationState): GamificationState {
        var result = GamificationState()
        dataStore.edit { p ->
            val stickers = runCatching { json.decodeFromString<List<String>>(p[KEY_STICKERS_JSON] ?: "[]") }.getOrDefault(emptyList())
            val completedTrees = runCatching { json.decodeFromString<List<String>>(p[KEY_COMPLETED_TREES_JSON] ?: "[]") }.getOrDefault(emptyList())
            val cur = GamificationState(
                totalXp = p[KEY_XP] ?: 0,
                totalWords = p[KEY_TOTAL_WORDS] ?: 0,
                currentStreak = p[KEY_CUR_STREAK] ?: 0,
                longestStreak = p[KEY_MAX_STREAK] ?: 0,
                lastActiveDate = p[KEY_LAST_ACTIVE].orEmpty(),
                unlockedStickerIds = stickers,
                completedTreeIds = completedTrees,
            )
            val next = transform(cur)
            result = next
            p[KEY_XP] = next.totalXp
            p[KEY_TOTAL_WORDS] = next.totalWords
            p[KEY_CUR_STREAK] = next.currentStreak
            p[KEY_MAX_STREAK] = next.longestStreak
            p[KEY_LAST_ACTIVE] = next.lastActiveDate
            p[KEY_STICKERS_JSON] = json.encodeToString(next.unlockedStickerIds)
            p[KEY_COMPLETED_TREES_JSON] = json.encodeToString(next.completedTreeIds.distinct())
        }
        return result
    }

    suspend fun saveNote(note: NoteItem) = db.noteDao().upsert(note.toEntity())
    suspend fun getNoteById(id: String): NoteItem? = db.noteDao().getById(id)?.toModel()
    suspend fun deleteNoteForever(id: String) {
        db.noteSnapshotDao().deleteForNote(id)
        db.noteDao().deleteForever(id)
    }

    suspend fun emptyTrash() = db.noteDao().emptyTrash()

    suspend fun saveFolder(folder: FolderItem) = db.folderDao().upsert(FolderEntity(folder.id, folder.name, folder.colorHex, folder.createdAtMs))
    suspend fun deleteFolder(id: String) = db.folderDao().deleteById(id)

    suspend fun saveTag(tag: TagItem) = db.tagDao().upsert(TagEntity(tag.id, tag.name, tag.colorHex))
    suspend fun deleteTag(id: String) = db.tagDao().deleteById(id)

    suspend fun saveDiagram(diagram: DiagramDocument) = db.diagramDao().upsert(diagram.toEntity())
    suspend fun getDiagramById(id: String): DiagramDocument? = db.diagramDao().getById(id)?.toModel()
    suspend fun deleteDiagram(id: String) = db.diagramDao().deleteById(id)
    suspend fun getAllDiagramsOnce(): List<DiagramDocument> = db.diagramDao().getAllOnce().map { it.toModel() }

    suspend fun snapshotAllForBackup(): Triple<List<NoteItem>, List<FolderItem>, List<TagItem>> {
        val allNotes = db.noteDao().getAllNotesOnce().map { it.toModel() }
        val allFolders = db.folderDao().getAllOnce().map { FolderItem(it.id, it.name, it.colorHex, it.createdAtMs) }
        val allTags = db.tagDao().getAllOnce().map { TagItem(it.id, it.name, it.colorHex) }
        return Triple(allNotes, allFolders, allTags)
    }

    suspend fun currentGamificationOnce(): GamificationState = gamification.first()

    suspend fun restoreFromBackup(
        notes: List<NoteItem>,
        folders: List<FolderItem>,
        tags: List<TagItem>,
        gam: GamificationState,
        diagrams: List<DiagramDocument> = emptyList(),
    ) {
        db.folderDao().upsertAll(folders.map { FolderEntity(it.id, it.name, it.colorHex, it.createdAtMs) })
        db.tagDao().upsertAll(tags.map { TagEntity(it.id, it.name, it.colorHex) })
        db.noteDao().upsertAll(notes.map { it.toEntity() })
        if (diagrams.isNotEmpty()) {
            db.diagramDao().upsertAll(diagrams.map { it.toEntity() })
        }
        updateGamification { gam }
    }

    private fun DiagramEntity.toModel(): DiagramDocument = DiagramDocument(
        id = id,
        title = title,
        nodes = runCatching { json.decodeFromString<List<DiagramNode>>(nodesJson) }.getOrDefault(emptyList()),
        edges = runCatching { json.decodeFromString<List<DiagramEdge>>(edgesJson) }.getOrDefault(emptyList()),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    private fun DiagramDocument.toEntity(): DiagramEntity = DiagramEntity(
        id = id,
        title = title,
        nodesJson = json.encodeToString(nodes),
        edgesJson = json.encodeToString(edges),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    private fun NoteEntity.toModel(): NoteItem = NoteItem(
        id = id,
        title = title,
        content = content,
        folderId = folderId,
        tagIds = runCatching { json.decodeFromString<List<String>>(tagIdsJson) }.getOrDefault(emptyList()),
        isFavorite = isFavorite,
        isPinned = isPinned,
        isTrashed = isTrashed,
        trashedAtMs = trashedAtMs,
        timeSpentSec = timeSpentSec,
        attachments = runCatching { json.decodeFromString<List<NoteAttachment>>(attachmentsJson) }.getOrDefault(emptyList()),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        treeId = treeId,
        parentNoteId = parentNoteId,
        treeWordGoal = treeWordGoal,
    )

    private fun NoteItem.toEntity(): NoteEntity = NoteEntity(
        id = id,
        title = title,
        content = content,
        folderId = folderId,
        tagIdsJson = json.encodeToString(tagIds),
        isFavorite = isFavorite,
        isPinned = isPinned,
        isTrashed = isTrashed,
        trashedAtMs = trashedAtMs,
        timeSpentSec = timeSpentSec,
        attachmentsJson = json.encodeToString(attachments),
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        cachedWordCount = wordCount,
        treeId = treeId,
        parentNoteId = parentNoteId,
        treeWordGoal = treeWordGoal,
    )

    companion object {
        private const val MAX_SNAPSHOTS_PER_NOTE = 10
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_FONT_SIZE = floatPreferencesKey("font_size_sp")
        private val KEY_VAULT_NAME = stringPreferencesKey("vault_name")
        private val KEY_PINNED_EMBLEM = stringPreferencesKey("pinned_emblem_id")
        private val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val KEY_OPEN_TABS = stringPreferencesKey("open_tab_ids_json")
        private val KEY_LAST_DRIVE_BACKUP = longPreferencesKey("last_drive_backup_ms")
        private val KEY_COMPLETED_TREES_JSON = stringPreferencesKey("completed_tree_ids_json")
        private val KEY_SEC_ENABLED = booleanPreferencesKey("sec_enabled")
        private val KEY_BIO_ENABLED = booleanPreferencesKey("bio_enabled")
        private val KEY_AUTOLOCK_MIN = intPreferencesKey("autolock_min")
        private val KEY_PIN_SALT = stringPreferencesKey("pin_salt_hex")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash_hex")
        private val KEY_XP = intPreferencesKey("gam_xp")
        private val KEY_TOTAL_WORDS = intPreferencesKey("gam_words")
        private val KEY_CUR_STREAK = intPreferencesKey("gam_streak")
        private val KEY_MAX_STREAK = intPreferencesKey("gam_max_streak")
        private val KEY_LAST_ACTIVE = stringPreferencesKey("gam_last_date")
        private val KEY_STICKERS_JSON = stringPreferencesKey("gam_stickers_json")
    }
}
