package com.moryjin.vaelith.desktop.ui.studios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.model.AttachmentType
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.vaelith.desktop.state.DesktopVaultController
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton
import com.moryjin.vaelith.desktop.win32.WindowsFileDialogs
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object IdeaForestLayoutEngine {
    fun computeNodePositions(
        status: IdeaTreeStatus,
        style: IdeaTreeVisualStyle,
    ): Map<String, Pair<Float, Float>> {
        val nodes = status.nodes
        if (nodes.isEmpty()) return emptyMap()
        val byDepth = nodes.groupBy { it.depth }
        val maxDepth = (nodes.maxOfOrNull { it.depth } ?: 0).coerceAtLeast(1)
        val out = LinkedHashMap<String, Pair<Float, Float>>(nodes.size)

        nodes.forEachIndexed { globalIdx, node ->
            if (node.posX != null && node.posY != null) {
                out[node.noteId] = node.posX!!.coerceIn(0.06f, 0.94f) to node.posY!!.coerceIn(0.06f, 0.94f)
                return@forEachIndexed
            }
            val siblings = byDepth[node.depth].orEmpty()
            val idxInDepth = siblings.indexOfFirst { it.noteId == node.noteId }.coerceAtLeast(0)
            val countInDepth = siblings.size.coerceAtLeast(1)
            val frac = (idxInDepth + 1f) / (countInDepth + 1f)
            val depthFrac = node.depth.toFloat() / maxDepth.toFloat()

            val pos = when (style) {
                IdeaTreeVisualStyle.SKILL_TREE_RPG -> {
                    val x = 0.12f + frac * 0.76f
                    val y = 0.84f - depthFrac * 0.66f
                    x to y
                }
                IdeaTreeVisualStyle.ORGANIC_TREE -> {
                    val spread = 0.14f + depthFrac * 0.34f
                    val x = (0.5f + (frac - 0.5f) * (spread * 2f)).coerceIn(0.10f, 0.90f)
                    val y = (0.85f - depthFrac * 0.64f).coerceIn(0.12f, 0.88f)
                    x to y
                }
                IdeaTreeVisualStyle.PIE_SUNBURST -> {
                    if (node.depth == 0) 0.5f to 0.5f else {
                        val angle = (2.0 * PI * idxInDepth / countInDepth) - PI / 2.0
                        val r = (0.16f + depthFrac * 0.24f).coerceAtMost(0.40f)
                        (0.5f + cos(angle).toFloat() * r) to (0.5f + sin(angle).toFloat() * r)
                    }
                }
                IdeaTreeVisualStyle.INVERTED_PYRAMID -> {
                    val x = 0.12f + frac * 0.76f
                    val y = 0.16f + depthFrac * 0.66f
                    x to y
                }
                IdeaTreeVisualStyle.SPHERE_3D -> {
                    if (node.depth == 0) 0.5f to 0.5f else {
                        val phi = globalIdx * 2.3999632f
                        val r = 0.14f + (globalIdx.toFloat() / nodes.size.coerceAtLeast(1)) * 0.28f
                        (0.5f + cos(phi) * r) to (0.5f + sin(phi) * r * 0.72f)
                    }
                }
            }
            out[node.noteId] = pos.first.coerceIn(0.06f, 0.94f) to pos.second.coerceIn(0.06f, 0.94f)
        }
        return out
    }
}

