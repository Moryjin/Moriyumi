package com.moryjin.moriyumi.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.GraphEdgeKind
import com.moryjin.moriyumi.core.data.GraphFilter
import com.moryjin.moriyumi.core.data.GraphPhysicsSolver
import com.moryjin.moriyumi.core.data.KnowledgeGraphData
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.PhysicsNodeState
import com.moryjin.moriyumi.core.ui.components.AtelierAmbientOrbBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierEmptyState
import com.moryjin.moriyumi.core.ui.components.AtelierSearchBar
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.components.MoriyumiMotion
import com.moryjin.moriyumi.core.ui.theme.LocalReduceMotion
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import kotlin.math.hypot

/**
 * Full-Screen Live Force-Directed Knowledge Graph ("شبكة المعرفة") inspired by Obsidian Graph View.
 * Supports 60/120fps spring physics, grabbing & dragging nodes with organic elastic neighbor pull,
 * pinch-to-zoom, pan, glowing signal pulses along connected edges, filters, and search highlight.
 */
@Composable
fun KnowledgeGraphScreen(
    vm: MoriyumiViewModel,
    onOpenDrawer: () -> Unit,
    onOpenQuickSwitcher: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    val notes by vm.activeNotes.collectAsState()
    var filter by remember { mutableStateOf(GraphFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var resetCounter by remember { mutableIntStateOf(0) }

    val graphData = remember(notes, filter) {
        MoriyumiKnowledgeEngine.buildGraph(notes, filter = filter)
    }
    val selectedNote = remember(notes, selectedNodeId) {
        notes.firstOrNull { it.id == selectedNodeId }
    }
    val selectedNodeMeta = remember(graphData, selectedNodeId) {
        graphData.nodes.firstOrNull { it.noteId == selectedNodeId }
    }

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        AtelierAmbientOrbBackdrop()
        AtelierDotBackdrop(dotColor = c.primary.copy(alpha = 0.08f))

        Column(modifier = Modifier.fillMaxSize()) {
            AtelierTopBar(
                title = "شبكة المعرفة",
                subtitle = "${graphData.nodes.size} عقدة · ${graphData.edges.size} رابط معرفي · اسحب أي عقدة!",
                leading = {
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
                },
                actions = {
                    IconButton(onClick = { resetCounter += 1 }) {
                        Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "توسيط الشبكة", tint = c.primary)
                    }
                    IconButton(onClick = onOpenQuickSwitcher) {
                        Icon(Icons.Rounded.Search, contentDescription = "انتقال سريع", tint = c.foreground)
                    }
                },
            )

            // Filter Pills & Highlight Search
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AtelierSearchBar(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "أضئ عقدة في الشبكة بالاسم...",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GraphFilter.entries) { f ->
                        val active = f == filter
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.primary else c.surface,
                            border = BorderStroke(1.dp, if (active) c.primary else c.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { filter = f },
                        ) {
                            Text(
                                text = f.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) c.onPrimary else c.foreground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (graphData.nodes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    AtelierEmptyState(
                        title = "لا توجد عقد في هذا العرض",
                        subtitle = "اربط ملاحظاتك باستخدام [[اسم الملاحظة]] أو الوسوم #وسم لتنمو شبكتك المعرفية هنا.",
                    )
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    InteractivePhysicsGraphCanvas(
                        graphData = graphData,
                        selectedNodeId = selectedNodeId,
                        highlightQuery = searchQuery.trim(),
                        resetTrigger = resetCounter,
                        onSelectNode = { selectedNodeId = it },
                        onDoubleTapNode = { onOpenNote(it) },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Floating Node Inspector Sheet
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectedNote != null && selectedNodeMeta != null,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        enter = slideInVertically(MoriyumiMotion.snappySpring()) { it / 2 } + fadeIn(tween(180)),
                        exit = slideOutVertically(tween(150)) { it / 2 } + fadeOut(tween(140)),
                    ) {
                        val note = selectedNote ?: return@AnimatedVisibility
                        val meta = selectedNodeMeta ?: return@AnimatedVisibility
                        val backlinksCount = remember(notes, note.id) {
                            MoriyumiKnowledgeEngine.findBacklinks(note, notes).size
                        }
                        val outgoingCount = remember(note.content) {
                            MoriyumiKnowledgeEngine.extractWikiLinks(note.content).size
                        }
                        AtelierCard(
                            containerColor = c.surface.copy(alpha = 0.96f),
                            borderColor = c.primary.copy(alpha = 0.55f),
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title.ifBlank { "بدون عنوان" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AtelierChip(label = "${meta.connectionCount} اتصال")
                                        AtelierChip(
                                            label = "$outgoingCount صادر · $backlinksCount خلفي",
                                            containerColor = c.secondarySoft,
                                            contentColor = c.secondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onOpenNote(note.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("فتح")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Interactive Force-Directed Physics Canvas (used in Global Graph & Local Mini-Graph).
 */
@Composable
fun InteractivePhysicsGraphCanvas(
    graphData: KnowledgeGraphData,
    selectedNodeId: String?,
    highlightQuery: String = "",
    resetTrigger: Int = 0,
    onSelectNode: (String?) -> Unit,
    onDoubleTapNode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current

    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var draggedNodeId by remember { mutableStateOf<String?>(null) }
    var frameTick by remember { mutableIntStateOf(0) }

    val physicsNodes = remember { mutableListOf<PhysicsNodeState>() }

    LaunchedEffect(graphData.nodes) {
        val existingMap = physicsNodes.associateBy { it.id }
        val nextLayout = GraphPhysicsSolver.createInitialLayout(graphData.nodes, existingMap)
        physicsNodes.clear()
        physicsNodes.addAll(nextLayout)
        // Warm-up physics settles graph quickly on first appearance
        repeat(if (reduceMotion) 60 else 28) {
            GraphPhysicsSolver.step(physicsNodes, graphData.edges)
        }
        frameTick++
    }

    LaunchedEffect(resetTrigger) {
        if (resetTrigger > 0) {
            panOffset = Offset.Zero
            zoom = 1f
        }
    }

    // Continuous 60/120fps physics solver while nodes are moving or being dragged
    LaunchedEffect(graphData, draggedNodeId, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var idleFrames = 0
        while (true) {
            withFrameNanos { }
            val energy = GraphPhysicsSolver.step(
                nodes = physicsNodes,
                edges = graphData.edges,
                draggedNodeId = draggedNodeId,
            )
            frameTick++
            if (draggedNodeId == null && energy < 0.06f) {
                idleFrames++
                if (idleFrames > 35) break
            } else {
                idleFrames = 0
            }
        }
    }

    // Luminous traveling pulse along connected edges
    val pulsePhase = if (reduceMotion) {
        0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "graphPulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "edgeSignal",
        )
        v
    }

    val nodeMetaById = remember(graphData.nodes) { graphData.nodes.associateBy { it.noteId } }
    val connectedToSelected = remember(graphData.edges, selectedNodeId) {
        if (selectedNodeId == null) {
            emptySet()
        } else {
            buildSet {
                add(selectedNodeId)
                graphData.edges.forEach { e ->
                    if (e.fromId == selectedNodeId) add(e.toId)
                    if (e.toId == selectedNodeId) add(e.fromId)
                }
            }
        }
    }

    var canvasCenter by remember { mutableStateOf(Offset.Zero) }

    val labelPaint = remember(c.foreground) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = c.foreground.toArgb()
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(graphData, zoom, panOffset) {
                detectTapGestures(
                    onTap = { tap ->
                        val worldX = (tap.x - canvasCenter.x - panOffset.x) / zoom
                        val worldY = (tap.y - canvasCenter.y - panOffset.y) / zoom
                        val hit = physicsNodes.minByOrNull { hypot((it.x - worldX).toDouble(), (it.y - worldY).toDouble()) }
                        if (hit != null && hypot((hit.x - worldX).toDouble(), (hit.y - worldY).toDouble()) <= hit.radius + 26f) {
                            onSelectNode(hit.id)
                        } else {
                            onSelectNode(null)
                        }
                    },
                    onDoubleTap = { tap ->
                        val worldX = (tap.x - canvasCenter.x - panOffset.x) / zoom
                        val worldY = (tap.y - canvasCenter.y - panOffset.y) / zoom
                        val hit = physicsNodes.minByOrNull { hypot((it.x - worldX).toDouble(), (it.y - worldY).toDouble()) }
                        if (hit != null && hypot((hit.x - worldX).toDouble(), (hit.y - worldY).toDouble()) <= hit.radius + 26f) {
                            onDoubleTapNode(hit.id)
                        }
                    },
                )
            }
            .pointerInput(graphData) {
                detectDragGestures(
                    onDragStart = { start ->
                        val worldX = (start.x - canvasCenter.x - panOffset.x) / zoom
                        val worldY = (start.y - canvasCenter.y - panOffset.y) / zoom
                        val hit = physicsNodes.minByOrNull { hypot((it.x - worldX).toDouble(), (it.y - worldY).toDouble()) }
                        if (hit != null && hypot((hit.x - worldX).toDouble(), (hit.y - worldY).toDouble()) <= hit.radius + 30f) {
                            draggedNodeId = hit.id
                            onSelectNode(hit.id)
                        } else {
                            draggedNodeId = null
                        }
                    },
                    onDragEnd = { draggedNodeId = null },
                    onDragCancel = { draggedNodeId = null },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dId = draggedNodeId
                        if (dId != null) {
                            val node = physicsNodes.firstOrNull { it.id == dId }
                            if (node != null) {
                                node.x += dragAmount.x / zoom
                                node.y += dragAmount.y / zoom
                                frameTick++
                            }
                        } else {
                            panOffset += dragAmount
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    if (draggedNodeId == null) {
                        zoom = (zoom * zoomChange).coerceIn(0.42f, 2.8f)
                        panOffset += pan
                    }
                }
            },
    ) {
        // Trigger redraw when physics steps
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        canvasCenter = Offset(size.width / 2f, size.height / 2f)
        val posMap = HashMap<String, Offset>(physicsNodes.size * 2)
        physicsNodes.forEach { n ->
            posMap[n.id] = Offset(
                x = canvasCenter.x + panOffset.x + n.x * zoom,
                y = canvasCenter.y + panOffset.y + n.y * zoom,
            )
        }

        // 1. Draw Edges (WikiLinks vs Shared Tags) + Animated Signal Pulses
        graphData.edges.forEach { edge ->
            val p1 = posMap[edge.fromId] ?: return@forEach
            val p2 = posMap[edge.toId] ?: return@forEach
            val isHighlighted = selectedNodeId != null && (edge.fromId == selectedNodeId || edge.toId == selectedNodeId)
            val dimmed = selectedNodeId != null && !isHighlighted
            val baseColor = if (edge.kind == GraphEdgeKind.WIKILINK) c.primary else c.secondary
            val alpha = when {
                isHighlighted -> 0.88f
                dimmed -> 0.14f
                edge.kind == GraphEdgeKind.WIKILINK -> 0.45f
                else -> 0.28f
            }
            drawLine(
                color = baseColor.copy(alpha = alpha),
                start = p1,
                end = p2,
                strokeWidth = (if (isHighlighted) 3.2f else if (edge.kind == GraphEdgeKind.WIKILINK) 2f else 1.4f) * zoom.coerceIn(0.75f, 1.4f),
                pathEffect = if (edge.kind == GraphEdgeKind.SHARED_TAG) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
            )
            // Luminous animated photon sliding along active links
            if (isHighlighted && !reduceMotion) {
                val px = p1.x + (p2.x - p1.x) * pulsePhase
                val py = p1.y + (p2.y - p1.y) * pulsePhase
                drawCircle(
                    color = baseColor,
                    radius = 4.6f * zoom.coerceIn(0.8f, 1.3f),
                    center = Offset(px, py),
                )
            }
        }

        // 2. Draw Nodes + Glow Halos + Selection Pulse + Crisp Arabic Labels
        physicsNodes.forEach { n ->
            val pos = posMap[n.id] ?: return@forEach
            val meta = nodeMetaById[n.id] ?: return@forEach
            val isSelected = n.id == selectedNodeId
            val isMatch = highlightQuery.isNotBlank() && meta.title.contains(highlightQuery, ignoreCase = true)
            val isNeighbor = n.id in connectedToSelected
            val dimmed = (selectedNodeId != null && !isNeighbor) || (highlightQuery.isNotBlank() && !isMatch)

            val nodeColor = when {
                isMatch -> c.success
                isSelected -> c.primary
                meta.isDaily -> c.secondary
                meta.isPinned -> c.primary
                meta.connectionCount > 0 -> c.primary.copy(alpha = 0.86f)
                else -> c.muted
            }.copy(alpha = if (dimmed) 0.28f else 1f)

            val scaledRadius = n.radius * zoom.coerceIn(0.65f, 1.65f)

            // Ambient radial halo on selected, matched, or hub nodes
            if (isSelected || isMatch || meta.connectionCount >= 2) {
                val haloFactor = if (isSelected && !reduceMotion) 2.2f + pulsePhase * 0.8f else 2.1f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(nodeColor.copy(alpha = if (isSelected) 0.42f else 0.22f), Color.Transparent),
                        center = pos,
                        radius = scaledRadius * haloFactor,
                    ),
                    radius = scaledRadius * haloFactor,
                    center = pos,
                )
            }

            // Core glowing orb
            drawCircle(
                color = nodeColor,
                radius = scaledRadius,
                center = pos,
            )

            // Inner specular ring for depth
            drawCircle(
                color = Color.White.copy(alpha = if (dimmed) 0.1f else 0.35f),
                radius = scaledRadius * 0.38f,
                center = Offset(pos.x - scaledRadius * 0.22f, pos.y - scaledRadius * 0.22f),
            )

            // Title label below node
            if (!dimmed || zoom > 1.15f) {
                labelPaint.textSize = (24f * zoom.coerceIn(0.75f, 1.2f))
                labelPaint.alpha = if (dimmed) 90 else 235
                val shortLabel = if (meta.title.length > 18) meta.title.take(17) + "…" else meta.title
                drawContext.canvas.nativeCanvas.drawText(
                    shortLabel,
                    pos.x,
                    pos.y + scaledRadius + (24f * zoom.coerceIn(0.8f, 1.15f)),
                    labelPaint,
                )
            }
        }
    }
}
