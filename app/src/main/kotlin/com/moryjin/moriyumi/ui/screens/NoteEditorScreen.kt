package com.moryjin.moriyumi.ui.screens

import com.moryjin.moriyumi.core.model.tr
import com.moryjin.moriyumi.core.model.trf

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.EditText
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.moryjin.moriyumi.ChecklistLineItem
import com.moryjin.moriyumi.MoriyumiNoteTools
import com.moryjin.moriyumi.MoriyumiPdfEngine
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.AudioMarkerParser
import com.moryjin.moriyumi.core.data.BacklinkMatch
import com.moryjin.moriyumi.core.data.CalloutKind
import com.moryjin.moriyumi.core.data.ChecklistEngine
import com.moryjin.moriyumi.core.data.DocumentSection
import com.moryjin.moriyumi.core.data.MoriyumiDocxEngine
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.MoriyumiMarkdownVaultEngine
import com.moryjin.moriyumi.core.data.NoteTextPowerEngine
import com.moryjin.moriyumi.core.data.OutlineHeading
import com.moryjin.moriyumi.core.data.ReadingBlock
import com.moryjin.moriyumi.core.data.SolarWorldKeplerEngine
import com.moryjin.moriyumi.core.data.UnlinkedMentionMatch
import com.moryjin.moriyumi.core.data.WikiLinkRef
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.AudioTimestampMarker
import com.moryjin.moriyumi.core.model.ChecklistItem
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.KanbanStatus
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteColorPalette
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.NoteKind
import com.moryjin.moriyumi.core.model.NoteSummary
import com.moryjin.moriyumi.core.model.countWords
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.moriyumi.core.model.estimateReadingTimeMinutes
import com.moryjin.moriyumi.core.model.formatTimeSpent
import com.moryjin.moriyumi.core.ui.components.AnimatedFolderChevron
import com.moryjin.moriyumi.core.ui.components.AtelierAmbientOrbBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
import com.moryjin.moriyumi.core.ui.components.MoriGlassBackdrop
import com.moryjin.moriyumi.core.ui.components.MoriGlassSurface
import com.moryjin.moriyumi.core.ui.components.AtelierEmptyState
import com.moryjin.moriyumi.core.ui.components.AtelierSearchBar
import com.moryjin.moriyumi.core.ui.components.MoriyumiMotion
import com.moryjin.moriyumi.core.ui.components.RollingOdometerText
import com.moryjin.moriyumi.core.ui.components.StaggeredReveal
import com.moryjin.moriyumi.core.ui.components.SwipeableNoteActionRow
import com.moryjin.moriyumi.core.ui.components.tactilePressScale
import com.moryjin.moriyumi.core.ui.theme.LocalReduceMotion
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class EditorAsyncIndex(
    val wordCount: Int = 0,
    val readingMins: Int = 1,
    val outgoingLinks: List<WikiLinkRef> = emptyList(),
    val inlineTags: List<String> = emptyList(),
    val outline: List<OutlineHeading> = emptyList(),
    val readingBlocks: List<ReadingBlock> = emptyList(),
    val checklistItems: List<ChecklistLineItem> = emptyList(),
    val audioMarkers: List<AudioTimestampMarker> = emptyList(),
)

private const val MASSIVE_TEXT_THRESHOLD_CHARS = 18_000

