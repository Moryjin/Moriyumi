package com.moryjin.moriyumi

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.data.MoriyumiBackupEngine
import com.moryjin.moriyumi.core.data.MoriyumiDiagramEngine
import com.moryjin.moriyumi.core.data.MoriyumiDocxEngine
import com.moryjin.moriyumi.core.data.MoriyumiGamificationEngine
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.MoriyumiMarkdownVaultEngine
import com.moryjin.moriyumi.core.data.NoteTemplate
import com.moryjin.moriyumi.core.database.MoriyumiStorage
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.DiagramDocument
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.IdeaTreeRewardTier
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.MoriyumiSettings
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.NoteSnapshot
import com.moryjin.moriyumi.core.model.NoteSummary
import com.moryjin.moriyumi.core.model.StickerDef
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.TagItem
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.media.MoriyumiTtsEngine
import com.moryjin.moriyumi.media.VoiceNoteRecorderPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class MoriyumiViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    val storage = MoriyumiStorage(appContext)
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
    val activeSummaries: StateFlow<List<NoteSummary>> = storage.activeSummaries.stateIn(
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
    val diagrams: StateFlow<List<DiagramDocument>> = storage.diagrams.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    private val _recentUnlockedSticker = MutableStateFlow<StickerDef?>(null)
    val recentUnlockedSticker: StateFlow<StickerDef?> = _recentUnlockedSticker.asStateFlow()

    private val _selectedFolderFilter = MutableStateFlow<String?>(null)
    val selectedFolderFilter: StateFlow<String?> = _selectedFolderFilter.asStateFlow()

    private val _selectedInlineTagFilter = MutableStateFlow<String?>(null)
    val selectedInlineTagFilter: StateFlow<String?> = _selectedInlineTagFilter.asStateFlow()

    // v5.1 Strict Focus Writing Timer & Daily Goal Celebrations
    data class FocusSessionUiState(
        val isActive: Boolean = false,
        val startedAtMs: Long = 0L,
        val elapsedSeconds: Long = 0L,
        val sessionWordsWritten: Int = 0,
        val lastReturnWarningsCount: Int = 0,
    )

    private val _focusSession = MutableStateFlow(FocusSessionUiState())
    val focusSession: StateFlow<FocusSessionUiState> = _focusSession.asStateFlow()

    private val _dailyGoalBannerMessage = MutableStateFlow<String?>(null)
    val dailyGoalBannerMessage: StateFlow<String?> = _dailyGoalBannerMessage.asStateFlow()

    private var focusTickerJob: Job? = null

    private var lastInteractionMs: Long = System.currentTimeMillis()

    init {
        viewModelScope.launch {
            val initialSettings = storage.settings.first()
            _isSettingsLoaded.value = true
            if (initialSettings.securityEnabled) {
                _isLocked.value = true
            }
            // Start 100% clean with zero demo data — and auto-clean untouched legacy starter items on upgrade
            val (existingNotes, existingFolders, existingTags) = storage.snapshotAllForBackup()
            val legacyDemoNoteIds = setOf("welcome-note-v4", "guide-wikilinks-v4", "starter-projects-v4")
            val legacyDemoFolderIds = setOf("folder-work", "folder-ideas", "folder-journal")
            val legacyDemoTagIds = setOf("tag-important", "tag-knowledge")

            val deletedDemoIds = mutableSetOf<String>()
            existingNotes.forEach { n ->
                if (n.id in legacyDemoNoteIds) {
                    storage.deleteNoteForever(n.id)
                    deletedDemoIds.add(n.id)
                }
            }
            if (deletedDemoIds.isNotEmpty()) {
                val remainingNotes = existingNotes.filterNot { it.id in deletedDemoIds }
                val usedFolders = remainingNotes.mapNotNull { it.folderId }.toSet()
                val usedTags = remainingNotes.flatMap { it.tagIds }.toSet()
                existingFolders.forEach { f ->
                    if (f.id in legacyDemoFolderIds && f.id !in usedFolders) {
                        storage.deleteFolder(f.id)
                    }
                }
                existingTags.forEach { t ->
                    if (t.id in legacyDemoTagIds && t.id !in usedTags) {
                        storage.deleteTag(t.id)
                    }
                }
                storage.updateSettings { s ->
                    s.copy(openTabIds = s.openTabIds.filterNot { it in deletedDemoIds })
                }
            }
        }
    }

    fun selectFolderFilter(folderId: String?) {
        _selectedFolderFilter.value = folderId
        if (folderId != null) _selectedInlineTagFilter.value = null
    }

    fun selectInlineTagFilter(tag: String?) {
        _selectedInlineTagFilter.value = tag
        if (tag != null) _selectedFolderFilter.value = null
    }

    fun clearWorkspaceFilters() {
        _selectedFolderFilter.value = null
        _selectedInlineTagFilter.value = null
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

    fun cycleThemeMode() {
        val entries = MoriyumiThemeMode.entries
        val next = entries[(entries.indexOf(settings.value.themeMode) + 1) % entries.size]
        setThemeMode(next)
    }

    fun setFontSize(sp: Float) {
        viewModelScope.launch { storage.updateSettings { it.copy(fontSizeSp = sp.coerceIn(13f, 28f)) } }
    }

    fun setVaultName(name: String) {
        viewModelScope.launch { storage.updateSettings { it.copy(vaultName = name) } }
    }

    fun setPinnedEmblem(stickerId: String) {
        viewModelScope.launch { storage.updateSettings { it.copy(pinnedEmblemId = stickerId) } }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { storage.updateSettings { it.copy(reduceMotion = enabled) } }
    }

    fun setQuietAchievements(quiet: Boolean) {
        viewModelScope.launch { storage.updateSettings { it.copy(quietAchievements = quiet) } }
    }

    fun markAchievementsSeen() {
        viewModelScope.launch {
            storage.updateGamification { cur ->
                if (cur.unseenAchievementsCount == 0) cur else cur.copy(unseenAchievementsCount = 0)
            }
        }
    }

    fun openTab(noteId: String) {
        viewModelScope.launch {
            storage.updateSettings { s ->
                val next = (listOf(noteId) + s.openTabIds.filterNot { it == noteId }).take(6)
                s.copy(openTabIds = next)
            }
        }
    }

    fun closeTab(noteId: String) {
        viewModelScope.launch {
            storage.updateSettings { s ->
                s.copy(openTabIds = s.openTabIds.filterNot { it == noteId })
            }
        }
    }

    fun dismissStickerBanner() {
        _recentUnlockedSticker.value = null
    }

    suspend fun searchActiveNoteIds(query: String): List<String> = withContext(Dispatchers.IO) {
        storage.searchActiveNoteIds(query.trim())
    }

    suspend fun createNewNote(
        folderId: String? = null,
        initialTitle: String = "",
        initialContent: String = "",
    ): String {
        val id = "note-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        storage.saveNote(
            NoteItem(
                id = id,
                title = initialTitle,
                content = initialContent,
                folderId = folderId,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        openTab(id)
        return id
    }

    suspend fun createNoteFromTemplate(template: NoteTemplate, folderId: String? = null): String {
        val today = dateKeyOffset(0)
        val time = currentTimeLabel()
        val dayAr = currentArabicDayName()
        val title = MoriyumiKnowledgeEngine.expandTemplate(template.defaultTitle, template.nameAr, today, time, dayAr)
        val body = MoriyumiKnowledgeEngine.expandTemplate(template.bodyTemplate, title, today, time, dayAr)
        return createNewNote(folderId = folderId, initialTitle = title, initialContent = body)
    }

    suspend fun openOrCreateDailyNote(dateKey: String = dateKeyOffset(0)): String {
        val title = MoriyumiKnowledgeEngine.dailyNoteTitle(dateKey)
        val existing = MoriyumiKnowledgeEngine.resolveTargetNote(title, activeNotes.value)
        if (existing != null) {
            openTab(existing.id)
            return existing.id
        }
        val journalFolder = folders.value.firstOrNull { it.name.contains("يوميات") }?.id
        // v6.0 «ريماي»: Clean empty body so ghost placeholder disappears on first keystroke!
        return createNewNote(folderId = journalFolder, initialTitle = title, initialContent = "")
    }

    suspend fun openOrCreateNoteByTitle(targetTitle: String, fallbackFolderId: String? = null): String {
        val clean = targetTitle.trim()
        val existing = MoriyumiKnowledgeEngine.resolveTargetNote(clean, activeNotes.value)
        if (existing != null) {
            openTab(existing.id)
            return existing.id
        }
        return createNewNote(
            folderId = fallbackFolderId,
            initialTitle = clean,
            initialContent = "",
        )
    }

    /**
     * Imports a Markdown (.md/.txt), Microsoft Word (.docx), or PDF (.pdf) document
     * 100% offline on Dispatchers.IO and saves it directly as a Moriyumi note.
     */
    suspend fun importDocumentFromUri(uri: Uri, folderId: String? = null): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = resolveFileName(uri)
                val lower = fileName.lowercase(Locale.ROOT)
                val mime = appContext.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)

                val imported = when {
                    lower.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                        appContext.contentResolver.openInputStream(uri)?.use { stream ->
                            MoriyumiDocxEngine.importDocx(stream, fileName).getOrThrow()
                        } ?: error("تعذر قراءة ملف Word")
                    }
                    lower.endsWith(".pdf") || mime.contains("pdf") -> {
                        appContext.contentResolver.openInputStream(uri)?.use { stream ->
                            MoriyumiPdfEngine.importPdfText(appContext, stream, fileName).getOrThrow()
                        } ?: error("تعذر قراءة ملف PDF")
                    }
                    else -> {
                        val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("تعذر قراءة الملف النصي")
                        MoriyumiMarkdownVaultEngine.importMarkdown(raw, fileName)
                    }
                }

                val attList = if (imported.sourceFormat == "PDF") {
                    listOf(
                        NoteAttachment(
                            id = "att-${UUID.randomUUID()}",
                            type = AttachmentType.PDF,
                            name = fileName,
                            uri = uri.toString(),
                        ),
                    )
                } else {
                    emptyList()
                }

                val id = "note-${UUID.randomUUID()}"
                val now = System.currentTimeMillis()
                storage.saveNote(
                    NoteItem(
                        id = id,
                        title = imported.title,
                        content = imported.content,
                        folderId = folderId,
                        attachments = attList,
                        createdAtMs = now,
                        updatedAtMs = now,
                    ),
                )
                openTab(id)

                // Unlock a celebratory milestone sticker on document import!
                var unlocked: StickerDef? = null
                storage.updateGamification { cur ->
                    val (next, st) = MoriyumiGamificationEngine.unlockMilestoneSticker(cur, StickerRarity.RARE)
                    unlocked = st
                    next
                }
                if (unlocked != null) {
                    _recentUnlockedSticker.value = unlocked
                }
                id to imported.title
            }
        }

    suspend fun exportVaultAsObsidianZip(output: OutputStream) = withContext(Dispatchers.IO) {
        val (notes, flds, _) = storage.snapshotAllForBackup()
        MoriyumiMarkdownVaultEngine.exportVaultAsObsidianZip(notes, flds, output)
    }

    private fun resolveFileName(uri: Uri): String {
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "مستند_مستورد.md"
    }

    fun linkUnlinkedMention(sourceNote: NoteItem, targetTitle: String) {
        viewModelScope.launch {
            val linked = MoriyumiKnowledgeEngine.linkFirstUnlinkedMention(sourceNote.content, targetTitle)
            if (linked != sourceNote.content) {
                storage.saveNote(sourceNote.copy(content = linked, updatedAtMs = System.currentTimeMillis()))
            }
        }
    }

    fun observeSnapshots(noteId: String): Flow<List<NoteSnapshot>> = storage.observeSnapshots(noteId)

    fun recordSnapshot(noteId: String, title: String, content: String) {
        viewModelScope.launch { storage.recordSnapshot(noteId, title, content) }
    }

    fun saveNoteWithGamification(
        note: NoteItem,
        previousWordCount: Int,
    ) {
        viewModelScope.launch {
            val autoTitle = if (note.title.isBlank() && note.content.isNotBlank()) {
                deriveDisplayTitle("", note.content)
            } else {
                note.title
            }
            val updated = note.copy(title = autoTitle, updatedAtMs = System.currentTimeMillis())
            storage.saveNote(updated)
            MoriyumiVisualWidgets.refreshAll(
                context = appContext,
                activeNotes = activeNotes.value,
                claimedTreeIds = gamification.value.completedTreeIds.toSet(),
                streakDays = gamification.value.currentStreak,
            )
            val deltaWords = (updated.wordCount - previousWordCount).coerceAtLeast(0)
            if (deltaWords > 0) {
                val today = dateKeyOffset(0)
                val yesterday = dateKeyOffset(-1)
                var newlyUnlocked: StickerDef? = null
                var newlyMetGoal: Pair<Int, Int>? = null
                var escalatedGoalTo: Int? = null
                storage.updateGamification { cur ->
                    val wasMetBefore = cur.dailyGoalLastMetDate == today
                    val oldGoal = cur.dailyWordGoal
                    val (nextState, unlocked) = MoriyumiGamificationEngine.recordWritingSession(cur, deltaWords, today, yesterday)
                    newlyUnlocked = unlocked
                    if (!wasMetBefore && nextState.dailyGoalLastMetDate == today) {
                        newlyMetGoal = nextState.dailyGoalStreak to oldGoal
                        if (nextState.dailyWordGoal > oldGoal) {
                            escalatedGoalTo = nextState.dailyWordGoal
                        }
                    }
                    if (previousWordCount < 1000 && updated.wordCount >= 1000 && newlyUnlocked == null) {
                        val (epicState, epicSticker) = MoriyumiGamificationEngine.unlockMilestoneSticker(nextState, StickerRarity.EPIC)
                        newlyUnlocked = epicSticker
                        epicState
                    } else {
                        nextState
                    }
                }
                if (_focusSession.value.isActive) {
                    _focusSession.value = _focusSession.value.copy(
                        sessionWordsWritten = _focusSession.value.sessionWordsWritten + deltaWords,
                    )
                    syncFocusPrefsWithCurrentState()
                }
                val isQuiet = settings.value.quietAchievements
                if (newlyUnlocked != null && !isQuiet) {
                    _recentUnlockedSticker.value = newlyUnlocked
                }
                if (!isQuiet) {
                    newlyMetGoal?.let { (streakDays, metGoal) ->
                        val escNote = escalatedGoalTo?.let { " · تم ترقية هدفك القادم تلقائياً إلى $it كلمة!" }.orEmpty()
                        _dailyGoalBannerMessage.value = "أنجزت هدف اليوم ($metGoal كلمة)! ستريك: $streakDays يوم (+120 XP)$escNote"
                    }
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
        viewModelScope.launch {
            storage.saveNote(note.copy(isTrashed = true, trashedAtMs = System.currentTimeMillis()))
            closeTab(note.id)
        }
    }

    fun restoreFromTrash(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isTrashed = false, trashedAtMs = null, updatedAtMs = System.currentTimeMillis())) }
    }

    fun deleteForever(noteId: String) {
        viewModelScope.launch {
            storage.deleteNoteForever(noteId)
            closeTab(noteId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch { storage.emptyTrash() }
    }

    fun createFolder(name: String, colorHex: String = "#7BE3FF") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { storage.saveFolder(FolderItem("folder-${UUID.randomUUID()}", clean, colorHex)) }
    }

    suspend fun createFolderAndReturnId(name: String, colorHex: String = "#7BE3FF"): String? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val id = "folder-${UUID.randomUUID()}"
        storage.saveFolder(FolderItem(id, clean, colorHex))
        return id
    }

    fun renameFolder(folder: FolderItem, newName: String, newColorHex: String = folder.colorHex) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { storage.saveFolder(folder.copy(name = clean, colorHex = newColorHex)) }
    }

    fun moveNoteToFolder(note: NoteItem, targetFolderId: String?) {
        viewModelScope.launch {
            storage.saveNote(note.copy(folderId = targetFolderId, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun deleteFolder(id: String) {
        viewModelScope.launch {
            if (_selectedFolderFilter.value == id) _selectedFolderFilter.value = null
            storage.deleteFolder(id)
        }
    }

    fun createTag(name: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { storage.saveTag(TagItem("tag-${UUID.randomUUID()}", clean, colorHex)) }
    }

    fun deleteTag(id: String) {
        viewModelScope.launch { storage.deleteTag(id) }
    }

    // ===== Moriyumi v6.0 «ريماي»: Multi-Tree, Multi-Shape, Placed & Photo-Rich Idea Forest =====
    suspend fun plantSeedIdea(
        title: String,
        wordGoal: Int = IdeaTreeGrowthEngine.DEFAULT_GOAL_SILVER,
        visualStyle: com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle = com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle.ORGANIC_TREE,
    ): String {
        val id = "seed-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifBlank { "بذرة فكرة جديدة" }
        val note = NoteItem(
            id = id,
            title = cleanTitle,
            content = "",
            folderId = _selectedFolderFilter.value,
            treeId = id,
            parentNoteId = null,
            treeWordGoal = wordGoal.coerceIn(500, 1000),
            treeVisualStyle = visualStyle.name,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        openTab(id)
        return id
    }

    fun convertNoteToSeedTree(
        note: NoteItem,
        wordGoal: Int = IdeaTreeGrowthEngine.DEFAULT_GOAL_SILVER,
        visualStyle: com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle = com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle.ORGANIC_TREE,
    ) {
        viewModelScope.launch {
            if (!note.treeId.isNullOrBlank()) return@launch
            storage.saveNote(
                note.copy(
                    treeId = note.id,
                    parentNoteId = null,
                    treeWordGoal = wordGoal.coerceIn(500, 1000),
                    treeVisualStyle = visualStyle.name,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun growBranchNote(
        parentNote: NoteItem,
        branchTitle: String,
        slotIndex: Int = -1,
    ): String {
        val tid = parentNote.treeId ?: parentNote.id
        if (parentNote.treeId == null) {
            storage.saveNote(parentNote.copy(treeId = tid, parentNoteId = null))
        }
        val cleanTitle = branchTitle.trim().ifBlank { "غصن فكرة جديد" }
        val branchId = "branch-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val branchNote = NoteItem(
            id = branchId,
            title = cleanTitle,
            content = "",
            folderId = parentNote.folderId,
            treeId = tid,
            parentNoteId = parentNote.id,
            treeWordGoal = parentNote.treeWordGoal,
            treeVisualStyle = parentNote.treeVisualStyle,
            treeNodeSlot = slotIndex,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(branchNote)
        openTab(branchId)
        return branchId
    }

    fun attachExistingNoteToTree(
        note: NoteItem,
        treeId: String,
        parentNoteId: String,
        slotIndex: Int = -1,
    ) {
        viewModelScope.launch {
            if (note.id == parentNoteId) return@launch
            storage.saveNote(
                note.copy(
                    treeId = treeId,
                    parentNoteId = parentNoteId,
                    treeNodeSlot = slotIndex,
                    treeNodePosX = null,
                    treeNodePosY = null,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun updateTreeVisualStyle(treeId: String, style: com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle) {
        viewModelScope.launch {
            val members = activeNotes.value.filter { it.treeId == treeId }
            val root = members.firstOrNull { it.parentNoteId == null } ?: members.firstOrNull() ?: return@launch
            val updatedRoot = root.copy(treeVisualStyle = style.name, updatedAtMs = System.currentTimeMillis())
            storage.saveNote(updatedRoot)
            val refreshedNotes = activeNotes.value.map { if (it.id == updatedRoot.id) updatedRoot else it }
            MoriyumiVisualWidgets.refreshAll(appContext, refreshedNotes, gamification.value.completedTreeIds.toSet(), gamification.value.currentStreak)
        }
    }

    fun updateTreeNodePlacement(
        noteId: String,
        newParentNoteId: String?,
        slotIndex: Int = -1,
        posX: Float? = null,
        posY: Float? = null,
    ) {
        viewModelScope.launch {
            val current = storage.getNoteById(noteId) ?: return@launch
            if (newParentNoteId == noteId) return@launch
            storage.saveNote(
                current.copy(
                    parentNoteId = newParentNoteId,
                    treeNodeSlot = slotIndex,
                    treeNodePosX = posX?.coerceIn(0.06f, 0.94f),
                    treeNodePosY = posY?.coerceIn(0.08f, 0.92f),
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun updateTreeNodeImage(noteId: String, imageUri: String?) {
        viewModelScope.launch {
            val current = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(current.copy(treeNodeImageUri = imageUri, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun removeNoteFromTree(noteId: String) {
        viewModelScope.launch {
            val current = storage.getNoteById(noteId) ?: return@launch
            if (current.parentNoteId == null) return@launch
            storage.saveNote(
                current.copy(
                    treeId = null,
                    parentNoteId = null,
                    treeNodeSlot = -1,
                    treeNodePosX = null,
                    treeNodePosY = null,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun claimIdeaTreeReward(status: IdeaTreeStatus): StickerDef? {
        if (!status.canClaimReward) return null
        var awardedSticker: StickerDef? = null
        storage.updateGamification { cur ->
            if (status.treeId in cur.completedTreeIds) return@updateGamification cur
            val isGold = status.rewardTier == IdeaTreeRewardTier.GOLD_1000
            val stickerId = IdeaTreeGrowthEngine.pickRewardStickerId(cur.completedTreeIds.size, isGold)
            awardedSticker = MORIYUMI_STICKERS_POOL.firstOrNull { it.id == stickerId }
            val nextStickers = if (stickerId in cur.unlockedStickerIds) cur.unlockedStickerIds else cur.unlockedStickerIds + stickerId
            cur.copy(
                totalXp = cur.totalXp + status.rewardTier.xpBonus,
                unlockedStickerIds = nextStickers,
                completedTreeIds = cur.completedTreeIds + status.treeId,
            )
        }
        awardedSticker?.let { _recentUnlockedSticker.value = it }
        return awardedSticker
    }

    // ===== Moriyumi v5.0: Diagram & Flowchart Studio =====
    suspend fun createNewDiagram(title: String): String {
        val doc = MoriyumiDiagramEngine.createStarterDiagram(title)
        storage.saveDiagram(doc)
        return doc.id
    }

    fun saveDiagram(diagram: DiagramDocument) {
        viewModelScope.launch { storage.saveDiagram(diagram.copy(updatedAtMs = System.currentTimeMillis())) }
    }

    fun deleteDiagram(id: String) {
        viewModelScope.launch { storage.deleteDiagram(id) }
    }

    fun recordDriveBackupSuccess() {
        viewModelScope.launch {
            storage.updateSettings { it.copy(lastDriveBackupAtMs = System.currentTimeMillis()) }
        }
    }

    // ===== Moriyumi v5.1: Strict Focus Writing Timer, Daily Word Goal & Guided Tour =====
    fun dismissDailyGoalBanner() {
        _dailyGoalBannerMessage.value = null
    }

    fun startFocusWritingSession() {
        val now = System.currentTimeMillis()
        val s = settings.value
        val g = gamification.value
        val todayWords = g.wordsWrittenOn(todayDateKey())
        WritingFocusAlarmScheduler.startSession(
            context = appContext,
            graceMinutes = s.focusLeaveGraceMinutes,
            repeatMinutes = s.focusRepeatWarningMinutes,
            customMessage = s.focusCustomReturnMessage,
            todayWords = todayWords,
            dailyGoal = g.dailyWordGoal,
        )
        _focusSession.value = FocusSessionUiState(
            isActive = true,
            startedAtMs = now,
            elapsedSeconds = 0L,
            sessionWordsWritten = 0,
            lastReturnWarningsCount = 0,
        )
        startFocusTicker(now)
    }

    fun stopFocusWritingSession() {
        focusTickerJob?.cancel()
        focusTickerJob = null
        WritingFocusAlarmScheduler.stopSession(appContext)
        _focusSession.value = FocusSessionUiState(isActive = false)
    }

    fun onAppMovedToBackground() {
        if (!_focusSession.value.isActive) return
        val s = settings.value
        val g = gamification.value
        WritingFocusAlarmScheduler.onAppMovedToBackground(
            context = appContext,
            graceMinutes = s.focusLeaveGraceMinutes,
            repeatMinutes = s.focusRepeatWarningMinutes,
            customMessage = s.focusCustomReturnMessage,
            todayWords = g.wordsWrittenOn(todayDateKey()),
            dailyGoal = g.dailyWordGoal,
        )
    }

    fun onAppReturnedToForeground() {
        val persistedActive = WritingFocusAlarmScheduler.isPersistedSessionActive(appContext)
        val warningsFired = WritingFocusAlarmScheduler.onAppReturnedToForeground(appContext)
        if (_focusSession.value.isActive && !persistedActive) {
            // User tapped "إيقاف المؤقت" directly from the notification action
            stopFocusWritingSession()
        } else if (_focusSession.value.isActive && warningsFired > 0) {
            _focusSession.value = _focusSession.value.copy(lastReturnWarningsCount = warningsFired)
        }
    }

    fun updateFocusTimerSettings(
        graceMinutes: Int,
        repeatMinutes: Int,
        customReturnMessage: String,
    ) {
        val safeGrace = graceMinutes.coerceIn(1, 30)
        val safeRepeat = repeatMinutes.coerceIn(1, 30)
        val cleanMsg = customReturnMessage.trim().take(240)
        viewModelScope.launch {
            storage.updateSettings {
                it.copy(
                    focusLeaveGraceMinutes = safeGrace,
                    focusRepeatWarningMinutes = safeRepeat,
                    focusCustomReturnMessage = cleanMsg,
                )
            }
            if (_focusSession.value.isActive) {
                val g = gamification.value
                WritingFocusAlarmScheduler.syncSessionMetadata(
                    context = appContext,
                    graceMinutes = safeGrace,
                    repeatMinutes = safeRepeat,
                    customMessage = cleanMsg,
                    todayWords = g.wordsWrittenOn(todayDateKey()),
                    dailyGoal = g.dailyWordGoal,
                )
            }
        }
    }

    fun updateDailyGoalSettings(
        dailyWordGoal: Int,
        autoIncreaseEnabled: Boolean,
        increaseStep: Int,
        increaseEveryDays: Int,
    ) {
        viewModelScope.launch {
            storage.updateGamification { cur ->
                MoriyumiGamificationEngine.updateDailyGoalConfig(
                    current = cur,
                    dailyWordGoal = dailyWordGoal,
                    autoIncreaseEnabled = autoIncreaseEnabled,
                    increaseStep = increaseStep,
                    increaseEveryDays = increaseEveryDays,
                )
            }
            if (_focusSession.value.isActive) {
                syncFocusPrefsWithCurrentState()
            }
        }
    }

    fun completeOnboardingTour() {
        viewModelScope.launch {
            storage.updateSettings { it.copy(hasCompletedOnboardingTour = true) }
        }
    }

    fun replayOnboardingTour() {
        viewModelScope.launch {
            storage.updateSettings { it.copy(hasCompletedOnboardingTour = false) }
        }
    }

    private fun startFocusTicker(startedAtMs: Long) {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (_focusSession.value.isActive) {
                val elapsed = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(0L)
                _focusSession.value = _focusSession.value.copy(elapsedSeconds = elapsed)
                delay(1_000L)
            }
        }
    }

    private fun syncFocusPrefsWithCurrentState() {
        val s = settings.value
        val g = gamification.value
        WritingFocusAlarmScheduler.syncSessionMetadata(
            context = appContext,
            graceMinutes = s.focusLeaveGraceMinutes,
            repeatMinutes = s.focusRepeatWarningMinutes,
            customMessage = s.focusCustomReturnMessage,
            todayWords = g.wordsWrittenOn(todayDateKey()),
            dailyGoal = g.dailyWordGoal,
        )
    }

    suspend fun exportBackupJson(passphrase: String? = null): String {
        val (notes, flds, tgs) = storage.snapshotAllForBackup()
        val gam = storage.currentGamificationOnce()
        val allDiagrams = storage.getAllDiagramsOnce()
        val raw = MoriyumiBackupEngine.encode(
            MoriyumiBackupBundle(
                version = 5,
                notes = notes,
                folders = flds,
                tags = tgs,
                diagrams = allDiagrams,
                gamification = gam,
            ),
        )
        return if (!passphrase.isNullOrBlank()) MoriyumiSecurityEngine.encryptAesGcmHex(raw, passphrase) else raw
    }

    suspend fun importBackupJson(payload: String, passphrase: String? = null): Result<Int> = runCatching {
        val plain = if (payload.trim().startsWith("MYV2:")) {
            require(!passphrase.isNullOrBlank()) { "هذه النسخة مشفّرة وتتطلب كلمة المرور" }
            MoriyumiSecurityEngine.decryptAesGcmHex(payload, passphrase).getOrThrow()
        } else {
            payload
        }
        val bundle = MoriyumiBackupEngine.decode(plain).getOrThrow()
        storage.restoreFromBackup(bundle.notes, bundle.folders, bundle.tags, bundle.gamification, bundle.diagrams)
        bundle.notes.size
    }

    fun todayDateKey(): String = dateKeyOffset(0)

    fun lastDaysKeys(days: Int = 84): List<String> =
        ((days - 1) downTo 0).map { offset -> dateKeyOffset(-offset) }

    private fun dateKeyOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysOffset) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun currentTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    private fun currentArabicDayName(): String {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الاثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            else -> "الجمعة"
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorder.release()
        ttsEngine.release()
    }
}
