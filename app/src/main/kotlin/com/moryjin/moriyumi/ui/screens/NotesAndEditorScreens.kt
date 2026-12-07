package com.moryjin.moriyumi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.core.content.ContextCompat
import com.moryjin.moriyumi.MoriyumiNoteTools
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.CalloutKind
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.ReadingBlock
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.countWords
import com.moryjin.moriyumi.core.model.estimateReadingTimeMinutes
import com.moryjin.moriyumi.core.model.formatTimeSpent
import com.moryjin.moriyumi.core.ui.components.AnimatedFolderChevron
import com.moryjin.moriyumi.core.ui.components.AtelierAmbientOrbBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NotesStudioScreen(
    vm: MoriyumiViewModel,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenDrawer: () -> Unit,
    onOpenQuickSwitcher: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTrash: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()
    val notes by vm.activeNotes.collectAsState()
    val folders by vm.folders.collectAsState()
    val drawerFolderFilter by vm.selectedFolderFilter.collectAsState()
    val drawerTagFilter by vm.selectedInlineTagFilter.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(VaultNotesFilter.ALL) }
    var compactList by remember { mutableStateOf(false) }

    val folderById = remember(folders) { folders.associateBy { it.id } }
    val totalLinks = remember(notes) { notes.sumOf { MoriyumiKnowledgeEngine.extractWikiLinks(it.content).size } }

    val filtered = remember(notes, searchQuery, filter, drawerFolderFilter, drawerTagFilter) {
        val q = searchQuery.trim()
        notes.filter { note ->
            val matchFolder = drawerFolderFilter == null || note.folderId == drawerFolderFilter
            val matchTag = drawerTagFilter == null ||
                MoriyumiKnowledgeEngine.extractInlineTags("${note.title}\n${note.content}")
                    .any { it.equals(drawerTagFilter, ignoreCase = true) }
            val matchTab = when (filter) {
                VaultNotesFilter.ALL -> true
                VaultNotesFilter.PINNED -> note.isPinned
                VaultNotesFilter.FAVORITES -> note.isFavorite
                VaultNotesFilter.LINKED -> MoriyumiKnowledgeEngine.extractWikiLinks(note.content).isNotEmpty()
            }
            val matchQuery = q.isBlank() ||
                note.title.contains(q, ignoreCase = true) ||
                note.content.contains(q, ignoreCase = true)
            matchFolder && matchTag && matchTab && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        AtelierAmbientOrbBackdrop()
        AtelierDotBackdrop(dotColor = c.primary.copy(alpha = 0.08f))

        Column(modifier = Modifier.fillMaxSize()) {
            // Obsidian-Inspired Top Workspace Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = c.surface,
                    border = BorderStroke(1.dp, c.border),
                    modifier = Modifier.size(42.dp),
                ) {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Rounded.Menu, contentDescription = "مستكشف الخزنة", tint = c.foreground)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.vaultName,
                        style = MaterialTheme.typography.titleLarge,
                        color = c.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RollingOdometerText(value = notes.size, suffix = "ملاحظة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                        Text("·", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        RollingOdometerText(value = totalLinks, suffix = "رابط معرفي", style = MaterialTheme.typography.labelSmall, color = c.secondary)
                    }
                }
                IconButton(onClick = {
                    scope.launch {
                        val id = vm.openOrCreateDailyNote()
                        onOpenNote(id)
                    }
                }) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = "ملاحظة اليوم", tint = c.primary)
                }
                IconButton(onClick = onOpenQuickSwitcher) {
                    Icon(Icons.Rounded.Search, contentDescription = "الانتقال السريع", tint = c.foreground)
                }
                IconButton(onClick = { compactList = !compactList }) {
                    Icon(
                        imageVector = Icons.Rounded.ViewList,
                        contentDescription = "تبديل العرض",
                        tint = if (compactList) c.primary else c.muted,
                    )
                }
            }

            // Active Drawer Folder / Inline Tag Banner
            AnimatedVisibility(
                visible = drawerFolderFilter != null || drawerTagFilter != null,
                enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
                exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
            ) {
                val activeLabel = when {
                    drawerFolderFilter != null -> "مجلد: ${folderById[drawerFolderFilter]?.name ?: "مجلد"}"
                    drawerTagFilter != null -> "وسم: #$drawerTagFilter"
                    else -> ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AtelierChip(label = activeLabel, containerColor = c.surfaceTint, contentColor = c.primary)
                    Text(
                        text = "إزالة الفلتر ×",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.muted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.clearWorkspaceFilters() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Search + Obsidian Filter Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AtelierSearchBar(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "ابحث في العناوين والنصوص والوسوم #...",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VaultNotesFilter.entries) { f ->
                        val active = filter == f
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.surface,
                            border = BorderStroke(1.dp, if (active) c.primary else c.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { filter = f },
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.onPrimary else c.foreground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.secondarySoft,
                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenTemplates),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = c.secondary, modifier = Modifier.size(15.dp))
                                Text("قوالب", style = MaterialTheme.typography.labelMedium, color = c.secondary)
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenFolders),
                        ) {
                            Text("المجلدات", style = MaterialTheme.typography.labelMedium, color = c.muted, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenTrash),
                        ) {
                            Text("السلة", style = MaterialTheme.typography.labelMedium, color = c.muted, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Notes Feed with Swipe Gestures, Spring Reordering & Shared-Element Hero Morph
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        AtelierEmptyState(
                            title = if (searchQuery.isNotBlank()) "لا توجد نتائج مطابقة" else "خزنتك جاهزة لأول فكرة",
                            subtitle = "ابدأ ملاحظة جديدة أو اختر قالباً منظماً، واربط أفكارك باستخدام [[اسم الملاحظة]].",
                            actionLabel = "إنشاء ملاحظة جديدة",
                            onAction = {
                                scope.launch {
                                    val id = vm.createNewNote(folderId = drawerFolderFilter)
                                    onOpenNote(id)
                                }
                            },
                        )
                    }
                } else {
                    itemsIndexed(filtered, key = { _, n -> n.id }) { index, note ->
                        val folder = note.folderId?.let { folderById[it] }
                        val wikiLinks = remember(note.content) { MoriyumiKnowledgeEngine.extractWikiLinks(note.content) }
                        val inlineTags = remember(note.title, note.content) { MoriyumiKnowledgeEngine.extractInlineTags("${note.title}\n${note.content}").take(3) }
                        val tasks = remember(note.content) { MoriyumiNoteTools.parseChecklistItems(note.content) }
                        val doneTasks = remember(tasks) { tasks.count { it.checked } }

                        val cardModifier = with(sharedTransitionScope) {
                            if (reduceMotion) {
                                Modifier.animateItem()
                            } else {
                                Modifier
                                    .animateItem(
                                        fadeInSpec = tween(220),
                                        placementSpec = MoriyumiMotion.snappySpring(),
                                        fadeOutSpec = tween(160),
                                    )
                                    .sharedBounds(
                                        sharedContentState = rememberSharedContentState(key = "note-card-${note.id}"),
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        boundsTransform = { _, _ -> MoriyumiMotion.heroSpring() },
                                    )
                            }
                        }

                        StaggeredReveal(index = index, modifier = cardModifier) {
                            SwipeableNoteActionRow(
                                isPinned = note.isPinned,
                                onSwipePin = { vm.togglePin(note) },
                                onSwipeTrash = { vm.moveToTrash(note) },
                            ) {
                                AtelierCard(
                                    containerColor = if (note.isPinned) c.surfaceTint.copy(alpha = 0.72f) else c.surface,
                                    borderColor = if (note.isPinned) c.primary.copy(alpha = 0.45f) else c.border,
                                    contentPadding = PaddingValues(if (compactList) 12.dp else 15.dp),
                                    onClick = {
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
                                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                text = note.title.ifBlank { "ملاحظة بدون عنوان" },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c.foreground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = { vm.toggleFavorite(note) }, modifier = Modifier.size(30.dp)) {
                                                Icon(
                                                    imageVector = if (note.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = "مفضلة",
                                                    tint = if (note.isFavorite) c.primary else c.muted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (!compactList && note.content.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = note.content.replace(Regex("[#>`*]"), "").trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (folder != null) {
                                            val fColor = parseHexColor(folder.colorHex, c.primary)
                                            item {
                                                AtelierChip(
                                                    label = folder.name,
                                                    containerColor = fColor.copy(alpha = 0.16f),
                                                    contentColor = fColor,
                                                )
                                            }
                                        }
                                        if (wikiLinks.isNotEmpty()) {
                                            item {
                                                AtelierChip(
                                                    label = "${wikiLinks.size} رابط",
                                                    containerColor = c.surfaceTint,
                                                    contentColor = c.primary,
                                                )
                                            }
                                        }
                                        if (tasks.isNotEmpty()) {
                                            item {
                                                AtelierChip(
                                                    label = "$doneTasks/${tasks.size} مهمة",
                                                    containerColor = c.secondarySoft,
                                                    contentColor = c.secondary,
                                                )
                                            }
                                        }
                                        items(inlineTags) { tag ->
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

        // Tactile Spring Floating Action Button
        val fabInteraction = remember { MutableInteractionSource() }
        FloatingActionButton(
            onClick = {
                scope.launch {
                    val id = vm.createNewNote(folderId = drawerFolderFilter)
                    onOpenNote(id)
                }
            },
            interactionSource = fabInteraction,
            containerColor = c.primary,
            contentColor = c.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 96.dp)
                .tactilePressScale(fabInteraction, pressedScale = 0.9f),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "ملاحظة جديدة")
        }
    }
}

/**
 * Obsidian-Inspired Minimalist Document Canvas:
 * - Open Document Tabs Strip
 * - Focus / Zen Mode Curtain
 * - Fluid Edit <-> Live Reading View Morph (with Callouts, Code, Interactive Checklists, Clickable [[WikiLinks]])
 * - Live [[ Autocomplete Popup
 * - Collapsible Properties Bar + Outgoing Links + Backlinks + Unlinked Mentions (1-tap auto-link!)
 * - Slide-over Document Outline, Local Mini-Graph Sheet, and Local Version Snapshots History
 * - Mobile Formatting Ribbon docked smoothly above keyboard (Zero AI!)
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
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by vm.settings.collectAsState()
    val allNotes by vm.activeNotes.collectAsState()
    val folders by vm.folders.collectAsState()
    val snapshots by vm.observeSnapshots(noteId).collectAsState(initial = emptyList())

    var loadedNote by remember(noteId) { mutableStateOf<NoteItem?>(null) }
    var title by remember(noteId) { mutableStateOf("") }
    var bodyField by remember(noteId) { mutableStateOf(TextFieldValue("")) }
    var folderId by remember(noteId) { mutableStateOf<String?>(null) }
    var isPinned by remember(noteId) { mutableStateOf(false) }
    var isFavorite by remember(noteId) { mutableStateOf(false) }
    var attachments by remember(noteId) { mutableStateOf<List<NoteAttachment>>(emptyList()) }
    var initialWordCount by remember(noteId) { mutableStateOf(0) }
    var elapsedSec by remember(noteId) { mutableLongStateOf(0L) }

    var isReadingMode by remember(noteId) { mutableStateOf(false) }
    var isZenMode by remember(noteId) { mutableStateOf(false) }
    var showProperties by remember(noteId) { mutableStateOf(false) }
    var showBacklinksExpanded by remember(noteId) { mutableStateOf(true) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showLocalGraphSheet by remember { mutableStateOf(false) }
    var showSnapshotsSheet by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showFolderSheet by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        vm.openTab(noteId)
        val n = vm.storage.getNoteById(noteId)
        if (n != null) {
            loadedNote = n
            title = n.title
            bodyField = TextFieldValue(n.content, selection = TextRange(n.content.length))
            folderId = n.folderId
            isPinned = n.isPinned
            isFavorite = n.isFavorite
            attachments = n.attachments
            initialWordCount = n.wordCount
            elapsedSec = n.timeSpentSec
        }
    }

    // Track focused writing seconds
    LaunchedEffect(noteId) {
        while (true) {
            delay(1_000L)
            elapsedSec += 1L
        }
    }

    fun persistCurrent(recordVersionSnapshot: Boolean = false) {
        val base = loadedNote ?: return
        val contentText = bodyField.text
        val next = base.copy(
            title = title,
            content = contentText,
            folderId = folderId,
            isPinned = isPinned,
            isFavorite = isFavorite,
            attachments = attachments,
            timeSpentSec = elapsedSec,
        )
        loadedNote = next
        vm.saveNoteWithGamification(next, initialWordCount)
        initialWordCount = next.wordCount
        if (recordVersionSnapshot) {
            vm.recordSnapshot(noteId, title, contentText)
        }
    }

    // Debounced auto-save
    LaunchedEffect(title, bodyField.text, folderId, isPinned, isFavorite, attachments) {
        if (loadedNote != null) {
            delay(500L)
            persistCurrent()
        }
    }

    DisposableEffect(noteId) {
        onDispose {
            persistCurrent(recordVersionSnapshot = true)
            if (isSpeaking) vm.ttsEngine.stop()
            if (isRecording) vm.voiceRecorder.stopRecording()
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                MoriyumiNoteTools.exportPdfToStream(title, bodyField.text, out)
            } ?: error("تعذر إنشاء ملف PDF")
            Toast.makeText(context, "تم تصدير الملاحظة بصيغة PDF بنجاح", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "تعذر التصدير: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val attachFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "مرفق"
        val type = when {
            name.endsWith(".pdf", true) -> AttachmentType.PDF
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

    val contentText = bodyField.text
    val liveWordCount = remember(title, contentText) { countWords("$title $contentText") }
    val readingMins = remember(title, contentText) { estimateReadingTimeMinutes("$title $contentText") }
    val outgoingLinks = remember(contentText) { MoriyumiKnowledgeEngine.extractWikiLinks(contentText) }
    val inlineTags = remember(title, contentText) { MoriyumiKnowledgeEngine.extractInlineTags("$title\n$contentText") }
    val outline = remember(contentText) { MoriyumiKnowledgeEngine.extractOutline(contentText) }
    val readingBlocks = remember(contentText) { MoriyumiKnowledgeEngine.parseReadingBlocks(contentText) }
    val checklistItems = remember(contentText) { MoriyumiNoteTools.parseChecklistItems(contentText) }
    val doneTasksCount = remember(checklistItems) { checklistItems.count { it.checked } }

    val currentNoteSnapshot = remember(noteId, title, contentText, folderId, isPinned, isFavorite) {
        (loadedNote ?: NoteItem(id = noteId, title = title, content = contentText)).copy(
            title = title,
            content = contentText,
            folderId = folderId,
            isPinned = isPinned,
            isFavorite = isFavorite,
        )
    }
    val backlinks = remember(currentNoteSnapshot.title, allNotes) {
        MoriyumiKnowledgeEngine.findBacklinks(currentNoteSnapshot, allNotes)
    }
    val unlinkedMentions = remember(currentNoteSnapshot.title, allNotes) {
        MoriyumiKnowledgeEngine.findUnlinkedMentions(currentNoteSnapshot, allNotes)
    }

    // Live [[ Autocomplete state
    val activeWikiQuery = remember(bodyField) {
        if (!isReadingMode) MoriyumiKnowledgeEngine.detectActiveWikiQuery(bodyField.text, bodyField.selection.start) else null
    }
    val wikiSuggestions = remember(activeWikiQuery, allNotes, noteId) {
        val q = activeWikiQuery ?: return@remember emptyList()
        allNotes.filter {
            it.id != noteId && it.title.isNotBlank() &&
                (q.query.isBlank() || it.title.contains(q.query, ignoreCase = true))
        }.take(6)
    }

    val openTabNotes = remember(settings.openTabIds, allNotes) {
        val byId = allNotes.associateBy { it.id }
        settings.openTabIds.mapNotNull { byId[it] }
    }

    fun insertAtCursor(snippet: String) {
        val txt = bodyField.text
        val start = bodyField.selection.start.coerceIn(0, txt.length)
        val end = bodyField.selection.end.coerceIn(0, txt.length)
        val updated = txt.substring(0, start) + snippet + txt.substring(end)
        val newCursor = start + snippet.length
        bodyField = TextFieldValue(updated, selection = TextRange(newCursor))
    }

    val rootContainerModifier = with(sharedTransitionScope) {
        if (reduceMotion) {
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
        // 1. Open Document Tabs Strip (Obsidian Tabs) — hides in Focus/Zen Mode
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
                                text = tabNote.title.ifBlank { "بدون عنوان" },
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
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { vm.closeTab(tabNote.id) },
                            )
                        }
                    }
                }
            }
        }

        // 2. Minimalist Obsidian Top Bar (morphs gently in Zen Mode)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = {
                    persistCurrent(recordVersionSnapshot = true)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = c.foreground)
                }
                // Animated Edit <-> Reading Mode Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isReadingMode) c.primary else c.surface,
                    border = BorderStroke(1.dp, if (isReadingMode) c.primary else c.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { isReadingMode = !isReadingMode },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isReadingMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = if (isReadingMode) c.onPrimary else c.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isReadingMode) "تحرير" else "قراءة",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isReadingMode) c.onPrimary else c.foreground,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isZenMode) {
                    IconButton(onClick = { showLocalGraphSheet = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Hub, contentDescription = "شبكة هذه الملاحظة", tint = c.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showOutlineSheet = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "فهرس العناوين", tint = c.foreground, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showSnapshotsSheet = true }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = "سجل النسخ", tint = c.muted, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            if (isSpeaking) {
                                vm.ttsEngine.stop()
                                isSpeaking = false
                            } else {
                                vm.ttsEngine.speak("$title. $contentText")
                                isSpeaking = true
                            }
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "تلاوة صوتية",
                            tint = if (isSpeaking) c.error else c.muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(onClick = { isZenMode = !isZenMode }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isZenMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = "وضع التركيز",
                        tint = if (isZenMode) c.primary else c.muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // 3. Main Scrollable Document Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            // Borderless Obsidian H1 Document Title
            if (isReadingMode) {
                Text(
                    text = title.ifBlank { "ملاحظة بدون عنوان" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.foreground,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            } else {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(color = c.foreground),
                    cursorBrush = SolidColor(c.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 6.dp),
                    decorationBox = { inner ->
                        if (title.isEmpty()) {
                            Text("عنوان الملاحظة...", style = MaterialTheme.typography.headlineMedium, color = c.muted.copy(alpha = 0.5f))
                        }
                        inner()
                    },
                )
            }

            // Collapsible YAML-Style Properties Bar (Obsidian Properties)
            AnimatedVisibility(visible = !isZenMode) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showProperties = !showProperties }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedFolderChevron(expanded = showProperties, tint = c.muted)
                            Text("خصائص الملاحظة", style = MaterialTheme.typography.labelMedium, color = c.muted)
                            RollingOdometerText(value = liveWordCount, suffix = "كلمة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                            Text("· ~$readingMins د · ${formatTimeSpent(elapsedSec)}", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { isPinned = !isPinned }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "تثبيت", tint = if (isPinned) c.primary else c.muted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { isFavorite = !isFavorite }, modifier = Modifier.size(28.dp)) {
                                Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "مفضلة", tint = if (isFavorite) c.primary else c.muted, modifier = Modifier.size(16.dp))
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
                            containerColor = c.surface.copy(alpha = 0.8f),
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showFolderSheet = true }
                                        .padding(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.primary, modifier = Modifier.size(17.dp))
                                    Text(currentFolder?.name ?: "بدون مجلد (اختر)", style = MaterialTheme.typography.labelMedium, color = c.foreground)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AtelierChip(label = "${outgoingLinks.size} صادر")
                                    AtelierChip(label = "${backlinks.size} خلفي", containerColor = c.secondarySoft, contentColor = c.secondary)
                                }
                            }
                            if (inlineTags.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(inlineTags) { tag ->
                                        AtelierChip(label = "#$tag", containerColor = c.background, contentColor = c.secondary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val safeName = title.ifBlank { "moriyumi-note" }.replace(Regex("""[^\p{L}\p{N}_-]"""), "_")
                                        pdfExportLauncher.launch("$safeName.pdf")
                                    },
                                    border = BorderStroke(1.dp, c.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.primary, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val md = MoriyumiNoteTools.exportMarkdown(title, contentText)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/markdown"
                                            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Moriyumi Note" })
                                            putExtra(Intent.EXTRA_TEXT, md)
                                        }
                                        context.startActivity(Intent.createChooser(send, "مشاركة Markdown"))
                                    },
                                    border = BorderStroke(1.dp, c.border),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = c.secondary, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("مشاركة", style = MaterialTheme.typography.labelSmall, color = c.foreground)
                                }
                                OutlinedButton(
                                    onClick = {
                                        loadedNote?.let {
                                            vm.moveToTrash(it)
                                            onBack()
                                        }
                                    },
                                    border = BorderStroke(1.dp, c.error.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.error, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حذف", style = MaterialTheme.typography.labelSmall, color = c.error)
                                }
                            }
                        }
                    }
                }
            }

            // Animated Checklist Progress Bar (when tasks exist)
            if (checklistItems.isNotEmpty()) {
                val progress by animateFloatAsState(
                    targetValue = doneTasksCount.toFloat() / checklistItems.size.toFloat(),
                    animationSpec = if (reduceMotion) tween(0) else MoriyumiMotion.snappySpring(),
                    label = "checklistProgress",
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)),
                        color = c.success,
                        trackColor = c.surfaceElevated,
                        strokeCap = StrokeCap.Round,
                    )
                    Text("$doneTasksCount/${checklistItems.size}", style = MaterialTheme.typography.labelSmall, color = c.success)
                }
            }

            // Live [[ WikiLink Autocomplete Floating Popup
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
                        modifier = Modifier.padding(vertical = 6.dp),
                    ) {
                        Text("ربط معرفي سريع [[...]]", style = MaterialTheme.typography.labelSmall, color = c.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (wikiSuggestions.isEmpty() && q.query.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val txt = bodyField.text
                                        val inserted = "[[${q.query}]]"
                                        val updated = txt.substring(0, q.replaceStart) + inserted + txt.substring(q.replaceEnd)
                                        bodyField = TextFieldValue(updated, TextRange(q.replaceStart + inserted.length))
                                    },
                            ) {
                                Text("إدراج رابط جديد [[${q.query}]]", style = MaterialTheme.typography.bodySmall, color = c.primary, modifier = Modifier.padding(10.dp))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                wikiSuggestions.forEach { target ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.surface.copy(alpha = 0.85f))
                                            .clickable {
                                                val txt = bodyField.text
                                                val inserted = "[[${target.title}]]"
                                                val updated = txt.substring(0, q.replaceStart) + inserted + txt.substring(q.replaceEnd)
                                                bodyField = TextFieldValue(updated, TextRange(q.replaceStart + inserted.length))
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                        Text(target.title, style = MaterialTheme.typography.bodySmall, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = c.border.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 6.dp))

            // 4. Fluid AnimatedContent Morph: Edit Canvas <-> Rich Live Reading View
            AnimatedContent(
                targetState = isReadingMode,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        (fadeIn(tween(220)) + scaleIn(tween(240, easing = MoriyumiMotion.EaseOut), initialScale = 0.98f))
                            .togetherWith(fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.98f))
                    }
                },
                label = "editReadMorph",
            ) { reading ->
                if (reading) {
                    RichObsidianReadingView(
                        blocks = readingBlocks,
                        fontSizeSp = settings.fontSizeSp,
                        onToggleChecklist = { lineIdx ->
                            val nextText = MoriyumiNoteTools.toggleChecklistItem(bodyField.text, lineIdx)
                            bodyField = TextFieldValue(nextText, selection = TextRange(nextText.length))
                        },
                        onClickWikiLink = { targetTitle ->
                            scope.launch {
                                persistCurrent()
                                val targetId = vm.openOrCreateNoteByTitle(targetTitle, folderId)
                                onOpenNote(targetId)
                            }
                        },
                    )
                } else {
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
                            .padding(vertical = 8.dp)
                            .height(340.dp),
                        decorationBox = { inner ->
                            if (bodyField.text.isEmpty()) {
                                Text(
                                    text = "ابدأ الكتابة هنا...\n• اكتب [[ للربط الفوري مع ملاحظة أخرى\n• أضف #وسم لتصنيف تلقائي\n• جرّب > [!tip] لصندوق تنبيه أنيق",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = settings.fontSizeSp.sp),
                                    color = c.muted.copy(alpha = 0.55f),
                                )
                            }
                            inner()
                        },
                    )
                }
            }

            // Attachments Strip (Voice notes & files)
            if (attachments.isNotEmpty() && !isZenMode) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(attachments, key = { it.id }) { att ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (att.type == AttachmentType.AUDIO) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "تشغيل",
                                        tint = c.primary,
                                        modifier = Modifier.size(18.dp).clickable { vm.voiceRecorder.togglePlayback(att.uri) },
                                    )
                                } else {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = c.secondary, modifier = Modifier.size(16.dp))
                                }
                                Text(att.name, style = MaterialTheme.typography.labelSmall, color = c.foreground, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 5. Outgoing WikiLinks + Backlinks + Unlinked Mentions (Obsidian Second-Brain Panels)
            if (!isZenMode) {
                if (outgoingLinks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("الروابط الصادرة (${outgoingLinks.size})", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(outgoingLinks, key = { it.raw }) { ref ->
                            val exists = MoriyumiKnowledgeEngine.resolveTargetNote(ref.targetTitle, allNotes) != null
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (exists) c.surfaceTint else c.surfaceElevated,
                                border = BorderStroke(1.dp, if (exists) c.primary.copy(alpha = 0.5f) else c.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        scope.launch {
                                            persistCurrent()
                                            val nextId = vm.openOrCreateNoteByTitle(ref.targetTitle, folderId)
                                            onOpenNote(nextId)
                                        }
                                    },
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

                if (backlinks.isNotEmpty() || unlinkedMentions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AtelierCard(containerColor = c.surface.copy(alpha = 0.85f), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showBacklinksExpanded = !showBacklinksExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AnimatedFolderChevron(expanded = showBacklinksExpanded, tint = c.primary)
                                Text(
                                    text = "الروابط الخلفية (${backlinks.size}) · إشارات غير مربوطة (${unlinkedMentions.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.foreground,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showBacklinksExpanded,
                            enter = expandVertically(MoriyumiMotion.snappySpring()) + fadeIn(),
                            exit = shrinkVertically(MoriyumiMotion.snappySpring()) + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                backlinks.forEach { bl ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.background.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                persistCurrent()
                                                onOpenNote(bl.sourceNote.id)
                                            },
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(bl.sourceNote.title, style = MaterialTheme.typography.labelLarge, color = c.primary)
                                            Text(bl.snippet, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }

                                if (unlinkedMentions.isNotEmpty()) {
                                    Text("إشارات غير مربوطة (اضغط للربط التلقائي)", style = MaterialTheme.typography.labelSmall, color = c.secondary)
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
                                                    Text(um.sourceNote.title, style = MaterialTheme.typography.labelLarge, color = c.foreground)
                                                    Text(um.snippet, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                OutlinedButton(
                                                    onClick = {
                                                        vm.linkUnlinkedMention(um.sourceNote, title)
                                                        Toast.makeText(context, "تم تحويل الإشارة إلى رابط معرفي!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    border = BorderStroke(1.dp, c.secondary),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                ) {
                                                    Text("ربط تلقائي", style = MaterialTheme.typography.labelSmall, color = c.secondary)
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

            Spacer(modifier = Modifier.height(48.dp))
        }

        // 6. Obsidian Mobile Formatting Ribbon (docks smoothly above keyboard in Edit Mode)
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item { RibbonActionChip(icon = Icons.Rounded.Link, label = "[[رابط]]", highlight = true) { insertAtCursor("[[") } }
                    item { RibbonActionChip(icon = Icons.Rounded.Title, label = "عنوان") { insertAtCursor("\n## ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.CheckBox, label = "مهمة") { insertAtCursor("\n- [ ] ") } }
                    item { RibbonActionChip(icon = Icons.Rounded.FormatBold, label = "عريض") { insertAtCursor("**نص**") } }
                    item { RibbonActionChip(icon = Icons.Rounded.Info, label = "تنبيه") { insertAtCursor("\n> [!tip] عنوان\n> ") } }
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
                                    audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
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

    // Document Outline Bottom Sheet
    if (showOutlineSheet) {
        ModalBottomSheet(onDismissRequest = { showOutlineSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فهرس العناوين (${outline.size})", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                if (outline.isEmpty()) {
                    Text("أضف عناوين باستخدام # أو ## أو ### لتظهر هنا كفهرس تفاعلي.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    outline.forEach { h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.background.copy(alpha = 0.6f))
                                .clickable {
                                    isReadingMode = true
                                    showOutlineSheet = false
                                }
                                .padding(start = ((h.level - 1) * 14 + 12).dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("H${h.level}", style = MaterialTheme.typography.labelSmall, color = c.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(h.text, style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Local Mini-Graph Bottom Sheet (1-hop & 2-hop neighborhood!)
    if (showLocalGraphSheet) {
        val localGraph = remember(noteId, allNotes) { MoriyumiKnowledgeEngine.buildLocalGraph(noteId, allNotes, depth = 2) }
        ModalBottomSheet(onDismissRequest = { showLocalGraphSheet = false }, containerColor = c.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("الشبكة الموضعية لهذه الملاحظة", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                Text("${localGraph.nodes.size} عقدة متصلة · انقر مرتين على أي عقدة لفتحها", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.background),
                ) {
                    InteractivePhysicsGraphCanvas(
                        graphData = localGraph,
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
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Local Version Snapshots History Bottom Sheet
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
                                        bodyField = TextFieldValue(snap.content, TextRange(snap.content.length))
                                        showSnapshotsSheet = false
                                        Toast.makeText(context, "تمت استعادة هذه النسخة", Toast.LENGTH_SHORT).show()
                                    },
                                    border = BorderStroke(1.dp, c.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text("استعادة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                }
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

    // Insert Template into Current Note
    if (showTemplatesDialog) {
        TemplatesPickerDialog(
            onDismiss = { showTemplatesDialog = false },
            onSelectTemplate = { tpl ->
                val expanded = MoriyumiKnowledgeEngine.expandTemplate(
                    template = tpl.bodyTemplate,
                    title = title.ifBlank { tpl.nameAr },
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

/**
 * Rich Obsidian Live Reading View:
 * Renders Headings, Colorful Callouts, Code Blocks, Blockquotes, Interactive Animated Checklists,
 * Horizontal Dividers, and Clickable [[WikiLinks]].
 */
@Composable
private fun RichObsidianReadingView(
    blocks: List<ReadingBlock>,
    fontSizeSp: Float,
    onToggleChecklist: (Int) -> Unit,
    onClickWikiLink: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    if (blocks.isEmpty()) {
        Text("لا يوجد نص بعد — بدّل إلى وضع التحرير للبدء.", style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(vertical = 24.dp))
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEach { block ->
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface)
                            .padding(12.dp),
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
                            .clickable(interactionSource = interaction, indication = null) {
                                onToggleChecklist(block.lineIndex)
                            }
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

                ReadingBlock.Divider -> {
                    HorizontalDivider(color = c.border, modifier = Modifier.padding(vertical = 6.dp))
                }

                is ReadingBlock.Paragraph -> {
                    ReadingTextWithWikiChips(text = block.text, fontSizeSp = fontSizeSp, onClickWikiLink = onClickWikiLink)
                }
            }
        }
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
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onClickWikiLink(ref.targetTitle) },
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
