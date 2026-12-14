package com.moryjin.vaelith.desktop.state

import com.moryjin.moriyumi.core.data.BookCompilerEngine
import com.moryjin.moriyumi.core.data.ChecklistEngine
import com.moryjin.moriyumi.core.data.MoriyumiDocxEngine
import com.moryjin.moriyumi.core.data.MoriyumiGamificationEngine
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.KanbanStatus
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.NoteKind
import com.moryjin.moriyumi.core.model.NoteSnapshot
import com.moryjin.moriyumi.core.model.NoteSummary
import com.moryjin.moriyumi.core.model.countWords
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.storage.isLocalAttachmentAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class NotesFilterState(
    val query: String = "",
    val folderId: String? = null,
    val colorHex: String? = null,
    val moodEmoji: String? = null,
    val onlyFavorites: Boolean = false,
    val noteKind: NoteKind? = null,
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            folderId != null ||
            colorHex != null ||
            moodEmoji != null ||
            onlyFavorites ||
            noteKind != null
}

data class NoteEditorSession(
    val note: NoteItem,
    val isDirty: Boolean = false,
    val saveStatusText: String = "محفوظ تلقائياً",
    val splitPreview: Boolean = false,
    val zenMode: Boolean = false,
    val isTimeCapsuleLocked: Boolean = false,
    val snapshots: List<NoteSnapshot> = emptyList(),
    val backlinks: List<NoteSummary> = emptyList(),
)

