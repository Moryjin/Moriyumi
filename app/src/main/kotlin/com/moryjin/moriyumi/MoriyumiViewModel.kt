package com.moryjin.moriyumi

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moryjin.moriyumi.core.data.BookCompilerEngine
import com.moryjin.moriyumi.core.data.ChecklistEngine
import com.moryjin.moriyumi.core.data.FlashcardSm2Engine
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
import com.moryjin.moriyumi.core.model.ChecklistItem
import com.moryjin.moriyumi.core.model.CustomPlanetRecord
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.DiagramDocument
import com.moryjin.moriyumi.core.model.FlashcardGrade
import com.moryjin.moriyumi.core.model.FlashcardItem
import com.moryjin.moriyumi.core.model.FolderItem
import com.moryjin.moriyumi.core.model.GamificationState
import com.moryjin.moriyumi.core.model.IdeaTreeRewardTier
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.InkNotebook
import com.moryjin.moriyumi.core.model.KanbanStatus
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.MoriyumiBackupBundle
import com.moryjin.moriyumi.core.model.MoriyumiSettings
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.NoteKind
import com.moryjin.moriyumi.core.model.NoteSnapshot
import com.moryjin.moriyumi.core.model.NoteSummary
import com.moryjin.moriyumi.core.model.PaperTemplate
import com.moryjin.moriyumi.core.model.ReminderRepeat
import com.moryjin.moriyumi.core.model.StickerDef
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.TagItem
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.media.AmbientFocusSoundEngine
import com.moryjin.moriyumi.media.AmbientSoundPreset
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
    val ambientSounds = AmbientFocusSoundEngine()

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
    val inkNotebooks: StateFlow<List<InkNotebook>> = storage.inkNotebooks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val flashcards: StateFlow<List<FlashcardItem>> = storage.flashcards.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )
    val customPlanets: StateFlow<List<CustomPlanetRecord>> = storage.customPlanets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList(),
    )

    private val _selectedColorFilter = MutableStateFlow<String?>(null)
    val selectedColorFilter: StateFlow<String?> = _selectedColorFilter.asStateFlow()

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
            // EXTRA-02: Never scan all notes (`snapshotAllForBackup`) on cold start.
            // Perform one-shot indexed PK cleanup of legacy v4 starter items on Dispatchers.IO only once.
            withContext(Dispatchers.IO) {
                val bootstrapPrefs = appContext.getSharedPreferences("vaelith_bootstrap", android.content.Context.MODE_PRIVATE)
                if (!bootstrapPrefs.getBoolean("legacy_demo_cleaned_v1", false)) {
                    val legacyDemoNoteIds = listOf("welcome-note-v4", "guide-wikilinks-v4", "starter-projects-v4")
                    val deletedDemoIds = mutableSetOf<String>()
                    legacyDemoNoteIds.forEach { demoId ->
                        if (storage.getNoteById(demoId) != null) {
                            storage.deleteNoteForever(demoId)
                            deletedDemoIds.add(demoId)
                        }
                    }
                    if (deletedDemoIds.isNotEmpty()) {
                        storage.updateSettings { s ->
                            s.copy(openTabIds = s.openTabIds.filterNot { it in deletedDemoIds })
                        }
                    }
                    bootstrapPrefs.edit().putBoolean("legacy_demo_cleaned_v1", true).apply()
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
        _selectedColorFilter.value = null
    }

    fun recordUserActivity() {
        lastInteractionMs = System.currentTimeMillis()
    }

    data class PinVerifyResult(
        val success: Boolean,
        val errorMessage: String? = null,
        val lockoutRemainingSec: Long = 0L,
    )

    fun checkAutoLockOnResume() {
        val s = settings.value
        if (MoriyumiSecurityEngine.shouldAutoLock(s.securityEnabled, lastInteractionMs, System.currentTimeMillis(), s.autoLockMinutes)) {
            lockNow()
        }
    }

    fun lockNow() {
        if (settings.value.securityEnabled) {
            _isLocked.value = true
            storage.secretKeyManager.wipeActiveDek()
            MoriyumiVisualWidgets.refreshAll(
                context = appContext,
                activeNotes = emptyList(),
                claimedTreeIds = emptySet(),
                streakDays = 0,
                appLockEnabled = true,
            )
        }
    }

    fun unlockWithBiometricSuccess(authenticatedCipher: javax.crypto.Cipher? = null) {
        viewModelScope.launch(Dispatchers.Default) {
            if (authenticatedCipher != null) {
                storage.secretKeyManager.unlockWithBiometricCipher(authenticatedCipher)
            }
            storage.updateSettings {
                it.copy(failedPinAttempts = 0, pinLockoutUntilMs = 0L, pinLockoutUntilElapsedMs = 0L)
            }
            if (storage.secretKeyManager.isUnlocked()) {
                storage.migrateLegacyPlaintextSecretNotes()
            }
        }
        lastInteractionMs = System.currentTimeMillis()
        _isLocked.value = false
    }

    private fun remainingLockoutMs(s: MoriyumiSettings, nowWallMs: Long, nowElapsedMs: Long): Long =
        MoriyumiSecurityEngine.computeEffectiveLockoutRemainingMs(
            failedAttempts = s.failedPinAttempts,
            lockoutUntilWallMs = s.pinLockoutUntilMs,
            lockoutUntilElapsedMs = s.pinLockoutUntilElapsedMs,
            nowWallMs = nowWallMs,
            nowElapsedMs = nowElapsedMs,
        )

    suspend fun verifyPinAndUnlock(pin: String): PinVerifyResult = withContext(Dispatchers.Default) {
        val s = settings.value
        val nowMs = System.currentTimeMillis()
        val nowElapsedMs = android.os.SystemClock.elapsedRealtime()
        val remLockMs = remainingLockoutMs(s, nowMs, nowElapsedMs)
        if (remLockMs > 0L) {
            val remSec = ((remLockMs + 999L) / 1000L).coerceAtLeast(1L)
            return@withContext PinVerifyResult(
                success = false,
                errorMessage = "تم تقييد المحاولات مؤقتاً — انتظر $remSec ثانية",
                lockoutRemainingSec = remSec,
            )
        }
        val ok = MoriyumiSecurityEngine.verifyPin(pin, s.pinSaltHex, s.pinHashHex)
        if (ok) {
            val upgradedHash = if (MoriyumiSecurityEngine.needsPinHashUpgrade(s.pinHashHex)) {
                MoriyumiSecurityEngine.hashPin(pin, s.pinSaltHex)
            } else {
                s.pinHashHex
            }
            val recommendUpgrade = MoriyumiSecurityEngine.isLegacyShortPin(pin)
            storage.updateSettings {
                it.copy(
                    pinHashHex = upgradedHash,
                    failedPinAttempts = 0,
                    pinLockoutUntilMs = 0L,
                    pinLockoutUntilElapsedMs = 0L,
                    pinUpgradeRecommended = recommendUpgrade,
                )
            }
            storage.secretKeyManager.unlockWithPin(pin)
            if (s.biometricEnabled) {
                storage.secretKeyManager.syncBiometricWrappedDek()
            }
            storage.migrateLegacyPlaintextSecretNotes()
            lastInteractionMs = System.currentTimeMillis()
            _isLocked.value = false
            PinVerifyResult(success = true)
        } else {
            val nextFails = s.failedPinAttempts + 1
            val lockMs = MoriyumiSecurityEngine.computeLockoutDurationMs(nextFails)
            val lockUntil = if (lockMs > 0L) nowMs + lockMs else 0L
            val lockUntilElapsed = if (lockMs > 0L) nowElapsedMs + lockMs else 0L
            storage.updateSettings {
                it.copy(
                    failedPinAttempts = nextFails,
                    pinLockoutUntilMs = lockUntil,
                    pinLockoutUntilElapsedMs = lockUntilElapsed,
                )
            }
            val remSec = lockMs / 1000L
            val msg = if (remSec > 0L) {
                "الرمز غير صحيح — تم القفل المؤقت لمدة $remSec ثانية"
            } else {
                "الرمز السري غير صحيح"
            }
            PinVerifyResult(success = false, errorMessage = msg, lockoutRemainingSec = remSec)
        }
    }

    suspend fun verifySecretNoteAccess(pin: String): PinVerifyResult = withContext(Dispatchers.Default) {
        val s = settings.value
        if (!s.securityEnabled) {
            val provisioned = storage.secretKeyManager.getOrProvisionActiveDekForWrite()
            val ok = provisioned != null
            MoriyumiSecurityEngine.wipe(provisioned)
            if (ok) storage.migrateLegacyPlaintextSecretNotes()
            return@withContext if (ok) PinVerifyResult(true) else PinVerifyResult(false, "تعذر فتح خزنة الجهاز الآمنة")
        }
        verifyPinAndUnlock(pin)
    }

    suspend fun unlockSecretVaultWithDeviceKeystore(): Boolean = withContext(Dispatchers.Default) {
        if (settings.value.securityEnabled) return@withContext false
        val provisioned = storage.secretKeyManager.getOrProvisionActiveDekForWrite()
        val ok = provisioned != null
        MoriyumiSecurityEngine.wipe(provisioned)
        if (ok) storage.migrateLegacyPlaintextSecretNotes()
        ok
    }

    suspend fun loadUnlockedNote(noteId: String): Result<NoteItem?> = withContext(Dispatchers.IO) {
        storage.getUnlockedNoteById(noteId)
    }

    suspend fun configurePinLock(
        newPin: String,
        biometricEnabled: Boolean,
        autoLockMinutes: Int,
        currentPin: String? = null,
    ): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val s = settings.value
            if (s.securityEnabled) {
                require(!currentPin.isNullOrBlank()) { "يرجى إدخال الرمز السري الحالي أولاً" }
                val nowMs = System.currentTimeMillis()
                val nowElapsedMs = android.os.SystemClock.elapsedRealtime()
                val remLockMs = remainingLockoutMs(s, nowMs, nowElapsedMs)
                require(remLockMs <= 0L) {
                    val rem = ((remLockMs + 999L) / 1000L).coerceAtLeast(1L)
                    "تم تقييد المحاولات مؤقتاً — انتظر $rem ثانية"
                }
                val verified = MoriyumiSecurityEngine.verifyPin(currentPin, s.pinSaltHex, s.pinHashHex)
                if (!verified) {
                    val nextFails = s.failedPinAttempts + 1
                    val lockMs = MoriyumiSecurityEngine.computeLockoutDurationMs(nextFails)
                    storage.updateSettings {
                        it.copy(
                            failedPinAttempts = nextFails,
                            pinLockoutUntilMs = if (lockMs > 0L) nowMs + lockMs else 0L,
                            pinLockoutUntilElapsedMs = if (lockMs > 0L) nowElapsedMs + lockMs else 0L,
                        )
                    }
                    error("الرمز السري الحالي غير صحيح")
                }
                storage.secretKeyManager.unlockWithPin(currentPin)
            }
            require(MoriyumiSecurityEngine.validateNewPin(newPin)) {
                "الرمز السري الجديد يجب أن يتكون من ${MoriyumiSecurityEngine.MIN_NEW_PIN_LENGTH} أرقام على الأقل"
            }
            val salt = MoriyumiSecurityEngine.generateSaltHex(16)
            val hash = MoriyumiSecurityEngine.hashPin(newPin, salt)
            storage.secretKeyManager.configurePinProtection(newPin)
            if (biometricEnabled) {
                storage.secretKeyManager.syncBiometricWrappedDek()
            }
            storage.updateSettings {
                it.copy(
                    securityEnabled = true,
                    biometricEnabled = biometricEnabled,
                    autoLockMinutes = autoLockMinutes,
                    pinSaltHex = salt,
                    pinHashHex = hash,
                    failedPinAttempts = 0,
                    pinLockoutUntilMs = 0L,
                    pinLockoutUntilElapsedMs = 0L,
                    pinUpgradeRecommended = false,
                )
            }
            storage.migrateLegacyPlaintextSecretNotes()
            lastInteractionMs = System.currentTimeMillis()
            MoriyumiVisualWidgets.refreshAll(appContext, emptyList(), emptySet(), 0, appLockEnabled = true)
        }
    }

    suspend fun disableSecurityLock(currentPin: String): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val s = settings.value
            if (s.securityEnabled) {
                val nowMs = System.currentTimeMillis()
                val nowElapsedMs = android.os.SystemClock.elapsedRealtime()
                val remLockMs = remainingLockoutMs(s, nowMs, nowElapsedMs)
                require(remLockMs <= 0L) {
                    val rem = ((remLockMs + 999L) / 1000L).coerceAtLeast(1L)
                    "تم تقييد المحاولات مؤقتاً — انتظر $rem ثانية"
                }
                require(currentPin.isNotBlank()) { "أدخل الرمز السري الحالي لإيقاف القفل" }
                val ok = MoriyumiSecurityEngine.verifyPin(currentPin, s.pinSaltHex, s.pinHashHex)
                if (!ok) {
                    val nextFails = s.failedPinAttempts + 1
                    val lockMs = MoriyumiSecurityEngine.computeLockoutDurationMs(nextFails)
                    storage.updateSettings {
                        it.copy(
                            failedPinAttempts = nextFails,
                            pinLockoutUntilMs = if (lockMs > 0L) nowMs + lockMs else 0L,
                            pinLockoutUntilElapsedMs = if (lockMs > 0L) nowElapsedMs + lockMs else 0L,
                        )
                    }
                    error("الرمز السري الحالي غير صحيح")
                }
                storage.secretKeyManager.unlockWithPin(currentPin)
                storage.secretKeyManager.downgradePinToDeviceKeystore()
            }
            storage.updateSettings {
                it.copy(
                    securityEnabled = false,
                    biometricEnabled = false,
                    pinSaltHex = "",
                    pinHashHex = "",
                    failedPinAttempts = 0,
                    pinLockoutUntilMs = 0L,
                    pinLockoutUntilElapsedMs = 0L,
                    pinUpgradeRecommended = false,
                )
            }
            _isLocked.value = false
            refreshStickyWidgetAsync()
        }
    }

    suspend fun enableRecoveryKey(): Result<String> = withContext(Dispatchers.Default) {
        storage.secretKeyManager.enableOptionalRecoveryKey().onSuccess {
            storage.updateSettings { s -> s.copy(recoveryKeyEnabled = true) }
        }
    }

    suspend fun recoverVaultWithRecoveryKey(recoveryKey: String, newPin: String): Result<Unit> =
        withContext(Dispatchers.Default) {
            storage.secretKeyManager.recoverWithRecoveryKey(recoveryKey, newPin).onSuccess {
                val salt = MoriyumiSecurityEngine.generateSaltHex(16)
                val hash = MoriyumiSecurityEngine.hashPin(newPin, salt)
                storage.updateSettings { s ->
                    s.copy(
                        securityEnabled = true,
                        pinSaltHex = salt,
                        pinHashHex = hash,
                        failedPinAttempts = 0,
                        pinLockoutUntilMs = 0L,
                        pinLockoutUntilElapsedMs = 0L,
                        pinUpgradeRecommended = false,
                    )
                }
                if (settings.value.biometricEnabled) {
                    storage.secretKeyManager.syncBiometricWrappedDek()
                }
                lastInteractionMs = System.currentTimeMillis()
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

    /**
     * H4: Computes backlinks and unlinked mentions off the Main thread using SQL pre-filtering
     * so opening a note in a 10,000-note vault never collects all full note bodies.
     */
    suspend fun computeEditorBacklinks(
        noteId: String,
        displayTitle: String,
    ): Pair<List<com.moryjin.moriyumi.core.data.BacklinkMatch>, List<com.moryjin.moriyumi.core.data.UnlinkedMentionMatch>> =
        withContext(Dispatchers.IO) {
            val cleanTitle = displayTitle.trim()
            if (cleanTitle.length < 2) return@withContext emptyList<com.moryjin.moriyumi.core.data.BacklinkMatch>() to emptyList()
            val candidateIds = storage.searchActiveNoteIds(cleanTitle).take(80)
            if (candidateIds.isEmpty()) return@withContext emptyList<com.moryjin.moriyumi.core.data.BacklinkMatch>() to emptyList()
            val candidates = candidateIds.mapNotNull { id ->
                if (id == noteId) null else storage.getNoteById(id)?.takeUnless { it.isTrashed || it.isSecretLocked }
            }
            val probe = NoteItem(id = noteId, title = cleanTitle, content = "")
            val back = MoriyumiKnowledgeEngine.findBacklinks(probe, candidates)
            val unlinked = MoriyumiKnowledgeEngine.findUnlinkedMentions(probe, candidates)
            back to unlinked
        }

    /**
     * H4: Lazily builds the local 2-hop graph on Dispatchers.Default only when the user opens the sheet.
     */
    suspend fun buildLocalGraphForNote(noteId: String): com.moryjin.moriyumi.core.data.KnowledgeGraphData =
        withContext(Dispatchers.Default) {
            val (notes, _, _) = storage.snapshotAllForBackup()
            val active = notes.filterNot { it.isTrashed || it.isSecretLocked }.take(400)
            MoriyumiKnowledgeEngine.buildLocalGraph(noteId, active, depth = 2)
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
                        val size = queryUriSizeBytes(uri)
                        require(size <= MAX_IMPORT_PDF_BYTES) { "حجم ملف PDF يتجاوز الحد الآمن (50 ميجابايت)" }
                        appContext.contentResolver.openInputStream(uri)?.use { stream ->
                            MoriyumiPdfEngine.importPdfText(appContext, stream, fileName).getOrThrow()
                        } ?: error("تعذر قراءة ملف PDF")
                    }
                    else -> {
                        val size = queryUriSizeBytes(uri)
                        require(size <= MAX_IMPORT_TEXT_BYTES) { "حجم الملف النصي يتجاوز الحد الآمن (15 ميجابايت)" }
                        val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                            readBoundedBytes(stream, MAX_IMPORT_TEXT_BYTES)
                        } ?: error("تعذر قراءة الملف النصي")
                        MoriyumiMarkdownVaultEngine.importMarkdownSafe(fileName, rawBytes).getOrThrow()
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
                appLockEnabled = settings.value.securityEnabled,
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

    fun toggleFavoriteById(noteId: String) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(isFavorite = !cur.isFavorite, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun togglePin(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isPinned = !note.isPinned, updatedAtMs = System.currentTimeMillis())) }
    }

    fun togglePinById(noteId: String) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(isPinned = !cur.isPinned, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun moveToTrash(note: NoteItem) {
        viewModelScope.launch {
            storage.saveNote(note.copy(isTrashed = true, trashedAtMs = System.currentTimeMillis()))
            NoteReminderScheduler.cancelReminder(appContext, note.id)
            NoteReminderScheduler.unpinFromStatusBar(appContext, note.id)
            closeTab(note.id)
        }
    }

    fun moveToTrashById(noteId: String) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(isTrashed = true, trashedAtMs = System.currentTimeMillis()))
            NoteReminderScheduler.cancelReminder(appContext, noteId)
            NoteReminderScheduler.unpinFromStatusBar(appContext, noteId)
            closeTab(noteId)
        }
    }

    fun moveNoteToFolderById(noteId: String, targetFolderId: String?) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(folderId = targetFolderId, updatedAtMs = System.currentTimeMillis()))
        }
    }

    suspend fun compileFolderIntoBookNote(folderId: String, bookTitle: String): String = withContext(Dispatchers.IO) {
        val (allNotes, _, _) = storage.snapshotAllForBackup()
        val chapters = allNotes.filter { it.folderId == folderId && !it.isTrashed && !it.isSecretLocked }
        compileFolderOrTreeIntoBookNote(bookTitle, chapters)
    }

    fun restoreFromTrash(note: NoteItem) {
        viewModelScope.launch { storage.saveNote(note.copy(isTrashed = false, trashedAtMs = null, updatedAtMs = System.currentTimeMillis())) }
    }

    fun deleteForever(noteId: String) {
        viewModelScope.launch {
            storage.deleteNoteForever(noteId)
            NoteReminderScheduler.cancelReminder(appContext, noteId)
            NoteReminderScheduler.unpinFromStatusBar(appContext, noteId)
            closeTab(noteId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val deletedIds = storage.emptyTrash()
            deletedIds.forEach { id ->
                NoteReminderScheduler.cancelReminder(appContext, id)
                NoteReminderScheduler.unpinFromStatusBar(appContext, id)
            }
            if (deletedIds.isNotEmpty()) {
                val idSet = deletedIds.toSet()
                storage.updateSettings { s ->
                    s.copy(openTabIds = s.openTabIds.filterNot { it in idSet })
                }
            }
        }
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
            MoriyumiVisualWidgets.refreshAll(
                appContext,
                refreshedNotes,
                gamification.value.completedTreeIds.toSet(),
                gamification.value.currentStreak,
                appLockEnabled = settings.value.securityEnabled,
            )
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
        val s = settings.value
        if (s.securityEnabled) {
            if (s.autoLockMinutes <= 0) {
                lockNow()
            } else {
                lastInteractionMs = System.currentTimeMillis()
            }
        }
        if (!_focusSession.value.isActive) return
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

    suspend fun exportBackupJson(passphrase: String? = null): String = withContext(Dispatchers.Default) {
        val includeSecrets = !passphrase.isNullOrBlank()
        val (notes, flds, tgs) = storage.snapshotAllForBackup(includeDecryptedSecrets = includeSecrets)
        val safeNotes = if (includeSecrets) notes else notes.filterNot { it.isSecretLocked }
        val gam = storage.currentGamificationOnce()
        val allDiagrams = storage.getAllDiagramsOnce()
        val allNotebooks = storage.getAllInkNotebooksOnce()
        val allCards = storage.getAllFlashcardsOnce()
        val allPlanets = storage.getAllCustomPlanetsOnce()
        val raw = MoriyumiBackupEngine.encode(
            MoriyumiBackupBundle(
                version = 7,
                notes = safeNotes,
                folders = flds,
                tags = tgs,
                diagrams = allDiagrams,
                inkNotebooks = allNotebooks,
                flashcards = allCards,
                customPlanets = allPlanets,
                gamification = gam,
            ),
        )
        if (!passphrase.isNullOrBlank()) MoriyumiSecurityEngine.encryptAesGcmHex(raw, passphrase) else raw
    }

    suspend fun importBackupJson(payload: String, passphrase: String? = null): Result<Int> = withContext(Dispatchers.Default) {
        runCatching {
            val trimmed = payload.trim()
            val plain = if (trimmed.startsWith("MYV3:") || trimmed.startsWith("MYV2:")) {
                require(!passphrase.isNullOrBlank()) { "هذه النسخة مشفّرة وتتطلب كلمة المرور" }
                MoriyumiSecurityEngine.decryptAesGcmHex(trimmed, passphrase).getOrThrow()
            } else {
                payload
            }
            val bundle = MoriyumiBackupEngine.decode(plain).getOrThrow()
            storage.restoreFromBackup(
                notes = bundle.notes,
                folders = bundle.folders,
                tags = bundle.tags,
                gam = bundle.gamification,
                diagrams = bundle.diagrams,
                inkNotebooks = bundle.inkNotebooks,
                flashcards = bundle.flashcards,
                customPlanets = bundle.customPlanets,
            )
            MoriyumiStickyNoteWidget.refreshFromNotes(appContext, bundle.notes)
            bundle.notes.size
        }
    }

    // ==================== v7.0 «رين» (Ren) Actions ====================

    fun setColorFilter(colorHex: String?) {
        _selectedColorFilter.value = if (_selectedColorFilter.value == colorHex) null else colorHex
    }

    fun setHomeViewMode(mode: String) {
        viewModelScope.launch { storage.updateSettings { it.copy(homeViewMode = mode) } }
    }

    fun setBionicReading(enabled: Boolean) {
        viewModelScope.launch { storage.updateSettings { it.copy(bionicReadingEnabled = enabled) } }
    }

    fun selectAmbientSound(preset: AmbientSoundPreset) {
        ambientSounds.selectPreset(viewModelScope, preset)
    }

    suspend fun createChecklistNote(
        title: String = "",
        folderId: String? = _selectedFolderFilter.value,
        colorHex: String? = _selectedColorFilter.value,
        calendarDateKey: String? = null,
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = id,
            title = title,
            content = "",
            folderId = folderId,
            colorHex = colorHex,
            noteKind = NoteKind.CHECKLIST,
            calendarDateKey = calendarDateKey,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        refreshStickyWidgetAsync()
        return id
    }

    suspend fun createDatedNote(dateKey: String, kind: NoteKind = NoteKind.TEXT): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = id,
            title = "",
            content = "",
            noteKind = kind,
            calendarDateKey = dateKey,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        refreshStickyWidgetAsync()
        return id
    }

    suspend fun createNoteForCelestialLocation(
        title: String = "",
        planetId: String = DefaultSolarSystem.EARTH_ID,
        moonId: String? = null,
        countryCode: String? = null,
        geoLat: Float? = null,
        geoLon: Float? = null,
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = id,
            title = title,
            content = "",
            planetId = planetId.ifBlank { DefaultSolarSystem.EARTH_ID },
            moonId = moonId,
            countryCode = countryCode,
            geoLat = geoLat,
            geoLon = geoLon,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        refreshStickyWidgetAsync()
        return id
    }

    suspend fun createNoteFromSharedText(sharedText: String, sharedSubject: String? = null): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = id,
            title = sharedSubject?.trim().orEmpty(),
            content = sharedText.trim(),
            calendarDateKey = todayDateKey(),
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        syncFlashcardsForNote(id, note.content)
        refreshStickyWidgetAsync()
        return id
    }

    suspend fun copyImageUriToLocalFile(sourceUri: Uri): Pair<String, Long>? = withContext(Dispatchers.IO) {
        var outFile: java.io.File? = null
        runCatching {
            val reportedSize = queryUriSizeBytes(sourceUri)
            require(reportedSize <= MAX_IMPORT_IMAGE_BYTES) { "حجم الصورة يتجاوز الحد المسموح (25 ميجابايت)" }
            val mediaDir = java.io.File(appContext.filesDir, "moriyumi_media").apply { mkdirs() }
            val buf = ByteArray(16 * 1024)
            var totalBytes = 0L
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                val firstRead = input.read(buf)
                require(firstRead > 0) { "ملف الصورة فارغ" }
                val detected = com.moryjin.moriyumi.core.data.ImageSafetyValidator.detectImageFormat(buf, firstRead)
                    ?: error("صيغة الملف ليست صورة مدعومة")
                val target = java.io.File(
                    mediaDir,
                    "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.${detected.extension}",
                )
                outFile = target
                target.outputStream().use { output ->
                    output.write(buf, 0, firstRead)
                    totalBytes += firstRead
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_IMPORT_IMAGE_BYTES) {
                            error("حجم الصورة يتجاوز الحد المسموح (25 ميجابايت)")
                        }
                        output.write(buf, 0, read)
                    }
                }
            } ?: return@withContext null

            val finalFile = outFile ?: return@withContext null
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(finalFile.absolutePath, opts)
            com.moryjin.moriyumi.core.data.ImageSafetyValidator
                .validateImageDimensions(opts.outWidth, opts.outHeight)
                .getOrThrow()
            finalFile.absolutePath to finalFile.length()
        }.onFailure {
            runCatching { outFile?.delete() }
        }.getOrNull()
    }

    private fun queryUriSizeBytes(uri: Uri): Long {
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx)
                }
            }
        }
        return -1L
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Long): ByteArray {
        val baos = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            require(total <= maxBytes) { "حجم الملف النصي يتجاوز الحد الآمن" }
            baos.write(buf, 0, read)
        }
        return baos.toByteArray()
    }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Long): String =
        String(readBoundedBytes(input, maxBytes), Charsets.UTF_8)

    suspend fun createOrAttachSharedImage(sourceUri: Uri, targetNoteId: String? = null): String? {
        val copied = copyImageUriToLocalFile(sourceUri) ?: return null
        val (localPath, sizeBytes) = copied
        val attachment = NoteAttachment(
            id = UUID.randomUUID().toString(),
            type = AttachmentType.IMAGE,
            name = "صورة مرفقة",
            uri = localPath,
            sizeBytes = sizeBytes,
        )
        val now = System.currentTimeMillis()
        val existing = if (!targetNoteId.isNullOrBlank()) storage.getNoteById(targetNoteId) else null
        return if (existing != null) {
            storage.saveNote(existing.copy(attachments = existing.attachments + attachment, updatedAtMs = now))
            refreshStickyWidgetAsync()
            existing.id
        } else {
            val id = UUID.randomUUID().toString()
            val note = NoteItem(
                id = id,
                title = "",
                content = "",
                attachments = listOf(attachment),
                calendarDateKey = todayDateKey(),
                createdAtMs = now,
                updatedAtMs = now,
            )
            storage.saveNote(note)
            refreshStickyWidgetAsync()
            id
        }
    }

    fun updateNoteColor(noteId: String, colorHex: String?) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(colorHex = colorHex, updatedAtMs = System.currentTimeMillis()))
            refreshStickyWidgetAsync()
        }
    }

    fun updateNoteMood(noteId: String, moodEmoji: String?) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(moodEmoji = moodEmoji, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun updateNoteKanbanStatus(noteId: String, status: KanbanStatus) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(kanbanStatus = status, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun updateNoteChecklist(noteId: String, items: List<ChecklistItem>) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(noteKind = NoteKind.CHECKLIST, checklistItems = items, updatedAtMs = System.currentTimeMillis()))
            refreshStickyWidgetAsync()
        }
    }

    fun toggleNoteSecretLock(noteId: String) {
        viewModelScope.launch {
            val cur = storage.getUnlockedNoteById(noteId).getOrNull()
                ?: storage.getNoteById(noteId)
                ?: return@launch
            if (cur.isSecretLocked && cur.isLockedContentUnavailable) {
                // Never strip encryption flag while content is still encrypted/locked
                return@launch
            }
            val nextLocked = !cur.isSecretLocked
            val updated = cur.copy(
                isSecretLocked = nextLocked,
                isLockedContentUnavailable = false,
                updatedAtMs = System.currentTimeMillis(),
            )
            storage.saveNote(updated)
            if (updated.isStatusBarPinned) {
                NoteReminderScheduler.pinNoteToStatusBar(appContext, updated, appLockEnabled = settings.value.securityEnabled)
            }
            refreshStickyWidgetAsync()
        }
    }

    fun setNoteTimeCapsule(noteId: String, unlockAtMs: Long?) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(timeCapsuleUnlockAtMs = unlockAtMs, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun setNoteCalendarDate(noteId: String, dateKey: String?) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(cur.copy(calendarDateKey = dateKey, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun setNoteReminder(noteId: String, triggerAtMs: Long?, repeat: ReminderRepeat = ReminderRepeat.NONE) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            val updated = cur.copy(reminderAtMs = triggerAtMs, reminderRepeat = repeat, updatedAtMs = System.currentTimeMillis())
            storage.saveNote(updated)
            if (triggerAtMs != null && triggerAtMs > System.currentTimeMillis()) {
                NoteReminderScheduler.scheduleReminder(appContext, noteId, triggerAtMs, repeat)
            } else {
                NoteReminderScheduler.cancelReminder(appContext, noteId)
            }
        }
    }

    fun toggleNoteStatusBarPin(noteId: String) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            val nextPinned = !cur.isStatusBarPinned
            val updated = cur.copy(isStatusBarPinned = nextPinned, updatedAtMs = System.currentTimeMillis())
            storage.saveNote(updated)
            if (nextPinned) {
                NoteReminderScheduler.pinNoteToStatusBar(appContext, updated, appLockEnabled = settings.value.securityEnabled)
            } else {
                NoteReminderScheduler.unpinFromStatusBar(appContext, noteId)
            }
        }
    }

    fun moveNoteToCelestialBody(
        noteId: String,
        planetId: String,
        moonId: String? = null,
        countryCode: String? = null,
        geoLat: Float? = null,
        geoLon: Float? = null,
    ) {
        viewModelScope.launch {
            val cur = storage.getNoteById(noteId) ?: return@launch
            storage.saveNote(
                cur.copy(
                    planetId = planetId.ifBlank { DefaultSolarSystem.EARTH_ID },
                    moonId = moonId,
                    countryCode = if (planetId == DefaultSolarSystem.EARTH_ID && moonId == null) countryCode else null,
                    geoLat = geoLat,
                    geoLon = geoLon,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun syncFlashcardsForNote(noteId: String, content: String) {
        viewModelScope.launch {
            val existing = storage.getFlashcardsForNoteOnce(noteId)
            val extracted = FlashcardSm2Engine.extractFromNote(noteId, content, existing)
            storage.deleteFlashcardsForNote(noteId)
            if (extracted.isNotEmpty()) {
                storage.saveFlashcards(extracted)
            }
        }
    }

    fun reviewFlashcard(card: FlashcardItem, grade: FlashcardGrade) {
        viewModelScope.launch {
            val next = FlashcardSm2Engine.review(card, grade)
            storage.saveFlashcard(next)
        }
    }

    suspend fun createInkNotebook(
        title: String = "دفتر حبر جديد",
        template: PaperTemplate = PaperTemplate.RULED,
        coverColorHex: String = "#38BDF8",
        linkedNoteId: String? = null,
        sourcePdfUri: String? = null,
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val nb = InkNotebook(
            id = id,
            title = title.trim().ifBlank { "دفتر حبر جديد" },
            linkedNoteId = linkedNoteId,
            sourcePdfUri = sourcePdfUri,
            paperTemplate = template,
            coverColorHex = coverColorHex,
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveInkNotebook(nb)
        return id
    }

    suspend fun getOrCreatePdfAnnotationNotebook(pdfUri: String, title: String): InkNotebook {
        val existing = storage.getInkNotebookByPdfUri(pdfUri)
        if (existing != null) return existing
        val id = createInkNotebook(
            title = title.ifBlank { "تعليقات PDF" },
            template = PaperTemplate.BLANK,
            sourcePdfUri = pdfUri,
        )
        return storage.getInkNotebookById(id) ?: InkNotebook(id = id, title = title, sourcePdfUri = pdfUri)
    }

    fun saveInkNotebook(notebook: InkNotebook) {
        viewModelScope.launch { storage.saveInkNotebook(notebook) }
    }

    fun deleteInkNotebook(id: String) {
        viewModelScope.launch { storage.deleteInkNotebook(id) }
    }

    fun saveCustomPlanet(record: CustomPlanetRecord) {
        viewModelScope.launch { storage.saveCustomPlanet(record) }
    }

    fun resizePlanet(planetId: String, radiusScale: Float) {
        viewModelScope.launch {
            val clamped = radiusScale.coerceIn(0.5f, 2.2f)
            val existing = storage.getAllCustomPlanetsOnce().firstOrNull { it.id == planetId }
            if (existing != null) {
                storage.saveCustomPlanet(existing.copy(radiusScale = clamped))
            } else {
                val base = DefaultSolarSystem.PLANETS.firstOrNull { it.id == planetId } ?: return@launch
                storage.saveCustomPlanet(
                    CustomPlanetRecord(
                        id = base.id,
                        nameAr = base.nameAr,
                        subtitleAr = base.subtitleAr,
                        primaryColorHex = base.primaryColorHex,
                        accentColorHex = base.accentColorHex,
                        atmosphereHex = base.atmosphereHex,
                        radiusScale = clamped,
                        orbitDistance = base.orbitDistance,
                        eccentricity = base.eccentricity,
                        hasRings = base.hasRings,
                        moons = base.moons,
                        isOverrideForDefault = true,
                    ),
                )
            }
        }
    }

    fun deleteCustomPlanet(planetId: String) {
        viewModelScope.launch { storage.deleteCustomPlanet(planetId) }
    }

    suspend fun createPdfLinkedStudyNote(pdfUri: String, pdfTitle: String, pageIndex: Int, excerpt: String): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val note = NoteItem(
            id = id,
            title = "ملخص $pdfTitle — ص ${pageIndex + 1}",
            content = excerpt.trim(),
            sourcePdfUri = pdfUri,
            sourcePdfPage = pageIndex,
            calendarDateKey = todayDateKey(),
            createdAtMs = now,
            updatedAtMs = now,
        )
        storage.saveNote(note)
        return id
    }

    suspend fun compileFolderOrTreeIntoBookNote(bookTitle: String, chapters: List<NoteItem>): String {
        val md = BookCompilerEngine.compileToMarkdown(
            bookTitle = bookTitle,
            authorName = settings.value.vaultName,
            chapters = chapters.sortedBy { it.createdAtMs },
        )
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        storage.saveNote(
            NoteItem(
                id = id,
                title = "📚 $bookTitle",
                content = md,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        return id
    }

    suspend fun mirrorVaultMarkdownToSafFolder(treeUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val (notes, _, _) = storage.snapshotAllForBackup()
            val active = notes.filter { !it.isTrashed && !it.isSecretLocked }
            val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            var count = 0
            active.forEach { note ->
                val safeName = deriveDisplayTitle(note.title, note.content)
                    .replace(Regex("""[\\/:*?"<>|]"""), "_")
                    .take(48)
                    .ifBlank { "note_${note.id.take(6)}" }
                val fileName = "${safeName}_${note.id.take(5)}.md"
                val createdUri = android.provider.DocumentsContract.createDocument(
                    appContext.contentResolver,
                    parentDocUri,
                    "text/markdown",
                    fileName,
                )
                if (createdUri != null) {
                    appContext.contentResolver.openOutputStream(createdUri, "wt")?.use { out ->
                        val front = "# ${deriveDisplayTitle(note.title, note.content)}\n\n${note.content}"
                        out.write(front.toByteArray(Charsets.UTF_8))
                    }
                    count++
                }
            }
            storage.updateSettings { it.copy(safMirrorTreeUri = treeUri.toString()) }
            count
        }
    }

    private fun refreshStickyWidgetAsync() {
        viewModelScope.launch {
            val locked = settings.value.securityEnabled
            if (locked) {
                MoriyumiStickyNoteWidget.refreshFromNotes(appContext, emptyList(), appLockEnabled = true)
            } else {
                val (allNotes, _, _) = storage.snapshotAllForBackup()
                MoriyumiStickyNoteWidget.refreshFromNotes(appContext, allNotes, appLockEnabled = false)
            }
        }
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
        storage.secretKeyManager.wipeActiveDek()
        ambientSounds.stop()
        voiceRecorder.release()
        ttsEngine.release()
    }

    companion object {
        private const val MAX_IMPORT_TEXT_BYTES = 15L * 1024L * 1024L
        private const val MAX_IMPORT_PDF_BYTES = 50L * 1024L * 1024L
        private const val MAX_IMPORT_IMAGE_BYTES = 25L * 1024L * 1024L
    }
}
