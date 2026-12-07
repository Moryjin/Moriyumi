package com.moryjin.moriyumi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextDecoration
import com.moryjin.moriyumi.MoriyumiNoteTools
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.model.AiAction
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.NoteAttachment
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.formatTimeSpent
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierEmptyState
import com.moryjin.moriyumi.core.ui.components.AtelierSearchBar
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import com.moryjin.moriyumi.core.ui.R as UiR

@Composable
fun NotesStudioScreen(
    vm: MoriyumiViewModel,
    onOpenNote: (String) -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTrash: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val scope = rememberCoroutineScope()
    val notes by vm.activeNotes.collectAsState()
    val trashed by vm.trashedNotes.collectAsState()
    val folders by vm.folders.collectAsState()
    val tags by vm.tags.collectAsState()
    val gam by vm.gamification.collectAsState()
    val settings by vm.settings.collectAsState()

    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, FAVORITES, PINNED, or folderId

    val filtered = remember(notes, query, filterMode) {
        val q = query.trim()
        notes.filter { n ->
            val matchFilter = when (filterMode) {
                "ALL" -> true
                "FAVORITES" -> n.isFavorite
                "PINNED" -> n.isPinned
                else -> n.folderId == filterMode
            }
            val matchQuery = q.isEmpty() ||
                n.title.contains(q, ignoreCase = true) ||
                n.content.contains(q, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Ink & Amber Atelier Studio Header Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, c.primary.copy(alpha = 0.36f)),
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = if (c.isDark) {
                                        listOf(Color(0xFF151722), Color(0xFF1E202C), Color(0xFF17161D))
                                    } else {
                                        listOf(Color(0xFF20232E), Color(0xFF2C2A24), Color(0xFF181A22))
                                    },
                                ),
                            ),
                    ) {
                        AtelierDotBackdrop(modifier = Modifier.matchParentSize())
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    border = BorderStroke(1.5.dp, Color(0xFFF2B84B).copy(alpha = 0.6f)),
                                    color = Color.Transparent,
                                ) {
                                    Image(
                                        painter = painterResource(id = UiR.drawable.moriyumi_brand_icon),
                                        contentDescription = "شعار Moriyumi",
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Moriyumi Studio", style = MaterialTheme.typography.titleLarge, color = Color(0xFFF4F3EE))
                                    Text(
                                        text = "المستوى ${gam.level} · سلسلة ${gam.currentStreak} يوم · ${notes.size} ملاحظة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFC5C8D4),
                                    )
                                }
                                if (settings.securityEnabled) {
                                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), modifier = Modifier.size(40.dp)) {
                                        IconButton(onClick = { vm.lockNow() }) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "قفل الآن", tint = Color(0xFFF2B84B))
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AtelierChip(
                                    label = "${gam.totalWords} كلمة مكتوبة",
                                    containerColor = Color(0xFFF2B84B).copy(alpha = 0.22f),
                                    contentColor = Color(0xFFFFDF9B),
                                )
                                AtelierChip(
                                    label = "المجلدات (${folders.size})",
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onOpenFolders),
                                )
                                AtelierChip(
                                    label = "المحذوفات (${trashed.size})",
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onOpenTrash),
                                )
                            }
                        }
                    }
                }
            }

            // Search Bar
            item {
                AtelierSearchBar(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "ابحث في العناوين والمحتوى والأفكار...",
                )
            }

            // Filter Pills (All, Favorites, Pinned, Folders)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val baseFilters = listOf("ALL" to "الكل (${notes.size})", "FAVORITES" to "المفضلة", "PINNED" to "المثبّتة")
                    items(baseFilters, key = { it.first }) { (key, label) ->
                        val active = filterMode == key
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.surface,
                            border = BorderStroke(1.dp, if (active) c.primary else c.border),
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { filterMode = key },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.onPrimary else c.foreground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                    items(folders, key = { it.id }) { folder ->
                        val active = filterMode == folder.id
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.surface,
                            border = BorderStroke(1.dp, if (active) c.primary else parseHexColor(folder.colorHex, c.border).copy(alpha = 0.5f)),
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { filterMode = folder.id },
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.onPrimary else c.foreground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    AtelierEmptyState(
                        title = "لا توجد ملاحظات مطابقة",
                        subtitle = "اضغط على زر «+» لإنشاء ملاحظة جديدة مع محرّر Markdown والذكاء الاصطناعي والمذكرات الصوتية.",
                        actionLabel = "إنشاء ملاحظة الآن",
                        onAction = {
                            scope.launch {
                                val id = vm.createNewNote(if (filterMode !in setOf("ALL", "FAVORITES", "PINNED")) filterMode else null)
                                onOpenNote(id)
                            }
                        },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { note ->
                    val folderName = remember(note.folderId, folders) { folders.firstOrNull { it.id == note.folderId }?.name }
                    val noteTags = remember(note.tagIds, tags) { tags.filter { it.id in note.tagIds } }

                    AtelierCard(
                        borderColor = if (note.isPinned) c.primary.copy(alpha = 0.55f) else c.border,
                        onClick = { onOpenNote(note.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (note.isPinned) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = c.primary, modifier = Modifier.size(15.dp))
                                }
                                if (folderName != null) {
                                    AtelierChip(label = folderName, containerColor = c.surfaceTint, contentColor = c.primary)
                                }
                                if (note.attachments.isNotEmpty()) {
                                    AtelierChip(label = "${note.attachments.size} مرفق", containerColor = c.secondarySoft, contentColor = c.secondary)
                                }
                            }
                            Row {
                                IconButton(onClick = { vm.toggleFavorite(note) }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = if (note.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "مفضلة",
                                        tint = if (note.isFavorite) c.primary else c.muted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { vm.moveToTrash(note) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "نقل للمحذوفات", tint = c.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = note.title.ifBlank { "ملاحظة بدون عنوان" },
                            style = MaterialTheme.typography.titleMedium,
                            color = c.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (note.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${note.wordCount} كلمة · ${formatTimeSpent(note.timeSpentSec)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                noteTags.take(2).forEach { tag ->
                                    AtelierChip(label = "#${tag.name}", containerColor = c.surfaceElevated, contentColor = c.secondary)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }

        // Studio Floating Action Button
        FloatingActionButton(
            onClick = {
                scope.launch {
                    val id = vm.createNewNote(if (filterMode !in setOf("ALL", "FAVORITES", "PINNED")) filterMode else null)
                    onOpenNote(id)
                }
            },
            containerColor = c.primary,
            contentColor = c.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 20.dp, bottom = 94.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "ملاحظة جديدة")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: String,
    vm: MoriyumiViewModel,
    onBack: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()
    val folders by vm.folders.collectAsState()
    val tags by vm.tags.collectAsState()
    val aiBusy by vm.aiBusy.collectAsState()
    val isRecording by vm.voiceRecorder.isRecording.collectAsState()
    val playingUri by vm.voiceRecorder.playingUri.collectAsState()

    var loadedNote by remember { mutableStateOf<NoteItem?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf<String?>(null) }
    var tagIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFavorite by remember { mutableStateOf(false) }
    var isPinned by remember { mutableStateOf(false) }
    var attachments by remember { mutableStateOf<List<NoteAttachment>>(emptyList()) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var initialWordCount by remember { mutableStateOf(0) }

    var showAiSheet by remember { mutableStateOf(false) }
    var showMetaSheet by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        val found = vm.storage.getNoteById(noteId)
        if (found != null) {
            loadedNote = found
            title = found.title
            content = found.content
            folderId = found.folderId
            tagIds = found.tagIds
            isFavorite = found.isFavorite
            isPinned = found.isPinned
            attachments = found.attachments
            elapsedSec = found.timeSpentSec
            initialWordCount = found.wordCount
        }
    }

    // Live writing time tracker
    LaunchedEffect(noteId) {
        while (true) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    fun persistCurrent() {
        val base = loadedNote ?: NoteItem(id = noteId, title = title, content = content)
        val updated = base.copy(
            title = title,
            content = content,
            folderId = folderId,
            tagIds = tagIds,
            isFavorite = isFavorite,
            isPinned = isPinned,
            timeSpentSec = elapsedSec,
            attachments = attachments,
        )
        loadedNote = updated
        vm.saveNoteWithGamification(updated, initialWordCount)
        initialWordCount = updated.wordCount
    }

    DisposableEffect(Unit) {
        onDispose {
            vm.ttsEngine.stop()
            vm.voiceRecorder.stopPlayback()
        }
    }

    val recordPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            vm.voiceRecorder.startRecording().onFailure {
                Toast.makeText(context, "تعذر بدء التسجيل الصوتي", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "يرجى السماح بصلاحية الميكروفون لتسجيل المذكرات الصوتية", Toast.LENGTH_SHORT).show()
        }
    }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val attType = when {
                mime.startsWith("image/") -> AttachmentType.IMAGE
                mime.startsWith("audio/") -> AttachmentType.AUDIO
                else -> AttachmentType.PDF
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "مرفق"
            attachments = attachments + NoteAttachment(
                id = "att-${UUID.randomUUID()}",
                type = attType,
                name = displayName,
                uri = uri.toString(),
            )
            persistCurrent()
            Toast.makeText(context, "تم إرفاق الملف بالملاحظة", Toast.LENGTH_SHORT).show()
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    MoriyumiNoteTools.exportPdfToStream(title, content, out)
                } ?: error("تعذر إنشاء ملف PDF")
            }.onSuccess {
                Toast.makeText(context, "تم تصدير الملاحظة كملف PDF بنجاح", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "تعذر التصدير إلى PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val mdExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val md = MoriyumiNoteTools.exportMarkdown(title, content)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(md.toByteArray(Charsets.UTF_8))
                } ?: error("تعذر حفظ الملف")
            }.onSuccess {
                Toast.makeText(context, "تم حفظ ملف الملاحظة بنجاح", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "تعذر حفظ الملف", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val checklistItems = remember(content) { MoriyumiNoteTools.parseChecklistItems(content) }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "تحرير الملاحظة",
            subtitle = "${formatTimeSpent(elapsedSec)} · ${com.moryjin.moriyumi.core.model.countWords("$title $content")} كلمة",
            onBack = {
                persistCurrent()
                onBack()
            },
            actions = {
                IconButton(onClick = { showAiSheet = true }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "الذكاء الاصطناعي", tint = c.primary)
                }
                IconButton(onClick = { vm.ttsEngine.speak("$title. $content") }) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "قراءة صوتية", tint = c.secondary)
                }
                IconButton(
                    onClick = {
                        persistCurrent()
                        Toast.makeText(context, "تم حفظ الملاحظة", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = c.primary)
                }
            },
        )

        // Formatting & Media Quick Toolbar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ToolChip(if (isRecording) "إيقاف التسجيل" else "مذكرة صوتية", if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, if (isRecording) c.error else c.secondary) {
                    if (isRecording) {
                        vm.voiceRecorder.stopRecording().onSuccess { rec ->
                            attachments = attachments + NoteAttachment(
                                id = "voice-${UUID.randomUUID()}",
                                type = AttachmentType.AUDIO,
                                name = rec.fileName,
                                uri = rec.filePath,
                                sizeBytes = rec.sizeBytes,
                                durationSec = rec.durationSec,
                            )
                            persistCurrent()
                            Toast.makeText(context, "تم حفظ المذكرة الصوتية", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            vm.voiceRecorder.startRecording()
                        } else {
                            recordPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
            }
            item {
                ToolChip("إرفاق ملف / PDF", Icons.Rounded.AttachFile, c.primary) {
                    attachLauncher.launch(arrayOf("image/*", "application/pdf", "audio/*"))
                }
            }
            item {
                ToolChip("مجلد ووسوم", Icons.Rounded.FolderOpen, c.primary) { showMetaSheet = true }
            }
            item {
                ToolChip(if (isPinned) "مثبّتة" else "تثبيت", Icons.Rounded.PushPin, if (isPinned) c.primary else c.muted) {
                    isPinned = !isPinned
                    persistCurrent()
                }
            }
            item {
                ToolChip("عنوان #", Icons.Rounded.Add, c.muted) { content = "$content\n# " }
            }
            item {
                ToolChip("مهمة [ ]", Icons.Rounded.Add, c.muted) { content = "$content\n- [ ] " }
            }
            item {
                ToolChip("عريض **", Icons.Rounded.Add, c.muted) { content = "$content **نص** " }
            }
            item {
                ToolChip("تصدير PDF", Icons.Rounded.PictureAsPdf, c.primary) {
                    val safeName = title.trim().ifBlank { "moriyumi-note" }.replace(Regex("""[^\p{L}\p{N}_-]+"""), "-").take(36)
                    pdfExportLauncher.launch("$safeName.pdf")
                }
            }
            item {
                ToolChip("حفظ نص", Icons.Rounded.Save, c.secondary) {
                    val safeName = title.trim().ifBlank { "moriyumi-note" }.replace(Regex("""[^\p{L}\p{N}_-]+"""), "-").take(36)
                    mdExportLauncher.launch("$safeName.md")
                }
            }
            item {
                ToolChip("مشاركة", Icons.Rounded.Share, c.muted) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "$title\n\n$content")
                    }
                    context.startActivity(Intent.createChooser(send, "مشاركة الملاحظة"))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("عنوان الملاحظة...", style = MaterialTheme.typography.titleLarge, color = c.muted) },
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = c.foreground),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.primary,
                        unfocusedBorderColor = c.border,
                        focusedContainerColor = c.surface,
                        unfocusedContainerColor = c.surface,
                    ),
                )
            }

            item {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    placeholder = { Text("اكتب أفكارك بحرية هنا... يمكنك استخدام تنسيق Markdown أو مساعد الذكاء الاصطناعي من الأعلى.", color = c.muted) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = c.foreground,
                        fontSize = settings.fontSizeSp.sp,
                        lineHeight = (settings.fontSizeSp * 1.65f).sp,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.primary,
                        unfocusedBorderColor = c.border,
                        focusedContainerColor = c.surface,
                        unfocusedContainerColor = c.surface,
                    ),
                )
            }

            if (checklistItems.isNotEmpty()) {
                item {
                    val doneCount = checklistItems.count { it.checked }
                    val ratio = doneCount.toFloat() / checklistItems.size.toFloat()
                    AtelierCard(
                        containerColor = c.surfaceTint,
                        borderColor = c.primary.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("قائمة المهام التفاعلية", style = MaterialTheme.typography.titleSmall, color = c.primary)
                            Text("$doneCount / ${checklistItems.size} منجزة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                            color = c.primary,
                            trackColor = c.border,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        checklistItems.forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        content = MoriyumiNoteTools.toggleChecklistItem(content, task.lineIndex)
                                        persistCurrent()
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = task.checked,
                                    onCheckedChange = {
                                        content = MoriyumiNoteTools.toggleChecklistItem(content, task.lineIndex)
                                        persistCurrent()
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = c.primary, checkmarkColor = c.onPrimary),
                                )
                                Text(
                                    text = task.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (task.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    ),
                                    color = if (task.checked) c.muted else c.foreground,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                item {
                    Text("المرفقات والمذكرات الصوتية (${attachments.size})", style = MaterialTheme.typography.titleSmall, color = c.primary)
                }
                items(attachments, key = { it.id }) { att ->
                    val isThisPlaying = playingUri == att.uri
                    AtelierCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (att.type == AttachmentType.AUDIO) Icons.Rounded.GraphicEq else Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = if (att.type == AttachmentType.AUDIO) c.secondary else c.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(att.name, style = MaterialTheme.typography.titleSmall, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(att.type.name, style = MaterialTheme.typography.labelSmall, color = c.muted)
                            }
                            if (att.type == AttachmentType.AUDIO) {
                                IconButton(onClick = { vm.voiceRecorder.togglePlayback(att.uri) }) {
                                    Icon(
                                        imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "تشغيل",
                                        tint = c.secondary,
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(att.uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            context.startActivity(viewIntent)
                                        }.onFailure { Toast.makeText(context, "تعذر فتح الملف", Toast.LENGTH_SHORT).show() }
                                    },
                                ) {
                                    Text("فتح", color = c.primary)
                                }
                            }
                            IconButton(
                                onClick = {
                                    attachments = attachments.filterNot { it.id == att.id }
                                    persistCurrent()
                                },
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف المرفق", tint = c.error)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }

    // AI Assistant BottomSheet
    if (showAiSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAiSheet = false },
            sheetState = sheetState,
            containerColor = c.surface,
            contentColor = c.foreground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.primary)
                    Text("مساعد الكتابة الذكي (Moriyumi AI)", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                }
                if (aiBusy) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                } else {
                    AiAction.entries.forEach { action ->
                        AtelierCard(
                            containerColor = c.background,
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                val targetText = content.ifBlank { title }
                                if (targetText.isBlank()) {
                                    Toast.makeText(context, "اكتب نصاً أولاً لاستخدام المساعد الذكي", Toast.LENGTH_SHORT).show()
                                    return@AtelierCard
                                }
                                scope.launch {
                                    vm.runAiAction(action, targetText)
                                        .onSuccess { res ->
                                            if (action == AiAction.GENERATE_TITLE) title = res else content = res
                                            persistCurrent()
                                            showAiSheet = false
                                            Toast.makeText(context, "تم تنفيذ: ${action.labelAr}", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure { err ->
                                            Toast.makeText(context, err.message ?: "تعذر معالجة النص", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            },
                        ) {
                            Text(action.labelAr, style = MaterialTheme.typography.titleSmall, color = c.primary)
                            Text(action.subtitleAr, style = MaterialTheme.typography.bodySmall, color = c.muted)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Folder & Tags Picker Sheet
    if (showMetaSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMetaSheet = false },
            sheetState = sheetState,
            containerColor = c.surface,
            contentColor = c.foreground,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("المجلد والوسوم", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                Text("اختر المجلد:", style = MaterialTheme.typography.titleSmall, color = c.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        val active = folderId == null
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.background,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { folderId = null; persistCurrent() },
                        ) {
                            Text("بدون مجلد", color = if (active) c.onPrimary else c.foreground, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                    items(folders, key = { it.id }) { f ->
                        val active = folderId == f.id
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.background,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { folderId = f.id; persistCurrent() },
                        ) {
                            Text(f.name, color = if (active) c.onPrimary else c.foreground, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
                HorizontalDivider(color = c.border)
                Text("الوسوم:", style = MaterialTheme.typography.titleSmall, color = c.secondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags, key = { it.id }) { t ->
                        val selected = t.id in tagIds
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) c.secondary else c.background,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                tagIds = if (selected) tagIds - t.id else tagIds + t.id
                                persistCurrent()
                            },
                        ) {
                            Text("#${t.name}", color = if (selected) Color(0xFF061E1A) else c.foreground, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
                Button(
                    onClick = { showMetaSheet = false },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("تم") }
            }
        }
    }
}

@Composable
private fun ToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.border),
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.foreground)
        }
    }
}