@Composable
fun IdeaForestStudio(
    controller: DesktopVaultController,
) {
    val c = VaelithDesktopTheme.colors
    val summaries by controller.repo.activeSummaries.collectAsState()
    val gamification by controller.repo.gamification.collectAsState()
    val uiScope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    var allNotes by remember { mutableStateOf<List<NoteItem>>(emptyList()) }
    LaunchedEffect(summaries) {
        allNotes = controller.repo.getAllActiveNotesOnce(unlockSecrets = false)
    }

    val trees = remember(allNotes, gamification.completedTreeIds) {
        IdeaTreeGrowthEngine.evaluateAllTrees(allNotes, gamification.completedTreeIds.toSet())
    }
    var selectedTreeId by remember { mutableStateOf<String?>(null) }
    val activeTree = trees.firstOrNull { it.treeId == selectedTreeId } ?: trees.firstOrNull()
    var selectedNodeId by remember(activeTree?.treeId) { mutableStateOf(activeTree?.rootNoteId) }
    var dragOffsets by remember(activeTree?.treeId) { mutableStateOf<Map<String, Pair<Float, Float>>>(emptyMap()) }
    var draggingId by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VaelithGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = c.primary)
                    Column {
                        Text("غابة الأفكار (شجرة المهارات RPG و4 أشكال)", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                        Text("${trees.size} شجرة نشطة · اسحب أي عقدة لإعادة تموضعها بحرية على السطح الرسومي", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                VaelithPrimaryButton(
                    text = "زراعة شجرة جديدة",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        uiScope.launch {
                            val newTreeId = "tree_${UUID.randomUUID().toString().take(8)}"
                            val root = NoteItem(
                                id = UUID.randomUUID().toString(),
                                title = "شجرة فكرة جديدة ${trees.size + 1}",
                                content = "اكتب نواة الفكرة هنا لتبدأ الشجرة بالنمو وتتفّرع إلى أغصان عميقة.",
                                treeId = newTreeId,
                                treeVisualStyle = IdeaTreeVisualStyle.SKILL_TREE_RPG.name,
                            )
                            controller.repo.upsertNote(root)
                            selectedTreeId = newTreeId
                            selectedNodeId = root.id
                        }
                    },
                )
            }
        }

        if (trees.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(trees, key = { it.treeId }) { tree ->
                    val selected = tree.treeId == activeTree?.treeId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) c.primary.copy(alpha = 0.22f) else c.surface,
                        border = BorderStroke(1.dp, if (selected) c.primary else c.border),
                        modifier = Modifier.clickable { selectedTreeId = tree.treeId },
                    ) {
                        Text(tree.rootTitle, style = MaterialTheme.typography.labelLarge, color = if (selected) c.foreground else c.muted, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }
        }

        if (activeTree == null) {
            VaelithGlassCard(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("ازرع أول شجرة فكرة لتبدأ بناء غابتك التفاعلية", color = c.muted)
                }
            }
        } else {
            val basePositions = remember(activeTree, activeTree.visualStyle) {
                IdeaForestLayoutEngine.computeNodePositions(activeTree, activeTree.visualStyle)
            }
            val effectivePositions = remember(basePositions, dragOffsets) { basePositions + dragOffsets }

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                // Main Skia GPU Canvas
                VaelithGlassCard(modifier = Modifier.weight(1.7f).fillMaxHeight(), contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IdeaTreeVisualStyle.entries.forEach { style ->
                                val isCurrent = activeTree.visualStyle == style
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCurrent) c.primary.copy(alpha = 0.22f) else c.surface,
                                    border = BorderStroke(1.dp, if (isCurrent) c.primary else c.border),
                                    modifier = Modifier.clickable {
                                        uiScope.launch {
                                            val root = controller.repo.getNoteById(activeTree.rootNoteId) ?: return@launch
                                            controller.repo.upsertNote(root.copy(treeVisualStyle = style.name))
                                        }
                                    },
                                ) {
                                    Text(style.labelAr, style = MaterialTheme.typography.labelSmall, color = if (isCurrent) c.foreground else c.muted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.clickable {
                                dragOffsets = emptyMap()
                                uiScope.launch {
                                    activeTree.nodes.forEach { bn ->
                                        val note = controller.repo.getNoteById(bn.noteId) ?: return@forEach
                                        if (note.treeNodePosX != null || note.treeNodePosY != null) {
                                            controller.repo.upsertNote(note.copy(treeNodePosX = null, treeNodePosY = null))
                                        }
                                    }
                                }
                            },
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = c.muted, modifier = Modifier.size(14.dp))
                                Text("توزيع تلقائي", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(activeTree.treeId, effectivePositions) {
                                    detectTapGestures { tap ->
                                        val hit = effectivePositions.entries.minByOrNull { (_, p) ->
                                            hypot((p.first * size.width - tap.x).toDouble(), (p.second * size.height - tap.y).toDouble())
                                        }
                                        if (hit != null) {
                                            val dist = hypot((hit.value.first * size.width - tap.x).toDouble(), (hit.value.second * size.height - tap.y).toDouble())
                                            if (dist <= 44.0) selectedNodeId = hit.key
                                        }
                                    }
                                }
                                .pointerInput(activeTree.treeId, effectivePositions) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val hit = effectivePositions.entries.minByOrNull { (_, p) ->
                                                hypot((p.first * size.width - start.x).toDouble(), (p.second * size.height - start.y).toDouble())
                                            }
                                            if (hit != null && hypot((hit.value.first * size.width - start.x).toDouble(), (hit.value.second * size.height - start.y).toDouble()) <= 44.0) {
                                                draggingId = hit.key
                                                selectedNodeId = hit.key
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            val id = draggingId ?: return@detectDragGestures
                                            change.consume()
                                            val cur = effectivePositions[id] ?: return@detectDragGestures
                                            val nx = (cur.first + dragAmount.x / size.width.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                            val ny = (cur.second + dragAmount.y / size.height.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                            dragOffsets = dragOffsets + (id to (nx to ny))
                                        },
                                        onDragEnd = {
                                            val id = draggingId ?: return@detectDragGestures
                                            draggingId = null
                                            val finalPos = dragOffsets[id] ?: return@detectDragGestures
                                            uiScope.launch {
                                                val note = controller.repo.getNoteById(id) ?: return@launch
                                                controller.repo.upsertNote(note.copy(treeNodePosX = finalPos.first, treeNodePosY = finalPos.second))
                                            }
                                        },
                                    )
                                },
                        ) {
                            // Draw curved branches between parent and child
                            activeTree.nodes.forEach { node ->
                                val parentId = node.parentNoteId ?: return@forEach
                                val p1 = effectivePositions[parentId] ?: return@forEach
                                val p2 = effectivePositions[node.noteId] ?: return@forEach
                                val start = Offset(p1.first * size.width, p1.second * size.height)
                                val end = Offset(p2.first * size.width, p2.second * size.height)
                                val ctrl = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f - 28f)
                                val path = Path().apply {
                                    moveTo(start.x, start.y)
                                    quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
                                }
                                drawPath(path = path, color = c.primary.copy(alpha = 0.55f), style = Stroke(width = 3f))
                            }
                            // Draw glowing RPG / botanical nodes + Arabic labels
                            activeTree.nodes.forEach { node ->
                                val pos = effectivePositions[node.noteId] ?: return@forEach
                                val center = Offset(pos.first * size.width, pos.second * size.height)
                                val isRoot = node.parentNoteId == null
                                val isSelected = node.noteId == selectedNodeId
                                val radius = if (isRoot) 30f else 22f
                                val fill = when {
                                    isRoot -> c.primary
                                    node.substantiveWords >= 45 -> c.success
                                    else -> c.surfaceElevated
                                }
                                if (isSelected) {
                                    drawCircle(color = c.primary.copy(alpha = 0.25f), radius = radius + 12f, center = center)
                                }
                                drawCircle(color = fill, radius = radius, center = center)
                                drawCircle(color = if (isSelected) Color.White else c.border, radius = radius, center = center, style = Stroke(width = if (isSelected) 3f else 1.5f))
                                val measured = textMeasurer.measure(
                                    text = node.displayTitle.take(18),
                                    style = TextStyle(color = c.foreground, fontSize = 11.sp),
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(center.x - measured.size.width / 2f, center.y + radius + 6f),
                                )
                            }
                        }
                    }
                }

                // Side Details & Actions Panel
                VaelithGlassCard(modifier = Modifier.weight(0.9f).fillMaxHeight(), contentPadding = PaddingValues(16.dp)) {
                    Text(activeTree.rootTitle, style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    Text("${activeTree.stage.labelAr} · ${activeTree.totalSubstantiveWords} / ${activeTree.wordGoal} كلمة", style = MaterialTheme.typography.bodySmall, color = c.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { activeTree.overallProgress }, modifier = Modifier.fillMaxWidth().height(6.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(activeTree.nextMilestoneHintAr, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Spacer(modifier = Modifier.height(12.dp))
                    val targetNode = activeTree.nodes.firstOrNull { it.noteId == selectedNodeId } ?: activeTree.nodes.firstOrNull()
                    if (targetNode != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VaelithPrimaryButton(
                                text = "فتح الملاحظة",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = { uiScope.launch { controller.openNote(targetNode.noteId) } },
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.surface,
                                border = BorderStroke(1.dp, c.border),
                                modifier = Modifier.clickable {
                                    uiScope.launch {
                                        val branch = NoteItem(
                                            id = UUID.randomUUID().toString(),
                                            title = "غصن جديد من ${targetNode.displayTitle.take(16)}",
                                            content = "",
                                            treeId = activeTree.treeId,
                                            parentNoteId = targetNode.noteId,
                                        )
                                        controller.repo.upsertNote(branch)
                                        selectedNodeId = branch.id
                                    }
                                },
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                    Text("إضافة غصن", style = MaterialTheme.typography.labelLarge, color = c.foreground)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.clickable {
                                val img = WindowsFileDialogs.pickOpenFile(title = "اختر صورة للعقدة", allowedExtensions = listOf("png", "jpg", "jpeg", "webp"))
                                if (img != null) {
                                    uiScope.launch {
                                        val saved = controller.repo.saveAttachmentFromFile(img, AttachmentType.IMAGE)
                                        val note = controller.repo.getNoteById(targetNode.noteId) ?: return@launch
                                        controller.repo.upsertNote(note.copy(treeNodeImageUri = saved.uri))
                                        controller.postStatusMessage("تم تعيين صورة العقدة بنجاح")
                                    }
                                }
                            },
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = c.secondary, modifier = Modifier.size(16.dp))
                                Text("تعيين صورة للعقدة", style = MaterialTheme.typography.labelMedium, color = c.foreground)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                        items(activeTree.nodes, key = { it.noteId }) { bn ->
                            val isSel = bn.noteId == selectedNodeId
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) c.primary.copy(alpha = 0.16f) else c.surfaceElevated,
                                border = BorderStroke(1.dp, if (isSel) c.primary else c.border),
                                modifier = Modifier.fillMaxWidth().clickable { selectedNodeId = bn.noteId },
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(bn.displayTitle, style = MaterialTheme.typography.bodySmall, color = c.foreground)
                                    Text("${bn.substantiveWords} ك", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
