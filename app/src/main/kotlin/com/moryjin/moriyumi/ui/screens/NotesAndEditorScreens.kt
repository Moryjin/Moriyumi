package com.moryjin.moriyumi.ui.screens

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

private enum class VaultNotesFilter(val label: String) {
    ALL("الكل"),
    PINNED("مثبّتة"),
    FAVORITES("المفضلة"),
    LINKED("مترابطة"),
}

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
private val LIST_EXCERPT_MD_REGEX = Regex("[#>`*]")
private val LIST_CALLOUT_PREFIX_REGEX = Regex("""\[![a-zA-Z]+\]\s*""")

private fun cleanSummaryExcerpt(raw: String, maxChars: Int): String =
    raw.take(maxChars)
        .replace(LIST_CALLOUT_PREFIX_REGEX, "")
        .replace(LIST_EXCERPT_MD_REGEX, "")
        .trim()

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NotesStudioScreen(
    vm: MoriyumiViewModel,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenDrawer: () -> Unit,
    onOpenQuickSwitcher: () -> Unit,
    onOpenTemplates: () -> Unit,
    onImportDocument: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenFocusTimer: () -> Unit = {},
    onOpenInkNotebooks: () -> Unit = {},
    enableSharedTransitions: Boolean = true,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val notes by vm.activeSummaries.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val drawerFolderFilter by vm.selectedFolderFilter.collectAsStateWithLifecycle()
    val drawerTagFilter by vm.selectedInlineTagFilter.collectAsStateWithLifecycle()
    val selectedColorFilter by vm.selectedColorFilter.collectAsStateWithLifecycle()
    val customPlanets by vm.customPlanets.collectAsStateWithLifecycle()
    val solarPlanets = remember(customPlanets) { DefaultSolarSystem.mergeWithCustom(customPlanets) }

    var searchQuery by remember { mutableStateOf("") }
    var sqlSearchMatchedIds by remember { mutableStateOf<Set<String>?>(null) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterPanel by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(VaultNotesFilter.ALL) }
    var notePendingDelete by remember { mutableStateOf<NoteSummary?>(null) }
    var notePendingMoveFolder by remember { mutableStateOf<NoteSummary?>(null) }
    var showQuickCreateFolder by remember { mutableStateOf(false) }
    var showQuickCreateNoteSheet by remember { mutableStateOf(false) }
    var newFolderNameDraft by remember { mutableStateOf("") }
    var newFolderColorDraft by remember { mutableStateOf("#A78BFA") }
    val vaultContext = LocalContext.current

    // H1: Run full-content SQL search off the Main thread with debounce; never read full content in list rows
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            sqlSearchMatchedIds = null
        } else {
            delay(180L)
            sqlSearchMatchedIds = vm.searchActiveNoteIds(q).toHashSet()
        }
    }

    val folderById = remember(folders) { folders.associateBy { it.id } }
    val folderCounts = remember(notes) { notes.groupingBy { it.folderId }.eachCount() }

    val filtered = remember(notes, searchQuery, sqlSearchMatchedIds, filter, drawerFolderFilter, drawerTagFilter, selectedColorFilter) {
        val q = searchQuery.trim()
        val sqlHits = sqlSearchMatchedIds
        notes.filter { note ->
            val matchFolder = drawerFolderFilter == null || note.folderId == drawerFolderFilter
            val matchColor = selectedColorFilter == null || note.colorHex.equals(selectedColorFilter, ignoreCase = true)
            val matchTag = drawerTagFilter == null ||
                note.cachedInlineTags.any { it.equals(drawerTagFilter, ignoreCase = true) }
            val matchTab = when (filter) {
                VaultNotesFilter.ALL -> true
                VaultNotesFilter.PINNED -> note.isPinned
                VaultNotesFilter.FAVORITES -> note.isFavorite
                VaultNotesFilter.LINKED -> note.cachedLinkCount > 0
            }
            val matchQuery = q.isBlank() ||
                (!note.isSecretLocked && (
                    note.title.contains(q, ignoreCase = true) ||
                        note.excerpt.contains(q, ignoreCase = true) ||
                        (sqlHits != null && note.id in sqlHits)
                    ))
            matchFolder && matchColor && matchTag && matchTab && matchQuery
        }
    }
    val kanbanGrouped = remember(filtered) { filtered.groupBy { it.kanbanStatus } }

    val hasActiveFilter = filter != VaultNotesFilter.ALL || selectedColorFilter != null

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        MoriGlassBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            // VÆLITH Architectural Top Bar: 2-tier calm header (zero stacked chrome clutter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.size(40.dp),
                    onClick = onOpenDrawer,
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Menu, contentDescription = "القائمة الجانبية", tint = c.foreground, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = drawerFolderFilter?.let { folderById[it]?.name } ?: settings.vaultName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RollingOdometerText(value = filtered.size, suffix = "ملاحظة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        if (drawerTagFilter != null) {
                            Text("· #$drawerTagFilter", style = MaterialTheme.typography.labelSmall, color = c.primary)
                        }
                    }
                }
                // Compact 1-tap View Mode cycle (LIST -> GRID -> KANBAN)
                val (nextMode, currentViewIcon, currentViewDesc) = when (settings.homeViewMode) {
                    "GRID" -> Triple("KANBAN", Icons.Rounded.GridView, "تبديل العرض (الشبكة)")
                    "KANBAN" -> Triple("LIST", Icons.Rounded.ViewWeek, "تبديل العرض (كانبان)")
                    else -> Triple("GRID", Icons.Rounded.ViewList, "تبديل العرض (القائمة)")
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.size(40.dp),
                    onClick = { vm.setHomeViewMode(nextMode) },
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(currentViewIcon, contentDescription = currentViewDesc, tint = c.foreground, modifier = Modifier.size(19.dp))
                    }
                }
                // Filter & Color Tray Toggle (keeps filter/swatch controls out of sight until needed)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showFilterPanel || hasActiveFilter) c.primary.copy(alpha = 0.16f) else c.surface,
                    border = BorderStroke(1.dp, if (showFilterPanel || hasActiveFilter) c.primary.copy(alpha = 0.55f) else c.border),
                    modifier = Modifier.size(40.dp),
                    onClick = { showFilterPanel = !showFilterPanel },
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "تصفية وألوان",
                            tint = if (showFilterPanel || hasActiveFilter) c.primary else c.foreground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                // Expandable Search Toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showSearchBar) c.primary.copy(alpha = 0.16f) else c.surface,
                    border = BorderStroke(1.dp, if (showSearchBar) c.primary.copy(alpha = 0.55f) else c.border),
                    modifier = Modifier.size(40.dp),
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "بحث",
                            tint = if (showSearchBar) c.primary else c.foreground,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Expandable Search Bar (appears cleanly only when needed)
            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    AtelierSearchBar(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "ابحث في ملاحظاتك والوسوم #...",
                    )
                }
            }

            // Tier 2: Crisp Architectural Folders Rail
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "fld-all") {
                    val active = drawerFolderFilter == null && drawerTagFilter == null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) c.primary.copy(alpha = 0.16f) else c.surface,
                        border = BorderStroke(1.dp, if (active) c.primary.copy(alpha = 0.55f) else c.border),
                        onClick = { vm.clearWorkspaceFilters() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "الكل",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) c.primary else c.foreground,
                            )
                            Text("${notes.size}", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                    }
                }
                items(folders, key = { "home-fld-${it.id}" }) { fld ->
                    val active = drawerFolderFilter == fld.id
                    val fColor = parseHexColor(fld.colorHex, c.primary)
                    val count = folderCounts[fld.id] ?: 0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) fColor.copy(alpha = 0.18f) else c.surface,
                        border = BorderStroke(1.dp, if (active) fColor.copy(alpha = 0.65f) else c.border),
                        onClick = { vm.selectFolderFilter(if (active) null else fld.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = fColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = fld.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) fColor else c.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("$count", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                    }
                }
                item(key = "fld-add") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, c.border),
                        onClick = {
                            newFolderNameDraft = ""
                            showQuickCreateFolder = true
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "مجلد جديد", tint = c.muted, modifier = Modifier.size(14.dp))
                            Text("مجلد", style = MaterialTheme.typography.labelMedium, color = c.muted)
                        }
                    }
                }
            }

            // Collapsible Filter + Color Swatch Tray (zero permanent vertical clutter!)
            AnimatedVisibility(
                visible = showFilterPanel,
                enter = expandVertically(tween(180)) + fadeIn(tween(140)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Filter Pills
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VaultNotesFilter.entries) { f ->
                                val active = filter == f
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) c.primary.copy(alpha = 0.18f) else c.background.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, if (active) c.primary.copy(alpha = 0.55f) else c.border),
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { filter = f },
                                ) {
                                    Text(
                                        text = f.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) c.primary else c.muted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        // Color Filter Row + Explicit View Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                item(key = "col-all") {
                                    val active = selectedColorFilter == null
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) c.primary.copy(alpha = 0.18f) else c.background,
                                        border = BorderStroke(1.2.dp, if (active) c.primary else c.border),
                                        modifier = Modifier.size(24.dp).clip(CircleShape).clickable { vm.setColorFilter(null) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("كل", style = MaterialTheme.typography.labelSmall, color = if (active) c.primary else c.muted)
                                        }
                                    }
                                }
                                items(NoteColorPalette.ALL.filter { it.hex != null }, key = { it.id }) { swatch ->
                                    val hex = swatch.hex ?: return@items
                                    val col = parseHexColor(hex, c.primary)
                                    val active = selectedColorFilter.equals(hex, ignoreCase = true)
                                    Surface(
                                        shape = CircleShape,
                                        color = col,
                                        border = if (active) BorderStroke(2.2.dp, c.foreground) else BorderStroke(1.dp, c.border.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .size(if (active) 24.dp else 20.dp)
                                            .clip(CircleShape)
                                            .clickable { vm.setColorFilter(hex) },
                                    ) {}
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    Triple("LIST", Icons.Rounded.ViewList, "قائمة"),
                                    Triple("GRID", Icons.Rounded.GridView, "شبكة"),
                                    Triple("KANBAN", Icons.Rounded.ViewWeek, "كانبان"),
                                ).forEach { (mode, icon, desc) ->
                                    val active = settings.homeViewMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (active) c.primary.copy(alpha = 0.20f) else Color.Transparent,
                                        border = BorderStroke(1.dp, if (active) c.primary.copy(alpha = 0.5f) else c.border.copy(alpha = 0.6f)),
                                        modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable { vm.setHomeViewMode(mode) },
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = desc,
                                            tint = if (active) c.primary else c.muted,
                                            modifier = Modifier.padding(6.dp).size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quiet 1-line active-filter summary pill when panel is collapsed
            if (!showFilterPanel && hasActiveFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (filter != VaultNotesFilter.ALL) {
                        AtelierChip(label = filter.label, containerColor = c.surfaceTint, contentColor = c.primary)
                    }
                    if (selectedColorFilter != null) {
                        AtelierChip(label = "تصفية لونية", containerColor = c.surfaceTint, contentColor = c.primary)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            filter = VaultNotesFilter.ALL
                            vm.setColorFilter(null)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("مسح التصفية", style = MaterialTheme.typography.labelSmall, color = c.muted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val nowMs = remember(filtered.size) { System.currentTimeMillis() }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
                    AtelierEmptyState(
                        title = if (searchQuery.isNotBlank() || selectedColorFilter != null) "لا توجد نتائج مطابقة" else "خزنتك جاهزة لأول فكرة",
                        subtitle = "أنشئ ملاحظة نصية أو قائمة مهام أو دفتر حبر، أو استورد ملف Word / PDF / Markdown دون إنترنت.",
                        actionLabel = "إنشاء ملاحظة جديدة",
                        onAction = { showQuickCreateNoteSheet = true },
                    )
                }
            } else if (settings.homeViewMode == "KANBAN") {
                // 3-Column Offline Kanban Board (💡 أفكار · ⚡ قيد العمل · ✅ مكتمل)
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(KanbanStatus.entries, key = { it.name }) { columnStatus ->
                        val colNotes = kanbanGrouped[columnStatus].orEmpty()
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = c.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.width(276.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${columnStatus.badgeEmoji} ${columnStatus.labelAr}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.foreground,
                                    )
                                    AtelierChip(label = "${colNotes.size}", containerColor = c.surfaceTint, contentColor = c.primary)
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(colNotes, key = { "kb-${it.id}" }) { note ->
                                        val tintColor = note.colorHex?.let { parseHexColor(it, c.primary) }
                                        val sealed = (note.timeCapsuleUnlockAtMs ?: 0L) > nowMs
                                        AtelierCard(
                                            containerColor = tintColor?.copy(alpha = 0.16f) ?: c.surface,
                                            borderColor = tintColor?.copy(alpha = 0.55f) ?: c.border,
                                            contentPadding = PaddingValues(12.dp),
                                            onClick = {
                                                vm.openTab(note.id)
                                                onOpenNote(note.id)
                                            },
                                        ) {
                                            Text(
                                                text = if (note.isSecretLocked) "ملاحظة سرّية" else "${note.moodEmoji?.plus(" ") ?: ""}${deriveDisplayTitle(note.title, note.excerpt)}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.foreground,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = when {
                                                    sealed -> "كبسولة زمنية مختومة"
                                                    note.isSecretLocked -> "ملاحظة سرّية محمية"
                                                    note.noteKind == NoteKind.CHECKLIST -> "${note.cachedChecklistDone} / ${note.cachedChecklistTotal} مهام منجزة"
                                                    else -> cleanSummaryExcerpt(note.excerpt, 90).ifBlank { "ملاحظة فارغة" }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.muted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                KanbanStatus.entries.filter { it != columnStatus }.forEach { nextStatus ->
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = c.surfaceTint,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { vm.updateNoteKanbanStatus(note.id, nextStatus) },
                                                    ) {
                                                        Text(
                                                            text = "← ${nextStatus.badgeEmoji}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = c.primary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (settings.homeViewMode == "GRID") {
                // 2-Column ColorNote Sticky Mori Glass Grid!
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    gridItems(filtered, key = { "grid-${it.id}" }) { note ->
                        val tintColor = note.colorHex?.let { parseHexColor(it, c.primary) }
                        val sealed = (note.timeCapsuleUnlockAtMs ?: 0L) > nowMs
                        AtelierCard(
                            containerColor = tintColor?.copy(alpha = 0.18f) ?: if (note.isPinned) c.surfaceTint.copy(alpha = 0.72f) else c.surface,
                            borderColor = tintColor?.copy(alpha = 0.6f) ?: if (note.isPinned) c.primary.copy(alpha = 0.45f) else c.border,
                            contentPadding = PaddingValues(13.dp),
                            onClick = {
                                vm.openTab(note.id)
                                onOpenNote(note.id)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (note.isSecretLocked) "ملاحظة سرّية" else "${note.moodEmoji?.plus(" ") ?: ""}${deriveDisplayTitle(note.title, note.excerpt)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.foreground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (note.isPinned) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = tintColor ?: c.primary, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    sealed -> "كبسولة زمنية مختومة"
                                    note.isSecretLocked -> "ملاحظة سرّية محمية"
                                    note.noteKind == NoteKind.CHECKLIST -> "قائمة مهام (${note.cachedChecklistDone}/${note.cachedChecklistTotal})"
                                    else -> cleanSummaryExcerpt(note.excerpt, 120).ifBlank { "اضغط للكتابة..." }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val planetLabel = solarPlanets.firstOrNull { it.id == note.planetId }?.nameAr
                            if (planetLabel != null) {
                                Text(
                                    text = planetLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tintColor ?: c.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                // Notes Feed with Swipe Gestures, ColorNote Tints & Tapped-Item Shared-Element Morph (H2)
                var transitioningNoteId by remember { mutableStateOf<String?>(null) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { _, n -> n.id },
                        contentType = { _, _ -> "note_card" },
                    ) { index, note ->
                        val folder = note.folderId?.let { folderById[it] }
                        val tintColor = note.colorHex?.let { parseHexColor(it, c.primary) }
                        val sealed = (note.timeCapsuleUnlockAtMs ?: 0L) > nowMs
                        val excerptSample = remember(note.id, note.updatedAtMs, note.isSecretLocked, sealed) {
                            when {
                                sealed -> "كبسولة زمنية مختومة — ستُفتح في موعدها المحدد"
                                note.isSecretLocked -> "ملاحظة سرّية محمية — اضغط لفتح الخزنة"
                                note.noteKind == NoteKind.CHECKLIST -> "قائمة مهام تفاعلية (${note.cachedChecklistDone} / ${note.cachedChecklistTotal} منجز)"
                                else -> cleanSummaryExcerpt(note.excerpt, 240)
                            }
                        }
                        val noteWordCount = note.cachedWordCount
                        val wikiLinksCount = if (note.isSecretLocked || sealed) 0 else note.cachedLinkCount
                        val inlineTags = remember(note.id, note.updatedAtMs, note.isSecretLocked, sealed) {
                            if (note.isSecretLocked || sealed) emptyList() else note.cachedInlineTags.take(3)
                        }

                        // H2: Apply sharedBounds ONLY to the tapped note so fast flings pay zero shared-element tracking cost
                        val cardModifier = with(sharedTransitionScope) {
                            if (reduceMotion || !enableSharedTransitions || transitioningNoteId != note.id) {
                                Modifier
                            } else {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "note-card-${note.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    boundsTransform = { _, _ -> MoriyumiMotion.heroSpring() },
                                )
                            }
                        }

                        StaggeredReveal(index = index, modifier = cardModifier) {
                            SwipeableNoteActionRow(
                                isPinned = note.isPinned,
                                onSwipePin = { vm.togglePinById(note.id) },
                                onSwipeTrash = { notePendingDelete = note },
                            ) {
                                AtelierCard(
                                    containerColor = tintColor?.copy(alpha = 0.16f)
                                        ?: if (note.isPinned) c.surfaceTint.copy(alpha = 0.72f) else c.surface,
                                    borderColor = tintColor?.copy(alpha = 0.55f)
                                        ?: if (note.isPinned) c.primary.copy(alpha = 0.45f) else c.border,
                                    contentPadding = PaddingValues(15.dp),
                                    onClick = {
                                        transitioningNoteId = note.id
                                        vm.openTab(note.id)
                                        onOpenNote(note.id)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            if (note.isPinned) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = tintColor ?: c.primary, modifier = Modifier.size(16.dp))
                                            }
                                            if (note.isSecretLocked) {
                                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.secondary, modifier = Modifier.size(15.dp))
                                            }
                                            Text(
                                                text = if (note.isSecretLocked) "ملاحظة سرّية" else "${note.moodEmoji?.plus(" ") ?: ""}${deriveDisplayTitle(note.title, note.excerpt)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.foreground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = { notePendingMoveFolder = note }, modifier = Modifier.size(30.dp)) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Folder,
                                                    contentDescription = "نقل إلى مجلد",
                                                    tint = if (folder != null) parseHexColor(folder.colorHex, c.secondary) else c.muted,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                            IconButton(onClick = { vm.toggleFavoriteById(note.id) }, modifier = Modifier.size(30.dp)) {
                                                Icon(
                                                    imageVector = if (note.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = "مفضلة",
                                                    tint = if (note.isFavorite) c.primary else c.muted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { notePendingDelete = note }, modifier = Modifier.size(30.dp)) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "حذف الملاحظة",
                                                    tint = c.error.copy(alpha = 0.78f),
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (excerptSample.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = excerptSample,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    // H9: Plain Row instead of nested LazyRow (eliminates SubcomposeLayout + LazyListState per card!)
                                    val hasBadges = folder != null || note.kanbanStatus != KanbanStatus.IDEA || noteWordCount >= 500 || wikiLinksCount > 0 || inlineTags.isNotEmpty()
                                    if (hasBadges) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (folder != null) {
                                                val fColor = parseHexColor(folder.colorHex, c.primary)
                                                AtelierChip(
                                                    label = folder.name,
                                                    containerColor = fColor.copy(alpha = 0.14f),
                                                    contentColor = fColor,
                                                )
                                            }
                                            if (note.kanbanStatus != KanbanStatus.IDEA) {
                                                AtelierChip(
                                                    label = note.kanbanStatus.labelAr,
                                                    containerColor = c.secondarySoft,
                                                    contentColor = c.secondary,
                                                )
                                            }
                                            if (noteWordCount >= 500) {
                                                AtelierChip(
                                                    label = "$noteWordCount كلمة",
                                                    containerColor = c.secondarySoft,
                                                    contentColor = c.secondary,
                                                )
                                            }
                                            if (wikiLinksCount > 0) {
                                                AtelierChip(
                                                    label = "$wikiLinksCount رابط",
                                                    containerColor = c.surfaceTint,
                                                    contentColor = c.primary,
                                                )
                                            }
                                            inlineTags.take(2).forEach { tag ->
                                                AtelierChip(
                                                    label = "#$tag",
                                                    containerColor = c.background.copy(alpha = 0.7f),
                                                    contentColor = c.muted,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val fabInteraction = remember { MutableInteractionSource() }
        FloatingActionButton(
            onClick = { showQuickCreateNoteSheet = true },
            interactionSource = fabInteraction,
            containerColor = c.primary,
            contentColor = c.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .then(
                    if (enableSharedTransitions) {
                        Modifier.padding(end = 20.dp, bottom = 92.dp)
                    } else {
                        Modifier.padding(end = 20.dp, bottom = 20.dp)
                    },
                )
                .tactilePressScale(fabInteraction, pressedScale = 0.94f),
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = "إنشاء جديد", modifier = Modifier.size(22.dp))
        }

        // VÆLITH 3-Way Quick Create Dialog (Clean Vector Icons, Zero Emoji Clutter)
        if (showQuickCreateNoteSheet) {
            AlertDialog(
                onDismissRequest = { showQuickCreateNoteSheet = false },
                containerColor = c.surface,
                title = { Text("إنشاء في خزنتك", color = c.foreground, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AtelierCard(
                            containerColor = c.surfaceTint.copy(alpha = 0.65f),
                            borderColor = c.primary.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                showQuickCreateNoteSheet = false
                                scope.launch {
                                    val id = vm.createNewNote(folderId = drawerFolderFilter)
                                    onOpenNote(id)
                                }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("ملاحظة نصية و Markdown", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                                    Text("كتابة حرة تدعم الروابط [[...]] والبطاقات والجداول", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                        AtelierCard(
                            containerColor = c.secondarySoft.copy(alpha = 0.45f),
                            borderColor = c.border,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                showQuickCreateNoteSheet = false
                                scope.launch {
                                    val id = vm.createChecklistNote(folderId = drawerFolderFilter)
                                    onOpenNote(id)
                                }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.CheckBox, contentDescription = null, tint = c.secondary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("قائمة مهام تفاعلية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                                    Text("مربعات إنجاز وفرز تلقائي للمهام المنجزة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                        AtelierCard(
                            containerColor = c.background.copy(alpha = 0.5f),
                            borderColor = c.border,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                showQuickCreateNoteSheet = false
                                onOpenInkNotebooks()
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = c.foreground, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("دفتر حبر وقلم متعدد الصفحات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                                    Text("ورق مسطّر أو شبكي أو كورنيل مع شريط المذاكرة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQuickCreateNoteSheet = false }) { Text("إغلاق", color = c.muted) }
                },
            )
        }

        val toDelete = notePendingDelete
        if (toDelete != null) {
            AlertDialog(
                onDismissRequest = { notePendingDelete = null },
                containerColor = c.surface,
                title = { Text("تأكيد حذف الملاحظة", color = c.foreground) },
                text = {
                    Text(
                        text = "هل تريد نقل «${if (toDelete.isSecretLocked) "ملاحظة سرّية" else deriveDisplayTitle(toDelete.title, toDelete.excerpt)}» إلى سلة المحذوفات؟ يمكنك استعادتها لاحقاً من السلة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            vm.moveToTrashById(toDelete.id)
                            notePendingDelete = null
                            Toast.makeText(vaultContext, "تم نقل الملاحظة إلى سلة المحذوفات", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = Color.White),
                    ) { Text("حذف") }
                },
                dismissButton = {
                    TextButton(onClick = { notePendingDelete = null }) { Text("إلغاء", color = c.muted) }
                },
            )
        }

        // Quick Create Folder Dialog (right from Home Folder Rail!)
        if (showQuickCreateFolder) {
            val folderSwatches = listOf("#7BE3FF", "#F5C469", "#A882FF", "#66E6B0", "#FF8EA1", "#60A5FA")
            AlertDialog(
                onDismissRequest = { showQuickCreateFolder = false },
                containerColor = c.surface,
                title = { Text("إنشاء مجلد جديد", color = c.foreground) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = newFolderNameDraft,
                            onValueChange = { newFolderNameDraft = it },
                            singleLine = true,
                            placeholder = { Text("مثلاً: الدراسة، الرواية، العمل...", color = c.muted) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            folderSwatches.forEach { hex ->
                                val col = parseHexColor(hex, c.primary)
                                val selected = newFolderColorDraft == hex
                                Surface(
                                    shape = CircleShape,
                                    color = col,
                                    border = if (selected) BorderStroke(2.5.dp, c.foreground) else null,
                                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable { newFolderColorDraft = hex },
                                ) {}
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newFolderNameDraft.isNotBlank()) {
                                vm.createFolder(newFolderNameDraft, newFolderColorDraft)
                                showQuickCreateFolder = false
                                Toast.makeText(vaultContext, "تم إنشاء المجلد", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    ) { Text("إنشاء") }
                },
                dismissButton = {
                    TextButton(onClick = { showQuickCreateFolder = false }) { Text("إلغاء", color = c.muted) }
                },
            )
        }

        // 1-Tap Move Note To Folder Dialog
        val toMove = notePendingMoveFolder
        if (toMove != null) {
            AlertDialog(
                onDismissRequest = { notePendingMoveFolder = null },
                containerColor = c.surface,
                title = { Text("نقل الملاحظة إلى مجلد", color = c.foreground) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (toMove.folderId == null) c.surfaceTint else c.background.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (toMove.folderId == null) c.primary else c.border),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                vm.moveNoteToFolderById(toMove.id, null)
                                notePendingMoveFolder = null
                                Toast.makeText(vaultContext, "تم إخراج الملاحظة إلى «الكل»", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Text("بدون مجلد (الكل)", style = MaterialTheme.typography.bodyMedium, color = c.foreground, modifier = Modifier.padding(12.dp))
                        }
                        folders.forEach { fld ->
                            val selected = toMove.folderId == fld.id
                            val fColor = parseHexColor(fld.colorHex, c.primary)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) fColor.copy(alpha = 0.22f) else c.background.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (selected) fColor else c.border),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                    vm.moveNoteToFolderById(toMove.id, fld.id)
                                    notePendingMoveFolder = null
                                    Toast.makeText(vaultContext, "تم النقل إلى «${fld.name}»", Toast.LENGTH_SHORT).show()
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = fColor, modifier = Modifier.size(18.dp))
                                    Text(fld.name, style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                notePendingMoveFolder = null
                                newFolderNameDraft = ""
                                showQuickCreateFolder = true
                            },
                            border = BorderStroke(1.dp, c.secondary),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = c.secondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إنشاء مجلد جديد", color = c.secondary)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { notePendingMoveFolder = null }) { Text("إغلاق", color = c.muted) }
                },
            )
        }
    }
}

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
            Toast.makeText(context, "يرجى تفعيل إذن الإشعارات ليتمكن موريومي من عرض التذكيرات", Toast.LENGTH_LONG).show()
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
                } ?: error("تعذر إنشاء ملف PDF")
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) "تم تصدير الملاحظة بصيغة PDF بنجاح" else "تعذر التصدير: ${result.exceptionOrNull()?.message}",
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
                } ?: error("تعذر إنشاء ملف Word")
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) "تم تصدير مستند Word (.docx) بنجاح!" else "تعذر التصدير: ${result.exceptionOrNull()?.message}",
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
                    ?: error("تعذر إنشاء ملف TXT")
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) "تم استخراج الملاحظة بصيغة TXT بنجاح!" else "تعذر التصدير: ${result.exceptionOrNull()?.message}",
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
                    ?: error("تعذر إنشاء ملف Markdown")
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (result.isSuccess) "تم حفظ ملف Markdown (.md) بنجاح!" else "تعذر التصدير: ${result.exceptionOrNull()?.message}",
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
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "مرفق"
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
        Toast.makeText(context, "تم إرفاق $name", Toast.LENGTH_SHORT).show()
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.voiceRecorder.startRecording()
            isRecording = true
        } else {
            Toast.makeText(context, "يرجى منح إذن الميكروفون لتسجيل الملاحظات الصوتية", Toast.LENGTH_SHORT).show()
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
                                text = if (tabNote.isSecretLocked) "ملاحظة سرّية" else deriveDisplayTitle(tabNote.title, tabNote.excerpt),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) c.primary else c.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(96.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق التبويب",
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = c.foreground)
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
                            text = if (isReadingMode) "تحرير" else "قراءة",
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
                            contentDescription = "ألوان وخصائص وكوكب الملاحظة",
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
                            contentDescription = "تبديل وضع قائمة المهام",
                            tint = if (noteKind == NoteKind.CHECKLIST) c.secondary else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = { showQuoteCardStudio = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "بطاقة اقتباس PNG", tint = c.secondary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showFolderSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = "تصنيف في مجلد",
                            tint = if (folderId != null) c.primary else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onOpenFocusTimer, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "مؤقت الكتابة الصارم والهدف اليومي",
                            tint = if (focusSession.isActive) c.primary else c.secondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = { showExportSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = "استخراج PDF / Word / TXT", tint = c.primary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showFindReplace = !showFindReplace }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.FindReplace, contentDescription = "بحث واستبدال", tint = if (showFindReplace) c.primary else c.foreground, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showLocalGraphSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Hub, contentDescription = "الشبكة الموضعية", tint = c.primary, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showOutlineSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "فهرس العناوين", tint = c.foreground, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showSnapshotsSheet = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = "سجل النسخ", tint = c.muted, modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف الملاحظة", tint = c.error.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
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
                            contentDescription = "تلاوة صوتية",
                            tint = if (isSpeaking) c.error else c.muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (!isContentBlocked) {
                    IconButton(onClick = { isZenMode = !isZenMode }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isZenMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = "وضع التركيز",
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
                        Text("⏳ كبسولة زمنية مختومة", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.primary)
                        Text(
                            text = "هذه الملاحظة رسالة إلى مستقبلك، وموعد فتحها هو:\n$unlockDateStr",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.foreground,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, c.border)) {
                                Text("العودة", color = c.foreground)
                            }
                            Button(
                                onClick = { timeCapsuleEarlyOpened = true },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) {
                                Text("فتح مبكر الآن")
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
                        Text("🔒 ملاحظة سرية مشفّرة (AES-256-GCM)", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                        Text(
                            text = if (settings.securityEnabled) {
                                "محتوى هذه الملاحظة مشفّر فعلياً على القرص بمفتاح Keystore + رمزك السري. أدخل الرمز لفك التشفير."
                            } else {
                                "محتوى هذه الملاحظة مشفّر بمفتاح أمان الجهاز (Android Keystore). يُنصح بتعيين رمز سري من الإعدادات لحماية مضاعفة."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        if (settings.securityEnabled) {
                            OutlinedTextField(
                                value = secretUnlockPin,
                                onValueChange = { secretUnlockPin = it.filter { ch -> ch.isDigit() }.take(12); secretUnlockError = null },
                                label = { Text("الرمز السري لفتح الملاحظة") },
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
                                            secretUnlockError = res.errorMessage ?: "الرمز السري غير صحيح"
                                            secretUnlockPin = ""
                                            false
                                        } else {
                                            true
                                        }
                                    } else {
                                        val ok = vm.unlockSecretVaultWithDeviceKeystore()
                                        if (!ok) secretUnlockError = "تعذر فتح مفتاح التشفير"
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
                                                secretUnlockError = "الملاحظة غير موجودة"
                                            }
                                        }.onFailure { err ->
                                            secretUnlockError = err.message ?: "فشل فك تشفير الملاحظة السرية"
                                        }
                                    }
                                    secretUnlockBusy = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = Color(0xFF061E1A)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (secretUnlockBusy) "جارٍ فك التشفير..." else "🔓 فك التشفير والفتح", fontWeight = FontWeight.Bold)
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
                            name = title.ifBlank { "مصدر PDF" },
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
                        text = "العودة إلى مصدر PDF · صفحة ${pdfPage + 1}",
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
                                Toast.makeText(context, "الانتقال إلى ${marker.rawTag}", Toast.LENGTH_SHORT).show()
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
                loadedNote?.parentNoteId != null -> "اكتب تفاصيل هذا الغصن المتفرّع هنا..."
                loadedNote?.treeId != null -> "ابدأ بكتابة جذور هذه الفكرة هنا حبة بحبة..."
                title.startsWith("يوميات ") -> "دوّن يومك وأفكارك بحرية هنا..."
                else -> "اكتب بحرية هنا... (يدعم [[الروابط]] و #الوسوم)"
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
                            text = "متفرّع من: ${deriveDisplayTitle(parentBranchNote.title, parentBranchNote.excerpt)}",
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
                            placeholder = { Text("ابحث داخل الملاحظة...", style = MaterialTheme.typography.bodySmall) },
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
                            Icon(Icons.Rounded.Search, contentDescription = "التالي", tint = c.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("استبدال بـ...", style = MaterialTheme.typography.bodySmall) },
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
                        ) { Text("استبدال", style = MaterialTheme.typography.labelSmall, color = c.foreground) }
                        Button(
                            onClick = {
                                if (findQuery.isNotBlank() && findMatchIndices.isNotEmpty()) {
                                    val count = findMatchIndices.size
                                    val replaced = bodyField.text.replace(findQuery, replaceQuery, ignoreCase = true)
                                    applyTextMutation(replaced)
                                    Toast.makeText(context, "تم استبدال $count موضع", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("الكل", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        // 4. Collapsible Properties Bar (Quiet Rename + Export Word/PDF/MD + Stats)
        AnimatedVisibility(visible = !isZenMode) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showProperties = !showProperties }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedFolderChevron(expanded = showProperties, tint = c.muted)
                        Text("خصائص وتصدير", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        RollingOdometerText(value = asyncIndex.wordCount, suffix = "كلمة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                        Text("· ~${asyncIndex.readingMins} د", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        Text(
                            text = if (hasUnsavedChanges) "· جارٍ الحفظ…" else if (autoSavedOnce) "· ✓ محفوظ تلقائياً" else "· حفظ تلقائي",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnsavedChanges) c.primary else c.success,
                            maxLines = 1,
                        )
                        if (isMassiveText) {
                            AtelierChip(
                                label = if (useSectionedMode) "أقسام ذكية" else "نص ضخم",
                                containerColor = c.secondarySoft,
                                contentColor = c.secondary,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { isPinned = !isPinned }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "تثبيت", tint = if (isPinned) c.primary else c.muted, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { isFavorite = !isFavorite }, modifier = Modifier.size(28.dp)) {
                            Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "مفضلة", tint = if (isFavorite) c.primary else c.muted, modifier = Modifier.size(15.dp))
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showProperties,
                    enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
                    exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
                ) {
                    val currentFolder = folders.firstOrNull { it.id == folderId }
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
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { showFolderSheet = true }.padding(4.dp),
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                Text(currentFolder?.name ?: "اختر مجلداً", style = MaterialTheme.typography.labelMedium, color = c.foreground)
                            }
                            OutlinedButton(
                                onClick = {
                                    renameDraft = title
                                    showRenameDialog = true
                                },
                                border = BorderStroke(1.dp, c.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                            ) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تسمية الملاحظة", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                            }
                        }

                        if (isMassiveText) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    flushActiveSectionToBody()
                                    useSectionedMode = !useSectionedMode
                                },
                                border = BorderStroke(1.dp, c.secondary),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (useSectionedMode) "التبديل إلى التحرير المتصل للنص الكامل" else "تفعيل التحرير بالأقسام الذكي (أسرع للنصوص الضخمة)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        // Export Row: Word (.docx), PDF (RTL), Markdown (.md), Share, Trash
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                val safeName = deriveDisplayTitle(title, bodyField.text).replace(Regex("""[^\p{L}\p{N}_-]"""), "_")
                                OutlinedButton(
                                    onClick = { docxExportLauncher.launch("$safeName.docx") },
                                    border = BorderStroke(1.dp, c.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Word (.docx)", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                }
                            }
                            item {
                                val safeName = deriveDisplayTitle(title, bodyField.text).replace(Regex("""[^\p{L}\p{N}_-]"""), "_")
                                OutlinedButton(
                                    onClick = { pdfExportLauncher.launch("$safeName.pdf") },
                                    border = BorderStroke(1.dp, c.secondary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.secondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF", style = MaterialTheme.typography.labelSmall, color = c.secondary)
                                }
                            }
                            item {
                                val safeName = deriveDisplayTitle(title, bodyField.text).replace(Regex("""[^\p{L}\p{N}_-]"""), "_")
                                OutlinedButton(
                                    onClick = { mdExportLauncher.launch("$safeName.md") },
                                    border = BorderStroke(1.dp, c.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text("Markdown (.md)", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        val md = MoriyumiMarkdownVaultEngine.exportMarkdownWithFrontmatter(title, bodyField.text)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, deriveDisplayTitle(title, bodyField.text))
                                            putExtra(Intent.EXTRA_TEXT, md)
                                        }
                                        context.startActivity(Intent.createChooser(send, "مشاركة الملاحظة"))
                                    },
                                    border = BorderStroke(1.dp, c.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = c.muted, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("مشاركة", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        loadedNote?.let { vm.moveToTrash(it); onBack() }
                                    },
                                    border = BorderStroke(1.dp, c.error.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.error, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حذف", style = MaterialTheme.typography.labelSmall, color = c.error)
                                }
                            }
                        }
                    }
                }
            }
        }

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
                    Text("ربط معرفي سريع [[...]]", style = MaterialTheme.typography.labelSmall, color = c.primary)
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
                            Text("إدراج رابط جديد [[${q.query}]]", style = MaterialTheme.typography.bodySmall, color = c.primary, modifier = Modifier.padding(10.dp))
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
                                    text = if (bionicReadingEnabled) "⚡ قراءة بيونيك + طيّ: مفعّل" else "⚡ قراءة بيونيك + طيّ الأقسام",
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
                                    text = "📑 فهرس تلقائي",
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
                                text = "صفحة فارغة — اضغط «تحرير» في الأعلى للبدء.",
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
                                    Toast.makeText(context, "تم تحويل الإشارة إلى رابط معرفي!", Toast.LENGTH_SHORT).show()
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
                                Toast.makeText(context, "تم تحويل الإشارة إلى رابط معرفي!", Toast.LENGTH_SHORT).show()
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
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "أعلى الملاحظة", tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showOutlineSheet = true },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "فهرس التنقل", tint = c.foreground, modifier = Modifier.size(18.dp))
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
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "أسفل الملاحظة", tint = c.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // 6. Mobile Formatting Ribbon (with Undo / Redo + Formatting + Voice + Attachments)
        AnimatedVisibility(
            visible = !isReadingMode,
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
                    item {
                        RibbonActionChip(icon = Icons.AutoMirrored.Rounded.Undo, label = "تراجع", highlight = undoStack.isNotEmpty()) {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(bodyField.text)
                                lastRecordedUndoText = prev
                                bodyField = TextFieldValue(prev, TextRange(prev.length))
                            }
                        }
                    }
                    item {
                        RibbonActionChip(icon = Icons.AutoMirrored.Rounded.Redo, label = "إعادة", highlight = redoStack.isNotEmpty()) {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(bodyField.text)
                                lastRecordedUndoText = next
                                bodyField = TextFieldValue(next, TextRange(next.length))
                            }
                        }
                    }
                    item { RibbonActionChip(icon = Icons.Rounded.Link, label = "[[رابط]]", highlight = true) { insertAtCursor("[[") } }
                    item { RibbonActionChip(icon = Icons.Rounded.Title, label = "عنوان") { insertAtCursor("\n## ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.CheckBox, label = "مهمة") { insertAtCursor("\n- [ ] ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.FormatBold, label = "عريض") { insertAtCursor("**نص**") } }
                    item { RibbonActionChip(icon = Icons.Rounded.Info, label = "تنبيه") { insertAtCursor("\n> [!tip] ملاحظة\n> ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.FormatQuote, label = "اقتباس") { insertAtCursor("\n> ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.Code, label = "كود") { insertAtCursor("\n```\n\n```\n") } }
                    item { RibbonActionChip(icon = Icons.Rounded.HorizontalRule, label = "فاصل") { insertAtCursor("\n---\n") } }
                    item { RibbonActionChip(icon = Icons.Rounded.AutoStories, label = "قالب") { showTemplatesDialog = true } }
                    item {
                        RibbonActionChip(
                            icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            label = if (isRecording) "إيقاف" else "صوت",
                            highlight = isRecording,
                        ) {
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
                                    Toast.makeText(context, "تم حفظ التسجيل الصوتي", Toast.LENGTH_SHORT).show()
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
                        }
                    }
                    item { RibbonActionChip(icon = Icons.Rounded.TableChart, label = "جدول") { showTableBuilder = true } }
                    item {
                        RibbonActionChip(icon = Icons.Rounded.ContentPaste, label = "لصق صورة") {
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
                                    Toast.makeText(context, "تم لصق الصورة وحفظها محلياً 100% دون إنترنت 🖼️", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "انسخ صورة من المتصفح أو شاركها إلى موريومي لإضافتها فوراً دون إنترنت", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    if (isRecording) {
                        item {
                            RibbonActionChip(icon = Icons.Rounded.Timer, label = "علامة وقت", highlight = true) {
                                val marker = AudioMarkerParser.formatTag(vm.voiceRecorder.currentRecordingElapsedSec())
                                insertAtCursor(" $marker ")
                            }
                        }
                    }
                    item { RibbonActionChip(icon = Icons.Rounded.AttachFile, label = "مرفق") { attachFileLauncher.launch(arrayOf("*/*")) } }
                    item {
                        RibbonActionChip(icon = Icons.Rounded.History, label = "لقطة") {
                            persistCurrent(recordVersionSnapshot = true)
                            Toast.makeText(context, "تم حفظ نسخة محلية في السجل", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        }
    }

    // Quiet Rename Note Dialog (only when user taps "تسمية الملاحظة" in Properties)
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = c.surface,
            title = { Text("تأكيد حذف الملاحظة", color = c.foreground) },
            text = {
                Text(
                    text = "هل تريد نقل «${deriveDisplayTitle(title, bodyField.text)}» إلى سلة المحذوفات؟ يمكنك استعادتها من السلة في أي وقت.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val current = loadedNote
                        showDeleteConfirm = false
                        if (current != null) {
                            vm.moveToTrash(current)
                            Toast.makeText(context, "تم نقل الملاحظة إلى سلة المحذوفات", Toast.LENGTH_SHORT).show()
                        }
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = Color.White),
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء", color = c.muted) }
            },
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = c.surface,
            title = { Text("تسمية الملاحظة في الخزنة", color = c.foreground) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("اسم الملاحظة (لا يظهر داخل النص)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        title = renameDraft.trim()
                        showRenameDialog = false
                        persistCurrent()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("إلغاء", color = c.muted) }
            },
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
                Toast.makeText(context, if (atMs != null) "تم جدولة التذكير المحلي بنجاح 🔔" else "تم إلغاء التذكير", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, if (nextPinned) "تم تثبيت الملاحظة في شريط الإشعارات 📌" else "تم فك التثبيت من الشريط", Toast.LENGTH_SHORT).show()
            },
            onToggleSecretLock = {
                val nextLocked = !currentLoadedForProps.isSecretLocked
                vm.toggleNoteSecretLock(currentLoadedForProps.id)
                loadedNote = currentLoadedForProps.copy(isSecretLocked = nextLocked)
                if (nextLocked) isSecretUnlockedInSession = true
                Toast.makeText(context, if (nextLocked) "تم تفعيل القفل السري لهذه الملاحظة 🔒" else "تم إلغاء القفل السري", Toast.LENGTH_SHORT).show()
            },
            onSetTimeCapsule = { unlockMs ->
                vm.setNoteTimeCapsule(currentLoadedForProps.id, unlockMs)
                loadedNote = currentLoadedForProps.copy(timeCapsuleUnlockAtMs = unlockMs)
                Toast.makeText(context, if (unlockMs != null) "تم ختم الكبسولة الزمنية ⏳" else "تم فتح الكبسولة الزمنية", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "تم نقل الملاحظة إلى وجهتها الكونية بنجاح 🪐", Toast.LENGTH_SHORT).show()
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
        ModalBottomSheet(onDismissRequest = { showOutlineSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فهرس العناوين (${asyncIndex.outline.size})", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                if (asyncIndex.outline.isEmpty()) {
                    Text("أضف عناوين باستخدام # أو ## أو ### لتظهر هنا كفهرس قفز فوري.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(asyncIndex.outline) { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.background.copy(alpha = 0.6f))
                                    .clickable {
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
                                    }
                                    .padding(start = ((h.level - 1) * 14 + 12).dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("H${h.level}", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(h.text, style = MaterialTheme.typography.bodyMedium, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Local Mini-Graph Bottom Sheet (computed lazily off-main only when opened)
    if (showLocalGraphSheet) {
        var localGraph by remember(noteId) { mutableStateOf<com.moryjin.moriyumi.core.data.KnowledgeGraphData?>(null) }
        LaunchedEffect(noteId) {
            localGraph = vm.buildLocalGraphForNote(noteId)
        }
        val graph = localGraph
        ModalBottomSheet(onDismissRequest = { showLocalGraphSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("الشبكة الموضعية لهذه الملاحظة", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                Text("${graph?.nodes?.size ?: 0} عقدة متصلة · انقر مرتين على أي عقدة لفتحها", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(310.dp).clip(RoundedCornerShape(20.dp)).background(c.background),
                ) {
                    if (graph != null) {
                        InteractivePhysicsGraphCanvas(
                            graphData = graph,
                            selectedNodeId = noteId,
                            onSelectNode = {},
                            onDoubleTapNode = { targetId ->
                                if (targetId != noteId) {
                                    showLocalGraphSheet = false
                                    persistCurrent()
                                    onOpenNote(targetId)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Local Version Snapshots History Sheet
    if (showSnapshotsSheet) {
        val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
        ModalBottomSheet(onDismissRequest = { showSnapshotsSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("سجل النسخ المحلية (${snapshots.size})", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                    Button(
                        onClick = {
                            persistCurrent(recordVersionSnapshot = true)
                            Toast.makeText(context, "تم حفظ لقطة الآن", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    ) { Text("حفظ لقطة") }
                }
                if (snapshots.isEmpty()) {
                    Text("تُحفظ النسخ تلقائياً عند مغادرة الملاحظة أو الضغط على «لقطة».", style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    snapshots.forEach { snap ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.background.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fmt.format(Date(snap.savedAtMs)), style = MaterialTheme.typography.labelMedium, color = c.primary)
                                    Text(snap.content.replace("\n", " ").take(70), style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        title = snap.title
                                        applyTextMutation(snap.content)
                                        showSnapshotsSheet = false
                                        Toast.makeText(context, "تمت استعادة هذه النسخة", Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, c.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) { Text("استعادة", style = MaterialTheme.typography.labelSmall, color = c.primary) }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Folder Picker Sheet
    if (showFolderSheet) {
        ModalBottomSheet(onDismissRequest = { showFolderSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اختر مجلد الملاحظة", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (folderId == null) c.surfaceTint else c.background,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                        folderId = null
                        showFolderSheet = false
                    },
                ) {
                    Text("بدون مجلد", style = MaterialTheme.typography.bodyMedium, color = c.foreground, modifier = Modifier.padding(12.dp))
                }
                folders.forEach { f ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (folderId == f.id) c.surfaceTint else c.background,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                            folderId = f.id
                            showFolderSheet = false
                        },
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = parseHexColor(f.colorHex, c.primary))
                            Text(f.name, style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAudioPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showAudioPermissionRationale = false },
            containerColor = c.surface,
            title = { Text("إذن الميكروفون للتسجيل المحلي", color = c.foreground) },
            text = {
                Text(
                    "يستخدم فاليث الميكروفون حصراً عند ضغطك على زر التسجيل لحفظ ملاحظة صوتية داخل التخزين الخاص على جهازك فقط. لا يملك التطبيق إذن إنترنت ولا يرسل أي صوت لأي خادم.",
                    color = c.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAudioPermissionRationale = false
                        audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) { Text("متابعة ومنح الإذن") }
            },
            dismissButton = {
                TextButton(onClick = { showAudioPermissionRationale = false }) {
                    Text("ليس الآن", color = c.muted)
                }
            },
        )
    }

    // Moriyumi v5.0 Export Note Sheet (PDF / Word .docx / Plain Text .txt / Markdown .md + Plant as Seed Tree)
    if (showExportSheet) {
        val safeBaseName = deriveDisplayTitle(title, bodyField.text)
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(40)
            .ifBlank { "moriyumi_note" }
        ModalBottomSheet(onDismissRequest = { showExportSheet = false }, containerColor = c.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("استخراج وتصدير الملاحظة", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                Text("اختر الصيغة لحفظ الملف مباشرة على جهازك أو في Google Drive:", style = MaterialTheme.typography.bodySmall, color = c.muted)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showExportSheet = false
                            pdfExportLauncher.launch("$safeBaseName.pdf")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF عربي")
                    }
                    Button(
                        onClick = {
                            showExportSheet = false
                            docxExportLauncher.launch("$safeBaseName.docx")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.background),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Word (.docx)")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showExportSheet = false
                            txtExportLauncher.launch("$safeBaseName.txt")
                        },
                        border = BorderStroke(1.dp, c.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("ملف نصي (.txt)", color = c.primary)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportSheet = false
                            mdExportLauncher.launch("$safeBaseName.md")
                        },
                        border = BorderStroke(1.dp, c.border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Markdown (.md)", color = c.foreground)
                    }
                }

                HorizontalDivider(color = c.border)

                // Convert note into Seed-to-Bloom Idea Tree or grow a new branch!
                val curLoaded = loadedNote
                if (curLoaded != null) {
                    OutlinedButton(
                        onClick = {
                            showExportSheet = false
                            persistCurrent()
                            if (curLoaded.treeId.isNullOrBlank()) {
                                vm.convertNoteToSeedTree(curLoaded.copy(title = title, content = bodyField.text))
                                Toast.makeText(context, "🌱 أصبحت هذه الملاحظة بذرة في غابة الأفكار!", Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch {
                                    val branchId = vm.growBranchNote(curLoaded.copy(title = title, content = bodyField.text), "غصن جديد")
                                    Toast.makeText(context, "🌿 تم تفريع غصن فكرة جديد!", Toast.LENGTH_SHORT).show()
                                    onOpenNote(branchId)
                                }
                            }
                        },
                        border = BorderStroke(1.dp, c.secondary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Park, contentDescription = null, tint = c.secondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (curLoaded.treeId.isNullOrBlank()) "تحويل إلى بذرة في غابة الأفكار 🌱" else "تفريع غصن فكرة جديد من هذه الملاحظة 🌿",
                            color = c.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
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
                    dayNameAr = "اليوم",
                )
                insertAtCursor(if (bodyField.text.isBlank()) expanded else "\n\n$expanded")
            },
        )
    }
}

@Composable
private fun EditorLinksAndAttachmentsFooter(
    attachments: List<NoteAttachment>,
    outgoingLinks: List<WikiLinkRef>,
    backlinks: List<BacklinkMatch>,
    unlinkedMentions: List<UnlinkedMentionMatch>,
    existingTitlesLower: Set<String>,
    showBacklinksExpanded: Boolean,
    onToggleBacklinks: () -> Unit,
    onPlayAudio: (String) -> Unit,
    onOpenPdf: (NoteAttachment) -> Unit,
    onOpenWikiLink: (String) -> Unit,
    onOpenNoteId: (String) -> Unit,
    onLinkUnlinked: (NoteItem) -> Unit,
) {
    val c = MoriyumiTheme.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (attachments.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(attachments, key = { it.id }) { att ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, if (att.type == AttachmentType.PDF) c.primary.copy(alpha = 0.45f) else c.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                when (att.type) {
                                    AttachmentType.AUDIO -> onPlayAudio(att.uri)
                                    AttachmentType.PDF -> onOpenPdf(att)
                                    else -> Unit
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when (att.type) {
                                AttachmentType.AUDIO -> Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", tint = c.primary, modifier = Modifier.size(18.dp))
                                AttachmentType.PDF -> Icon(Icons.Rounded.PictureAsPdf, contentDescription = "فتح PDF", tint = c.primary, modifier = Modifier.size(16.dp))
                                else -> Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = c.secondary, modifier = Modifier.size(16.dp))
                            }
                            Text(att.name, style = MaterialTheme.typography.labelSmall, color = c.foreground, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (outgoingLinks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("الروابط الصادرة (${outgoingLinks.size})", style = MaterialTheme.typography.labelMedium, color = c.muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(outgoingLinks, key = { it.raw }) { ref ->
                        val exists = ref.targetTitle.trim().lowercase() in existingTitlesLower
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (exists) c.surfaceTint else c.surfaceElevated,
                            border = BorderStroke(1.dp, if (exists) c.primary.copy(alpha = 0.5f) else c.border),
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onOpenWikiLink(ref.targetTitle) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = if (exists) c.primary else c.muted, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (exists) ref.displayLabel else "${ref.displayLabel} (+ إنشاء)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (exists) c.primary else c.muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (backlinks.isNotEmpty() || unlinkedMentions.isNotEmpty()) {
            AtelierCard(containerColor = c.surface.copy(alpha = 0.85f), contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggleBacklinks),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedFolderChevron(expanded = showBacklinksExpanded, tint = c.primary)
                    Text(
                        text = "الروابط الخلفية (${backlinks.size}) · غير مربوطة (${unlinkedMentions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.foreground,
                    )
                }
                AnimatedVisibility(
                    visible = showBacklinksExpanded,
                    enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
                    exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        backlinks.forEach { bl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.background.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onOpenNoteId(bl.sourceNote.id) },
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(deriveDisplayTitle(bl.sourceNote.title, bl.sourceNote.content), style = MaterialTheme.typography.labelLarge, color = c.primary)
                                    Text(bl.snippet, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        unlinkedMentions.forEach { um ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.background.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, c.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deriveDisplayTitle(um.sourceNote.title, um.sourceNote.content), style = MaterialTheme.typography.labelLarge, color = c.foreground)
                                        Text(um.snippet, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onLinkUnlinked(um.sourceNote) },
                                        border = BorderStroke(1.dp, c.secondary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) { Text("ربط تلقائي", style = MaterialTheme.typography.labelSmall, color = c.secondary) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RibbonActionChip(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) c.surfaceTint else c.background.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (highlight) c.primary.copy(alpha = 0.5f) else c.border),
        modifier = Modifier
            .tactilePressScale(interaction)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (highlight) c.primary else c.foreground, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (highlight) c.primary else c.foreground)
        }
    }
}

@Composable
private fun ReadingBlockCard(
    block: ReadingBlock,
    fontSizeSp: Float,
    onToggleChecklist: (Int) -> Unit,
    onClickWikiLink: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    when (block) {
        is ReadingBlock.Heading -> {
            val style = when (block.level) {
                1 -> MaterialTheme.typography.headlineSmall
                2 -> MaterialTheme.typography.titleLarge
                else -> MaterialTheme.typography.titleMedium
            }
            Text(
                text = block.text,
                style = style,
                color = if (block.level == 1) c.primary else c.foreground,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        is ReadingBlock.Callout -> {
            val (accent, icon) = when (block.kind) {
                CalloutKind.TIP -> c.secondary to Icons.Rounded.AutoStories
                CalloutKind.IMPORTANT -> c.primary to Icons.Rounded.Info
                CalloutKind.WARNING -> Color(0xFFF5A623) to Icons.Rounded.Warning
                CalloutKind.QUOTE -> c.muted to Icons.Rounded.FormatQuote
                CalloutKind.NOTE -> Color(0xFF63A4FF) to Icons.Rounded.Info
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text(block.title, style = MaterialTheme.typography.titleSmall, color = accent)
                    }
                    block.bodyLines.forEach { line ->
                        ReadingTextWithWikiChips(text = line, fontSizeSp = fontSizeSp - 1f, onClickWikiLink = onClickWikiLink)
                    }
                }
            }
        }

        is ReadingBlock.CodeBlock -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.surfaceElevated,
                border = BorderStroke(1.dp, c.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (block.language.isNotBlank()) {
                        Text(block.language, style = MaterialTheme.typography.labelSmall, color = c.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = block.code,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = c.foreground,
                    )
                }
            }
        }

        is ReadingBlock.Quote -> {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.width(3.dp).height(34.dp).background(c.primary, RoundedCornerShape(50)))
                Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = c.muted,
                )
            }
        }

        is ReadingBlock.ChecklistItem -> {
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale(interaction, pressedScale = 0.98f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (block.checked) c.surface.copy(alpha = 0.5f) else c.surface)
                    .clickable(interactionSource = interaction, indication = null) { onToggleChecklist(block.lineIndex) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (block.checked) c.success else c.primary,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = fontSizeSp.sp,
                        textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (block.checked) c.muted else c.foreground,
                )
            }
        }

        is ReadingBlock.BulletItem -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Text("•", style = MaterialTheme.typography.titleMedium, color = c.primary)
                ReadingTextWithWikiChips(text = block.text, fontSizeSp = fontSizeSp, onClickWikiLink = onClickWikiLink)
            }
        }

        ReadingBlock.Divider -> HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))

        is ReadingBlock.Paragraph -> ReadingTextWithWikiChips(text = block.text, fontSizeSp = fontSizeSp, onClickWikiLink = onClickWikiLink)
    }
}

@Composable
private fun ReadingTextWithWikiChips(
    text: String,
    fontSizeSp: Float,
    onClickWikiLink: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    val links = remember(text) { MoriyumiKnowledgeEngine.extractWikiLinks(text) }
    val cleanDisplay = remember(text) {
        text.replace(Regex("""\[\[([^\]|]+)\|([^\]]+)\]\]"""), "$2")
            .replace(Regex("""\[\[([^\]]+)\]\]"""), "$1")
            .replace("**", "")
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = cleanDisplay,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.62f).sp,
            ),
            color = c.foreground,
        )
        if (links.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(links, key = { it.raw }) { ref ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = c.surfaceTint,
                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onClickWikiLink(ref.targetTitle) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = c.primary, modifier = Modifier.size(13.dp))
                            Text(ref.displayLabel, style = MaterialTheme.typography.labelSmall, color = c.primary)
                        }
                    }
                }
            }
        }
    }
}
