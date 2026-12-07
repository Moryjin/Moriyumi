package com.moryjin.moriyumi.core.database

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moryjin.moriyumi.core.model.AiProvider
import com.moryjin.moriyumi.core.model.ChatMessage
import com.moryjin.moriyumi.core.model.ChatRole
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MoriyumiSettings
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.TagItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.moriyumiDataStore: DataStore<Preferences> by preferencesDataStore(name = "moriyumi_prefs_v2")

class MoriyumiStorage(context: Context) {
    private val appContext = context.applicationContext
    val db: MoriyumiDatabase = MoriyumiDatabase.getInstance(appContext)
    private val dataStore = appContext.moriyumiDataStore
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val settings: Flow<MoriyumiSettings> = dataStore.data.map { p ->
        MoriyumiSettings(
            themeMode = runCatching {
                MoriyumiThemeMode.valueOf(p[KEY_THEME] ?: MoriyumiThemeMode.DARK.name)
            }.getOrDefault(MoriyumiThemeMode.DARK),
            fontSizeSp = (p[KEY_FONT_SIZE] ?: 17f).coerceIn(13f, 28f),
            securityEnabled = p[KEY_SEC_ENABLED] ?: false,
            biometricEnabled = p[KEY_BIO_ENABLED] ?: false,
            autoLockMinutes = (p[KEY_AUTOLOCK_MIN] ?: 5).coerceIn(0, 60),
            pinSaltHex = p[KEY_PIN_SALT].orEmpty(),
            pinHashHex = p[KEY_PIN_HASH].orEmpty(),
            aiProviderId = p[KEY_AI_PROVIDER] ?: AiProvider.OFFLINE_SMART.id,
            aiApiKey = p[KEY_AI_KEY].orEmpty(),
            aiModel = p[KEY_AI_MODEL] ?: AiProvider.OFFLINE_SMART.defaultModel,
        )
    }

    val gamification: Flow<GamificationState> = dataStore.data.map { p ->
        val stickersRaw = p[KEY_STICKERS_JSON] ?: "[]"
        val stickers = runCatching { json.decodeFromString<List<String>>(stickersRaw) }.getOrDefault(emptyList())
        GamificationState(
            totalXp = p[KEY_XP] ?: 0,
            totalWords = p[KEY_TOTAL_WORDS] ?: 0,
            currentStreak = p[KEY_CUR_STREAK] ?: 0,
            longestStreak = p[KEY_MAX_STREAK] ?: 0,
            lastActiveDate = p[KEY_LAST_ACTIVE].orEmpty(),
            unlockedStickerIds = stickers,
        )
    }

    val activeNotes: Flow<List<NoteItem>> = db.noteDao().observeActiveNotes().map { list -> list.map { it.toModel() } }
    val trashedNotes: Flow<List<NoteItem>> = db.noteDao().observeTrashedNotes().map { list -> list.map { it.toModel() } }
    val folders: Flow<List<FolderItem>> = db.folderDao().observeAll().map { list ->
        list.map { FolderItem(it.id, it.name, it.colorHex, it.createdAtMs) }
    }
    val tags: Flow<List<TagItem>> = db.tagDao().observeAll().map { list ->
        list.map { TagItem(it.id, it.name, it.colorHex) }
    }
    val chatMessages: Flow<List<ChatMessage>> = db.chatDao().observeAll().map { list ->
        list.map {
            ChatMessage(
                id = it.id,
                role = runCatching { ChatRole.valueOf(it.role) }.getOrDefault(ChatRole.ASSISTANT),
                content = it.content,
                providerLabel = it.providerLabel,
                timestampMs = it.timestampMs,
            )
        }
    }

    suspend fun updateSettings(transform: (MoriyumiSettings) -> MoriyumiSettings) {
        dataStore.edit { p ->
            val cur = MoriyumiSettings(
                themeMode = runCatching { MoriyumiThemeMode.valueOf(p[KEY_THEME] ?: MoriyumiThemeMode.DARK.name) }.getOrDefault(MoriyumiThemeMode.DARK),
                fontSizeSp = p[KEY_FONT_SIZE] ?: 17f,
                securityEnabled = p[KEY_SEC_ENABLED] ?: false,
                biometricEnabled = p[KEY_BIO_ENABLED] ?: false,
                autoLockMinutes = p[KEY_AUTOLOCK_MIN] ?: 5,
                pinSaltHex = p[KEY_PIN_SALT].orEmpty(),
                pinHashHex = p[KEY_PIN_HASH].orEmpty(),
                aiProviderId = p[KEY_AI_PROVIDER] ?: AiProvider.OFFLINE_SMART.id,
                aiApiKey = p[KEY_AI_KEY].orEmpty(),
                aiModel = p[KEY_AI_MODEL] ?: AiProvider.OFFLINE_SMART.defaultModel,
            )
            val next = transform(cur)
            p[KEY_THEME] = next.themeMode.name
            p[KEY_FONT_SIZE] = next.fontSizeSp.coerceIn(13f, 28f)
            p[KEY_SEC_ENABLED] = next.securityEnabled
            p[KEY_BIO_ENABLED] = next.biometricEnabled
            p[KEY_AUTOLOCK_MIN] = next.autoLockMinutes.coerceIn(0, 60)
            p[KEY_PIN_SALT] = next.pinSaltHex
            p[KEY_PIN_HASH] = next.pinHashHex
            p[KEY_AI_PROVIDER] = next.aiProviderId
            p[KEY_AI_KEY] = next.aiApiKey
            p[KEY_AI_MODEL] = next.aiModel
        }
    }

