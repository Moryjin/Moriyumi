package com.moryjin.moriyumi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moryjin.moriyumi.core.data.MoriyumiAiEngine
import com.moryjin.moriyumi.core.data.MoriyumiBackupEngine
import com.moryjin.moriyumi.core.data.MoriyumiGamificationEngine
import com.moryjin.moriyumi.core.database.MoriyumiStorage
import com.moryjin.moriyumi.core.model.AiAction
import com.moryjin.moriyumi.core.model.AiProvider
import com.moryjin.moriyumi.core.model.ChatMessage
import com.moryjin.moriyumi.core.model.ChatRole
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.MoriyumiSettings
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.StickerDef
import com.moryjin.moriyumi.core.model.TagItem
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.media.MoriyumiTtsEngine
import com.moryjin.moriyumi.media.VoiceNoteRecorderPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class MoriyumiViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    val storage = MoriyumiStorage(appContext)
    val aiEngine = MoriyumiAiEngine()
    val voiceRecorder = VoiceNoteRecorderPlayer(appContext)
    val ttsEngine = MoriyumiTtsEngine(appContext)

    val settings: StateFlow<MoriyumiSettings> = storage.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), MoriyumiSettings(),
    )
    val gamification: StateFlow<GamificationState> = storage.gamification.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), GamificationState(),
    )
    val activeNotes: StateFlow<List<NoteItem>> = storage.activeNotes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val trashedNotes: StateFlow<List<NoteItem>> = storage.trashedNotes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val folders: StateFlow<List<FolderItem>> = storage.folders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val tags: StateFlow<List<TagItem>> = storage.tags.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val chatMessages: StateFlow<List<ChatMessage>> = storage.chatMessages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _recentUnlockedSticker = MutableStateFlow<StickerDef?>(null)
    val recentUnlockedSticker: StateFlow<StickerDef?> = _recentUnlockedSticker.asStateFlow()

    private var lastInteractionMs: Long = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            val initialSettings = storage.settings.first()
            if (initialSettings.securityEnabled) {
                _isLocked.value = true
            }
            // Seed welcome starter note & folders on first ever launch
            val existing = storage.snapshotAllForBackup()
            if (existing.first.isEmpty() && existing.second.isEmpty()) {
                val fWork = FolderItem(id = "folder-work", name = "العمل والمشاريع", colorHex = "#F2B84B")
                val fIdeas = FolderItem(id = "folder-ideas", name = "أفكار وإلهام", colorHex = "#5CD6C0")
                val fJournal = FolderItem(id = "folder-journal", name = "يومياتي الخاصة", colorHex = "#B583F2")
                storage.saveFolder(fWork)
                storage.saveFolder(fIdeas)
                storage.saveFolder(fJournal)

                val tPinned = TagItem(id = "tag-important", name = "مهم", colorHex = "#F2B84B")
                val tAi = TagItem(id = "tag-ai", name = "ذكاء اصطناعي", colorHex = "#5CD6C0")
                storage.saveTag(tPinned)
                storage.saveTag(tAi)

                storage.saveNote(
                    NoteItem(
                        id = "welcome-note-v2",
                        title = "مرحباً بك في استوديو Moriyumi v2.0",
                        content = "# أهلاً بك في الجيل الثاني الأصيل\n\n- محرّر ملاحظات فائق السرعة محفوظ محلياً في Room SQLite.\n- تسجيل المذكرات الصوتية وإرفاق الصور وملفات PDF.\n- مساعد ذكاء اصطناعي يعمل فوراً دون إنترنت، ويدعم مفاتيح Gemini و OpenAI و Groq.\n- خزنة أمان حقيقية ببصمة الإصبع ورمز PIN مشفّر بـ PBKDF2 وقفل تلقائي.\n- نظام تحفيز كتابة يومي مع 25 شارة وملصقاً قابلاً للفتح!",
                        folderId = fIdeas.id,
                        tagIds = listOf(tPinned.id, tAi.id),
                        isPinned = true,
                        isFavorite = true,
                    ),
                )
            }
        }
    }

    fun recordUserActivity() {
        lastInteractionMs = System.currentTimeMillis()
    }

    fun checkAutoLockOnResume() {
        val s = settings.value
        if (MoriyumiSecurityEngine.shouldAutoLock(s.securityEnabled, lastInteractionMs, System.currentTimeMillis(), s.autoLockMinutes)) {
            _isLocked.value = true
        }
    }

    fun lockNow() {
        if (settings.value.securityEnabled) _isLocked.value = true
    }

    fun unlockWithBiometricSuccess() {
        lastInteractionMs = System.currentTimeMillis()
        _isLocked.value = false
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val s = settings.value
        val ok = MoriyumiSecurityEngine.verifyPin(pin, s.pinSaltHex, s.pinHashHex)
        if (ok) {
            lastInteractionMs = System.currentTimeMillis()
            _isLocked.value = false
        }
        return ok
    }

    fun configurePinLock(newPin: String, biometricEnabled: Boolean, autoLockMinutes: Int) {
        viewModelScope.launch {
            val salt = MoriyumiSecurityEngine.generateSaltHex()
            val hash = MoriyumiSecurityEngine.hashPin(newPin, salt)
            storage.updateSettings {
                it.copy(
                    securityEnabled = true,
                    biometricEnabled = biometricEnabled,
                    autoLockMinutes = autoLockMinutes,
                    pinSaltHex = salt,
                    pinHashHex = hash,
                )
            }
            lastInteractionMs = System.currentTimeMillis()
        }
    }

    fun disableSecurityLock() {
        viewModelScope.launch {
            storage.updateSettings {
                it.copy(securityEnabled = false, biometricEnabled = false, pinSaltHex = "", pinHashHex = "")
            }
            _isLocked.value = false
        }
    }

    fun setThemeMode(mode: MoriyumiThemeMode) {
        viewModelScope.launch { storage.updateSettings { it.copy(themeMode = mode) } }
    }

    fun setFontSize(sp: Float) {
        viewModelScope.launch { storage.updateSettings { it.copy(fontSizeSp = sp.coerceIn(13f, 28f)) } }
    }

    fun updateAiConfig(provider: AiProvider, apiKey: String, model: String) {
        viewModelScope.launch {
            storage.updateSettings {
                it.copy(
                    aiProviderId = provider.id,
                    aiApiKey = apiKey.trim(),
                    aiModel = model.trim().ifBlank { provider.defaultModel },
                )
            }
        }
    }

    fun dismissStickerBanner() {
        _recentUnlockedSticker.value = null
    }

    suspend fun createNewNote(folderId: String? = null): String {
        val id = "note-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        storage.saveNote(NoteItem(id = id, title = "", content = "", folderId = folderId, createdAtMs = now, updatedAtMs = now))
        return id
    }

    fun saveNoteWithGamification(
        note: NoteItem,
        previousWordCount: Int,
    ) {
        viewModelScope.launch {
            val updated = note.copy(updatedAtMs = System.currentTimeMillis())
            storage.saveNote(updated)
            val deltaWords = (updated.wordCount - previousWordCount).coerceAtLeast(0)
            if (deltaWords > 0) {
                val today = dateKeyOffset(0)
                val yesterday = dateKeyOffset(-1)
                var newlyUnlocked: StickerDef? = null
                storage.updateGamification { cur ->
                    val (nextState, unlocked) = MoriyumiGamificationEngine.recordWritingSession(cur, deltaWords, today, yesterday)
                    newlyUnlocked = unlocked
                    nextState
                }
                if (newlyUnlocked != null) {
                    _recentUnlockedSticker.value = newlyUnlocked
                }
            }
        }
    }

    fun toggleFavorite(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isFavorite = !note.isFavorite, updatedAtMs = System.currentTimeMillis())) }
    }

    fun togglePin(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isPinned = !note.isPinned, updatedAtMs = System.currentTimeMillis())) }
    }

    fun moveToTrash(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isTrashed = true, trashedAtMs = System.currentTimeMillis())) }
    }

    fun restoreFromTrash(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isTrashed = false, trashedAtMs = null, updatedAtMs = System.currentTimeMillis())) }
    }

    fun deleteForever(noteId: String) {
        viewModelScope.launch { storage.deleteNoteForever(noteId) }
    }

    fun emptyTrash() {
        viewModelScope.launch { storage.emptyTrash() }
    }

    fun createFolder(name: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { storage.saveFolder(FolderItem("folder-${UUID.randomUUID()}", clean, colorHex)) }
    }

    fun deleteFolder(id: String) {
        viewModelScope.launch { storage.deleteFolder(id) }
    }

    fun createTag(name: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { storage.saveTag(TagItem("tag-${UUID.randomUUID()}", clean, colorHex)) }
    }

    fun deleteTag(id: String) {
        viewModelScope.launch { storage.deleteTag(id) }
    }

    suspend fun runAiAction(action: AiAction, text: String): Result<String> {
        _aiBusy.value = true
        return try {
            val s = settings.value
            aiEngine.runAction(action, text, AiProvider.fromId(s.aiProviderId), s.aiApiKey, s.aiModel)
        } finally {
            _aiBusy.value = false
        }
    }

    fun sendAiChat(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val s = settings.value
            val provider = AiProvider.fromId(s.aiProviderId)
            val userMsg = ChatMessage("msg-${UUID.randomUUID()}", ChatRole.USER, clean, provider.labelAr)
            storage.addChatMessage(userMsg)
            _aiBusy.value = true
            val res = aiEngine.sendChat(chatMessages.value, clean, provider, s.aiApiKey, s.aiModel)
            _aiBusy.value = false
            val replyText = res.getOrElse { "تعذر الاتصال بالمزوّد: ${it.message ?: "تحقق من المفتاح والإنترنت"}" }
            storage.addChatMessage(
                ChatMessage("msg-${UUID.randomUUID()}", ChatRole.ASSISTANT, replyText, provider.labelAr),
            )
        }
    }

    fun clearChat() {
        viewModelScope.launch { storage.clearChat() }
    }

    fun saveChatAnswerAsNote(content: String) {
        viewModelScope.launch {
            val title = aiEngine.processOffline(AiAction.GENERATE_TITLE, content)
            storage.saveNote(NoteItem("note-${UUID.randomUUID()}", title, content))
        }
    }

    suspend fun exportBackupJson(passphrase: String? = null): String {
        val (notes, flds, tgs) = storage.snapshotAllForBackup()
        val gam = storage.currentGamificationOnce()
        val raw = MoriyumiBackupEngine.encode(MoriyumiBackupBundle(notes = notes, folders = flds, tags = tgs, gamification = gam))
        return if (!passphrase.isNullOrBlank()) MoriyumiSecurityEngine.encryptAesGcmHex(raw, passphrase) else raw
    }

    suspend fun importBackupJson(payload: String, passphrase: String? = null): Result<Int> = runCatching {
        val plain = if (payload.trim().startsWith("MYV2:")) {
            require(!passphrase.isNullOrBlank()) { "هذه النسخة مشفّرة وتتطلب كلمة المرور" }
            MoriyumiSecurityEngine.decryptAesGcmHex(payload, passphrase).getOrThrow()
        } else payload
        val bundle = MoriyumiBackupEngine.decode(plain).getOrThrow()
        storage.restoreFromBackup(bundle.notes, bundle.folders, bundle.tags, bundle.gamification)
        bundle.notes.size
    }

    private fun dateKeyOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysOffset) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorder.release()
        ttsEngine.release()
    }
}