/**
 * Central reactive controller coordinating Notes Studio filtering, debounced auto-save,
 * checklists, snapshots, SEC-03 secret locking, time capsules, attachment relinking,
 * Book Compiler, and workspace tab synchronization.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DesktopVaultController(
    val repo: DesktopVaultRepository,
    val backupService: VaelithBackupService,
    val mirrorService: DesktopMarkdownMirrorService,
    val tabs: TabsCoordinator,
    val storageMode: VaultStorageMode,
    val scope: CoroutineScope,
    private val nowProvider: () -> Long = System::currentTimeMillis,
    private val searchDebounceMs: Long = 160L,
) {
    private val _filterState = MutableStateFlow(NotesFilterState())
    val filterState: StateFlow<NotesFilterState> = _filterState.asStateFlow()

    private val _filteredSummaries = MutableStateFlow<List<NoteSummary>>(repo.activeSummaries.value)
    val filteredSummaries: StateFlow<List<NoteSummary>> = _filteredSummaries.asStateFlow()

    private val _activeEditor = MutableStateFlow<NoteEditorSession?>(null)
    val activeEditor: StateFlow<NoteEditorSession?> = _activeEditor.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isInspectorVisible = MutableStateFlow(repo.settings.value.inspectorVisible)
    val isInspectorVisible: StateFlow<Boolean> = _isInspectorVisible.asStateFlow()

    private val _pendingMoriImportPath = MutableStateFlow<Path?>(null)
    val pendingMoriImportPath: StateFlow<Path?> = _pendingMoriImportPath.asStateFlow()

    private val saveMutex = Mutex()
    private var autoSaveJob: Job? = null
    private var statusClearJob: Job? = null
    private var lastSavedWordCountByNoteId = HashMap<String, Int>()

    init {
        scope.launch {
            combine(repo.activeSummaries, _filterState) { summaries, filter ->
                summaries to filter
            }.collectLatest { (summaries, filter) ->
                val trimmedQuery = filter.query.trim()
                val matchedIds: Set<String>? = if (trimmedQuery.isNotEmpty()) {
                    if (searchDebounceMs > 0L) {
                        delay(searchDebounceMs)
                    }
                    runCatching { repo.searchActiveNoteIds(trimmedQuery).toSet() }
                        .getOrDefault(emptySet())
                } else {
                    null
                }
                _filteredSummaries.value = applyFilters(summaries, filter, matchedIds)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Filters & Layout Controls
    // -------------------------------------------------------------------------

    fun updateFilter(transform: (NotesFilterState) -> NotesFilterState) {
        _filterState.update(transform)
    }

    fun setSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun setFolderFilter(folderId: String?) {
        _filterState.update { it.copy(folderId = folderId) }
    }

    fun setColorFilter(colorHex: String?) {
        _filterState.update { it.copy(colorHex = colorHex) }
    }

    fun setMoodFilter(moodEmoji: String?) {
        _filterState.update { it.copy(moodEmoji = moodEmoji) }
    }

    fun setOnlyFavoritesFilter(onlyFavorites: Boolean) {
        _filterState.update { it.copy(onlyFavorites = onlyFavorites) }
    }

    fun setNoteKindFilter(noteKind: NoteKind?) {
        _filterState.update { it.copy(noteKind = noteKind) }
    }

    fun clearFilters() {
        _filterState.value = NotesFilterState()
    }

    fun toggleInspector() {
        setInspectorVisible(!_isInspectorVisible.value)
    }

    fun setInspectorVisible(visible: Boolean) {
        _isInspectorVisible.value = visible
        scope.launch {
            runCatching { repo.updateSettings { it.copy(inspectorVisible = visible) } }
        }
    }

    fun toggleSplitPreview() {
        _activeEditor.update { session ->
            session?.copy(splitPreview = !session.splitPreview)
        }
    }

    fun toggleZenMode() {
        _activeEditor.update { session ->
            session?.copy(zenMode = !session.zenMode)
        }
    }

    fun postStatusMessage(message: String) {
        _statusMessage.value = message
        statusClearJob?.cancel()
        statusClearJob = scope.launch {
            delay(4_000L)
            if (_statusMessage.value == message) {
                _statusMessage.value = null
            }
        }
    }

    fun clearStatusMessage() {
        statusClearJob?.cancel()
        _statusMessage.value = null
    }

    fun clearPendingMoriImport() {
        _pendingMoriImportPath.value = null
    }

    // -------------------------------------------------------------------------
    // Note Lifecycle
    // -------------------------------------------------------------------------

    suspend fun createNewNote(
        kind: NoteKind = NoteKind.TEXT,
        folderId: String? = null,
        templateContent: String? = null,
        initialTitle: String = "",
    ): NoteItem {
        flushPendingSave()
        val now = nowProvider()
        val note = NoteItem(
            id = UUID.randomUUID().toString(),
            title = initialTitle,
            content = templateContent.orEmpty(),
            folderId = folderId,
            noteKind = kind,
            createdAtMs = now,
            updatedAtMs = now,
        )
        repo.upsertNote(note)
        lastSavedWordCountByNoteId[note.id] = note.wordCount
        val prevSplit = _activeEditor.value?.splitPreview ?: false
        val prevZen = _activeEditor.value?.zenMode ?: false
        _activeEditor.value = NoteEditorSession(
            note = note,
            isDirty = false,
            saveStatusText = "محفوظ تلقائياً",
            splitPreview = prevSplit,
            zenMode = prevZen,
            isTimeCapsuleLocked = false,
            snapshots = emptyList(),
            backlinks = emptyList(),
        )
        tabs.openNote(note.id, deriveDisplayTitle(note.title, note.content))
        return note
    }

    suspend fun openNote(noteId: String, unlockSecret: Boolean = false) {
        val current = _activeEditor.value
        if (current != null && current.note.id != noteId && current.isDirty) {
            saveActiveNoteNow(createSnapshot = false)
        }
        val loaded = repo.getNoteById(noteId, unlockSecret = unlockSecret) ?: return
        val now = nowProvider()
        val isTimeCapsuleLocked = loaded.timeCapsuleUnlockAtMs?.let { it > now } == true
        val snapshots = if (loaded.isSecretLocked) emptyList() else repo.getSnapshotsForNote(noteId)
        val backlinks = computeBacklinks(loaded)
        if (!loaded.isLockedContentUnavailable) {
            lastSavedWordCountByNoteId[loaded.id] = loaded.wordCount
        }
        val prevSplit = current?.splitPreview ?: false
        val prevZen = current?.zenMode ?: false
        _activeEditor.value = NoteEditorSession(
            note = loaded,
            isDirty = false,
            saveStatusText = "محفوظ تلقائياً",
            splitPreview = prevSplit,
            zenMode = prevZen,
            isTimeCapsuleLocked = isTimeCapsuleLocked,
            snapshots = snapshots,
            backlinks = backlinks,
        )
        val tabTitle = if (loaded.isSecretLocked) {
            "ملاحظة سرّية"
        } else {
            deriveDisplayTitle(loaded.title, loaded.content)
        }
        tabs.openNote(loaded.id, tabTitle)
    }

    fun updateActiveNote(transform: (NoteItem) -> NoteItem) {
        val session = _activeEditor.value ?: return
        if (session.isTimeCapsuleLocked || session.note.isLockedContentUnavailable) {
            return
        }
        val transformed = transform(session.note).copy(updatedAtMs = nowProvider())
        val isTimeCapsuleLocked = transformed.timeCapsuleUnlockAtMs?.let { it > nowProvider() } == true
        _activeEditor.value = session.copy(
            note = transformed,
            isDirty = true,
            saveStatusText = "جارٍ الحفظ...",
            isTimeCapsuleLocked = isTimeCapsuleLocked,
        )
        val tabTitle = if (transformed.isSecretLocked) {
            "ملاحظة سرّية"
        } else {
            deriveDisplayTitle(transformed.title, transformed.content)
        }
        tabs.updateNoteTitle(transformed.id, tabTitle)
        scheduleAutoSave()
    }

    suspend fun saveActiveNoteNow(createSnapshot: Boolean = false) {
        autoSaveJob?.cancel()
        autoSaveJob = null
        saveMutex.withLock {
            val session = _activeEditor.value ?: return
            val noteToSave = session.note
            repo.upsertNote(noteToSave)

            if (!noteToSave.isSecretLocked && !noteToSave.isLockedContentUnavailable) {
                recordWritingDelta(noteToSave)
            }

            if (createSnapshot && !noteToSave.isSecretLocked && !noteToSave.isLockedContentUnavailable) {
                repo.createSnapshot(noteToSave)
            }

            maybeMirrorNote(noteToSave)

            val refreshedSnapshots = if (noteToSave.isSecretLocked) {
                emptyList()
            } else {
                repo.getSnapshotsForNote(noteToSave.id)
            }
            val refreshedBacklinks = computeBacklinks(noteToSave)
            val isCapsuleLocked = noteToSave.timeCapsuleUnlockAtMs?.let { it > nowProvider() } == true

            _activeEditor.update { current ->
                if (current == null || current.note.id != noteToSave.id) {
                    current
                } else {
                    val stillDirty = current.note != noteToSave
                    current.copy(
                        isDirty = stillDirty,
                        saveStatusText = if (stillDirty) "جارٍ الحفظ..." else "محفوظ تلقائياً",
                        isTimeCapsuleLocked = isCapsuleLocked,
                        snapshots = refreshedSnapshots,
                        backlinks = refreshedBacklinks,
                    )
                }
            }
            if (createSnapshot) {
                postStatusMessage("تم حفظ لقطة جديدة من الملاحظة")
            }
        }
    }

    suspend fun flushPendingSave() {
        val current = _activeEditor.value
        if (current != null && current.isDirty) {
            saveActiveNoteNow(createSnapshot = false)
        }
    }

    // -------------------------------------------------------------------------
    // Checklists
    // -------------------------------------------------------------------------

    suspend fun toggleChecklistItem(itemId: String) {
        val session = _activeEditor.value ?: return
        if (session.isTimeCapsuleLocked || session.note.isLockedContentUnavailable) return
        val updatedItems = ChecklistEngine.toggleItem(session.note.checklistItems, itemId)
        val updated = session.note.copy(
            checklistItems = updatedItems,
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
    }

    suspend fun addChecklistItem(text: String) {
        val session = _activeEditor.value ?: return
        if (session.isTimeCapsuleLocked || session.note.isLockedContentUnavailable) return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val updatedItems = ChecklistEngine.addItem(session.note.checklistItems, clean)
        val updated = session.note.copy(
            noteKind = NoteKind.CHECKLIST,
            checklistItems = updatedItems,
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
    }

    suspend fun removeChecklistItem(itemId: String) {
        val session = _activeEditor.value ?: return
        if (session.isTimeCapsuleLocked || session.note.isLockedContentUnavailable) return
        val updatedItems = ChecklistEngine.removeItem(session.note.checklistItems, itemId)
        val updated = session.note.copy(
            checklistItems = updatedItems,
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
    }

    suspend fun clearCompletedChecklistItems() {
        val session = _activeEditor.value ?: return
        if (session.isTimeCapsuleLocked || session.note.isLockedContentUnavailable) return
        val updatedItems = ChecklistEngine.clearCompleted(session.note.checklistItems)
        val updated = session.note.copy(
            checklistItems = updatedItems,
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
    }

    fun toggleMarkdownChecklistLine(lineIndex: Int) {
        updateActiveNote { note ->
            val lines = note.content.lines().toMutableList()
            if (lineIndex !in lines.indices) return@updateActiveNote note
            val line = lines[lineIndex]
            val unchecked = Regex("""^(\s*[-*]\s*)\[ ](\s*.*)$""")
            val checked = Regex("""^(\s*[-*]\s*)\[[xX]](\s*.*)$""")
            lines[lineIndex] = when {
                unchecked.matches(line) -> unchecked.replace(line, "$1[x]$2")
                checked.matches(line) -> checked.replace(line, "$1[ ]$2")
                else -> line
            }
            note.copy(content = lines.joinToString("\n"))
        }
    }

    // -------------------------------------------------------------------------
    // Note Properties: Pin, Favorite, Secret Lock, Color, Mood, Kanban, Folder, Time Capsule
    // -------------------------------------------------------------------------

    suspend fun togglePin(noteId: String? = null) {
        mutateNoteMetadata(noteId) { it.copy(isPinned = !it.isPinned) }
    }

    suspend fun toggleFavorite(noteId: String? = null) {
        mutateNoteMetadata(noteId) { it.copy(isFavorite = !it.isFavorite) }
    }

    suspend fun toggleSecretLock() {
        val session = _activeEditor.value ?: return
        val note = session.note
        if (note.isSecretLocked) {
            if (note.isLockedContentUnavailable) {
                postStatusMessage("افتح الملاحظة السرّية أولاً لإلغاء التشفير")
                return
            }
            val unlockedPlain = note.copy(
                isSecretLocked = false,
                isLockedContentUnavailable = false,
                updatedAtMs = nowProvider(),
            )
            repo.upsertNote(unlockedPlain)
            _activeEditor.value = session.copy(
                note = unlockedPlain,
                isDirty = false,
                saveStatusText = "محفوظ تلقائياً",
                snapshots = repo.getSnapshotsForNote(unlockedPlain.id),
                backlinks = computeBacklinks(unlockedPlain),
            )
            tabs.updateNoteTitle(unlockedPlain.id, deriveDisplayTitle(unlockedPlain.title, unlockedPlain.content))
            postStatusMessage("تم إلغاء القفل السرّي للملاحظة")
        } else {
            val encrypted = note.copy(
                isSecretLocked = true,
                isLockedContentUnavailable = false,
                updatedAtMs = nowProvider(),
            )
            repo.upsertNote(encrypted)
            val lockedStub = repo.getNoteById(encrypted.id, unlockSecret = false)
                ?: encrypted.copy(
                    title = "",
                    content = "",
                    checklistItems = emptyList(),
                    attachments = emptyList(),
                    isLockedContentUnavailable = true,
                )
            _activeEditor.value = session.copy(
                note = lockedStub,
                isDirty = false,
                saveStatusText = "مشفّرة ومقفلة",
                snapshots = emptyList(),
                backlinks = emptyList(),
            )
            tabs.updateNoteTitle(lockedStub.id, "ملاحظة سرّية")
            postStatusMessage("تم تشفير الملاحظة وحمايتها بقفل سرّي")
        }
    }

    suspend fun lockActiveSecretNoteView() {
        val session = _activeEditor.value ?: return
        if (!session.note.isSecretLocked) return
        flushPendingSave()
        openNote(session.note.id, unlockSecret = false)
    }

    suspend fun setNoteColor(hex: String?, noteId: String? = null) {
        mutateNoteMetadata(noteId) { it.copy(colorHex = hex) }
    }

    suspend fun setNoteMood(mood: String?) {
        mutateNoteMetadata(null) { it.copy(moodEmoji = mood) }
    }

    suspend fun setNoteKanban(status: KanbanStatus) {
        mutateNoteMetadata(null) { it.copy(kanbanStatus = status) }
    }

    suspend fun setNoteFolder(folderId: String?, noteId: String? = null) {
        mutateNoteMetadata(noteId) { it.copy(folderId = folderId) }
    }

    suspend fun setNoteKind(kind: NoteKind) {
        mutateNoteMetadata(null) { it.copy(noteKind = kind) }
    }

    suspend fun setTimeCapsule(unlockAtMs: Long?) {
        val session = _activeEditor.value ?: return
        if (session.note.isLockedContentUnavailable) return
        val updated = session.note.copy(
            timeCapsuleUnlockAtMs = unlockAtMs,
            updatedAtMs = nowProvider(),
        )
        repo.upsertNote(updated)
        val isLocked = unlockAtMs != null && unlockAtMs > nowProvider()
        _activeEditor.value = session.copy(
            note = updated,
            isDirty = false,
            saveStatusText = "محفوظ تلقائياً",
            isTimeCapsuleLocked = isLocked,
        )
        postStatusMessage(
            if (isLocked) "تم إغلاق كبسولة الزمن حتى الموعد المحدد" else "تم إلغاء كبسولة الزمن",
        )
    }

    suspend fun restoreSnapshot(snapshot: NoteSnapshot) {
        val session = _activeEditor.value
        val target = if (session != null && session.note.id == snapshot.noteId) {
            session.note
        } else {
            repo.getNoteById(snapshot.noteId, unlockSecret = false) ?: return
        }
        if (target.isSecretLocked) return

        val restored = target.copy(
            title = snapshot.title,
            content = snapshot.content,
            updatedAtMs = nowProvider(),
        )
        repo.upsertNote(restored)
        val refreshedSnapshots = repo.getSnapshotsForNote(restored.id)
        val refreshedBacklinks = computeBacklinks(restored)
        _activeEditor.value = (session ?: NoteEditorSession(restored)).copy(
            note = restored,
            isDirty = false,
            saveStatusText = "محفوظ تلقائياً",
            snapshots = refreshedSnapshots,
            backlinks = refreshedBacklinks,
        )
        tabs.updateNoteTitle(restored.id, deriveDisplayTitle(restored.title, restored.content))
        postStatusMessage("تمت استعادة النسخة السابقة بنجاح")
    }

    // -------------------------------------------------------------------------
    // Attachments & Drag-and-Drop Imports (Review Focus #3)
    // -------------------------------------------------------------------------

    fun isAttachmentAvailable(uri: String): Boolean =
        isLocalAttachmentAvailable(repo.vaultDir, uri)

    suspend fun attachLocalFile(source: Path): NoteAttachment {
        val session = _activeEditor.value
            ?: run {
                createNewNote(kind = NoteKind.TEXT, folderId = _filterState.value.folderId)
                _activeEditor.value!!
            }
        require(!session.note.isLockedContentUnavailable && !session.isTimeCapsuleLocked) {
            "Cannot attach file to a locked note"
        }
        val type = detectAttachmentType(source)
        val saved = repo.saveAttachmentFromFile(source, type)
        val updated = session.note.copy(
            attachments = session.note.attachments + saved,
            sourcePdfUri = if (type == AttachmentType.PDF && session.note.sourcePdfUri.isNullOrBlank()) {
                saved.uri
            } else {
                session.note.sourcePdfUri
            },
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
        postStatusMessage("تم إرفاق ${saved.name}")
        return saved
    }

    suspend fun relinkAttachment(attachmentId: String, newLocalFile: Path) {
        val session = _activeEditor.value ?: return
        if (session.note.isLockedContentUnavailable || session.isTimeCapsuleLocked) return
        val existing = session.note.attachments.firstOrNull { it.id == attachmentId } ?: return
        val copied = repo.saveAttachmentFromFile(newLocalFile, existing.type, existing.durationSec)
        val replaced = existing.copy(
            name = copied.name,
            uri = copied.uri,
            sizeBytes = copied.sizeBytes,
        )
        val updated = session.note.copy(
            attachments = session.note.attachments.map { if (it.id == attachmentId) replaced else it },
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
        postStatusMessage("تمت إعادة ربط المرفق بنجاح")
    }

    suspend fun removeAttachment(attachmentId: String) {
        val session = _activeEditor.value ?: return
        if (session.note.isLockedContentUnavailable || session.isTimeCapsuleLocked) return
        val updated = session.note.copy(
            attachments = session.note.attachments.filterNot { it.id == attachmentId },
            updatedAtMs = nowProvider(),
        )
        _activeEditor.value = session.copy(note = updated, isDirty = true)
        saveActiveNoteNow(createSnapshot = false)
        postStatusMessage("تمت إزالة المرفق")
    }

    suspend fun importDroppedFiles(paths: List<Path>) {
        if (paths.isEmpty()) return
        var importedCount = 0
        for (path in paths) {
            if (!runCatching { Files.isRegularFile(path) }.getOrDefault(false)) continue
            val ext = path.fileName?.toString()?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
            when (ext) {
                "png", "jpg", "jpeg", "webp", "gif", "bmp", "pdf" -> {
                    runCatching { attachLocalFile(path) }.onSuccess { importedCount++ }
                }
                "docx" -> {
                    val imported = withContext(Dispatchers.IO) {
                        Files.newInputStream(path).use { input ->
                            MoriyumiDocxEngine.importDocx(input, path.fileName.toString())
                        }
                    }
                    imported.onSuccess { doc ->
                        createNewNote(
                            kind = NoteKind.TEXT,
                            folderId = _filterState.value.folderId,
                            templateContent = doc.content,
                            initialTitle = doc.title,
                        )
                        importedCount++
                    }.onFailure { err ->
                        postStatusMessage("تعذّر استيراد Word: ${err.message ?: "ملف غير صالح"}")
                    }
                }
                "md", "markdown", "txt" -> {
                    runCatching {
                        val size = Files.size(path)
                        require(size <= MAX_TEXT_IMPORT_BYTES) { "حجم الملف النصي يتجاوز الحد الآمن" }
                        val text = withContext(Dispatchers.IO) { Files.readString(path, Charsets.UTF_8) }
                        val rawName = path.fileName.toString()
                        val title = rawName.substringBeforeLast('.').ifBlank { "ملاحظة مستوردة" }
                        createNewNote(
                            kind = NoteKind.TEXT,
                            folderId = _filterState.value.folderId,
                            templateContent = text,
                            initialTitle = title,
                        )
                    }.onSuccess { importedCount++ }
                        .onFailure { err -> postStatusMessage("تعذّر استيراد الملف: ${err.message}") }
                }
                "mori" -> {
                    _pendingMoriImportPath.value = path
                    postStatusMessage("تم رصد نسخة .mori — أدخل كلمة المرور للاستيراد من الإعدادات")
                }
            }
        }
        if (importedCount > 0) {
            postStatusMessage("تم استيراد $importedCount ملف بنجاح")
        }
    }

    // -------------------------------------------------------------------------
    // Export & Book Compiler
    // -------------------------------------------------------------------------

    suspend fun exportActiveNoteMarkdown(target: Path) {
        val session = _activeEditor.value ?: return
        val note = session.note
        require(!note.isLockedContentUnavailable) { "افتح الملاحظة السرّية أولاً قبل التصدير" }
        val title = deriveDisplayTitle(note.title, note.content)
        val body = buildString {
            append("# ").append(title).append("\n\n")
            if (note.noteKind == NoteKind.CHECKLIST && note.checklistItems.isNotEmpty()) {
                note.checklistItems.forEach { item ->
                    append(if (item.isDone) "- [x] " else "- [ ] ").append(item.text).append('\n')
                }
                if (note.content.isNotBlank()) {
                    append('\n').append(note.content.trim()).append('\n')
                }
            } else {
                append(note.content.trim()).append('\n')
            }
        }
        withContext(Dispatchers.IO) {
            target.parent?.let { Files.createDirectories(it) }
            Files.writeString(target, body, Charsets.UTF_8)
        }
        postStatusMessage("تم تصدير Markdown إلى ${target.fileName}")
    }

    suspend fun exportActiveNoteDocx(target: Path) {
        val session = _activeEditor.value ?: return
        val note = session.note
        require(!note.isLockedContentUnavailable) { "افتح الملاحظة السرّية أولاً قبل التصدير" }
        val title = deriveDisplayTitle(note.title, note.content)
        val contentForExport = if (note.noteKind == NoteKind.CHECKLIST && note.checklistItems.isNotEmpty()) {
            buildString {
                note.checklistItems.forEach { item ->
                    append(if (item.isDone) "- [x] " else "- [ ] ").append(item.text).append('\n')
                }
                if (note.content.isNotBlank()) {
                    append('\n').append(note.content)
                }
            }
        } else {
            note.content
        }
        withContext(Dispatchers.IO) {
            target.parent?.let { Files.createDirectories(it) }
            BufferedOutputStream(
                Files.newOutputStream(
                    target,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE,
                ),
            ).use { out ->
                MoriyumiDocxEngine.exportDocx(title, contentForExport, out)
            }
        }
        postStatusMessage("تم تصدير مستند Word إلى ${target.fileName}")
    }

    suspend fun compileFolderIntoBookNote(
        folderId: String,
        bookTitle: String,
        authorName: String = "",
    ): NoteItem {
        flushPendingSave()
        val chapters = repo.getAllActiveNotesOnce(unlockSecrets = false)
            .filter { !it.isTrashed && !it.isSecretLocked && it.folderId == folderId }
            .sortedBy { it.createdAtMs }
        require(chapters.isNotEmpty()) { "المجلد لا يحتوي على فصول صالحة للتجميع" }

        val cleanTitle = bookTitle.trim().ifBlank { "مخطوطة فاليث" }
        val compiledMarkdown = BookCompilerEngine.compileToMarkdown(
            bookTitle = cleanTitle,
            authorName = authorName.trim(),
            chapters = chapters,
        )
        val bookNote = createNewNote(
            kind = NoteKind.TEXT,
            folderId = folderId,
            templateContent = compiledMarkdown,
            initialTitle = cleanTitle,
        )
        postStatusMessage("تم تجميع ${chapters.size} فصول في كتاب «$cleanTitle»")
        return bookNote
    }

    // -------------------------------------------------------------------------
    // Folders, Trash, Duplicate, WikiLinks, Daily Note & Theme
    // -------------------------------------------------------------------------

    suspend fun createFolder(name: String, colorHex: String = "#A78BFA"): FolderItem {
        val folder = FolderItem(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "مجلد جديد" },
            colorHex = colorHex,
            createdAtMs = nowProvider(),
        )
        repo.upsertFolder(folder)
        postStatusMessage("تم إنشاء مجلد «${folder.name}»")
        return folder
    }

    suspend fun moveNoteToTrash(noteId: String) {
        val active = _activeEditor.value
        if (active != null && active.note.id == noteId) {
            autoSaveJob?.cancel()
            _activeEditor.value = null
        }
        repo.moveToTrash(noteId)
        tabs.closeTab("note:$noteId")
        postStatusMessage("تم نقل الملاحظة إلى سلة المهملات")
    }

    suspend fun duplicateNote(noteId: String): NoteItem? {
        val existing = repo.getNoteById(noteId, unlockSecret = false) ?: return null
        if (existing.isSecretLocked) {
            postStatusMessage("لا يمكن نسخ ملاحظة سرّية وهي مقفلة")
            return null
        }
        val now = nowProvider()
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            title = "${deriveDisplayTitle(existing.title, existing.content)} (نسخة)",
            isPinned = false,
            createdAtMs = now,
            updatedAtMs = now,
        )
        repo.upsertNote(copy)
        openNote(copy.id)
        postStatusMessage("تم إنشاء نسخة من الملاحظة")
        return copy
    }

    suspend fun openDailyNote(): NoteItem {
        val now = nowProvider()
        val dateKey = formatDateKey(now)
        val targetTitle = MoriyumiKnowledgeEngine.dailyNoteTitle(dateKey)
        val existingSummary = repo.activeSummaries.value.firstOrNull {
            !it.isSecretLocked && MoriyumiKnowledgeEngine.normalizeTitle(it.title) ==
                MoriyumiKnowledgeEngine.normalizeTitle(targetTitle)
        }
        if (existingSummary != null) {
            openNote(existingSummary.id)
            return _activeEditor.value!!.note
        }
        val tpl = MoriyumiKnowledgeEngine.BUILT_IN_TEMPLATES.first()
        val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date(now))
        val dayNameAr = arabicDayName(now)
        val expanded = MoriyumiKnowledgeEngine.expandTemplate(
            template = tpl.bodyTemplate,
            title = targetTitle,
            dateKey = dateKey,
            timeLabel = timeLabel,
            dayNameAr = dayNameAr,
        )
        return createNewNote(
            kind = NoteKind.TEXT,
            folderId = _filterState.value.folderId,
            templateContent = expanded,
            initialTitle = targetTitle,
        )
    }

    suspend fun openNoteByTitleOrCreate(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val allActive = repo.getAllActiveNotesOnce(unlockSecrets = false)
        val resolved = MoriyumiKnowledgeEngine.resolveTargetNote(clean, allActive)
        if (resolved != null) {
            openNote(resolved.id)
        } else {
            createNewNote(
                kind = NoteKind.TEXT,
                folderId = _filterState.value.folderId,
                initialTitle = clean,
            )
            postStatusMessage("تم إنشاء ملاحظة مرتبطة «$clean»")
        }
    }

    suspend fun cycleTheme() {
        val modes = MoriyumiThemeMode.entries
        val current = repo.settings.value.themeMode
        val next = modes[(modes.indexOf(current) + 1) % modes.size]
        setTheme(next)
    }

    suspend fun setTheme(mode: MoriyumiThemeMode) {
        repo.updateSettings { it.copy(themeMode = mode) }
        postStatusMessage("تم تفعيل مظهر ${mode.labelAr}")
    }

    // -------------------------------------------------------------------------
    // Internal Helpers
    // -------------------------------------------------------------------------

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = scope.launch {
            delay(AUTO_SAVE_DEBOUNCE_MS)
            runCatching { saveActiveNoteNow(createSnapshot = false) }
        }
    }

    private suspend fun mutateNoteMetadata(
        noteId: String?,
        transform: (NoteItem) -> NoteItem,
    ) {
        val session = _activeEditor.value
        val targetId = noteId ?: session?.note?.id ?: return
        if (session != null && session.note.id == targetId) {
            val updated = transform(session.note).copy(updatedAtMs = nowProvider())
            repo.upsertNote(updated)
            _activeEditor.value = session.copy(
                note = updated,
                isDirty = false,
                saveStatusText = "محفوظ تلقائياً",
            )
        } else {
            val loaded = repo.getNoteById(targetId, unlockSecret = false) ?: return
            val updated = transform(loaded).copy(updatedAtMs = nowProvider())
            repo.upsertNote(updated)
        }
    }

    private fun applyFilters(
        summaries: List<NoteSummary>,
        filter: NotesFilterState,
        matchedIds: Set<String>?,
    ): List<NoteSummary> = summaries.filter { s ->
        if (matchedIds != null && s.id !in matchedIds) return@filter false
        if (filter.folderId != null && s.folderId != filter.folderId) return@filter false
        if (filter.colorHex != null && !s.colorHex.equals(filter.colorHex, ignoreCase = true)) return@filter false
        if (filter.moodEmoji != null && s.moodEmoji != filter.moodEmoji) return@filter false
        if (filter.onlyFavorites && !s.isFavorite) return@filter false
        if (filter.noteKind != null && s.noteKind != filter.noteKind) return@filter false
        true
    }

    private suspend fun computeBacklinks(note: NoteItem): List<NoteSummary> {
        if (note.isSecretLocked || note.title.isBlank()) return emptyList()
        val allActive = repo.getAllActiveNotesOnce(unlockSecrets = false)
        val matches = MoriyumiKnowledgeEngine.findBacklinks(note, allActive)
        val summaryById = repo.activeSummaries.value.associateBy { it.id }
        return matches.mapNotNull { m -> summaryById[m.sourceNote.id] }
    }

    private suspend fun recordWritingDelta(note: NoteItem) {
        val currentWords = countWords("${note.title} ${note.content}")
        val previousWords = lastSavedWordCountByNoteId[note.id] ?: currentWords
        lastSavedWordCountByNoteId[note.id] = currentWords
        val addedWords = (currentWords - previousWords).coerceAtLeast(0)
        if (addedWords <= 0) return

        val now = nowProvider()
        val todayKey = formatDateKey(now)
        val yesterdayKey = formatDateKey(now - 86_400_000L)
        repo.updateGamification { state ->
            MoriyumiGamificationEngine.recordWritingSession(
                current = state,
                addedWords = addedWords,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey,
            ).first
        }
    }

    private suspend fun maybeMirrorNote(note: NoteItem) {
        if (note.isSecretLocked || note.isLockedContentUnavailable) return
        val settings = repo.settings.value
        if (!settings.markdownMirrorAutoSync || settings.markdownMirrorDir.isBlank()) return
        runCatching {
            mirrorService.syncNoteToFolder(note, Path.of(settings.markdownMirrorDir))
        }
    }

    private fun detectAttachmentType(path: Path): AttachmentType {
        val ext = path.fileName?.toString()?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return when (ext) {
            "png", "jpg", "jpeg", "webp", "gif", "bmp" -> AttachmentType.IMAGE
            "wav", "mp3", "m4a", "ogg", "flac", "aac" -> AttachmentType.AUDIO
            "pdf" -> AttachmentType.PDF
            "docx", "doc" -> AttachmentType.DOCX
            else -> AttachmentType.MARKDOWN
        }
    }

    private fun formatDateKey(timeMs: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))

    private fun arabicDayName(timeMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الإثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            Calendar.FRIDAY -> "الجمعة"
            else -> ""
        }
    }

    companion object {
        private const val AUTO_SAVE_DEBOUNCE_MS = 700L
        private const val MAX_TEXT_IMPORT_BYTES = 16L * 1024L * 1024L
    }
}