    suspend fun updateGamification(transform: (GamificationState) -> GamificationState): GamificationState {
        var result = GamificationState()
        dataStore.edit { p ->
            val stickers = runCatching { json.decodeFromString<List<String>>(p[KEY_STICKERS_JSON] ?: "[]") }.getOrDefault(emptyList())
            val cur = GamificationState(
                totalXp = p[KEY_XP] ?: 0,
                totalWords = p[KEY_TOTAL_WORDS] ?: 0,
                currentStreak = p[KEY_CUR_STREAK] ?: 0,
                longestStreak = p[KEY_MAX_STREAK] ?: 0,
                lastActiveDate = p[KEY_LAST_ACTIVE].orEmpty(),
                unlockedStickerIds = stickers,
            )
            val next = transform(cur)
            result = next
            p[KEY_XP] = next.totalXp
            p[KEY_TOTAL_WORDS] = next.totalWords
            p[KEY_CUR_STREAK] = next.currentStreak
            p[KEY_MAX_STREAK] = next.longestStreak
            p[KEY_LAST_ACTIVE] = next.lastActiveDate
            p[KEY_STICKERS_JSON] = json.encodeToString(next.unlockedStickerIds)
        }
        return result
    }

    suspend fun saveNote(note: NoteItem) = db.noteDao().upsert(note.toEntity())
    suspend fun getNoteById(id: String): NoteItem? = db.noteDao().getById(id)?.toModel()
    suspend fun deleteNoteForever(id: String) = db.noteDao().deleteForever(id)
    suspend fun emptyTrash() = db.noteDao().emptyTrash()

    suspend fun saveFolder(folder: FolderItem) = db.folderDao().upsert(FolderEntity(folder.id, folder.name, folder.colorHex, folder.createdAtMs))
    suspend fun deleteFolder(id: String) = db.folderDao().deleteById(id)

    suspend fun saveTag(tag: TagItem) = db.tagDao().upsert(TagEntity(tag.id, tag.name, tag.colorHex))
    suspend fun deleteTag(id: String) = db.tagDao().deleteById(id)

    suspend fun addChatMessage(msg: ChatMessage) = db.chatDao().insert(
        ChatMessageEntity(msg.id, msg.role.name, msg.content, msg.providerLabel, msg.timestampMs),
    )

    suspend fun clearChat() = db.chatDao().clearAll()

    suspend fun snapshotAllForBackup(): Triple<List<NoteItem>, List<FolderItem>, List<TagItem>> {
        val allNotes = db.noteDao().getAllNotesOnce().map { it.toModel() }
        val allFolders = db.folderDao().getAllOnce().map { FolderItem(it.id, it.name, it.colorHex, it.createdAtMs) }
        val allTags = db.tagDao().getAllOnce().map { TagItem(it.id, it.name, it.colorHex) }
        return Triple(allNotes, allFolders, allTags)
    }

    suspend fun currentGamificationOnce(): GamificationState = gamification.first()

    suspend fun restoreFromBackup(notes: List<NoteItem>, folders: List<FolderItem>, tags: List<TagItem>, gam: GamificationState) {
        db.folderDao().upsertAll(folders.map { FolderEntity(it.id, it.name, it.colorHex, it.createdAtMs) })
        db.tagDao().upsertAll(tags.map { TagEntity(it.id, it.name, it.colorHex) })
        db.noteDao().upsertAll(notes.map { it.toEntity() })
        updateGamification { gam }
    }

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
    )

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_FONT_SIZE = floatPreferencesKey("font_size_sp")
        private val KEY_SEC_ENABLED = booleanPreferencesKey("sec_enabled")
        private val KEY_BIO_ENABLED = booleanPreferencesKey("bio_enabled")
        private val KEY_AUTOLOCK_MIN = intPreferencesKey("autolock_min")
        private val KEY_PIN_SALT = stringPreferencesKey("pin_salt_hex")
        private val KEY_PIN_HASH = stringPreferencesKey("pin_hash_hex")
        private val KEY_AI_PROVIDER = stringPreferencesKey("ai_provider")
        private val KEY_AI_KEY = stringPreferencesKey("ai_api_key")
        private val KEY_AI_MODEL = stringPreferencesKey("ai_model")
        private val KEY_XP = intPreferencesKey("gam_xp")
        private val KEY_TOTAL_WORDS = intPreferencesKey("gam_words")
        private val KEY_CUR_STREAK = intPreferencesKey("gam_streak")
        private val KEY_MAX_STREAK = intPreferencesKey("gam_max_streak")
        private val KEY_LAST_ACTIVE = stringPreferencesKey("gam_last_date")
        private val KEY_STICKERS_JSON = stringPreferencesKey("gam_stickers_json")
    }
}
