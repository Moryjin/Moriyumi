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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.core.data.GraphEdge
import com.moryjin.moriyumi.core.data.GraphEdgeKind
import com.moryjin.moriyumi.core.data.GraphFilter
import com.moryjin.moriyumi.core.data.GraphNode
import com.moryjin.moriyumi.core.data.GraphPhysicsSolver
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.data.PhysicsNodeState
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.vaelith.desktop.state.DesktopVaultController
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithIconPill
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

data class CappedKnowledgeGraph(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
    val totalNoteCount: Int,
    val wasCapped: Boolean,
)

data class SettledPhysicsResult(
    val positions: List<PhysicsNodeState>,
    val stepsRun: Int,
    val finalEnergy: Float,
)

object KnowledgeGraphEngine {
    const val DEFAULT_MAX_NODES = 250

    fun buildCappedGraph(
        notes: List<NoteItem>,
        filter: GraphFilter = GraphFilter.ALL,
        maxNodes: Int = DEFAULT_MAX_NODES,
    ): CappedKnowledgeGraph {
        val visible = notes.filter { !it.isTrashed && !it.isSecretLocked }
        val ranked = visible.sortedWith(
            compareByDescending<NoteItem> { it.isPinned }
                .thenByDescending { it.updatedAtMs },
        )
        val wasCapped = ranked.size > maxNodes
        val slice = if (wasCapped) ranked.take(maxNodes) else ranked
        val raw = MoriyumiKnowledgeEngine.buildGraph(slice, filter)
        val finalNodes = if (raw.nodes.size > maxNodes) raw.nodes.take(maxNodes) else raw.nodes
        val keptIds = finalNodes.mapTo(HashSet()) { it.noteId }
        val finalEdges = raw.edges.filter { it.fromId in keptIds && it.toId in keptIds }
        return CappedKnowledgeGraph(
            nodes = finalNodes,
            edges = finalEdges,
            totalNoteCount = visible.size,
            wasCapped = wasCapped || raw.nodes.size > maxNodes,
        )
    }

    fun runPhysicsUntilSettled(
        nodes: List<GraphNode>,
        edges: List<GraphEdge>,
        maxSteps: Int = 220,
        settleThreshold: Float = 0.25f,
    ): SettledPhysicsResult {
        val states = GraphPhysicsSolver.createInitialLayout(nodes)
        var energy = Float.MAX_VALUE
        var steps = 0
        while (steps < maxSteps && energy > settleThreshold) {
            energy = GraphPhysicsSolver.step(states, edges)
            steps += 1
        }
        return SettledPhysicsResult(positions = states, stepsRun = steps, finalEnergy = energy)
    }
}