/**
 * Moriyumi v4.0 Pure-Canvas Massive-Text Editor:
 * - ZERO Title box inside the open note (opens straight onto pure content!)
 * - Quiet optional Rename Dialog inside collapsible Properties Bar
 * - Adaptive Massive-Text Engine (supports 100,000+ words via Native Android EditText + Smart Sectioned Mode)
 * - Virtualized LazyColumn Reading View with real Scroll-to-Heading Outline Jump & Reading Progress Bar
 * - Off-Main-Thread Debounced Indexing (Dispatchers.Default)
 * - In-Note Find & Replace + 50-Step Undo / Redo
 * - Full Offline Export (.docx Word RTL, .pdf Arabic RTL, .md) & Native PDF Attachment Viewer
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun NoteEditorScreen(
    noteId: String,
    vm: MoriyumiViewModel,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenFocusTimer: () -> Unit = {},
    enableSharedTransitions: Boolean = true,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by vm.settings.collectAsStateWithLifecycle()
    val focusSession by vm.focusSession.collectAsStateWithLifecycle()
    val allSummaries by vm.activeSummaries.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val snapshots by vm.observeSnapshots(noteId).collectAsStateWithLifecycle(initialValue = emptyList())

    var loadedNote by remember(noteId) { mutableStateOf<NoteItem?>(null) }
    var title by remember(noteId) { mutableStateOf("") }
    var bodyField by remember(noteId) { mutableStateOf(TextFieldValue("")) }
    var externalEditVersion by remember(noteId) { mutableIntStateOf(0) }
    var folderId by remember(noteId) { mutableStateOf<String?>(null) }
    var isPinned by remember(noteId) { mutableStateOf(false) }
    var isFavorite by remember(noteId) { mutableStateOf(false) }
    var attachments by remember(noteId) { mutableStateOf<List<NoteAttachment>>(emptyList()) }
    var noteKind by remember(noteId) { mutableStateOf(NoteKind.TEXT) }
    var checklistItems by remember(noteId) { mutableStateOf<List<ChecklistItem>>(emptyList()) }
    var initialWordCount by remember(noteId) { mutableStateOf(0) }
    // H4: Track elapsed seconds in a non-state holder so the 1s timer never recomposes the entire editor!
    val elapsedSecHolder = remember(noteId) { LongArray(1) }
    var hasUnsavedChanges by remember(noteId) { mutableStateOf(false) }
    var autoSavedOnce by remember(noteId) { mutableStateOf(false) }

    // Moriyumi v7.0 «رين» (Ren) Editor Power States
    val customPlanets by vm.customPlanets.collectAsStateWithLifecycle()
    val solarPlanets = remember(customPlanets) { DefaultSolarSystem.mergeWithCustom(customPlanets) }
    val activeAmbientSound by vm.ambientSounds.activePreset.collectAsStateWithLifecycle()
    var showPowerProperties by remember(noteId) { mutableStateOf(false) }
    var showQuoteCardStudio by remember(noteId) { mutableStateOf(false) }
    var showTableBuilder by remember(noteId) { mutableStateOf(false) }
    var showAutoToc by remember(noteId) { mutableStateOf(false) }
    var bionicReadingEnabled by remember(noteId) { mutableStateOf(false) }
    var isSecretUnlockedInSession by remember(noteId) { mutableStateOf(false) }
    var secretUnlockPin by remember(noteId) { mutableStateOf("") }
    var secretUnlockError by remember(noteId) { mutableStateOf<String?>(null) }
    var secretUnlockBusy by remember(noteId) { mutableStateOf(false) }
    var timeCapsuleEarlyOpened by remember(noteId) { mutableStateOf(false) }
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, tr("يرجى تفعيل إذن الإشعارات ليتمكن فاليث من عرض التذكيرات"), Toast.LENGTH_LONG).show()
        }
    }
    var viewingPdfInitialPage by remember(noteId) { mutableStateOf<Int?>(null) }

    // 50-step Undo / Redo History
    val undoStack = remember(noteId) { mutableStateListOf<String>() }
    val redoStack = remember(noteId) { mutableStateListOf<String>() }
    var lastRecordedUndoText by remember(noteId) { mutableStateOf("") }

    // Massive-text Smart Sectioned Editor state (decoupled from per-keystroke 200k join/split!)
    var useSectionedMode by remember(noteId) { mutableStateOf(false) }
    var activeSectionIndex by remember(noteId) { mutableIntStateOf(0) }
    var sections by remember(noteId) { mutableStateOf<List<DocumentSection>>(emptyList()) }
    var activeSectionDraft by remember(noteId) { mutableStateOf("") }
    var activeSectionDirty by remember(noteId) { mutableStateOf(false) }
    var backlinksState by remember(noteId) { mutableStateOf<List<BacklinkMatch>>(emptyList()) }
    var unlinkedMentionsState by remember(noteId) { mutableStateOf<List<UnlinkedMentionMatch>>(emptyList()) }

    // In-Note Find & Replace state
    var showFindReplace by remember(noteId) { mutableStateOf(false) }
    var findQuery by remember(noteId) { mutableStateOf("") }
    var replaceQuery by remember(noteId) { mutableStateOf("") }
    var currentMatchIdx by remember(noteId) { mutableIntStateOf(0) }

    var isReadingMode by remember(noteId) { mutableStateOf(false) }
    var isZenMode by remember(noteId) { mutableStateOf(false) }
    var showProperties by remember(noteId) { mutableStateOf(false) }
    var showBacklinksExpanded by remember(noteId) { mutableStateOf(false) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showLocalGraphSheet by remember { mutableStateOf(false) }
    var showSnapshotsSheet by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showFolderSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }
    var viewingPdfAttachment by remember { mutableStateOf<NoteAttachment?>(null) }

    var isRecording by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    val readingListState = rememberLazyListState()
    val editScrollState = rememberScrollState()

    LaunchedEffect(noteId) {
        vm.openTab(noteId)
        val n = vm.storage.getNoteById(noteId)
        if (n != null) {
            loadedNote = n
            title = n.title
            bodyField = TextFieldValue(n.content, selection = TextRange(0))
            externalEditVersion += 1
            lastRecordedUndoText = n.content
            folderId = n.folderId
            isPinned = n.isPinned
            isFavorite = n.isFavorite
            attachments = n.attachments
            noteKind = n.noteKind
            checklistItems = n.checklistItems
            initialWordCount = n.wordCount
            elapsedSecHolder[0] = n.timeSpentSec
            useSectionedMode = n.content.length >= MASSIVE_TEXT_THRESHOLD_CHARS
        }
    }

    // Track focused writing seconds without triggering Compose recomposition every 1s
    LaunchedEffect(noteId) {
        while (true) {
            delay(1_000L)
            elapsedSecHolder[0] += 1L
        }
    }

    // H4: Split massive documents off the Main thread only when loaded, mode toggled, or externally mutated
    LaunchedEffect(noteId, useSectionedMode, externalEditVersion) {
        if (useSectionedMode && bodyField.text.length >= 4_000) {
            val snapshot = bodyField.text
            val split = withContext(Dispatchers.Default) {
                MoriyumiMarkdownVaultEngine.splitIntoSections(snapshot, maxCharsPerSection = 8_000)
            }
            sections = split
            val clampedIdx = activeSectionIndex.coerceIn(0, (split.lastIndex).coerceAtLeast(0))
            activeSectionIndex = clampedIdx
            activeSectionDraft = split.getOrNull(clampedIdx)?.content.orEmpty()
            activeSectionDirty = false
        } else {
            sections = emptyList()
            activeSectionDirty = false
        }
    }

    fun flushActiveSectionToBody(): String {
        if (!useSectionedMode || !activeSectionDirty || sections.isEmpty()) return bodyField.text
        val idx = activeSectionIndex.coerceIn(0, sections.lastIndex)
        val updated = sections.toMutableList()
        updated[idx] = updated[idx].copy(content = activeSectionDraft)
        sections = updated
        activeSectionDirty = false
        val joined = MoriyumiMarkdownVaultEngine.joinSections(updated)
        bodyField = TextFieldValue(joined)
        return joined
    }

    // Debounced flush of active section draft (never joins 200k text on individual keystrokes)
    LaunchedEffect(activeSectionDraft, activeSectionDirty) {
        if (useSectionedMode && activeSectionDirty && sections.isNotEmpty()) {
            hasUnsavedChanges = true
            delay(500L)
            flushActiveSectionToBody()
        }
    }

    // Record Undo checkpoints gracefully after brief typing pauses
    LaunchedEffect(bodyField.text) {
        val cur = bodyField.text
        if (cur != lastRecordedUndoText && loadedNote != null) {
            delay(700L)
            if (cur != lastRecordedUndoText) {
                if (undoStack.size >= 50) undoStack.removeAt(0)
                undoStack.add(lastRecordedUndoText)
                redoStack.clear()
                lastRecordedUndoText = cur
            }
        }
    }

    fun applyTextMutation(newText: String, cursorPos: Int = newText.length) {
        if (newText != bodyField.text) {
            if (undoStack.size >= 50) undoStack.removeAt(0)
            undoStack.add(bodyField.text)
            redoStack.clear()
            lastRecordedUndoText = newText
            bodyField = TextFieldValue(newText, TextRange(cursorPos.coerceIn(0, newText.length)))
            externalEditVersion += 1
        }
    }

    fun persistCurrent(recordVersionSnapshot: Boolean = false) {
        val base = loadedNote ?: return
        // SEC-03: Never overwrite encrypted secret note payload while locked or unverified!
        if (base.isSecretLocked && (!isSecretUnlockedInSession || base.isLockedContentUnavailable)) return
        val contentText = flushActiveSectionToBody()
        val next = base.copy(
            title = title,
            content = contentText,
            folderId = folderId,
            isPinned = isPinned,
            isFavorite = isFavorite,
            attachments = attachments,
            noteKind = noteKind,
            checklistItems = checklistItems,
            timeSpentSec = elapsedSecHolder[0],
        )
        loadedNote = next
        vm.saveNoteWithGamification(next, initialWordCount)
        if (contentText.contains("::")) {
            vm.syncFlashcardsForNote(noteId, contentText)
        }
        initialWordCount = next.wordCount
        hasUnsavedChanges = false
        autoSavedOnce = true
        if (recordVersionSnapshot) {
            vm.recordSnapshot(noteId, title, contentText)
        }
    }

    // Layer 1: Fast 500ms debounced auto-save after any typing or metadata edit
    LaunchedEffect(title, bodyField.text, folderId, isPinned, isFavorite, attachments, noteKind, checklistItems) {
        val base = loadedNote ?: return@LaunchedEffect
        val dirty = title != base.title ||
            bodyField.text != base.content ||
            folderId != base.folderId ||
            isPinned != base.isPinned ||
            isFavorite != base.isFavorite ||
            attachments != base.attachments ||
            noteKind != base.noteKind ||
            checklistItems != base.checklistItems
        if (dirty) {
            hasUnsavedChanges = true
            delay(500L)
            persistCurrent()
        }
    }

    // Layer 2: Continuous-typing 15s safety flush (even if writer never pauses)
    LaunchedEffect(noteId) {
        while (true) {
            delay(15_000L)
            if (loadedNote != null && hasUnsavedChanges) {
                persistCurrent()
            }
        }
    }

    // Layer 3: Immediate auto-save flush when app moves to background / screen turns off
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, noteId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (loadedNote != null && hasUnsavedChanges) {
                    persistCurrent()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            persistCurrent(recordVersionSnapshot = true)
            if (isSpeaking) vm.ttsEngine.stop()
            if (isRecording) vm.voiceRecorder.stopRecording()
        }
    }

    // Export Launchers: Arabic RTL PDF, Microsoft Word (.docx), and Markdown (.md)
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    MoriyumiPdfEngine.exportArabicRtlPdf(title, bodyField.text, out)
                } ?: error(tr("تعذر إنشاء ملف PDF"))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) tr("تم تصدير الملاحظة بصيغة PDF بنجاح") else trf("تعذر التصدير: %1\$s", result.exceptionOrNull()?.message),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val docxExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    MoriyumiDocxEngine.exportDocx(deriveDisplayTitle(title, bodyField.text), bodyField.text, out)
                } ?: error(tr("تعذر إنشاء ملف Word"))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) tr("تم تصدير مستند Word (.docx) بنجاح!") else trf("تعذر التصدير: %1\$s", result.exceptionOrNull()?.message),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    var showExportSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAudioPermissionRationale by remember { mutableStateOf(false) }

    val txtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val txt = MoriyumiNoteTools.exportPlainText(deriveDisplayTitle(title, bodyField.text), bodyField.text)
                context.contentResolver.openOutputStream(uri)?.use { it.write(txt.toByteArray(Charsets.UTF_8)) }
                    ?: error(tr("تعذر إنشاء ملف TXT"))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) tr("تم استخراج الملاحظة بصيغة TXT بنجاح!") else trf("تعذر التصدير: %1\$s", result.exceptionOrNull()?.message),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val mdExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val result = runCatching {
                val md = MoriyumiMarkdownVaultEngine.exportMarkdownWithFrontmatter(title, bodyField.text)
                context.contentResolver.openOutputStream(uri)?.use { it.write(md.toByteArray(Charsets.UTF_8)) }
                    ?: error(tr("تعذر إنشاء ملف Markdown"))
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) tr("تم حفظ ملف Markdown (.md) بنجاح!") else trf("تعذر التصدير: %1\$s", result.exceptionOrNull()?.message),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val attachFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: tr("مرفق")
        val type = when {
            name.endsWith(".pdf", true) -> AttachmentType.PDF
            name.endsWith(".docx", true) -> AttachmentType.DOCX
            name.endsWith(".md", true) -> AttachmentType.MARKDOWN
            name.endsWith(".mp3", true) || name.endsWith(".m4a", true) -> AttachmentType.AUDIO
            else -> AttachmentType.IMAGE
        }
        attachments = attachments + NoteAttachment(
            id = "att-${UUID.randomUUID()}",
            type = type,
            name = name,
            uri = uri.toString(),
        )
        Toast.makeText(context, trf("تم إرفاق %1\$s", name), Toast.LENGTH_SHORT).show()
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.voiceRecorder.startRecording()
            isRecording = true
        } else {
            Toast.makeText(context, tr("يرجى منح إذن الميكروفون لتسجيل الملاحظات الصوتية"), Toast.LENGTH_SHORT).show()
        }
    }

    // Off-Main-Thread Debounced Indexing to keep main-thread work off the typing path
    var asyncIndex by remember(noteId) { mutableStateOf(EditorAsyncIndex()) }
    LaunchedEffect(bodyField.text, title, isReadingMode) {
        val textSnapshot = bodyField.text
        val readingModeNow = isReadingMode
        if (textSnapshot.length > 4_000) delay(280L)
        val computed = withContext(Dispatchers.Default) {
            val wc = countWords(textSnapshot)
            val mins = estimateReadingTimeMinutes(textSnapshot)
            val links = if (textSnapshot.contains("[[")) MoriyumiKnowledgeEngine.extractWikiLinks(textSnapshot) else emptyList()
            val tags = if (textSnapshot.contains("#")) MoriyumiKnowledgeEngine.extractInlineTags(textSnapshot) else emptyList()
            val outlineList = if (textSnapshot.contains("#")) MoriyumiKnowledgeEngine.extractOutline(textSnapshot) else emptyList()
            val blocks = if (readingModeNow) MoriyumiKnowledgeEngine.parseReadingBlocks(textSnapshot) else emptyList()
            val checks = if (textSnapshot.contains("[ ]") || textSnapshot.contains("[x]", true)) {
                MoriyumiNoteTools.parseChecklistItems(textSnapshot)
            } else emptyList()
            val markers = if (textSnapshot.contains("[⏱")) AudioMarkerParser.extractMarkers(textSnapshot) else emptyList()
            EditorAsyncIndex(wc, mins, links, tags, outlineList, blocks, checks, markers)
        }
        asyncIndex = computed
    }

    // H4: Compute backlinks & unlinked mentions lazily on Dispatchers.IO only when expanded
    LaunchedEffect(noteId, title, showBacklinksExpanded) {
        if (!showBacklinksExpanded) return@LaunchedEffect
        val displayTitle = deriveDisplayTitle(title, bodyField.text.take(240))
        val (back, unlinked) = vm.computeEditorBacklinks(noteId, displayTitle)
        backlinksState = back
        unlinkedMentionsState = unlinked
    }

    // Find matches off main thread
    var findMatchIndices by remember(noteId) { mutableStateOf<List<Int>>(emptyList()) }
    LaunchedEffect(findQuery, bodyField.text, showFindReplace) {
        if (!showFindReplace || findQuery.isBlank()) {
            findMatchIndices = emptyList()
            currentMatchIdx = 0
            return@LaunchedEffect
        }
        val textSnap = bodyField.text
        val qSnap = findQuery
        val matches = withContext(Dispatchers.Default) {
            val found = mutableListOf<Int>()
            var pos = 0
            while (pos < textSnap.length && found.size < 2000) {
                val idx = textSnap.indexOf(qSnap, pos, ignoreCase = true)
                if (idx < 0) break
                found.add(idx)
                pos = idx + qSnap.length.coerceAtLeast(1)
            }
            found
        }
        findMatchIndices = matches
        if (currentMatchIdx >= matches.size) currentMatchIdx = 0
    }

    // Massive-text flag
    val isMassiveText = bodyField.text.length >= MASSIVE_TEXT_THRESHOLD_CHARS

    // Live [[ Autocomplete state
    val activeWikiQuery = remember(bodyField, isReadingMode, useSectionedMode) {
        if (!isReadingMode && !useSectionedMode) {
            MoriyumiKnowledgeEngine.detectActiveWikiQuery(bodyField.text, bodyField.selection.start)
        } else {
            null
        }
    }
    val wikiSuggestions = remember(activeWikiQuery, allSummaries, noteId) {
        val q = activeWikiQuery ?: return@remember emptyList()
        allSummaries.filter {
            it.id != noteId && !it.isSecretLocked && deriveDisplayTitle(it.title, it.excerpt).isNotBlank() &&
                (q.query.isBlank() || deriveDisplayTitle(it.title, it.excerpt).contains(q.query, ignoreCase = true))
        }.take(6)
    }

    val openTabNotes = remember(settings.openTabIds, allSummaries) {
        val byId = allSummaries.associateBy { it.id }
        settings.openTabIds.mapNotNull { byId[it] }
    }

    val existingTitlesLower = remember(allSummaries) {
        allSummaries.asSequence()
            .filterNot { it.isSecretLocked }
            .map { deriveDisplayTitle(it.title, it.excerpt).trim().lowercase() }
            .filter { it.isNotBlank() }
            .toHashSet()
    }

    val readingScrollProgress by remember {
        derivedStateOf {
            val total = asyncIndex.readingBlocks.size.coerceAtLeast(1)
            val first = readingListState.firstVisibleItemIndex
            ((first + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    fun insertAtCursor(snippet: String) {
        val txt = bodyField.text
        val start = bodyField.selection.start.coerceIn(0, txt.length)
        val end = bodyField.selection.end.coerceIn(0, txt.length)
        val updated = txt.substring(0, start) + snippet + txt.substring(end)
        applyTextMutation(updated, start + snippet.length)
    }

    val rootContainerModifier = with(sharedTransitionScope) {
        if (reduceMotion || !enableSharedTransitions) {
            Modifier.fillMaxSize().background(c.background).imePadding()
        } else {
            Modifier
                .fillMaxSize()
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "note-card-$noteId"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> MoriyumiMotion.heroSpring() },
                )
                .background(c.background)
                .imePadding()
        }
    }

    Column(modifier = rootContainerModifier) {
        // 1. Open Document Tabs Strip (hides cleanly in Focus/Zen Mode)
        AnimatedVisibility(
            visible = !isZenMode && openTabNotes.size > 1,
            enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
            exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface.copy(alpha = 0.9f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(openTabNotes, key = { it.id }) { tabNote ->
                    val active = tabNote.id == noteId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) c.surfaceTint else c.background.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (active) c.primary.copy(alpha = 0.5f) else c.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (!active) {
                                    persistCurrent()
                                    onOpenNote(tabNote.id)
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (tabNote.isSecretLocked) tr("ملاحظة سرّية") else deriveDisplayTitle(tabNote.title, tabNote.excerpt),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) c.primary else c.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(96.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("إغلاق التبويب"),
                                tint = c.muted,
                                modifier = Modifier.size(14.dp).clickable { vm.closeTab(tabNote.id) },
                            )
                        }
                    }
                }
            }
        }

        val sealedUntilMs = loadedNote?.timeCapsuleUnlockAtMs
        val isTimeCapsuleSealed = sealedUntilMs != null && sealedUntilMs > System.currentTimeMillis() && !timeCapsuleEarlyOpened
        val isSecretGated = loadedNote?.isSecretLocked == true && !isSecretUnlockedInSession
        val isContentBlocked = isTimeCapsuleSealed || isSecretGated

        // 2. Slim Minimalist Top Bar (NO title box inside the page!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = {
                    if (!isContentBlocked) persistCurrent(recordVersionSnapshot = true)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("رجوع"), tint = c.foreground)
                }
                if (!isContentBlocked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isReadingMode) c.primary else c.surface,
                    border = BorderStroke(1.dp, if (isReadingMode) c.primary else c.border),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { isReadingMode = !isReadingMode },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isReadingMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (isReadingMode) c.onPrimary else c.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isReadingMode) tr("تحرير") else tr("قراءة"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isReadingMode) c.onPrimary else c.foreground,
                        )
                    }
                }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (!isZenMode && !isContentBlocked) {
                    IconButton(onClick = { showPowerProperties = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = tr("ألوان وخصائص وكوكب الملاحظة"),
                            tint = loadedNote?.colorHex?.let { parseHexColor(it, c.primary) } ?: c.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            noteKind = if (noteKind == NoteKind.CHECKLIST) NoteKind.TEXT else NoteKind.CHECKLIST
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (noteKind == NoteKind.CHECKLIST) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = tr("تبديل وضع قائمة المهام"),
                            tint = if (noteKind == NoteKind.CHECKLIST) c.secondary else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = { showQuoteCardStudio = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = tr("بطاقة اقتباس PNG"), tint = c.secondary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showFolderSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = tr("تصنيف في مجلد"),
                            tint = if (folderId != null) c.primary else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onOpenFocusTimer, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = tr("مؤقت الكتابة الصارم والهدف اليومي"),
                            tint = if (focusSession.isActive) c.primary else c.secondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = { showExportSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = tr("استخراج PDF / Word / TXT"), tint = c.primary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showFindReplace = !showFindReplace }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.FindReplace, contentDescription = tr("بحث واستبدال"), tint = if (showFindReplace) c.primary else c.foreground, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showLocalGraphSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Hub, contentDescription = tr("الشبكة الموضعية"), tint = c.primary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showOutlineSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = tr("فهرس العناوين"), tint = c.foreground, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showSnapshotsSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = tr("سجل النسخ"), tint = c.muted, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = tr("حذف الملاحظة"), tint = c.error.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = {
                            if (isSpeaking) {
                                vm.ttsEngine.stop()
                                isSpeaking = false
                            } else {
                                vm.ttsEngine.speak(bodyField.text.take(3500))
                                isSpeaking = true
                            }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = tr("تلاوة صوتية"),
                            tint = if (isSpeaking) c.error else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (!isContentBlocked) {
                    IconButton(onClick = { isZenMode = !isZenMode }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isZenMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = tr("وضع التركيز"),
                            tint = if (isZenMode) c.primary else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Moriyumi v7.0 «رين»: Time Capsule Sealed Guard & Per-Note Secret Vault Lock Guard (SEC-03)
        if (isTimeCapsuleSealed && sealedUntilMs != null) {
            val unlockDateStr = remember(sealedUntilMs) {
                SimpleDateFormat("yyyy-MM-dd · HH:mm", Locale.US).format(Date(sealedUntilMs))
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                AtelierCard(
                    containerColor = c.surface,
                    borderColor = c.primary.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(tr("⏳ كبسولة زمنية مختومة"), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.primary)
                        Text(
                            text = trf("هذه الملاحظة رسالة إلى مستقبلك، وموعد فتحها هو:\n%1\$s", unlockDateStr),
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.foreground,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, c.border)) {
                                Text(tr("العودة"), color = c.foreground)
                            }
                            Button(
                                onClick = { timeCapsuleEarlyOpened = true },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) {
                                Text(tr("فتح مبكر الآن"))
                            }
                        }
                    }
                }
            }
        } else if (isSecretGated) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                AtelierCard(
                    containerColor = c.surface,
                    borderColor = c.secondary.copy(alpha = 0.6f),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.secondary, modifier = Modifier.size(44.dp))
                        Text(tr("ملاحظة خاصة مقفلة"), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                        Text(
                            text = if (settings.securityEnabled) {
                                tr("محتوى هذه الملاحظة محمي ومشفّر على جهازك. أدخل رمزك السري لفتحها.")
                            } else {
                                tr("محتوى هذه الملاحظة محمي بمفتاح أمان جهازك. يمكنك إضافة رمز سري من الإعدادات لحماية إضافية.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        if (settings.securityEnabled) {
                            OutlinedTextField(
                                value = secretUnlockPin,
                                onValueChange = { secretUnlockPin = it.filter { ch -> ch.isDigit() }.take(12); secretUnlockError = null },
                                label = { Text(tr("الرمز السري لفتح الملاحظة")) },
                                singleLine = true,
                                enabled = !secretUnlockBusy,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (secretUnlockError != null) {
                            Text(secretUnlockError!!, style = MaterialTheme.typography.bodySmall, color = c.error)
                        }
                        Button(
                            enabled = !secretUnlockBusy && (!settings.securityEnabled || secretUnlockPin.isNotBlank()),
                            onClick = {
                                secretUnlockBusy = true
                                secretUnlockError = null
                                scope.launch {
                                    val authOk = if (settings.securityEnabled) {
                                        val res = vm.verifySecretNoteAccess(secretUnlockPin)
                                        if (!res.success) {
                                            secretUnlockError = res.errorMessage ?: tr("الرمز السري غير صحيح")
                                            secretUnlockPin = ""
                                            false
                                        } else {
                                            true
                                        }
                                    } else {
                                        val ok = vm.unlockSecretVaultWithDeviceKeystore()
                                        if (!ok) secretUnlockError = tr("تعذر فتح مفتاح التشفير")
                                        ok
                                    }
                                    if (authOk) {
                                        vm.loadUnlockedNote(noteId).onSuccess { decrypted ->
                                            if (decrypted != null) {
                                                loadedNote = decrypted
                                                title = decrypted.title
                                                bodyField = TextFieldValue(decrypted.content, selection = TextRange(0))
                                                externalEditVersion += 1
                                                lastRecordedUndoText = decrypted.content
                                                attachments = decrypted.attachments
                                                checklistItems = decrypted.checklistItems
                                                initialWordCount = decrypted.wordCount
                                                useSectionedMode = decrypted.content.length >= MASSIVE_TEXT_THRESHOLD_CHARS
                                                secretUnlockPin = ""
                                                isSecretUnlockedInSession = true
                                            } else {
                                                secretUnlockError = tr("الملاحظة غير موجودة")
                                            }
                                        }.onFailure { err ->
                                            secretUnlockError = err.message ?: tr("فشل فك تشفير الملاحظة السرية")
                                        }
                                    }
                                    secretUnlockBusy = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = Color(0xFF061E1A)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (secretUnlockBusy) tr("جارٍ فك التشفير...") else tr("🔓 فك التشفير والفتح"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {

        // Flexcil-style PDF Source Study Link Banner (1-tap jump back to exact PDF page!)
        val linkedPdfUri = loadedNote?.sourcePdfUri
        if (!isZenMode && !linkedPdfUri.isNullOrBlank()) {
            val pdfPage = loadedNote?.sourcePdfPage ?: 0
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.surfaceTint,
                border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        viewingPdfInitialPage = pdfPage
                        viewingPdfAttachment = NoteAttachment(
                            id = "src-pdf-$noteId",
                            type = AttachmentType.PDF,
                            name = title.ifBlank { tr("مصدر PDF") },
                            uri = linkedPdfUri,
                        )
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.secondary, modifier = Modifier.size(17.dp))
                    Text(
                        text = trf("العودة إلى مصدر PDF · صفحة %1\$s", pdfPage + 1),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = c.secondary,
                    )
                }
            }
        }

        // Synced Audio Timestamp Marker Jump Chips (computed off-main in asyncIndex)
        val audioMarkers = asyncIndex.audioMarkers
        val primaryAudioAttachment = remember(attachments) { attachments.firstOrNull { it.type == AttachmentType.AUDIO } }
        if (!isZenMode && audioMarkers.isNotEmpty() && primaryAudioAttachment != null) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(audioMarkers, key = { "${it.startIndex}-${it.seconds}" }) { marker ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                // BUG-01: playOrSeekTo takes seconds directly (it multiplies by 1000 internally)
                                vm.voiceRecorder.playOrSeekTo(primaryAudioAttachment.uri, marker.seconds)
                                Toast.makeText(context, trf("الانتقال إلى %1\$s", marker.rawTag), Toast.LENGTH_SHORT).show()
                            },
                    ) {
                        Text(
                            text = marker.rawTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // True Ghost Placeholder helper text (disappears the instant user types first character!)
        val editorGhostPlaceholder = remember(loadedNote?.treeId, loadedNote?.parentNoteId, title) {
            when {
                loadedNote?.parentNoteId != null -> tr("اكتب تفاصيل هذا الغصن المتفرّع هنا...")
                loadedNote?.treeId != null -> tr("ابدأ بكتابة جذور هذه الفكرة هنا حبة بحبة...")
                title.startsWith(tr("يوميات ")) -> tr("دوّن يومك وأفكارك بحرية هنا...")
                else -> tr("اكتب بحرية هنا... (يدعم [[الروابط]] و #الوسوم)")
            }
        }
        val parentBranchNote = remember(loadedNote?.parentNoteId, allSummaries) {
            val pid = loadedNote?.parentNoteId ?: return@remember null
            allSummaries.firstOrNull { it.id == pid }
        }
        if (!isZenMode && parentBranchNote != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.surfaceTint,
                    border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        persistCurrent()
                        onOpenNote(parentBranchNote.id)
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Park, contentDescription = null, tint = c.secondary, modifier = Modifier.size(14.dp))
                        Text(
                            text = trf("متفرّع من: %1\$s", deriveDisplayTitle(parentBranchNote.title, parentBranchNote.excerpt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Live Reading Progress Indicator for Long Books / Massive Texts
        if (isReadingMode && asyncIndex.readingBlocks.size > 4) {
            LinearProgressIndicator(
                progress = { readingScrollProgress },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = c.primary,
                trackColor = c.surfaceElevated,
            )
        }

        // 3. In-Note Find & Replace Bar (Essential for Massive Texts!)
        AnimatedVisibility(
            visible = showFindReplace,
            enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
            exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
        ) {
            Surface(
                color = c.surface,
                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text(tr("ابحث داخل الملاحظة..."), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (findMatchIndices.isEmpty()) "0" else "${currentMatchIdx + 1}/${findMatchIndices.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primary,
                        )
                        IconButton(
                            onClick = {
                                if (findMatchIndices.isNotEmpty()) {
                                    currentMatchIdx = (currentMatchIdx + 1) % findMatchIndices.size
                                    val pos = findMatchIndices[currentMatchIdx]
                                    bodyField = bodyField.copy(selection = TextRange(pos, (pos + findQuery.length).coerceAtMost(bodyField.text.length)))
                                }
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = tr("التالي"), tint = c.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text(tr("استبدال بـ..."), style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                if (findQuery.isNotBlank() && findMatchIndices.isNotEmpty()) {
                                    val pos = findMatchIndices[currentMatchIdx]
                                    val txt = bodyField.text
                                    val replaced = txt.substring(0, pos) + replaceQuery + txt.substring((pos + findQuery.length).coerceAtMost(txt.length))
                                    applyTextMutation(replaced, pos + replaceQuery.length)
                                }
                            },
                            border = BorderStroke(1.dp, c.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text(tr("استبدال"), style = MaterialTheme.typography.labelSmall, color = c.foreground) }
                        Button(
                            onClick = {
                                if (findQuery.isNotBlank() && findMatchIndices.isNotEmpty()) {
                                    val count = findMatchIndices.size
                                    val replaced = bodyField.text.replace(findQuery, replaceQuery, ignoreCase = true)
                                    applyTextMutation(replaced)
                                    Toast.makeText(context, trf("تم استبدال %1\$s موضع", count), Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text(tr("الكل"), style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // 4. Collapsible Properties Bar (Quiet Rename + Export Word/PDF/MD + Stats)
        NoteEditorPropertiesSection(
            visible = !isZenMode,
            showProperties = showProperties,
            onToggleProperties = { showProperties = !showProperties },
            wordCount = asyncIndex.wordCount,
            readingMins = asyncIndex.readingMins,
            hasUnsavedChanges = hasUnsavedChanges,
            autoSavedOnce = autoSavedOnce,
            isMassiveText = isMassiveText,
            useSectionedMode = useSectionedMode,
            isPinned = isPinned,
            onTogglePinned = { isPinned = !isPinned },
            isFavorite = isFavorite,
            onToggleFavorite = { isFavorite = !isFavorite },
            currentFolderName = folders.firstOrNull { it.id == folderId }?.name,
            onOpenFolderSheet = { showFolderSheet = true },
            onOpenRename = {
                renameDraft = title
                showRenameDialog = true
            },
            onToggleSectionedMode = {
                flushActiveSectionToBody()
                useSectionedMode = !useSectionedMode
            },
            safeExportName = deriveDisplayTitle(title, bodyField.text).replace(Regex("""[^\p{L}\p{N}_-]"""), "_"),
            onExportDocx = { docxExportLauncher.launch("$it.docx") },
            onExportPdf = { pdfExportLauncher.launch("$it.pdf") },
            onExportMd = { mdExportLauncher.launch("$it.md") },
            onShare = {
                val md = MoriyumiMarkdownVaultEngine.exportMarkdownWithFrontmatter(title, bodyField.text)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, deriveDisplayTitle(title, bodyField.text))
                    putExtra(Intent.EXTRA_TEXT, md)
                }
                context.startActivity(Intent.createChooser(send, tr("مشاركة الملاحظة")))
            },
            onTrash = { loadedNote?.let { vm.moveToTrash(it); onBack() } },
        )

        // Smart Chapter/Section Selector Strip for Ultra-Massive Documents
        if (!isReadingMode && useSectionedMode && sections.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(sections, key = { it.index }) { sec ->
                    val active = sec.index == activeSectionIndex
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) c.secondary else c.surface,
                        border = BorderStroke(1.dp, if (active) c.secondary else c.border),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                            if (!active) {
                                flushActiveSectionToBody()
                                activeSectionIndex = sec.index
                                activeSectionDraft = sections.getOrNull(sec.index)?.content.orEmpty()
                                activeSectionDirty = false
                            }
                        },
                    ) {
                        Text(
                            text = sec.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color(0xFF061E1A) else c.foreground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Live [[ WikiLink Autocomplete Popup
        AnimatedVisibility(
            visible = activeWikiQuery != null,
            enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
            exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
        ) {
            val q = activeWikiQuery
            if (q != null) {
                AtelierCard(
                    containerColor = c.surfaceTint,
                    borderColor = c.primary.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(tr("ربط معرفي سريع [[...]]"), style = MaterialTheme.typography.labelSmall, color = c.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (wikiSuggestions.isEmpty() && q.query.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.surface,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                val txt = bodyField.text
                                val inserted = "[[${q.query}]]"
                                applyTextMutation(txt.substring(0, q.replaceStart) + inserted + txt.substring(q.replaceEnd), q.replaceStart + inserted.length)
                            },
                        ) {
                            Text(trf("إدراج رابط جديد [[%1\$s]]", q.query), style = MaterialTheme.typography.bodySmall, color = c.primary, modifier = Modifier.padding(10.dp))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            wikiSuggestions.forEach { target ->
                                val targetLabel = deriveDisplayTitle(target.title, target.excerpt)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.surface.copy(alpha = 0.85f))
                                        .clickable {
                                            val txt = bodyField.text
                                            val inserted = "[[$targetLabel]]"
                                            applyTextMutation(txt.substring(0, q.replaceStart) + inserted + txt.substring(q.replaceEnd), q.replaceStart + inserted.length)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                    Text(targetLabel, style = MaterialTheme.typography.bodySmall, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. MAIN PURE CONTENT CANVAS (NO IN-NOTE TITLE! Full-screen virtualized reading OR massive-text editor!)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = isReadingMode,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        (fadeIn(tween(200)) + scaleIn(tween(220, easing = MoriyumiMotion.EaseOut), initialScale = 0.985f))
                            .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.985f))
                    }
                },
                label = "pureCanvasMode",
            ) { reading ->
            if (reading) {
                // Virtualized LazyColumn Reading Engine with Bionic Reading & Collapsible Sections
                LazyColumn(
                    state = readingListState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 56.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (bionicReadingEnabled) c.primary.copy(alpha = 0.22f) else c.surface,
                                border = BorderStroke(1.dp, if (bionicReadingEnabled) c.primary else c.border),
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { bionicReadingEnabled = !bionicReadingEnabled },
                            ) {
                                Text(
                                    text = if (bionicReadingEnabled) tr("⚡ قراءة بيونيك + طيّ: مفعّل") else tr("⚡ قراءة بيونيك + طيّ الأقسام"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bionicReadingEnabled) c.primary else c.muted,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.surface,
                                border = BorderStroke(1.dp, c.border),
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { showAutoToc = true },
                            ) {
                                Text(
                                    text = tr("📑 فهرس تلقائي"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.foreground,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    if (noteKind == NoteKind.CHECKLIST && checklistItems.isNotEmpty()) {
                        item {
                            ChecklistEditorPanel(
                                items = checklistItems,
                                onItemsChanged = { checklistItems = it },
                            )
                        }
                    }
                    if (bionicReadingEnabled && bodyField.text.isNotBlank()) {
                        item {
                            CollapsibleBionicReadingPanel(
                                content = bodyField.text,
                                bionicEnabled = true,
                            )
                        }
                    } else if (asyncIndex.readingBlocks.isEmpty()) {
                        item {
                            Text(
                                text = tr("صفحة فارغة — اضغط «تحرير» في الأعلى للبدء."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted,
                                modifier = Modifier.padding(vertical = 32.dp),
                            )
                        }
                    } else {
                        itemsIndexed(asyncIndex.readingBlocks) { _, block ->
                            ReadingBlockCard(
                                block = block,
                                fontSizeSp = settings.fontSizeSp,
                                onToggleChecklist = { lineIdx ->
                                    val nextText = MoriyumiNoteTools.toggleChecklistItem(bodyField.text, lineIdx)
                                    applyTextMutation(nextText)
                                },
                                onClickWikiLink = { targetTitle ->
                                    scope.launch {
                                        persistCurrent()
                                        val targetId = vm.openOrCreateNoteByTitle(targetTitle, folderId)
                                        onOpenNote(targetId)
                                    }
                                },
                            )
                        }
                    }

                    if (!isZenMode) {
                        item {
                            EditorLinksAndAttachmentsFooter(
                                attachments = attachments,
                                outgoingLinks = asyncIndex.outgoingLinks,
                                backlinks = backlinksState,
                                unlinkedMentions = unlinkedMentionsState,
                                existingTitlesLower = existingTitlesLower,
                                showBacklinksExpanded = showBacklinksExpanded,
                                onToggleBacklinks = { showBacklinksExpanded = !showBacklinksExpanded },
                                onPlayAudio = { vm.voiceRecorder.togglePlayback(it) },
                                onOpenPdf = { viewingPdfAttachment = it },
                                onOpenWikiLink = { targetTitle ->
                                    scope.launch {
                                        persistCurrent()
                                        val nextId = vm.openOrCreateNoteByTitle(targetTitle, folderId)
                                        onOpenNote(nextId)
                                    }
                                },
                                onOpenNoteId = { id -> persistCurrent(); onOpenNote(id) },
                                onLinkUnlinked = { src ->
                                    vm.linkUnlinkedMention(src, deriveDisplayTitle(title, bodyField.text))
                                    Toast.makeText(context, tr("تم تحويل الإشارة إلى رابط معرفي!"), Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }
            } else if (useSectionedMode && sections.isNotEmpty()) {
                // H4: Sectioned Long-Document Editor — edits ONLY activeSectionDraft on keystrokes (0 full-doc join/split!)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(editScrollState)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = activeSectionDraft,
                        onValueChange = { updatedSec ->
                            activeSectionDraft = updatedSec
                            activeSectionDirty = true
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = c.foreground,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * 1.62f).sp,
                        ),
                        cursorBrush = SolidColor(c.primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp),
                        decorationBox = { inner ->
                            if (activeSectionDraft.isEmpty()) {
                                Text(
                                    text = editorGhostPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.fontSizeSp.sp),
                                    color = c.muted.copy(alpha = 0.48f),
                                )
                            }
                            inner()
                        },
                    )
                    Spacer(modifier = Modifier.height(48.dp))
                }
            } else if (isMassiveText) {
                // Contiguous Native Android EditText — uses externalEditVersion so update never copies 200k chars during typing!
                val textColorArgb = c.foreground.toArgb()
                val hintColorArgb = c.muted.copy(alpha = 0.5f).toArgb()
                AndroidView(
                    factory = { ctx ->
                        EditText(ctx).apply {
                            background = null
                            gravity = Gravity.TOP or Gravity.START
                            setTextColor(textColorArgb)
                            setHintTextColor(hintColorArgb)
                            hint = editorGhostPlaceholder
                            textSize = settings.fontSizeSp
                            setLineSpacing(8f, 1.35f)
                            setPadding(52, 24, 52, 96)
                            isVerticalScrollBarEnabled = true
                            tag = externalEditVersion
                            setText(bodyField.text)
                            addTextChangedListener(object : TextWatcher {
                                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                                override fun afterTextChanged(s: Editable?) {
                                    val v = s?.toString().orEmpty()
                                    if (v != bodyField.text) {
                                        bodyField = TextFieldValue(v, TextRange(selectionStart.coerceIn(0, v.length)))
                                    }
                                }
                            })
                        }
                    },
                    update = { et ->
                        et.setTextColor(textColorArgb)
                        et.textSize = settings.fontSizeSp
                        if (et.tag != externalEditVersion) {
                            et.tag = externalEditVersion
                            val sel = bodyField.selection.start.coerceIn(0, bodyField.text.length)
                            et.setText(bodyField.text)
                            et.setSelection(sel)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Crisp Unbounded Pure-Content Compose Canvas (starts right at the top — NO title!)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(editScrollState)
                        .padding(horizontal = 20.dp),
                ) {
                    if (noteKind == NoteKind.CHECKLIST) {
                        Spacer(modifier = Modifier.height(6.dp))
                        ChecklistEditorPanel(
                            items = checklistItems,
                            onItemsChanged = { checklistItems = it },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (asyncIndex.checklistItems.isNotEmpty()) {
                        val done = asyncIndex.checklistItems.count { it.checked }
                        val progress by animateFloatAsState(
                            targetValue = done.toFloat() / asyncIndex.checklistItems.size.toFloat(),
                            animationSpec = if (reduceMotion) tween(0) else MoriyumiMotion.snappySpring(),
                            label = "checklistProgress",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50)),
                                color = c.success,
                                trackColor = c.surfaceElevated,
                                strokeCap = StrokeCap.Round,
                            )
                            Text("$done/${asyncIndex.checklistItems.size}", style = MaterialTheme.typography.labelSmall, color = c.success)
                        }
                    }

                    BasicTextField(
                        value = bodyField,
                        onValueChange = { bodyField = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = c.foreground,
                            fontSize = settings.fontSizeSp.sp,
                            lineHeight = (settings.fontSizeSp * 1.62f).sp,
                        ),
                        cursorBrush = SolidColor(c.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 380.dp)
                            .padding(vertical = 10.dp),
                        decorationBox = { inner ->
                            if (bodyField.text.isEmpty()) {
                                Text(
                                    text = editorGhostPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.fontSizeSp.sp),
                                    color = c.muted.copy(alpha = 0.48f),
                                )
                            }
                            inner()
                        },
                    )

                    if (!isZenMode) {
                        EditorLinksAndAttachmentsFooter(
                            attachments = attachments,
                            outgoingLinks = asyncIndex.outgoingLinks,
                            backlinks = backlinksState,
                            unlinkedMentions = unlinkedMentionsState,
                            existingTitlesLower = existingTitlesLower,
                            showBacklinksExpanded = showBacklinksExpanded,
                            onToggleBacklinks = { showBacklinksExpanded = !showBacklinksExpanded },
                            onPlayAudio = { vm.voiceRecorder.togglePlayback(it) },
                            onOpenPdf = { viewingPdfAttachment = it },
                            onOpenWikiLink = { targetTitle ->
                                scope.launch {
                                    persistCurrent()
                                    val nextId = vm.openOrCreateNoteByTitle(targetTitle, folderId)
                                    onOpenNote(nextId)
                                }
                            },
                            onOpenNoteId = { id -> persistCurrent(); onOpenNote(id) },
                            onLinkUnlinked = { src ->
                                vm.linkUnlinkedMention(src, deriveDisplayTitle(title, bodyField.text))
                                Toast.makeText(context, tr("تم تحويل الإشارة إلى رابط معرفي!"), Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
            }

            // Ultra-Smooth Floating Quick-Jump Navigator Pill (Top / Outline / Bottom)
            // Lives in outer BoxScope (NOT inside AnimatedContent!) so it wraps tightly around its 3 icons!
            if (!isZenMode && bodyField.text.length >= 420) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    if (isReadingMode) readingListState.animateScrollToItem(0)
                                    else editScrollState.animateScrollTo(0)
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = tr("أعلى الملاحظة"), tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showOutlineSheet = true },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = tr("فهرس التنقل"), tint = c.foreground, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    if (isReadingMode && asyncIndex.readingBlocks.isNotEmpty()) {
                                        readingListState.animateScrollToItem(asyncIndex.readingBlocks.lastIndex)
                                    } else {
                                        editScrollState.animateScrollTo(editScrollState.maxValue)
                                    }
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = tr("أسفل الملاحظة"), tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // 6. Mobile Formatting Ribbon (extracted to keep NoteEditorScreen DEX register count lean)
        NoteEditorFormattingRibbon(
            visible = !isReadingMode,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isRecording = isRecording,
            onUndo = {
                if (undoStack.isNotEmpty()) {
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    redoStack.add(bodyField.text)
                    lastRecordedUndoText = prev
                    bodyField = TextFieldValue(prev, TextRange(prev.length))
                }
            },
            onRedo = {
                if (redoStack.isNotEmpty()) {
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    undoStack.add(bodyField.text)
                    lastRecordedUndoText = next
                    bodyField = TextFieldValue(next, TextRange(next.length))
                }
            },
            onInsert = { insertAtCursor(it) },
            onOpenTemplates = { showTemplatesDialog = true },
            onToggleVoice = {
                if (isRecording) {
                    val res = vm.voiceRecorder.stopRecording().getOrNull()
                    isRecording = false
                    if (res != null) {
                        attachments = attachments + NoteAttachment(
                            id = "aud-${UUID.randomUUID()}",
                            type = AttachmentType.AUDIO,
                            name = res.fileName,
                            uri = res.filePath,
                            sizeBytes = res.sizeBytes,
                            durationSec = res.durationSec,
                        )
                        Toast.makeText(context, tr("تم حفظ التسجيل الصوتي"), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        vm.voiceRecorder.startRecording()
                        isRecording = true
                    } else {
                        showAudioPermissionRationale = true
                    }
                }
            },
            onOpenTableBuilder = { showTableBuilder = true },
            onPasteImage = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip
                val uri = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).uri else null
                if (uri != null) {
                    scope.launch {
                        val savedId = vm.createOrAttachSharedImage(uri, targetNoteId = noteId)
                        val refreshed = if (savedId != null) vm.storage.getNoteById(savedId) else null
                        if (refreshed != null) {
                            attachments = refreshed.attachments
                            loadedNote = refreshed
                        }
                        Toast.makeText(context, tr("تم حفظ الصورة داخل الملاحظة"), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, tr("انسخ صورة من المتصفح أو شاركها إلى فاليث لإضافتها فوراً دون إنترنت"), Toast.LENGTH_LONG).show()
                }
            },
            onInsertTimeMarker = {
                val marker = AudioMarkerParser.formatTag(vm.voiceRecorder.currentRecordingElapsedSec())
                insertAtCursor(" $marker ")
            },
            onAttachFile = { attachFileLauncher.launch(arrayOf("*/*")) },
            onSaveSnapshot = {
                persistCurrent(recordVersionSnapshot = true)
                Toast.makeText(context, tr("تم حفظ نسخة محلية في السجل"), Toast.LENGTH_SHORT).show()
            },
        )
        }
    }

    // Quiet Rename & Delete Dialogs
    if (showDeleteConfirm) {
        EditorDeleteConfirmDialog(
            displayTitle = deriveDisplayTitle(title, bodyField.text),
            onConfirm = {
                val current = loadedNote
                showDeleteConfirm = false
                if (current != null) {
                    vm.moveToTrash(current)
                    Toast.makeText(context, tr("تم نقل الملاحظة إلى سلة المحذوفات"), Toast.LENGTH_SHORT).show()
                }
                onBack()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showRenameDialog) {
        EditorRenameDialog(
            renameDraft = renameDraft,
            onDraftChange = { renameDraft = it },
            onConfirm = {
                title = renameDraft.trim()
                showRenameDialog = false
                persistCurrent()
            },
            onDismiss = { showRenameDialog = false },
        )
    }

    // Native PDF Attachment Viewer Full-Screen Dialog
    val pdfAtt = viewingPdfAttachment
    if (pdfAtt != null) {
        Dialog(
            onDismissRequest = {
                viewingPdfAttachment = null
                viewingPdfInitialPage = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PdfViewerDialogScreen(
                uriString = pdfAtt.uri,
                title = pdfAtt.name,
                vm = vm,
                initialPage = viewingPdfInitialPage,
                onClose = {
                    viewingPdfAttachment = null
                    viewingPdfInitialPage = null
                },
                onOpenExtractedNote = { newId ->
                    viewingPdfAttachment = null
                    viewingPdfInitialPage = null
                    onOpenNote(newId)
                },
            )
        }
    }

    // Moriyumi v7.0 «رين»: All-in-One Power Properties Sheet (ColorNote, Mood, Kanban, Reminders, Secret Lock, Time Capsule, Ambient Sounds, Celestial Move)
    val currentLoadedForProps = loadedNote
    if (showPowerProperties && currentLoadedForProps != null) {
        NotePowerPropertiesDialog(
            note = currentLoadedForProps,
            planets = solarPlanets,
            activeAmbientSound = activeAmbientSound,
            onColorChange = { hex ->
                vm.updateNoteColor(currentLoadedForProps.id, hex)
                loadedNote = currentLoadedForProps.copy(colorHex = hex)
            },
            onMoodChange = { mood ->
                vm.updateNoteMood(currentLoadedForProps.id, mood)
                loadedNote = currentLoadedForProps.copy(moodEmoji = mood)
            },
            onKanbanChange = { status ->
                vm.updateNoteKanbanStatus(currentLoadedForProps.id, status)
                loadedNote = currentLoadedForProps.copy(kanbanStatus = status)
            },
            onSetReminder = { atMs, rep ->
                if (atMs != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.setNoteReminder(currentLoadedForProps.id, atMs, rep)
                loadedNote = currentLoadedForProps.copy(reminderAtMs = atMs, reminderRepeat = rep)
                Toast.makeText(context, if (atMs != null) tr("تم جدولة التذكير المحلي بنجاح 🔔") else tr("تم إلغاء التذكير"), Toast.LENGTH_SHORT).show()
            },
            onToggleStatusBarPin = {
                val nextPinned = !currentLoadedForProps.isStatusBarPinned
                if (nextPinned && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                vm.toggleNoteStatusBarPin(currentLoadedForProps.id)
                loadedNote = currentLoadedForProps.copy(isStatusBarPinned = nextPinned)
                Toast.makeText(context, if (nextPinned) tr("تم تثبيت الملاحظة في شريط الإشعارات 📌") else tr("تم فك التثبيت من الشريط"), Toast.LENGTH_SHORT).show()
            },
            onToggleSecretLock = {
                val nextLocked = !currentLoadedForProps.isSecretLocked
                vm.toggleNoteSecretLock(currentLoadedForProps.id)
                loadedNote = currentLoadedForProps.copy(isSecretLocked = nextLocked)
                if (nextLocked) isSecretUnlockedInSession = true
                Toast.makeText(context, if (nextLocked) tr("تم تفعيل القفل السري لهذه الملاحظة 🔒") else tr("تم إلغاء القفل السري"), Toast.LENGTH_SHORT).show()
            },
            onSetTimeCapsule = { unlockMs ->
                vm.setNoteTimeCapsule(currentLoadedForProps.id, unlockMs)
                loadedNote = currentLoadedForProps.copy(timeCapsuleUnlockAtMs = unlockMs)
                Toast.makeText(context, if (unlockMs != null) tr("تم ختم الكبسولة الزمنية ⏳") else tr("تم فتح الكبسولة الزمنية"), Toast.LENGTH_SHORT).show()
            },
            onSelectAmbientSound = { preset -> vm.selectAmbientSound(preset) },
            onMoveToCelestial = { planetId, moonId, countryCode, lat, lon ->
                vm.moveNoteToCelestialBody(currentLoadedForProps.id, planetId, moonId, countryCode, lat, lon)
                loadedNote = currentLoadedForProps.copy(
                    planetId = planetId,
                    moonId = moonId,
                    countryCode = countryCode,
                    geoLat = lat,
                    geoLon = lon,
                )
                Toast.makeText(context, tr("تم نقل الملاحظة إلى وجهتها الكونية بنجاح 🪐"), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPowerProperties = false },
        )
    }

    if (showQuoteCardStudio) {
        val selStart = bodyField.selection.min.coerceIn(0, bodyField.text.length)
        val selEnd = bodyField.selection.max.coerceIn(0, bodyField.text.length)
        val pickedQuote = if (selEnd > selStart) {
            bodyField.text.substring(selStart, selEnd)
        } else {
            bodyField.text.take(260)
        }
        QuoteCardStudioDialog(
            initialQuote = pickedQuote,
            sourceTitle = deriveDisplayTitle(title, bodyField.text),
            onDismiss = { showQuoteCardStudio = false },
        )
    }

    if (showTableBuilder) {
        VisualTableBuilderDialog(
            onInsertMarkdown = { mdTable -> insertAtCursor("\n$mdTable\n") },
            onDismiss = { showTableBuilder = false },
        )
    }

    if (showAutoToc) {
        val headings = remember(bodyField.text) { NoteTextPowerEngine.extractTocHeadings(bodyField.text) }
        AutoTocDialog(
            headings = headings,
            onSelectHeading = { h ->
                val idx = bodyField.text.indexOf(h.title)
                if (idx >= 0) {
                    bodyField = bodyField.copy(selection = TextRange(idx))
                }
            },
            onDismiss = { showAutoToc = false },
        )
    }

    // Document Outline Bottom Sheet with REAL Scroll-to-Heading jump!
    if (showOutlineSheet) {
        EditorOutlineSheet(
            outline = asyncIndex.outline,
            onSelectHeading = { h ->
                isReadingMode = true
                showOutlineSheet = false
                val blockIdx = asyncIndex.readingBlocks.indexOfFirst {
                    it is ReadingBlock.Heading && it.text == h.text
                }
                if (blockIdx >= 0) {
                    scope.launch {
                        delay(120L)
                        readingListState.animateScrollToItem(blockIdx)
                    }
                }
            },
            onDismiss = { showOutlineSheet = false },
        )
    }

    // Local Mini-Graph Bottom Sheet (computed lazily off-main only when opened)
    if (showLocalGraphSheet) {
        EditorLocalGraphSheet(
            noteId = noteId,
            vm = vm,
            onDoubleTapTarget = { targetId ->
                showLocalGraphSheet = false
                persistCurrent()
                onOpenNote(targetId)
            },
            onDismiss = { showLocalGraphSheet = false },
        )
    }

    // Local Version Snapshots History Sheet
    if (showSnapshotsSheet) {
        EditorSnapshotsSheet(
            snapshots = snapshots,
            onSaveSnapshotNow = {
                persistCurrent(recordVersionSnapshot = true)
                Toast.makeText(context, tr("تم حفظ لقطة الآن"), Toast.LENGTH_SHORT).show()
            },
            onRestoreSnapshot = { snap ->
                title = snap.title
                applyTextMutation(snap.content)
                showSnapshotsSheet = false
                Toast.makeText(context, tr("تمت استعادة هذه النسخة"), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showSnapshotsSheet = false },
        )
    }

    // Folder Picker Sheet
    if (showFolderSheet) {
        EditorFolderPickerSheet(
            folders = folders,
            selectedFolderId = folderId,
            onSelectFolder = { chosen ->
                folderId = chosen
                showFolderSheet = false
            },
            onDismiss = { showFolderSheet = false },
        )
    }

    if (showAudioPermissionRationale) {
        EditorAudioPermissionRationaleDialog(
            onGrant = {
                showAudioPermissionRationale = false
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showAudioPermissionRationale = false },
        )
    }

    // Export Note Sheet (PDF / Word .docx / Plain Text .txt / Markdown .md + Plant as Seed Tree)
    if (showExportSheet) {
        val safeBaseName = deriveDisplayTitle(title, bodyField.text)
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(40)
            .ifBlank { "vaelith_note" }
        val curLoaded = loadedNote
        EditorExportSheet(
            safeBaseName = safeBaseName,
            hasTreeId = !curLoaded?.treeId.isNullOrBlank(),
            showTreeAction = curLoaded != null,
            onExportPdf = { filename ->
                showExportSheet = false
                pdfExportLauncher.launch(filename)
            },
            onExportDocx = { filename ->
                showExportSheet = false
                docxExportLauncher.launch(filename)
            },
            onExportTxt = { filename ->
                showExportSheet = false
                txtExportLauncher.launch(filename)
            },
            onExportMd = { filename ->
                showExportSheet = false
                mdExportLauncher.launch(filename)
            },
            onTreeAction = {
                val cur = loadedNote
                showExportSheet = false
                if (cur != null) {
                    persistCurrent()
                    if (cur.treeId.isNullOrBlank()) {
                        vm.convertNoteToSeedTree(cur.copy(title = title, content = bodyField.text))
                        Toast.makeText(context, tr("أصبحت هذه الملاحظة بذرة في غابة الأفكار!"), Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            val branchId = vm.growBranchNote(cur.copy(title = title, content = bodyField.text), tr("غصن جديد"))
                            Toast.makeText(context, tr("تم تفريع غصن فكرة جديد!"), Toast.LENGTH_SHORT).show()
                            onOpenNote(branchId)
                        }
                    }
                }
            },
            onDismiss = { showExportSheet = false },
        )
    }

    // Insert Template Dialog
    if (showTemplatesDialog) {
        TemplatesPickerDialog(
            onDismiss = { showTemplatesDialog = false },
            onSelectTemplate = { tpl ->
                val expanded = MoriyumiKnowledgeEngine.expandTemplate(
                    template = tpl.bodyTemplate,
                    title = deriveDisplayTitle(title, bodyField.text),
                    dateKey = vm.todayDateKey(),
                    timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                    dayNameAr = tr("اليوم"),
                )
                insertAtCursor(if (bodyField.text.isBlank()) expanded else "\n\n$expanded")
            },
        )
    }
}

@Composable
private fun NoteEditorPropertiesSection(
    visible: Boolean,
    showProperties: Boolean,
    onToggleProperties: () -> Unit,
    wordCount: Int,
    readingMins: Int,
    hasUnsavedChanges: Boolean,
    autoSavedOnce: Boolean,
    isMassiveText: Boolean,
    useSectionedMode: Boolean,
    isPinned: Boolean,
    onTogglePinned: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    currentFolderName: String?,
    onOpenFolderSheet: () -> Unit,
    onOpenRename: () -> Unit,
    onToggleSectionedMode: () -> Unit,
    safeExportName: String,
    onExportDocx: (String) -> Unit,
    onExportPdf: (String) -> Unit,
    onExportMd: (String) -> Unit,
    onShare: () -> Unit,
    onTrash: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    AnimatedVisibility(visible = visible) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleProperties)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedFolderChevron(expanded = showProperties, tint = c.muted)
                    Text(tr("خصائص وتصدير"), style = MaterialTheme.typography.labelSmall, color = c.muted)
                    RollingOdometerText(value = wordCount, suffix = tr("كلمة"), style = MaterialTheme.typography.labelSmall, color = c.primary)
                    Text(trf("· ~%1\$s د", readingMins), style = MaterialTheme.typography.labelSmall, color = c.muted)
                    Text(
                        text = if (hasUnsavedChanges) tr("· جارٍ الحفظ…") else if (autoSavedOnce) tr("· ✓ محفوظ تلقائياً") else tr("· حفظ تلقائي"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnsavedChanges) c.primary else c.success,
                        maxLines = 1,
                    )
                    if (isMassiveText) {
                        AtelierChip(
                            label = if (useSectionedMode) tr("أقسام ذكية") else tr("نص ضخم"),
                            containerColor = c.secondarySoft,
                            contentColor = c.secondary,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onTogglePinned, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.PushPin, contentDescription = tr("تثبيت"), tint = if (isPinned) c.primary else c.muted, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(28.dp)) {
                        Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = tr("مفضلة"), tint = if (isFavorite) c.primary else c.muted, modifier = Modifier.size(15.dp))
                    }
                }
            }

            AnimatedVisibility(
                visible = showProperties,
                enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
                exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
            ) {
                AtelierCard(
                    containerColor = c.surface.copy(alpha = 0.85f),
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenFolderSheet).padding(4.dp),
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                            Text(currentFolderName ?: tr("اختر مجلداً"), style = MaterialTheme.typography.labelMedium, color = c.foreground)
                        }
                        OutlinedButton(
                            onClick = onOpenRename,
                            border = BorderStroke(1.dp, c.border),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("تسمية الملاحظة"), style = MaterialTheme.typography.labelSmall, color = c.foreground)
                        }
                    }

                    if (isMassiveText) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onToggleSectionedMode,
                            border = BorderStroke(1.dp, c.secondary),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            Text(
                                text = if (useSectionedMode) tr("التبديل إلى التحرير المتصل للنص الكامل") else tr("تفعيل التحرير بالأقسام الذكي (أسرع للنصوص الضخمة)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.secondary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            OutlinedButton(
                                onClick = { onExportDocx(safeExportName) },
                                border = BorderStroke(1.dp, c.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Word (.docx)", style = MaterialTheme.typography.labelSmall, color = c.primary)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onExportPdf(safeExportName) },
                                border = BorderStroke(1.dp, c.secondary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.secondary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", style = MaterialTheme.typography.labelSmall, color = c.secondary)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onExportMd(safeExportName) },
                                border = BorderStroke(1.dp, c.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("Markdown (.md)", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onShare,
                                border = BorderStroke(1.dp, c.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = c.muted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("مشاركة"), style = MaterialTheme.typography.labelSmall, color = c.foreground)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onTrash,
                                border = BorderStroke(1.dp, c.error.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.error, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("حذف"), style = MaterialTheme.typography.labelSmall, color = c.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteEditorFormattingRibbon(
    visible: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isRecording: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsert: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onToggleVoice: () -> Unit,
    onOpenTableBuilder: () -> Unit,
    onPasteImage: () -> Unit,
    onInsertTimeMarker: () -> Unit,
    onAttachFile: () -> Unit,
    onSaveSnapshot: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
        exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
    ) {
        Surface(
            color = c.surface,
            border = BorderStroke(1.dp, c.border),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item { RibbonActionChip(icon = Icons.AutoMirrored.Rounded.Undo, label = tr("تراجع"), highlight = canUndo, onClick = onUndo) }
                item { RibbonActionChip(icon = Icons.AutoMirrored.Rounded.Redo, label = tr("إعادة"), highlight = canRedo, onClick = onRedo) }
                item { RibbonActionChip(icon = Icons.Rounded.Link, label = tr("[[رابط]]"), highlight = true) { onInsert("[[") } }
                item { RibbonActionChip(icon = Icons.Rounded.Title, label = tr("عنوان")) { onInsert("\n## ") } }
                item { RibbonActionChip(icon = Icons.Rounded.CheckBox, label = tr("مهمة")) { onInsert("\n- [ ] ") } }
                item { RibbonActionChip(icon = Icons.Rounded.FormatBold, label = tr("عريض")) { onInsert(tr("**نص**")) } }
                item { RibbonActionChip(icon = Icons.Rounded.Info, label = tr("تنبيه")) { onInsert(tr("\n> [!tip] ملاحظة\n> ")) } }
                item { RibbonActionChip(icon = Icons.Rounded.FormatQuote, label = tr("اقتباس")) { onInsert("\n> ") } }
                item { RibbonActionChip(icon = Icons.Rounded.Code, label = tr("كود")) { onInsert("\n```\n\n```\n") } }
                item { RibbonActionChip(icon = Icons.Rounded.HorizontalRule, label = tr("فاصل")) { onInsert("\n---\n") } }
                item { RibbonActionChip(icon = Icons.Rounded.AutoStories, label = tr("قالب"), onClick = onOpenTemplates) }
                item {
                    RibbonActionChip(
                        icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        label = if (isRecording) tr("إيقاف") else tr("صوت"),
                        highlight = isRecording,
                        onClick = onToggleVoice,
                    )
                }
                item { RibbonActionChip(icon = Icons.Rounded.TableChart, label = tr("جدول"), onClick = onOpenTableBuilder) }
                item { RibbonActionChip(icon = Icons.Rounded.ContentPaste, label = tr("لصق صورة"), onClick = onPasteImage) }
                if (isRecording) {
                    item { RibbonActionChip(icon = Icons.Rounded.Timer, label = tr("علامة وقت"), highlight = true, onClick = onInsertTimeMarker) }
                }
                item { RibbonActionChip(icon = Icons.Rounded.AttachFile, label = tr("مرفق"), onClick = onAttachFile) }
                item { RibbonActionChip(icon = Icons.Rounded.History, label = tr("لقطة"), onClick = onSaveSnapshot) }
            }
        }
    }
}
