package com.moryjin.moriyumi.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.model.IdeaTreeBranchNode
import com.moryjin.moriyumi.core.model.IdeaTreeStage
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.components.MoriGlassBackdrop
import com.moryjin.moriyumi.core.ui.components.MoriGlassSurface
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import kotlinx.coroutines.launch

/**
 * Moriyumi v6.0 «ريماي» Multi-Tree, Multi-Shape Idea Forest Studio:
 * - Unlimited independent trees (create new seed OR promote any existing note into a tree)
 * - 4 selectable visual forms per tree: Organic Tree, Pie/Sunburst, Inverted Pyramid, 3D Sphere
 * - Exact node placement (choose parent branch + left/right/crown slot OR drag directly on canvas)
 * - Photo medallions directly on tree nodes
 * - Tall zoomable canvas + Fullscreen Studio mode
 */
@Composable
fun IdeaForestScreen(
    vm: MoriyumiViewModel,
    onOpenNote: (String) -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val notes by vm.activeNotes.collectAsState()
    val gam by vm.gamification.collectAsState()
    val trees = remember(notes, gam.completedTreeIds) {
        IdeaTreeGrowthEngine.evaluateAllTrees(notes, gam.completedTreeIds.toSet())
    }
    var selectedTreeId by remember(trees.size) { mutableStateOf(trees.firstOrNull()?.treeId) }
    val activeTree = trees.firstOrNull { it.treeId == selectedTreeId } ?: trees.firstOrNull()

    var selectedNodeId by remember(activeTree?.treeId) { mutableStateOf(activeTree?.rootNoteId) }
    var isPlacementDragMode by remember { mutableStateOf(false) }
    var showFullscreenCanvas by remember { mutableStateOf(false) }

    var showPlantDialog by remember { mutableStateOf(false) }
    var seedTitleInput by remember { mutableStateOf("") }
    var seedGoalInput by remember { mutableIntStateOf(500) }
    var seedStyleInput by remember { mutableStateOf(IdeaTreeVisualStyle.ORGANIC_TREE) }

    var branchParentNote by remember { mutableStateOf<NoteItem?>(null) }
    var branchTitleInput by remember { mutableStateOf("") }
    var branchSlotInput by remember { mutableIntStateOf(-1) }
    var attachModeExisting by remember { mutableStateOf(false) }

    var pendingImageNodeId by remember { mutableStateOf<String?>(null) }
    val nodeImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val targetId = pendingImageNodeId
        pendingImageNodeId = null
        if (uri == null || targetId == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        vm.updateTreeNodeImage(targetId, uri.toString())
        Toast.makeText(context, "تم تثبيت الصورة على العقدة بنجاح", Toast.LENGTH_SHORT).show()
    }

    val freeNotesForTree = remember(notes) { notes.filter { it.treeId.isNullOrBlank() } }

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        MoriGlassBackdrop()

        Column(modifier = Modifier.fillMaxSize()) {
            AtelierTopBar(
                title = "غابة الأفكار",
                subtitle = "${trees.size} شجرة · أشكال متعددة، صور، وتحديد موضع حر",
                onBack = onBack,
                leading = if (onBack == null && onOpenDrawer != null) {
                    {
                        MoriGlassSurface(
                            shape = CircleShape,
                            containerColor = c.surface,
                            accentColor = c.primary,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(40.dp),
                            onClick = onOpenDrawer,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Menu, contentDescription = "القائمة الجانبية", tint = c.foreground, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                } else {
                    null
                },
                actions = {
                    Button(
                        onClick = {
                            seedTitleInput = ""
                            seedStyleInput = IdeaTreeVisualStyle.ORGANIC_TREE
                            showPlantDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("شجرة جديدة", style = MaterialTheme.typography.labelLarge)
                    }
                },
            )

            if (trees.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 112.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AtelierCard(
                        containerColor = c.surface,
                        borderColor = c.primary.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(shape = CircleShape, color = c.surfaceTint, modifier = Modifier.size(68.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Park, contentDescription = null, tint = c.primary, modifier = Modifier.size(36.dp))
                                }
                            }
                            Text("ازرع أول شجرة فكرة الآن 🌱", style = MaterialTheme.typography.headlineSmall, color = c.foreground, textAlign = TextAlign.Center)
                            Text(
                                "أنشئ عدداً غير محدود من الأشجار، اختر شكلها (شجرة، فطيرة، هرم مقلوب، أو كرة 3D)، ضع ملاحظاتك في المكان الذي تريده، وأضف صوراً مباشرة على أغصانها!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = { showPlantDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Icon(Icons.Rounded.Eco, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("زراعة أول شجرة فكرة")
                            }
                        }
                    }
                }
            } else {
                // Prominent Unlimited Multi-Tree Forest Switcher + Always-Visible "+ شجرة جديدة" card
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(trees, key = { it.treeId }) { tree ->
                        val active = tree.treeId == activeTree?.treeId
                        MoriGlassSurface(
                            shape = RoundedCornerShape(50),
                            containerColor = if (active) c.primary.copy(alpha = 0.24f) else c.surface,
                            accentColor = if (active) c.primary else c.border,
                            shadowElevation = 2.dp,
                            onClick = {
                                selectedTreeId = tree.treeId
                                selectedNodeId = tree.rootNoteId
                            },
                        ) {
                            Text(
                                text = "${tree.visualStyle.badgeAr.substringBefore(" ")} ${tree.rootTitle.take(18)} (${tree.nodes.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) c.primary else c.foreground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                    item(key = "add-another-tree") {
                        MoriGlassSurface(
                            shape = RoundedCornerShape(50),
                            containerColor = c.surfaceTint,
                            accentColor = c.secondary,
                            shadowElevation = 2.dp,
                            onClick = {
                                seedTitleInput = ""
                                showPlantDialog = true
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = c.secondary, modifier = Modifier.size(15.dp))
                                Text("شجرة جديدة", style = MaterialTheme.typography.labelMedium, color = c.secondary)
                            }
                        }
                    }
                }

                if (activeTree != null) {
                    val selectedNode = activeTree.nodes.firstOrNull { it.noteId == selectedNodeId }
                        ?: activeTree.nodes.firstOrNull()
                    val selectedFullNote = selectedNode?.let { sn -> notes.firstOrNull { it.id == sn.noteId } }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWideTablet = maxWidth >= 760.dp
                        if (isWideTablet) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(modifier = Modifier.weight(1.15f).fillMaxHeight()) {
                                    TreeStudioHeroCard(
                                        tree = activeTree,
                                        selectedNode = selectedNode,
                                        isPlacementDragMode = isPlacementDragMode,
                                        onToggleDragMode = { isPlacementDragMode = !isPlacementDragMode },
                                        onToggleFullscreen = { showFullscreenCanvas = true },
                                        onSelectStyle = { style -> vm.updateTreeVisualStyle(activeTree.treeId, style) },
                                        onSelectNode = { selectedNodeId = it },
                                        onDragCommitPosition = { id, nx, ny ->
                                            val n = activeTree.nodes.firstOrNull { it.noteId == id }
                                            vm.updateTreeNodePlacement(id, n?.parentNoteId, n?.slotIndex ?: -1, nx, ny)
                                        },
                                        onResetNodePos = { id ->
                                            val n = activeTree.nodes.firstOrNull { it.noteId == id }
                                            vm.updateTreeNodePlacement(id, n?.parentNoteId, n?.slotIndex ?: -1, null, null)
                                        },
                                        onOpenSelected = { selectedNode?.let { onOpenNote(it.noteId) } },
                                        onBranchFromSelected = {
                                            if (selectedFullNote != null) {
                                                branchParentNote = selectedFullNote
                                                branchTitleInput = ""
                                                branchSlotInput = -1
                                                attachModeExisting = false
                                            }
                                        },
                                        onPickImageForSelected = {
                                            selectedNode?.let {
                                                pendingImageNodeId = it.noteId
                                                nodeImagePicker.launch(arrayOf("image/*"))
                                            }
                                        },
                                        onRemoveImageForSelected = {
                                            selectedNode?.let { vm.updateTreeNodeImage(it.noteId, null) }
                                        },
                                        onClaimReward = {
                                            scope.launch {
                                                val sticker = vm.claimIdeaTreeReward(activeTree)
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                Toast.makeText(
                                                    context,
                                                    "🌸 مبارك! استلمت مكافأة الشجرة (+${activeTree.rewardTier.xpBonus} XP${sticker?.let { " + ملصق ${it.nameAr}" } ?: ""})",
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        },
                                    )
                                }
                                LazyColumn(
                                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 84.dp),
                                ) {
                                    item {
                                        TreeGrowthGuidanceCard(
                                            tree = activeTree,
                                            onOpenRoot = { onOpenNote(activeTree.rootNoteId) },
                                            onAddRootBranch = {
                                                branchParentNote = notes.firstOrNull { it.id == activeTree.rootNoteId }
                                                branchTitleInput = ""
                                                branchSlotInput = -1
                                                attachModeExisting = false
                                            },
                                        )
                                    }
                                    items(activeTree.nodes, key = { it.noteId }) { node ->
                                        val fullNote = notes.firstOrNull { it.id == node.noteId }
                                        TreeBranchNodeCard(
                                            node = node,
                                            isSelected = node.noteId == selectedNode?.noteId,
                                            onSelect = { selectedNodeId = node.noteId },
                                            onOpen = { onOpenNote(node.noteId) },
                                            onBranchFromHere = {
                                                if (fullNote != null) {
                                                    branchParentNote = fullNote
                                                    branchTitleInput = ""
                                                    branchSlotInput = -1
                                                    attachModeExisting = false
                                                }
                                            },
                                            onPickImage = {
                                                pendingImageNodeId = node.noteId
                                                nodeImagePicker.launch(arrayOf("image/*"))
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    TreeStudioHeroCard(
                                        tree = activeTree,
                                        selectedNode = selectedNode,
                                        isPlacementDragMode = isPlacementDragMode,
                                        onToggleDragMode = { isPlacementDragMode = !isPlacementDragMode },
                                        onToggleFullscreen = { showFullscreenCanvas = true },
                                        onSelectStyle = { style -> vm.updateTreeVisualStyle(activeTree.treeId, style) },
                                        onSelectNode = { selectedNodeId = it },
                                        onDragCommitPosition = { id, nx, ny ->
                                            val n = activeTree.nodes.firstOrNull { it.noteId == id }
                                            vm.updateTreeNodePlacement(id, n?.parentNoteId, n?.slotIndex ?: -1, nx, ny)
                                        },
                                        onResetNodePos = { id ->
                                            val n = activeTree.nodes.firstOrNull { it.noteId == id }
                                            vm.updateTreeNodePlacement(id, n?.parentNoteId, n?.slotIndex ?: -1, null, null)
                                        },
                                        onOpenSelected = { selectedNode?.let { onOpenNote(it.noteId) } },
                                        onBranchFromSelected = {
                                            if (selectedFullNote != null) {
                                                branchParentNote = selectedFullNote
                                                branchTitleInput = ""
                                                branchSlotInput = -1
                                                attachModeExisting = false
                                            }
                                        },
                                        onPickImageForSelected = {
                                            selectedNode?.let {
                                                pendingImageNodeId = it.noteId
                                                nodeImagePicker.launch(arrayOf("image/*"))
                                            }
                                        },
                                        onRemoveImageForSelected = {
                                            selectedNode?.let { vm.updateTreeNodeImage(it.noteId, null) }
                                        },
                                        onClaimReward = {
                                            scope.launch {
                                                val sticker = vm.claimIdeaTreeReward(activeTree)
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                Toast.makeText(
                                                    context,
                                                    "🌸 مبارك! استلمت مكافأة الشجرة (+${activeTree.rewardTier.xpBonus} XP${sticker?.let { " + ملصق ${it.nameAr}" } ?: ""})",
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        },
                                    )
                                }
                                item {
                                    TreeGrowthGuidanceCard(
                                        tree = activeTree,
                                        onOpenRoot = { onOpenNote(activeTree.rootNoteId) },
                                        onAddRootBranch = {
                                            branchParentNote = notes.firstOrNull { it.id == activeTree.rootNoteId }
                                            branchTitleInput = ""
                                            branchSlotInput = -1
                                            attachModeExisting = false
                                        },
                                    )
                                }
                                item {
                                    Text("عقد وأغصان الشجرة (${activeTree.nodes.size})", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                                }
                                items(activeTree.nodes, key = { it.noteId }) { node ->
                                    val fullNote = notes.firstOrNull { it.id == node.noteId }
                                    TreeBranchNodeCard(
                                        node = node,
                                        isSelected = node.noteId == selectedNode?.noteId,
                                        onSelect = { selectedNodeId = node.noteId },
                                        onOpen = { onOpenNote(node.noteId) },
                                        onBranchFromHere = {
                                            if (fullNote != null) {
                                                branchParentNote = fullNote
                                                branchTitleInput = ""
                                                branchSlotInput = -1
                                                attachModeExisting = false
                                            }
                                        },
                                        onPickImage = {
                                            pendingImageNodeId = node.noteId
                                            nodeImagePicker.launch(arrayOf("image/*"))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Fullscreen Immersive Tree Studio Dialog
                    if (showFullscreenCanvas) {
                        Dialog(
                            onDismissRequest = { showFullscreenCanvas = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false),
                        ) {
                            Box(modifier = Modifier.fillMaxSize().background(c.background)) {
                                InteractiveIdeaTreeCanvas(
                                    tree = activeTree,
                                    selectedNodeId = selectedNodeId,
                                    isPlacementDragMode = isPlacementDragMode,
                                    onSelectNode = { selectedNodeId = it },
                                    onDragCommitPosition = { id, nx, ny ->
                                        val n = activeTree.nodes.firstOrNull { it.noteId == id }
                                        vm.updateTreeNodePlacement(id, n?.parentNoteId, n?.slotIndex ?: -1, nx, ny)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    allowSingleFingerPan = true,
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MoriGlassSurface(
                                        shape = RoundedCornerShape(50),
                                        containerColor = c.surface,
                                        accentColor = if (isPlacementDragMode) c.secondary else c.primary,
                                        onClick = { isPlacementDragMode = !isPlacementDragMode },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = if (isPlacementDragMode) c.secondary else c.foreground, modifier = Modifier.size(16.dp))
                                            Text(
                                                if (isPlacementDragMode) "وضع تحريك العقد مفعّل" else "حرّك العقد بيدك",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isPlacementDragMode) c.secondary else c.foreground,
                                            )
                                        }
                                    }
                                    MoriGlassSurface(
                                        shape = CircleShape,
                                        containerColor = c.surface,
                                        accentColor = c.primary,
                                        modifier = Modifier.size(42.dp),
                                        onClick = { showFullscreenCanvas = false },
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.FullscreenExit, contentDescription = "إغلاق ملء الشاشة", tint = c.foreground)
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

    // Plant New Tree OR Promote Existing Note Into a New Tree Dialog
    if (showPlantDialog) {
        AlertDialog(
            onDismissRequest = { showPlantDialog = false },
            containerColor = c.surface,
            title = { Text("إنشاء شجرة جديدة 🌱", color = c.foreground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = seedTitleInput,
                        onValueChange = { seedTitleInput = it },
                        singleLine = true,
                        placeholder = { Text("عنوان الفكرة الأساسية...", color = c.muted) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("اختر الشكل البصري للشجرة:", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IdeaTreeVisualStyle.entries) { style ->
                            val selected = seedStyleInput == style
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) c.primary else c.background.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (selected) c.primary else c.border),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { seedStyleInput = style },
                            ) {
                                Text(
                                    text = style.badgeAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) c.onPrimary else c.foreground,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500 to "500 كلمة (فضّي)", 1000 to "1,000 كلمة (ذهبي)").forEach { (goal, lbl) ->
                            val active = seedGoalInput == goal
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) c.secondary.copy(alpha = 0.22f) else c.background.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (active) c.secondary else c.border),
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { seedGoalInput = goal },
                            ) {
                                Text(
                                    lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) c.secondary else c.muted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                    if (freeNotesForTree.isNotEmpty()) {
                        Text("أو حوّل ملاحظة موجودة لشجرة مستقلة:", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(freeNotesForTree.take(8), key = { it.id }) { freeNote ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.surfaceTint,
                                    border = BorderStroke(1.dp, c.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                                        vm.convertNoteToSeedTree(freeNote, seedGoalInput, seedStyleInput)
                                        selectedTreeId = freeNote.id
                                        showPlantDialog = false
                                        Toast.makeText(context, "تم تحويل الملاحظة إلى شجرة مستقلة!", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Text(
                                        text = deriveDisplayTitle(freeNote.title, freeNote.content).take(16),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val newId = vm.plantSeedIdea(seedTitleInput, seedGoalInput, seedStyleInput)
                            selectedTreeId = newId
                            selectedNodeId = newId
                            showPlantDialog = false
                            onOpenNote(newId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) { Text("زراعة والكتابة") }
            },
            dismissButton = {
                TextButton(onClick = { showPlantDialog = false }) { Text("إلغاء", color = c.muted) }
            },
        )
    }

    // Add Branch OR Place Existing Vault Note Into a Specific Slot Under Selected Parent
    val parentForBranch = branchParentNote
    if (parentForBranch != null && activeTree != null) {
        val slots = listOf(-1 to "تلقائي", 0 to "يسار الشجرة", 1 to "يمين الشجرة", 2 to "قمة الشجرة")
        AlertDialog(
            onDismissRequest = { branchParentNote = null },
            containerColor = c.surface,
            title = { Text("تثبيت ملاحظة على «${deriveDisplayTitle(parentForBranch.title, parentForBranch.content).take(18)}»", color = c.foreground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (!attachModeExisting) c.primary else c.background.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { attachModeExisting = false },
                        ) {
                            Text("غصن جديد", style = MaterialTheme.typography.labelMedium, color = if (!attachModeExisting) c.onPrimary else c.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (attachModeExisting) c.primary else c.background.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { attachModeExisting = true },
                        ) {
                            Text("ملاحظة موجودة", style = MaterialTheme.typography.labelMedium, color = if (attachModeExisting) c.onPrimary else c.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }

                    Text("موضع الملاحظة على الشجرة:", style = MaterialTheme.typography.labelSmall, color = c.muted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(slots) { (slotVal, slotLabel) ->
                            val active = branchSlotInput == slotVal
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) c.secondary.copy(alpha = 0.24f) else c.background.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (active) c.secondary else c.border),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { branchSlotInput = slotVal },
                            ) {
                                Text(slotLabel, style = MaterialTheme.typography.labelSmall, color = if (active) c.secondary else c.foreground, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }

                    if (!attachModeExisting) {
                        OutlinedTextField(
                            value = branchTitleInput,
                            onValueChange = { branchTitleInput = it },
                            singleLine = true,
                            placeholder = { Text("عنوان الغصن الفرعي...", color = c.muted) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        val attachable = notes.filter { it.id != parentForBranch.id && it.id != activeTree.rootNoteId && it.treeId != activeTree.treeId }
                        if (attachable.isEmpty()) {
                            Text("لا توجد ملاحظات حرة خارج هذه الشجرة حالياً.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                        } else {
                            LazyColumn(modifier = Modifier.height(160.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(attachable, key = { it.id }) { candidate ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.background.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, c.border),
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                            vm.attachExistingNoteToTree(candidate, activeTree.treeId, parentForBranch.id, branchSlotInput)
                                            selectedNodeId = candidate.id
                                            branchParentNote = null
                                            Toast.makeText(context, "تم وضع الملاحظة على الشجرة!", Toast.LENGTH_SHORT).show()
                                        },
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Link, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                            Text(deriveDisplayTitle(candidate.title, candidate.content), style = MaterialTheme.typography.bodySmall, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!attachModeExisting) {
                    Button(
                        onClick = {
                            scope.launch {
                                val branchId = vm.growBranchNote(parentForBranch, branchTitleInput, branchSlotInput)
                                selectedNodeId = branchId
                                branchParentNote = null
                                onOpenNote(branchId)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    ) { Text("تفريع والكتابة") }
                }
            },
            dismissButton = {
                TextButton(onClick = { branchParentNote = null }) { Text("إلغاء", color = c.muted) }
            },
        )
    }
}

@Composable
private fun TreeStudioHeroCard(
    tree: IdeaTreeStatus,
    selectedNode: IdeaTreeBranchNode?,
    isPlacementDragMode: Boolean,
    onToggleDragMode: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSelectStyle: (IdeaTreeVisualStyle) -> Unit,
    onSelectNode: (String) -> Unit,
    onDragCommitPosition: (noteId: String, normX: Float, normY: Float) -> Unit,
    onResetNodePos: (String) -> Unit,
    onOpenSelected: () -> Unit,
    onBranchFromSelected: () -> Unit,
    onPickImageForSelected: () -> Unit,
    onRemoveImageForSelected: () -> Unit,
    onClaimReward: () -> Unit,
) {
    val c = MoriyumiTheme.colors

    AtelierCard(
        containerColor = c.surface,
        borderColor = when (tree.stage) {
            IdeaTreeStage.BLOOMING_GOLD -> Color(0xFFF2B84B)
            IdeaTreeStage.BLOOMING_SILVER -> c.secondary
            else -> c.border
        },
        contentPadding = PaddingValues(14.dp),
    ) {
        // Header + Fullscreen + Drag-to-Place Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tree.rootTitle, style = MaterialTheme.typography.titleLarge, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${tree.totalSubstantiveWords} / ${tree.wordGoal} كلمة · ${tree.nodes.size} عقدة · ${tree.stage.badgeAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.muted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleDragMode, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = "تحديد موضع العقد بالسحب",
                        tint = if (isPlacementDragMode) c.secondary else c.muted,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onToggleFullscreen, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "ملء الشاشة",
                        tint = c.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 4 Visual Shape Selector Strip (Organic Tree / Pie / Inverted Pyramid / 3D Sphere)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(IdeaTreeVisualStyle.entries) { style ->
                val active = tree.visualStyle == style
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) c.primary.copy(alpha = 0.22f) else c.background.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, if (active) c.primary else c.border.copy(alpha = 0.5f)),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onSelectStyle(style) },
                ) {
                    Text(
                        text = style.badgeAr,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) c.primary else c.muted,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Tall 400dp Interactive Living Canvas (Zoomable, Pannable, Draggable, Photo-Rich!)
        InteractiveIdeaTreeCanvas(
            tree = tree,
            selectedNodeId = selectedNode?.noteId,
            isPlacementDragMode = isPlacementDragMode,
            onSelectNode = onSelectNode,
            onDragCommitPosition = onDragCommitPosition,
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
        )

        if (isPlacementDragMode && tree.visualStyle != IdeaTreeVisualStyle.SPHERE_3D) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "وضع التحريك الحر مفعّل: اسحب أي عقدة بإصبعك لتثبيتها في المكان الذي تريده!",
                style = MaterialTheme.typography.labelSmall,
                color = c.secondary,
            )
        }

        // Selected Node Quick Action Bar (Open / Branch Here / Attach Image / Reset Pos)
        if (selectedNode != null) {
            Spacer(Modifier.height(10.dp))
            MoriGlassSurface(
                shape = RoundedCornerShape(16.dp),
                containerColor = c.background.copy(alpha = 0.55f),
                accentColor = c.primary,
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "العقدة المختارة: ${selectedNode.displayTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${selectedNode.substantiveWords} كلمة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.primary,
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenSelected),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(14.dp))
                                    Text("فتح", style = MaterialTheme.typography.labelSmall, color = c.onPrimary)
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.secondary.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.55f)),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onBranchFromSelected),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = c.secondary, modifier = Modifier.size(14.dp))
                                    Text("وضع ملاحظة هنا", style = MaterialTheme.typography.labelSmall, color = c.secondary)
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceTint,
                                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onPickImageForSelected),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                                    Text(if (selectedNode.imageUri != null) "تغيير الصورة" else "إضافة صورة", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                }
                            }
                        }
                        if (selectedNode.imageUri != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.error.copy(alpha = 0.16f),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onRemoveImageForSelected),
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.ImageNotSupported, contentDescription = null, tint = c.error, modifier = Modifier.size(14.dp))
                                        Text("إزالة الصورة", style = MaterialTheme.typography.labelSmall, color = c.error)
                                    }
                                }
                            }
                        }
                        if (selectedNode.posX != null) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = c.background,
                                    border = BorderStroke(1.dp, c.border),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onResetNodePos(selectedNode.noteId) },
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = c.muted, modifier = Modifier.size(14.dp))
                                        Text("موضع تلقائي", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { tree.overallProgress },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
            color = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) c.primary else c.secondary,
            trackColor = c.border,
        )

        if (tree.canClaimReward) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onClaimReward,
                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("استلام ${tree.rewardTier.labelAr} (+${tree.rewardTier.xpBonus} XP)", fontWeight = FontWeight.Bold)
            }
        } else if (tree.rewardAlreadyClaimed) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = c.surfaceTint,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.primary)
                    Text("شجرة مكتملة ومكافأتها محفوظة في غابتك 🏆", style = MaterialTheme.typography.labelLarge, color = c.primary)
                }
            }
        }
    }
}

@Composable
private fun TreeGrowthGuidanceCard(
    tree: IdeaTreeStatus,
    onOpenRoot: () -> Unit,
    onAddRootBranch: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    AtelierCard(
        containerColor = c.surface,
        borderColor = c.secondary.copy(alpha = 0.4f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Text("الخطوة التالية لنمو الشجرة", style = MaterialTheme.typography.titleSmall, color = c.secondary)
        Spacer(Modifier.height(4.dp))
        Text(tree.nextMilestoneHintAr, style = MaterialTheme.typography.bodyMedium, color = c.foreground)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenRoot,
                border = BorderStroke(1.dp, c.primary),
                modifier = Modifier.weight(1f),
            ) {
                Text("فتح الجذر", color = c.primary)
            }
            Button(
                onClick = onAddRootBranch,
                colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = Color(0xFF061E1A)),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("إضافة ملاحظة / غصن")
            }
        }
    }
}

@Composable
private fun TreeBranchNodeCard(
    node: IdeaTreeBranchNode,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onBranchFromHere: () -> Unit,
    onPickImage: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val indent = (node.depth * 14).coerceAtMost(42).dp
    AtelierCard(
        modifier = Modifier.padding(start = indent),
        containerColor = if (isSelected) c.surfaceTint else c.surface,
        borderColor = if (isSelected) c.primary else c.border,
        contentPadding = PaddingValues(12.dp),
        onClick = onSelect,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (node.depth == 0) "🌱" else "🌿"} ${node.displayTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${node.substantiveWords} كلمة حقيقية · عمق ${node.depth}${if (node.imageUri != null) " · 🖼️ صورة" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.muted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onPickImage, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "صورة للعقدة", tint = c.primary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onBranchFromHere, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.AccountTree, contentDescription = "تفريع غصن", tint = c.secondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onOpen, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح الملاحظة", tint = c.foreground, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