@Composable
fun KnowledgeGraphStudio(
    controller: DesktopVaultController,
) {
    val c = VaelithDesktopTheme.colors
    val summaries by controller.repo.activeSummaries.collectAsState()
    val uiScope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    var filter by remember { mutableStateOf(GraphFilter.ALL) }
    var graphData by remember { mutableStateOf<CappedKnowledgeGraph?>(null) }
    var settledNodes by remember { mutableStateOf<List<PhysicsNodeState>>(emptyList()) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableStateOf(1f) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(summaries, filter) {
        val computed = withContext(Dispatchers.Default) {
            val all = controller.repo.getAllActiveNotesOnce(unlockSecrets = false)
            val capped = KnowledgeGraphEngine.buildCappedGraph(all, filter)
            val settled = KnowledgeGraphEngine.runPhysicsUntilSettled(capped.nodes, capped.edges)
            capped to settled.positions
        }
        graphData = computed.first
        settledNodes = computed.second
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VaelithGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = c.primary)
                    Column {
                        Text("الشبكة المعرفية التفاعلية (Knowledge Graph)", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                        val info = graphData?.let {
                            val capNote = if (it.wasCapped) " (سقف الأداء 250 عقدة)" else ""
                            "${it.nodes.size} عقدة · ${it.edges.size} رابط$capNote"
                        } ?: "جاري حساب الفيزياء..."
                        Text(info, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GraphFilter.entries.forEach { gf ->
                        val active = gf == filter
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) c.primary.copy(alpha = 0.22f) else c.surface,
                            border = BorderStroke(1.dp, if (active) c.primary else c.border),
                            modifier = Modifier.clickable { filter = gf },
                        ) {
                            Text(gf.labelAr, style = MaterialTheme.typography.labelMedium, color = if (active) c.foreground else c.muted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                    VaelithIconPill(icon = Icons.Rounded.ZoomIn, contentDescription = "تكبير", onClick = { zoom = (zoom * 1.2f).coerceAtMost(3f) })
                    VaelithIconPill(icon = Icons.Rounded.ZoomOut, contentDescription = "تصغير", onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.35f) })
                }
            }
        }

        VaelithGlassCard(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
            val g = graphData
            if (g == null || settledNodes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("اربط ملاحظاتك عبر [[روابط معرفية]] أو #وسوم لترى شبكتك تنبض بالحياة", color = c.muted)
                }
            } else {
                val nodeById = remember(g.nodes) { g.nodes.associateBy { it.noteId } }
                val posById = remember(settledNodes) { settledNodes.associateBy { it.id } }

                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    panOffset += dragAmount
                                }
                            }
                            .pointerInput(settledNodes, panOffset, zoom) {
                                detectTapGestures { tap ->
                                    val cx = size.width / 2f + panOffset.x
                                    val cy = size.height / 2f + panOffset.y
                                    val hit = settledNodes.minByOrNull { n ->
                                        hypot((cx + n.x * zoom - tap.x).toDouble(), (cy + n.y * zoom - tap.y).toDouble())
                                    }
                                    if (hit != null) {
                                        val dist = hypot((cx + hit.x * zoom - tap.x).toDouble(), (cy + hit.y * zoom - tap.y).toDouble())
                                        if (dist <= (hit.radius * zoom + 16f)) {
                                            selectedNodeId = hit.id
                                        }
                                    }
                                }
                            },
                    ) {
                        val cx = size.width / 2f + panOffset.x
                        val cy = size.height / 2f + panOffset.y

                        g.edges.forEach { edge ->
                            val a = posById[edge.fromId] ?: return@forEach
                            val b = posById[edge.toId] ?: return@forEach
                            val color = if (edge.kind == GraphEdgeKind.WIKILINK) c.primary.copy(alpha = 0.5f) else c.secondary.copy(alpha = 0.22f)
                            drawLine(
                                color = color,
                                start = Offset(cx + a.x * zoom, cy + a.y * zoom),
                                end = Offset(cx + b.x * zoom, cy + b.y * zoom),
                                strokeWidth = if (edge.kind == GraphEdgeKind.WIKILINK) 2f else 1.2f,
                            )
                        }

                        settledNodes.forEach { st ->
                            val meta = nodeById[st.id] ?: return@forEach
                            val center = Offset(cx + st.x * zoom, cy + st.y * zoom)
                            val r = (st.radius * zoom).coerceIn(6f, 40f)
                            val isSelected = st.id == selectedNodeId
                            if (isSelected) {
                                drawCircle(color = c.primary.copy(alpha = 0.25f), radius = r + 10f, center = center)
                            }
                            drawCircle(
                                color = if (meta.isPinned) Color(0xFFF5C469) else c.primary,
                                radius = r,
                                center = center,
                            )
                            drawCircle(color = c.border, radius = r, center = center, style = Stroke(width = 1.5f))
                            if (zoom >= 0.75f || isSelected || meta.connectionCount >= 2) {
                                val layout = textMeasurer.measure(
                                    text = meta.title.take(18),
                                    style = TextStyle(color = c.foreground, fontSize = 11.sp),
                                )
                                drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y + r + 4f))
                            }
                        }
                    }

                    // Floating Selected Node Card
                    val selMeta = selectedNodeId?.let { nodeById[it] }
                    if (selMeta != null) {
                        VaelithGlassCard(
                            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp).width(300.dp),
                            containerColor = c.surfaceElevated,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Text(selMeta.title, style = MaterialTheme.typography.titleSmall, color = c.foreground)
                            Text("${selMeta.connectionCount} رابط · ${selMeta.wordCount} كلمة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            Spacer(modifier = Modifier.height(10.dp))
                            VaelithPrimaryButton(
                                text = "فتح الملاحظة في تبويب",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = { uiScope.launch { controller.openNote(selMeta.noteId) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
