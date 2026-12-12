package com.moryjin.moriyumi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.core.model.IdeaTreeBranchNode
import com.moryjin.moriyumi.core.model.IdeaTreeStage
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.IdeaTreeVisualStyle
import com.moryjin.moriyumi.core.ui.theme.LocalReduceMotion
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computed screen layout for a tree node across Organic Tree, Pie/Sunburst,
 * Inverted Pyramid, and 3D Sphere renderers.
 */
data class RenderedTreeNodeHit(
    val node: IdeaTreeBranchNode,
    val center: Offset,
    val radius: Float,
    val accentColor: Color,
    val depthZ: Float = 1f,
)

private val TREE_NODE_PALETTE: List<Color> = listOf(
    Color(0xFF7BE3FF),
    Color(0xFFF5C469),
    Color(0xFF66E6B0),
    Color(0xFFA882FF),
    Color(0xFFFF8EA1),
    Color(0xFF60A5FA),
    Color(0xFF34D399),
    Color(0xFFFBBF24),
)

/**
 * Exact mathematical point on a cubic Bézier curve so every branch attaches
 * seamlessly to the curved living trunk (fixes v5.x detached-branch visual bug!).
 */
private fun cubicBezierPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    val x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x
    val y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    return Offset(x, y)
}

/**
 * Safely decodes downsampled square thumbnails off the main thread for tree node image medallions.
 */
@Composable
fun rememberTreeNodeBitmaps(nodes: List<IdeaTreeBranchNode>): Map<String, ImageBitmap> {
    val context = LocalContext.current
    val cache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val uris = remember(nodes) { nodes.mapNotNull { n -> n.imageUri?.takeIf { it.isNotBlank() }?.let { n.noteId to it } } }

    LaunchedEffect(uris) {
        uris.forEach { (noteId, uriStr) ->
            val key = "$noteId|$uriStr"
            if (key !in cache) {
                val bmp = withContext(Dispatchers.IO) { decodeThumbnailSafe(context, uriStr, 168) }
                if (bmp != null) {
                    cache[key] = bmp.asImageBitmap()
                }
            }
        }
    }
    return cache
}

private fun decodeThumbnailSafe(context: Context, uriStr: String, targetPx: Int): Bitmap? = runCatching {
    val uri = Uri.parse(uriStr)
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    val rawW = opts.outWidth
    val rawH = opts.outHeight
    if (rawW <= 0 || rawH <= 0) return null
    var sample = 1
    while ((rawW / sample) > targetPx * 2 && (rawH / sample) > targetPx * 2) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) } ?: return null
    val side = min(raw.width, raw.height)
    val x0 = (raw.width - side) / 2
    val y0 = (raw.height - side) / 2
    val cropped = Bitmap.createBitmap(raw, x0, y0, side, side)
    if (cropped != raw) raw.recycle()
    Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true).also {
        if (it != cropped) cropped.recycle()
    }
}.getOrNull()

/**
 * Interactive Multi-Shape Idea Tree Studio Canvas (v6.0 «ريماي»):
 * - Supports 4 selectable visual modes: Organic Tree, Pie/Sunburst, Inverted Pyramid, 3D Sphere
 * - Supports Pinch-to-Zoom & Pan, Tap-to-Select, and Drag-to-Place custom coordinates
 * - Renders node photo medallions with glowing Mori Glass rings
 */
@Composable
fun InteractiveIdeaTreeCanvas(
    tree: IdeaTreeStatus,
    selectedNodeId: String?,
    isPlacementDragMode: Boolean,
    onSelectNode: (String) -> Unit,
    onDragCommitPosition: (noteId: String, normX: Float, normY: Float) -> Unit,
    modifier: Modifier = Modifier,
    allowSingleFingerPan: Boolean = false,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val bitmaps = rememberTreeNodeBitmaps(tree.nodes)

    val animGrowthState = animateFloatAsState(
        targetValue = tree.overallProgress.coerceAtLeast(0.16f),
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 200f),
        label = "v6TreeGrowth",
    )
    val swayState = if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "v6TreeAmbient")
        infinite.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
            label = "sway",
        )
    }
    val shimmerState = if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "v6TreeShimmer")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(5400, easing = LinearEasing), RepeatMode.Restart),
            label = "shimmer",
        )
    }

    var zoom by remember(tree.treeId, tree.visualStyle) { mutableFloatStateOf(1f) }
    var panOffset by remember(tree.treeId, tree.visualStyle) { mutableStateOf(Offset.Zero) }
    var sphereYaw by remember(tree.treeId) { mutableFloatStateOf(0.45f) }
    var spherePitch by remember(tree.treeId) { mutableFloatStateOf(-0.20f) }

    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragPreviewPos by remember { mutableStateOf<Offset?>(null) }
    // EXTRA-03: Non-state refs updated inside draw scope so drawing NEVER triggers Compose recomposition or pointerInput restarts!
    val latestHitsRef = remember { AtomicReference<List<RenderedTreeNodeHit>>(emptyList()) }
    val canvasSizeRef = remember { AtomicReference(Size.Zero) }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    val backdropBrush = remember(tree.visualStyle, c.isDark) {
        when (tree.visualStyle) {
            IdeaTreeVisualStyle.SKILL_TREE_RPG -> Brush.radialGradient(
                listOf(Color(0xFF121C3A), Color(0xFF070E20), Color(0xFF030610)),
            )
            IdeaTreeVisualStyle.ORGANIC_TREE -> Brush.verticalGradient(
                listOf(Color(0xFF071124), Color(0xFF0E1D38), Color(0xFF122C2F)),
            )
            IdeaTreeVisualStyle.PIE_SUNBURST -> Brush.radialGradient(
                listOf(Color(0xFF14223E), Color(0xFF0A1122), Color(0xFF060A14)),
            )
            IdeaTreeVisualStyle.INVERTED_PYRAMID -> Brush.verticalGradient(
                listOf(Color(0xFF151934), Color(0xFF0D1429), Color(0xFF070C18)),
            )
            IdeaTreeVisualStyle.SPHERE_3D -> Brush.radialGradient(
                listOf(Color(0xFF0F203D), Color(0xFF070E1F), Color(0xFF040710)),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(backdropBrush)
            .pointerInput(tree.treeId, tree.visualStyle, isPlacementDragMode) {
                detectTapGestures { tap ->
                    val hit = latestHitsRef.get()
                        .sortedByDescending { it.depthZ }
                        .firstOrNull { hypot(tap.x - it.center.x, tap.y - it.center.y) <= (it.radius + 20f) }
                    if (hit != null) {
                        onSelectNode(hit.node.noteId)
                    }
                }
            }
            .pointerInput(tree.treeId, tree.visualStyle, isPlacementDragMode, allowSingleFingerPan) {
                if (isPlacementDragMode && tree.visualStyle != IdeaTreeVisualStyle.SPHERE_3D) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val hit = latestHitsRef.get().firstOrNull {
                                hypot(start.x - it.center.x, start.y - it.center.y) <= (it.radius + 28f)
                            }
                            if (hit != null) {
                                draggingNodeId = hit.node.noteId
                                dragPreviewPos = hit.center
                                onSelectNode(hit.node.noteId)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (draggingNodeId != null) {
                                change.consume()
                                val sz = canvasSizeRef.get()
                                val prev = dragPreviewPos ?: change.position
                                dragPreviewPos = Offset(
                                    (prev.x + dragAmount.x).coerceIn(28f, (sz.width - 28f).coerceAtLeast(28f)),
                                    (prev.y + dragAmount.y).coerceIn(28f, (sz.height - 28f).coerceAtLeast(28f)),
                                )
                            }
                        },
                        onDragEnd = {
                            val id = draggingNodeId
                            val pos = dragPreviewPos
                            val sz = canvasSizeRef.get()
                            if (id != null && pos != null && sz.width > 1f && sz.height > 1f) {
                                val nx = ((pos.x - panOffset.x - sz.width / 2f) / zoom + sz.width / 2f) / sz.width
                                val ny = ((pos.y - panOffset.y - sz.height / 2f) / zoom + sz.height / 2f) / sz.height
                                onDragCommitPosition(id, nx.coerceIn(0.06f, 0.94f), ny.coerceIn(0.08f, 0.92f))
                            }
                            draggingNodeId = null
                            dragPreviewPos = null
                        },
                        onDragCancel = {
                            draggingNodeId = null
                            dragPreviewPos = null
                        },
                    )
                } else if (allowSingleFingerPan && tree.visualStyle == IdeaTreeVisualStyle.SPHERE_3D) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        sphereYaw += pan.x * 0.0085f
                        spherePitch = (spherePitch + pan.y * 0.0065f).coerceIn(-1.25f, 1.25f)
                        zoom = (zoom * gestureZoom).coerceIn(0.75f, 2.2f)
                    }
                } else if (allowSingleFingerPan) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.72f, 2.5f)
                        zoom = nextZoom
                        val sz = canvasSizeRef.get()
                        val maxPanX = sz.width * 0.45f * nextZoom
                        val maxPanY = sz.height * 0.45f * nextZoom
                        panOffset = Offset(
                            (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                        )
                    }
                } else {
                    // H8: Inside scrolling LazyColumn, 1-finger vertical drags MUST pass through to parent scroll!
                    // Only 2-finger pinch/pan gestures manipulate the inline canvas so the page NEVER gets stuck.
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val gestureZoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (gestureZoom != 1f || pan != Offset.Zero) {
                                    if (tree.visualStyle == IdeaTreeVisualStyle.SPHERE_3D) {
                                        sphereYaw += pan.x * 0.0085f
                                        spherePitch = (spherePitch + pan.y * 0.0065f).coerceIn(-1.25f, 1.25f)
                                        zoom = (zoom * gestureZoom).coerceIn(0.75f, 2.2f)
                                    } else {
                                        val nextZoom = (zoom * gestureZoom).coerceIn(0.72f, 2.5f)
                                        zoom = nextZoom
                                        val sz = canvasSizeRef.get()
                                        val maxPanX = sz.width * 0.45f * nextZoom
                                        val maxPanY = sz.height * 0.45f * nextZoom
                                        panOffset = Offset(
                                            (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                        )
                                    }
                                    event.changes.forEach { if (it.pressed) it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            canvasSizeRef.set(size)
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val animGrowth = animGrowthState.value
            val shimmer = shimmerState.value
            val effectiveSway = if (reduceMotion) 0f else swayState.value

            fun toScreen(raw: Offset): Offset = Offset(
                cx + (raw.x - cx) * zoom + panOffset.x,
                cy + (raw.y - cy) * zoom + panOffset.y,
            )

            // Subtle ambient stars / glass specks
            for (s in 0 until 22) {
                val sx = ((s * 97 + 31) % 100) / 100f * w
                val sy = ((s * 61 + 17) % 100) / 100f * h * 0.78f
                val alpha = 0.14f + 0.18f * ((sin(shimmer + s * 0.7f) + 1f) * 0.5f)
                drawCircle(Color.White.copy(alpha = alpha), radius = 1.4f + (s % 2), center = Offset(sx, sy))
            }

            val computedHits = when (tree.visualStyle) {
                IdeaTreeVisualStyle.SKILL_TREE_RPG -> drawRpgSkillTreeConstellation(
                    tree = tree,
                    shimmer = shimmer,
                    reduceMotion = reduceMotion,
                    selectedNodeId = selectedNodeId,
                    draggingNodeId = draggingNodeId,
                    dragPreviewPos = dragPreviewPos,
                    bitmaps = bitmaps,
                    labelPaint = labelPaint,
                    toScreen = ::toScreen,
                    zoom = zoom,
                )
                IdeaTreeVisualStyle.ORGANIC_TREE -> drawOrganicTree(
                    tree = tree,
                    animGrowth = animGrowth,
                    sway = effectiveSway,
                    shimmer = shimmer,
                    selectedNodeId = selectedNodeId,
                    draggingNodeId = draggingNodeId,
                    dragPreviewPos = dragPreviewPos,
                    bitmaps = bitmaps,
                    labelPaint = labelPaint,
                    toScreen = ::toScreen,
                    zoom = zoom,
                )
                IdeaTreeVisualStyle.PIE_SUNBURST -> drawPieSunburstTree(
                    tree = tree,
                    selectedNodeId = selectedNodeId,
                    draggingNodeId = draggingNodeId,
                    dragPreviewPos = dragPreviewPos,
                    bitmaps = bitmaps,
                    labelPaint = labelPaint,
                    toScreen = ::toScreen,
                    zoom = zoom,
                )
                IdeaTreeVisualStyle.INVERTED_PYRAMID -> drawInvertedPyramidTree(
                    tree = tree,
                    selectedNodeId = selectedNodeId,
                    draggingNodeId = draggingNodeId,
                    dragPreviewPos = dragPreviewPos,
                    bitmaps = bitmaps,
                    labelPaint = labelPaint,
                    toScreen = ::toScreen,
                    zoom = zoom,
                )
                IdeaTreeVisualStyle.SPHERE_3D -> drawSphere3DTree(
                    tree = tree,
                    yaw = sphereYaw,
                    pitch = spherePitch,
                    zoom = zoom,
                    selectedNodeId = selectedNodeId,
                    bitmaps = bitmaps,
                    labelPaint = labelPaint,
                )
            }
            latestHitsRef.set(computedHits)
        }
    }
}

private fun DrawScope.drawRpgSkillTreeConstellation(
    tree: IdeaTreeStatus,
    shimmer: Float,
    reduceMotion: Boolean,
    selectedNodeId: String?,
    draggingNodeId: String?,
    dragPreviewPos: Offset?,
    bitmaps: Map<String, ImageBitmap>,
    labelPaint: Paint,
    toScreen: (Offset) -> Offset,
    zoom: Float,
): List<RenderedTreeNodeHit> {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.54f
    val minDim = min(w, h)

    // Subtle sacred geometry constellation rings
    val ringRadii = listOf(minDim * 0.19f, minDim * 0.34f, minDim * 0.46f)
    ringRadii.forEachIndexed { idx, rr ->
        drawCircle(
            color = Color(0xFF7BE3FF).copy(alpha = 0.08f + idx * 0.02f),
            radius = rr * zoom,
            center = toScreen(Offset(cx, cy)),
            style = Stroke(width = 1.4f),
        )
    }

    val root = tree.nodes.firstOrNull { it.depth == 0 } ?: tree.nodes.firstOrNull() ?: return emptyList()
    val primary = tree.nodes.filter { it.depth == 1 }
    val secondary = tree.nodes.filter { it.depth >= 2 }

    val posById = mutableMapOf<String, Offset>()
    val rootRaw = run {
        val px = root.posX
        val py = root.posY
        if (px != null && py != null) Offset(px * w, py * h) else Offset(cx, cy)
    }
    posById[root.noteId] = if (draggingNodeId == root.noteId && dragPreviewPos != null) dragPreviewPos else toScreen(rootRaw)

    primary.forEachIndexed { idx, node ->
        val px = node.posX
        val py = node.posY
        val raw = if (px != null && py != null) {
            Offset(px * w, py * h)
        } else {
            val angle = (-PI / 2.0) + (idx.toDouble() / primary.size.coerceAtLeast(1)) * (2.0 * PI)
            Offset(
                cx + (cos(angle) * minDim * 0.31f).toFloat(),
                cy + (sin(angle) * minDim * 0.29f).toFloat(),
            )
        }
        posById[node.noteId] = if (draggingNodeId == node.noteId && dragPreviewPos != null) dragPreviewPos else toScreen(raw)
    }

    secondary.forEachIndexed { idx, node ->
        val px = node.posX
        val py = node.posY
        val parentPos = posById[node.parentNoteId] ?: posById[root.noteId] ?: toScreen(Offset(cx, cy))
        val raw = if (px != null && py != null) {
            Offset(px * w, py * h)
        } else {
            val baseAngle = kotlin.math.atan2((parentPos.y - cy).toDouble(), (parentPos.x - cx).toDouble())
            val spread = ((idx % 3) - 1) * 0.42
            val angle = baseAngle + spread
            Offset(
                cx + (cos(angle) * minDim * 0.45f).toFloat(),
                cy + (sin(angle) * minDim * 0.42f).toFloat(),
            )
        }
        posById[node.noteId] = if (draggingNodeId == node.noteId && dragPreviewPos != null) dragPreviewPos else toScreen(raw)
    }

    // 1. Draw 3-State Glowing Energy Conduits with flowing energy sparks
    val pulseT = if (reduceMotion) 0.5f else ((shimmer / (2f * PI.toFloat())) % 1f)
    tree.nodes.filter { it.depth > 0 }.forEach { node ->
        val from = posById[node.parentNoteId] ?: posById[root.noteId] ?: return@forEach
        val to = posById[node.noteId] ?: return@forEach
        val words = node.substantiveWords
        val (conduitColor, strokeW, isMastered) = when {
            words >= 300 -> Triple(Color(0xFFF5C469), 4.6f * zoom, true)
            words >= 50 -> Triple(Color(0xFF7BE3FF), 3.4f * zoom, false)
            else -> Triple(Color(0xFF64748B), 2.0f * zoom, false)
        }
        val midCtrl = Offset((from.x + to.x) * 0.5f, (from.y + to.y) * 0.5f - 18f * zoom)
        val path = Path().apply {
            moveTo(from.x, from.y)
            quadraticTo(midCtrl.x, midCtrl.y, to.x, to.y)
        }
        // Soft outer energy bloom
        if (words >= 50) {
            drawPath(path, color = conduitColor.copy(alpha = 0.25f), style = Stroke(width = strokeW * 2.8f, cap = StrokeCap.Round))
        }
        drawPath(
            path = path,
            color = conduitColor.copy(alpha = if (words >= 50) 0.88f else 0.42f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
        // Animated traveling light spark along active conduits
        if (words >= 50 && !reduceMotion) {
            val u = 1f - pulseT
            val sparkX = u * u * from.x + 2f * u * pulseT * midCtrl.x + pulseT * pulseT * to.x
            val sparkY = u * u * from.y + 2f * u * pulseT * midCtrl.y + pulseT * pulseT * to.y
            drawCircle(Color.White.copy(alpha = 0.92f), radius = if (isMastered) 5.5f else 4f, center = Offset(sparkX, sparkY))
            drawCircle(conduitColor.copy(alpha = 0.5f), radius = if (isMastered) 11f else 8f, center = Offset(sparkX, sparkY))
        }
    }

    // 2. Draw Ornate RPG Skill Node Medallions (Bronze -> Cyan -> Emerald -> Royal Gold)
    val hits = mutableListOf<RenderedTreeNodeHit>()
    tree.nodes.forEachIndexed { idx, node ->
        val center = posById[node.noteId] ?: return@forEachIndexed
        val isRoot = node.depth == 0
        val isSelected = node.noteId == selectedNodeId
        val baseR = (if (isRoot) 34f else if (node.depth == 1) 24f else 19f) * zoom
        val radius = if (isSelected) baseR * 1.14f else baseR

        val rarityColor = when {
            node.substantiveWords >= 300 || (isRoot && tree.stage.stageIndex >= 3) -> Color(0xFFF5C469) // Royal Gold
            node.substantiveWords >= 140 -> Color(0xFF34D399) // Flourishing Emerald
            node.substantiveWords >= 50 -> Color(0xFF7BE3FF) // Sapling Cyan
            else -> Color(0xFFC08457) // Seed Bronze
        }

        // Awakening shockwave ring on selected node
        if (isSelected) {
            val waveScale = if (reduceMotion) 1.45f else 1.35f + 0.35f * ((sin(shimmer * 2f) + 1f) * 0.5f)
            drawCircle(rarityColor.copy(alpha = 0.38f), radius = radius * waveScale, center = center, style = Stroke(width = 2.6f))
        }

        // Soft aura glow
        drawCircle(
            brush = Brush.radialGradient(listOf(rarityColor.copy(alpha = 0.42f), Color.Transparent), center, radius * 1.9f),
            radius = radius * 1.9f,
            center = center,
        )

        // Keystone Diamond Frame for Root Core
        if (isRoot) {
            val d = radius * 1.34f
            val diamond = Path().apply {
                moveTo(center.x, center.y - d)
                lineTo(center.x + d, center.y)
                lineTo(center.x, center.y + d)
                lineTo(center.x - d, center.y)
                close()
            }
            drawPath(diamond, color = Color(0xFF0A1428).copy(alpha = 0.85f))
            drawPath(diamond, color = rarityColor.copy(alpha = 0.85f), style = Stroke(width = 2.8f, join = StrokeJoin.Round))
        }

        // Frosted Dark Medallion Core
        drawCircle(Color(0xFF0B1528), radius = radius, center = center)

        // Optional circular photo medallion inside node
        val imgUri = node.imageUri
        val bmp = if (!imgUri.isNullOrBlank()) bitmaps["${node.noteId}|$imgUri"] else null
        if (bmp != null) {
            val clipCircle = Path().apply {
                addOval(Rect(center.x - radius + 3f, center.y - radius + 3f, center.x + radius - 3f, center.y + radius - 3f))
            }
            clipPath(clipCircle) {
                val side = ((radius - 3f) * 2f).roundToInt().coerceAtLeast(1)
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset((center.x - radius + 3f).roundToInt(), (center.y - radius + 3f).roundToInt()),
                    dstSize = IntSize(side, side),
                )
            }
        } else {
            drawCircle(
                brush = Brush.radialGradient(listOf(rarityColor.copy(alpha = 0.38f), Color(0xFF081020)), center, radius),
                radius = radius - 3f,
                center = center,
            )
        }

        // Double Concentric Metallic-Glass Ring + Word Progress Arc
        drawCircle(rarityColor.copy(alpha = 0.36f), radius = radius, center = center, style = Stroke(width = 3.2f))
        val progressSweep = ((node.substantiveWords.toFloat() / 300f).coerceIn(0.08f, 1f)) * 360f
        drawArc(
            color = rarityColor,
            startAngle = -90f,
            sweepAngle = progressSweep,
            useCenter = false,
            topLeft = Offset(center.x - radius - 4f, center.y - radius - 4f),
            size = Size((radius + 4f) * 2f, (radius + 4f) * 2f),
            style = Stroke(width = 3.4f, cap = StrokeCap.Round),
        )

        // Crisp Arabic Label
        labelPaint.color = if (isSelected) Color(0xFFFEF08A).toArgb() else Color(0xFFF1F5F9).toArgb()
        labelPaint.textSize = (if (isRoot) 28f else 23f) * zoom.coerceIn(0.85f, 1.3f)
        drawContext.canvas.nativeCanvas.drawText(
            node.displayTitle.take(18),
            center.x,
            center.y + radius + 28f * zoom.coerceIn(0.85f, 1.2f),
            labelPaint,
        )

        hits += RenderedTreeNodeHit(node = node, center = center, radius = radius, accentColor = rarityColor)
    }

    // 3. Compact Translucent Constellation Minimap when zoomed in
    if (zoom > 1.15f && hits.isNotEmpty()) {
        val mapW = 112f
        val mapH = 74f
        val mapTopLeft = Offset(16f, 16f)
        drawRoundRect(
            color = Color(0xAA071022),
            topLeft = mapTopLeft,
            size = Size(mapW, mapH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
        )
        drawRoundRect(
            color = Color(0x557BE3FF),
            topLeft = mapTopLeft,
            size = Size(mapW, mapH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
            style = Stroke(width = 1.5f),
        )
        hits.forEach { hit ->
            val mx = mapTopLeft.x + (hit.center.x / w.coerceAtLeast(1f)).coerceIn(0.05f, 0.95f) * mapW
            val my = mapTopLeft.y + (hit.center.y / h.coerceAtLeast(1f)).coerceIn(0.08f, 0.92f) * mapH
            drawCircle(hit.accentColor, radius = if (hit.node.depth == 0) 4f else 2.6f, center = Offset(mx, my))
        }
    }

    return hits
}

private fun DrawScope.drawOrganicTree(
    tree: IdeaTreeStatus,
    animGrowth: Float,
    sway: Float,
    shimmer: Float,
    selectedNodeId: String?,
    draggingNodeId: String?,
    dragPreviewPos: Offset?,
    bitmaps: Map<String, ImageBitmap>,
    labelPaint: Paint,
    toScreen: (Offset) -> Offset,
    zoom: Float,
): List<RenderedTreeNodeHit> {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val groundY = h * 0.87f
    val hits = mutableListOf<RenderedTreeNodeHit>()

    // Glowing soil horizon mound
    val moundCenter = toScreen(Offset(cx, groundY + 14f))
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF285950), Color(0xFF10252C), Color.Transparent),
            center = moundCenter,
            radius = w * 0.48f * zoom,
        ),
        topLeft = Offset(moundCenter.x - w * 0.44f * zoom, moundCenter.y - h * 0.09f * zoom),
        size = Size(w * 0.88f * zoom, h * 0.20f * zoom),
    )

    // Exact cubic Bézier trunk control points (tall, graceful, much larger!)
    val trunkHeight = h * (0.34f + animGrowth * 0.40f)
    val swayPx = sway * 5.5f * animGrowth
    val p0 = Offset(cx, groundY)
    val p1 = Offset(cx - w * 0.025f, groundY - trunkHeight * 0.35f)
    val p2 = Offset(cx + swayPx * 0.6f + w * 0.02f, groundY - trunkHeight * 0.72f)
    val p3 = Offset(cx + swayPx, groundY - trunkHeight)

    val sp0 = toScreen(p0)
    val sp1 = toScreen(p1)
    val sp2 = toScreen(p2)
    val sp3 = toScreen(p3)

    // Subtle glowing roots anchored under ground
    for (r in -2..2) {
        if (r == 0) continue
        val rootEnd = toScreen(Offset(cx + r * w * 0.095f, groundY + h * (0.045f + (2 - kotlin.math.abs(r)) * 0.015f)))
        val rootCtrl = toScreen(Offset(cx + r * w * 0.04f, groundY + h * 0.02f))
        val rootPath = Path().apply {
            moveTo(sp0.x, sp0.y)
            quadraticTo(rootCtrl.x, rootCtrl.y, rootEnd.x, rootEnd.y)
        }
        drawPath(
            rootPath,
            color = Color(0xFF5CD6C0).copy(alpha = 0.26f),
            style = Stroke(width = (3.5f * zoom), cap = StrokeCap.Round),
        )
    }

    // Tapered lush organic trunk (3 layered segments so base is thick & crown tapers naturally!)
    val trunkBaseColor = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFF2B84B) else Color(0xFF9C764C)
    val trunkHighlight = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFFFE599) else Color(0xFFC8A070)
    val steps = 18
    for (i in 0 until steps) {
        val t0 = i / steps.toFloat()
        val t1 = (i + 1) / steps.toFloat()
        val a = cubicBezierPoint(sp0, sp1, sp2, sp3, t0)
        val b = cubicBezierPoint(sp0, sp1, sp2, sp3, t1)
        val width = ((22f - t0 * 14f) * (0.65f + animGrowth * 0.35f) * zoom).coerceAtLeast(3.5f)
        drawLine(
            brush = Brush.linearGradient(listOf(trunkBaseColor, trunkHighlight), start = a, end = b),
            start = a,
            end = b,
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }

    // Build parent -> children map for unlimited multi-tier organic branching!
    val rootNode = tree.nodes.firstOrNull { it.noteId == tree.rootNoteId } ?: tree.nodes.firstOrNull()
    val childrenByParent = tree.nodes.filter { it.noteId != rootNode?.noteId }.groupBy { it.parentNoteId ?: rootNode?.noteId }
    val posByNoteId = mutableMapOf<String, Offset>()

    // Crown ambient foliage halo behind branches
    val crownCenter = sp3
    val canopyRadius = w * (0.24f + animGrowth * 0.16f) * zoom
    val canopyPrimary = when (tree.stage) {
        IdeaTreeStage.BLOOMING_GOLD -> Color(0xFFFFD166)
        IdeaTreeStage.BLOOMING_SILVER -> Color(0xFFF472B6)
        else -> Color(0xFF34D399)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(canopyPrimary.copy(alpha = 0.22f), Color(0xFF5CD6C0).copy(alpha = 0.08f), Color.Transparent),
            center = crownCenter,
            radius = canopyRadius * 1.45f,
        ),
        radius = canopyRadius * 1.45f,
        center = crownCenter,
    )

    // Root node sits gracefully at trunk base (or custom dragged position)
    if (rootNode != null) {
        val rpx = rootNode.posX
        val rpy = rootNode.posY
        val rawRoot = if (rpx != null && rpy != null) {
            Offset(rpx * w, rpy * h)
        } else {
            Offset(cx, groundY - 8f)
        }
        val rootScreen = if (draggingNodeId == rootNode.noteId && dragPreviewPos != null) dragPreviewPos else toScreen(rawRoot)
        posByNoteId[rootNode.noteId] = rootScreen
    }

    // Primary branches (depth 1) anchored EXACTLY onto trunk Bézier curve B(t)!
    val primaries = childrenByParent[rootNode?.noteId].orEmpty()
    val pCount = primaries.size
    primaries.forEachIndexed { idx, branch ->
        val slot = if (branch.slotIndex in 0..3) branch.slotIndex else idx
        val side = when (branch.slotIndex) {
            0 -> -1f // Left
            1 -> 1f  // Right
            2 -> 0f  // Top Crown
            else -> if (idx % 2 == 0) -1f else 1f
        }
        val tierFraction = if (pCount <= 1) 0.72f else (0.38f + (idx.toFloat() / pCount.toFloat()) * 0.56f).coerceIn(0.36f, 0.96f)
        val anchorOnTrunk = cubicBezierPoint(sp0, sp1, sp2, sp3, tierFraction)

        val defaultRaw = if (side == 0f) {
            Offset(cx + swayPx, groundY - trunkHeight - h * 0.13f)
        } else {
            val spreadX = side * w * (0.23f + (idx % 3) * 0.085f)
            val liftY = h * (0.11f + (idx / 2) * 0.045f)
            val baseRaw = cubicBezierPoint(p0, p1, p2, p3, tierFraction)
            Offset((baseRaw.x + spreadX).coerceIn(w * 0.10f, w * 0.90f), (baseRaw.y - liftY).coerceIn(h * 0.12f, groundY - 40f))
        }
        val bpx = branch.posX
        val bpy = branch.posY
        val chosenRaw = if (bpx != null && bpy != null) {
            Offset(bpx * w, bpy * h)
        } else {
            defaultRaw
        }
        val tipScreen = if (draggingNodeId == branch.noteId && dragPreviewPos != null) dragPreviewPos else toScreen(chosenRaw)
        posByNoteId[branch.noteId] = tipScreen

        val accent = TREE_NODE_PALETTE[slot % TREE_NODE_PALETTE.size]
        val ctrl1 = Offset(anchorOnTrunk.x + (tipScreen.x - anchorOnTrunk.x) * 0.35f, anchorOnTrunk.y - 14f * zoom)
        val ctrl2 = Offset(anchorOnTrunk.x + (tipScreen.x - anchorOnTrunk.x) * 0.72f, tipScreen.y + 18f * zoom)
        val branchPath = Path().apply {
            moveTo(anchorOnTrunk.x, anchorOnTrunk.y)
            cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, tipScreen.x, tipScreen.y)
        }
        drawPath(
            branchPath,
            brush = Brush.linearGradient(listOf(trunkBaseColor, accent), start = anchorOnTrunk, end = tipScreen),
            style = Stroke(width = (7.5f * zoom).coerceAtLeast(3f), cap = StrokeCap.Round),
        )

        // Lush foliage cluster around branch tip
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent), center = tipScreen, radius = 38f * zoom),
            radius = 38f * zoom,
            center = tipScreen,
        )

        // Draw Depth 2+ sub-branches recursively from this branch tip!
        drawSubBranchesRecursive(
            parentId = branch.noteId,
            parentPos = tipScreen,
            parentSide = if (side == 0f) 1f else side,
            childrenByParent = childrenByParent,
            posByNoteId = posByNoteId,
            w = w,
            h = h,
            zoom = zoom,
            draggingNodeId = draggingNodeId,
            dragPreviewPos = dragPreviewPos,
            toScreen = toScreen,
            accent = accent,
            depth = 2,
        )
    }

    // If tree has no branches yet, draw 2 delicate sprouting guide shoots attached accurately to trunk!
    if (primaries.isEmpty()) {
        listOf(-1f to 0.65f, 1f to 0.78f).forEach { (dir, t) ->
            val anchor = cubicBezierPoint(sp0, sp1, sp2, sp3, t)
            val tip = Offset(anchor.x + dir * w * 0.16f * zoom, anchor.y - h * 0.08f * zoom)
            val shoot = Path().apply {
                moveTo(anchor.x, anchor.y)
                quadraticTo(anchor.x + dir * 24f * zoom, anchor.y - 6f * zoom, tip.x, tip.y)
            }
            drawPath(shoot, Color(0xFF5CD6C0).copy(alpha = 0.45f), style = Stroke(width = 3.5f * zoom, cap = StrokeCap.Round))
            drawCircle(Color(0xFF5CD6C0).copy(alpha = 0.28f), radius = 14f * zoom, center = tip)
            drawCircle(Color(0xFF5CD6C0), radius = 6.5f * zoom, center = tip)
        }
    }

    // Blooming celebratory fireflies
    if (tree.stage.stageIndex >= 2) {
        val count = if (tree.stage.stageIndex >= 3) 18 else 8
        for (p in 0 until count) {
            val ang = shimmer + p * 0.48f
            val px = crownCenter.x + cos(ang) * (w * 0.34f * zoom * ((p % 4 + 1) / 4f))
            val py = crownCenter.y + 12f + sin(ang * 1.25f) * (h * 0.24f * zoom)
            val col = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFFFE599) else Color(0xFF9CEBFF)
            drawCircle(col.copy(alpha = 0.68f), radius = (2.8f + (p % 3)) * zoom, center = Offset(px, py))
        }
    }

    // Draw all nodes (medallion image OR glowing glass orb + title label)
    tree.nodes.forEachIndexed { idx, node ->
        val center = posByNoteId[node.noteId] ?: return@forEachIndexed
        val isRoot = node.noteId == tree.rootNoteId
        val isSelected = node.noteId == selectedNodeId
        val accent = if (isRoot) {
            if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFFFD166) else Color(0xFF7BE3FF)
        } else {
            TREE_NODE_PALETTE[idx % TREE_NODE_PALETTE.size]
        }
        val radius = ((if (isRoot) 26f else if (node.depth == 1) 21f else 16f) * zoom).coerceIn(13f, 44f)
        drawNodeMedallion(
            node = node,
            center = center,
            radius = radius,
            accent = accent,
            isSelected = isSelected,
            bitmap = node.imageUri?.let { bitmaps["${node.noteId}|$it"] },
            labelPaint = labelPaint,
        )
        hits.add(RenderedTreeNodeHit(node, center, radius, accent, depthZ = if (isSelected) 2f else 1f))
    }
    return hits
}

private fun DrawScope.drawSubBranchesRecursive(
    parentId: String,
    parentPos: Offset,
    parentSide: Float,
    childrenByParent: Map<String?, List<IdeaTreeBranchNode>>,
    posByNoteId: MutableMap<String, Offset>,
    w: Float,
    h: Float,
    zoom: Float,
    draggingNodeId: String?,
    dragPreviewPos: Offset?,
    toScreen: (Offset) -> Offset,
    accent: Color,
    depth: Int,
) {
    if (depth > 4) return
    val kids = childrenByParent[parentId].orEmpty()
    kids.forEachIndexed { idx, child ->
        val angleSpread = (-0.85f + (idx.toFloat() / kids.size.coerceAtLeast(1).toFloat()) * 1.7f)
        val dist = (64f - depth * 6f).coerceAtLeast(38f) * zoom
        val defaultPos = Offset(
            (parentPos.x + (parentSide * 0.45f + sin(angleSpread)) * dist).coerceIn(32f, w - 32f),
            (parentPos.y - (0.75f + cos(angleSpread) * 0.35f) * dist).coerceIn(32f, h - 48f),
        )
        val cpx = child.posX
        val cpy = child.posY
        val childPos = when {
            draggingNodeId == child.noteId && dragPreviewPos != null -> dragPreviewPos
            cpx != null && cpy != null -> toScreen(Offset(cpx * w, cpy * h))
            else -> defaultPos
        }
        posByNoteId[child.noteId] = childPos
        val subPath = Path().apply {
            moveTo(parentPos.x, parentPos.y)
            quadraticTo(
                (parentPos.x + childPos.x) * 0.5f,
                min(parentPos.y, childPos.y) - 10f * zoom,
                childPos.x,
                childPos.y,
            )
        }
        drawPath(
            subPath,
            color = accent.copy(alpha = 0.72f),
            style = Stroke(width = (4.2f - depth * 0.5f).coerceAtLeast(2f) * zoom, cap = StrokeCap.Round),
        )
        drawSubBranchesRecursive(
            parentId = child.noteId,
            parentPos = childPos,
            parentSide = parentSide,
            childrenByParent = childrenByParent,
            posByNoteId = posByNoteId,
            w = w,
            h = h,
            zoom = zoom,
            draggingNodeId = draggingNodeId,
            dragPreviewPos = dragPreviewPos,
            toScreen = toScreen,
            accent = accent,
            depth = depth + 1,
        )
    }
}

private fun DrawScope.drawPieSunburstTree(
    tree: IdeaTreeStatus,
    selectedNodeId: String?,
    draggingNodeId: String?,
    dragPreviewPos: Offset?,
    bitmaps: Map<String, ImageBitmap>,
    labelPaint: Paint,
    toScreen: (Offset) -> Offset,
    zoom: Float,
): List<RenderedTreeNodeHit> {
    val w = size.width
    val h = size.height
    val center = toScreen(Offset(w / 2f, h / 2f))
    val maxR = min(w, h) * 0.41f * zoom
    val hits = mutableListOf<RenderedTreeNodeHit>()

    val root = tree.nodes.firstOrNull { it.noteId == tree.rootNoteId } ?: tree.nodes.firstOrNull()
    val primaries = tree.nodes.filter { it.depth == 1 }
    val subByParent = tree.nodes.filter { it.depth >= 2 }.groupBy { it.parentNoteId }

    // Outer glass radar rings
    drawCircle(Color.White.copy(alpha = 0.08f), radius = maxR * 1.04f, center = center, style = Stroke(width = 1.4f))
    drawCircle(Color.White.copy(alpha = 0.06f), radius = maxR * 0.68f, center = center, style = Stroke(width = 1.2f))

    val innerR = maxR * 0.30f
    val midR = maxR * 0.70f
    val outerR = maxR * 0.98f

    if (primaries.isEmpty()) {
        // Draw clean glowing pie halo when only root exists
        drawArc(
            brush = Brush.sweepGradient(listOf(Color(0xFF7BE3FF), Color(0xFFF5C469), Color(0xFFA882FF), Color(0xFF7BE3FF)), center = center),
            startAngle = -90f,
            sweepAngle = (tree.overallProgress.coerceAtLeast(0.12f) * 360f),
            useCenter = false,
            topLeft = Offset(center.x - midR, center.y - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = 24f * zoom, cap = StrokeCap.Round),
        )
    } else {
        val totalWeight = primaries.sumOf { it.substantiveWords.coerceAtLeast(25) }.toFloat().coerceAtLeast(1f)
        var startDeg = -90f
        primaries.forEachIndexed { idx, branch ->
            val weight = branch.substantiveWords.coerceAtLeast(25).toFloat()
            val sweep = (weight / totalWeight) * 360f
            val accent = TREE_NODE_PALETTE[idx % TREE_NODE_PALETTE.size]
            val selected = branch.noteId == selectedNodeId
            val wedgeGap = if (primaries.size > 1) 2.6f else 0f
            val arcR = (innerR + midR) * 0.5f
            val strokeW = (midR - innerR) * (if (selected) 0.98f else 0.88f)

            drawArc(
                color = accent.copy(alpha = if (selected) 0.50f else 0.28f),
                startAngle = startDeg + wedgeGap / 2f,
                sweepAngle = (sweep - wedgeGap).coerceAtLeast(4f),
                useCenter = false,
                topLeft = Offset(center.x - arcR, center.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Specular outer rim of slice
            drawArc(
                color = accent.copy(alpha = if (selected) 0.95f else 0.65f),
                startAngle = startDeg + wedgeGap / 2f,
                sweepAngle = (sweep - wedgeGap).coerceAtLeast(4f),
                useCenter = false,
                topLeft = Offset(center.x - midR, center.y - midR),
                size = Size(midR * 2f, midR * 2f),
                style = Stroke(width = if (selected) 3.4f else 2f),
            )

            val midRad = Math.toRadians((startDeg + sweep / 2f).toDouble()).toFloat()
            val defaultNodePos = Offset(center.x + cos(midRad) * arcR, center.y + sin(midRad) * arcR)
            val bpx = branch.posX
            val bpy = branch.posY
            val nodePos = when {
                draggingNodeId == branch.noteId && dragPreviewPos != null -> dragPreviewPos
                bpx != null && bpy != null -> toScreen(Offset(bpx * w, bpy * h))
                else -> defaultNodePos
            }
            val nodeR = (19f * zoom).coerceIn(14f, 34f)
            drawNodeMedallion(
                node = branch,
                center = nodePos,
                radius = nodeR,
                accent = accent,
                isSelected = selected,
                bitmap = branch.imageUri?.let { bitmaps["${branch.noteId}|$it"] },
                labelPaint = labelPaint,
            )
            hits.add(RenderedTreeNodeHit(branch, nodePos, nodeR, accent))

            // Outer sunburst ring for sub-branches belonging to this primary slice
            val subs = subByParent[branch.noteId].orEmpty()
            if (subs.isNotEmpty()) {
                val subSweep = (sweep - wedgeGap).coerceAtLeast(8f) / subs.size
                subs.forEachIndexed { sIdx, sub ->
                    val subStart = startDeg + wedgeGap / 2f + sIdx * subSweep
                    val subR = (midR + outerR) * 0.5f
                    drawArc(
                        color = accent.copy(alpha = if (sub.noteId == selectedNodeId) 0.45f else 0.20f),
                        startAngle = subStart + 1f,
                        sweepAngle = (subSweep - 2f).coerceAtLeast(4f),
                        useCenter = false,
                        topLeft = Offset(center.x - subR, center.y - subR),
                        size = Size(subR * 2f, subR * 2f),
                        style = Stroke(width = (outerR - midR) * 0.82f),
                    )
                    val sRad = Math.toRadians((subStart + subSweep / 2f).toDouble()).toFloat()
                    val spx = sub.posX
                    val spy = sub.posY
                    val sPos = when {
                        draggingNodeId == sub.noteId && dragPreviewPos != null -> dragPreviewPos
                        spx != null && spy != null -> toScreen(Offset(spx * w, spy * h))
                        else -> Offset(center.x + cos(sRad) * subR, center.y + sin(sRad) * subR)
                    }
                    val sr = (14f * zoom).coerceIn(11f, 26f)
                    drawNodeMedallion(
                        node = sub,
                        center = sPos,
                        radius = sr,
                        accent = accent,
                        isSelected = sub.noteId == selectedNodeId,
                        bitmap = sub.imageUri?.let { bitmaps["${sub.noteId}|$it"] },
                        labelPaint = labelPaint,
                    )
                    hits.add(RenderedTreeNodeHit(sub, sPos, sr, accent))
                }
            }

            startDeg += sweep
        }
    }

    // Center Root Medallion
    if (root != null) {
        val rPos = if (draggingNodeId == root.noteId && dragPreviewPos != null) dragPreviewPos else center
        val rootR = (innerR * 0.78f).coerceIn(24f, 48f)
        drawNodeMedallion(
            node = root,
            center = rPos,
            radius = rootR,
            accent = Color(0xFFF5C469),
            isSelected = root.noteId == selectedNodeId,
            bitmap = root.imageUri?.let { bitmaps["${root.noteId}|$it"] },
            labelPaint = labelPaint,
        )
        hits.add(RenderedTreeNodeHit(root, rPos, rootR, Color(0xFFF5C469), depthZ = 2f))
    }

    return hits
}

private fun DrawScope.drawInvertedPyramidTree(
    tree: IdeaTreeStatus,
    selectedNodeId: String?,
    draggingNodeId: String?,
    dragPreviewPos: Offset?,
    bitmaps: Map<String, ImageBitmap>,
    labelPaint: Paint,
    toScreen: (Offset) -> Offset,
    zoom: Float,
): List<RenderedTreeNodeHit> {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val hits = mutableListOf<RenderedTreeNodeHit>()

    val topY = h * 0.10f
    val bottomY = h * 0.88f
    val topHalfW = w * 0.43f

    // Draw inverted luminous glass pyramid outer silhouette (wide top -> sharp core apex bottom)
    val pTopL = toScreen(Offset(cx - topHalfW, topY))
    val pTopR = toScreen(Offset(cx + topHalfW, topY))
    val pApex = toScreen(Offset(cx, bottomY))
    val pyramidPath = Path().apply {
        moveTo(pTopL.x, pTopL.y)
        lineTo(pTopR.x, pTopR.y)
        lineTo(pApex.x, pApex.y)
        close()
    }
    drawPath(
        pyramidPath,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF7BE3FF).copy(alpha = 0.16f), Color(0xFFA882FF).copy(alpha = 0.12f), Color(0xFFF5C469).copy(alpha = 0.24f)),
            startY = pTopL.y,
            endY = pApex.y,
        ),
    )
    drawPath(
        pyramidPath,
        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.48f), Color(0xFF7BE3FF).copy(alpha = 0.55f), Color(0xFFF5C469))),
        style = Stroke(width = 2.4f, join = StrokeJoin.Round),
    )

    // Group nodes by depth tier: Depth 0 at bottom apex, Depth 1 in middle tier, Depth 2+ in wide top tier!
    val maxDepth = (tree.nodes.maxOfOrNull { it.depth } ?: 0).coerceAtLeast(2)
    val tiers = (0..maxDepth).map { d -> tree.nodes.filter { it.depth == d } }

    // Draw horizontal translucent glass tier dividers
    for (tierIdx in 1..maxDepth) {
        val f = tierIdx.toFloat() / (maxDepth + 1).toFloat()
        val y = bottomY - (bottomY - topY) * f
        val halfW = topHalfW * f
        val a = toScreen(Offset(cx - halfW, y))
        val b = toScreen(Offset(cx + halfW, y))
        drawLine(Color.White.copy(alpha = 0.20f), start = a, end = b, strokeWidth = 1.4f)
    }

    val posById = mutableMapOf<String, Offset>()
    tiers.forEachIndexed { depth, layerNodes ->
        if (layerNodes.isEmpty()) return@forEachIndexed
        val f = ((depth + 0.55f) / (maxDepth + 1f)).coerceIn(0.14f, 0.90f)
        val yRaw = bottomY - (bottomY - topY) * f
        val halfSpan = (topHalfW * f * 0.78f).coerceAtLeast(24f)
        layerNodes.forEachIndexed { idx, node ->
            val xRaw = if (layerNodes.size == 1) {
                cx
            } else {
                val frac = idx.toFloat() / (layerNodes.size - 1).toFloat()
                (cx - halfSpan) + frac * (halfSpan * 2f)
            }
            val npx = node.posX
            val npy = node.posY
            val pos = when {
                draggingNodeId == node.noteId && dragPreviewPos != null -> dragPreviewPos
                npx != null && npy != null -> toScreen(Offset(npx * w, npy * h))
                else -> toScreen(Offset(xRaw, yRaw))
            }
            posById[node.noteId] = pos
        }
    }

    // Connecting luminous energy beams between child and parent
    tree.nodes.forEach { node ->
        val pId = node.parentNoteId ?: return@forEach
        val a = posById[node.noteId] ?: return@forEach
        val b = posById[pId] ?: return@forEach
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFF7BE3FF).copy(alpha = 0.55f), Color(0xFFF5C469).copy(alpha = 0.55f)), start = a, end = b),
            start = a,
            end = b,
            strokeWidth = (2.4f * zoom).coerceAtLeast(1.5f),
        )
    }

    // Draw nodes
    tree.nodes.forEachIndexed { idx, node ->
        val pos = posById[node.noteId] ?: return@forEachIndexed
        val isRoot = node.noteId == tree.rootNoteId
        val accent = if (isRoot) Color(0xFFF5C469) else TREE_NODE_PALETTE[idx % TREE_NODE_PALETTE.size]
        val radius = ((if (isRoot) 24f else 19f) * zoom).coerceIn(13f, 38f)
        drawNodeMedallion(
            node = node,
            center = pos,
            radius = radius,
            accent = accent,
            isSelected = node.noteId == selectedNodeId,
            bitmap = node.imageUri?.let { bitmaps["${node.noteId}|$it"] },
            labelPaint = labelPaint,
        )
        hits.add(RenderedTreeNodeHit(node, pos, radius, accent, depthZ = if (isRoot) 2f else 1f))
    }

    return hits
}

private fun DrawScope.drawSphere3DTree(
    tree: IdeaTreeStatus,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    selectedNodeId: String?,
    bitmaps: Map<String, ImageBitmap>,
    labelPaint: Paint,
): List<RenderedTreeNodeHit> {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val sphereR = min(w, h) * 0.37f * zoom
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val cosP = cos(pitch)
    val sinP = sin(pitch)

    // Atmospheric holographic sphere glow & shell
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF7BE3FF).copy(alpha = 0.24f), Color(0xFF1A3566).copy(alpha = 0.36f), Color.Transparent),
            center = Offset(cx - sphereR * 0.22f, cy - sphereR * 0.24f),
            radius = sphereR * 1.25f,
        ),
        radius = sphereR * 1.18f,
        center = Offset(cx, cy),
    )
    drawCircle(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.48f), Color(0xFF7BE3FF).copy(alpha = 0.42f), Color(0xFFA882FF).copy(alpha = 0.22f)),
            start = Offset(cx - sphereR, cy - sphereR),
            end = Offset(cx + sphereR, cy + sphereR),
        ),
        radius = sphereR,
        center = Offset(cx, cy),
        style = Stroke(width = 2.2f),
    )

    // Wireframe parallels & meridians
    for (latDeg in listOf(-45, 0, 45)) {
        val lat = Math.toRadians(latDeg.toDouble()).toFloat()
        val ringPath = Path()
        var started = false
        for (step in 0..36) {
            val lon = (step / 36f) * (2f * PI.toFloat())
            val x = cos(lat) * cos(lon)
            val y = sin(lat)
            val z = cos(lat) * sin(lon)
            val rx = x * cosY + z * sinY
            val rz = -x * sinY + z * cosY
            val ry = y * cosP - rz * sinP
            val px = cx + rx * sphereR
            val py = cy + ry * sphereR
            if (!started) { ringPath.moveTo(px, py); started = true } else ringPath.lineTo(px, py)
        }
        drawPath(ringPath, Color(0xFF7BE3FF).copy(alpha = 0.14f), style = Stroke(width = 1.1f))
    }

    // Project nodes onto Fibonacci sphere
    val n = tree.nodes.size.coerceAtLeast(1)
    val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
    val projected = tree.nodes.mapIndexed { idx, node ->
        val y0 = if (idx == 0) 0f else (1f - ((idx + 0.5f) / n.toFloat()) * 2f).coerceIn(-0.82f, 0.82f)
        val rLat = sqrt((1f - y0 * y0).coerceAtLeast(0f))
        val theta = if (idx == 0) 0f else idx * goldenAngle
        val x0 = cos(theta) * rLat
        val z0 = if (idx == 0) 1f else sin(theta) * rLat

        val rx = x0 * cosY + z0 * sinY
        val rz1 = -x0 * sinY + z0 * cosY
        val ry = y0 * cosP - rz1 * sinP
        val rz = y0 * sinP + rz1 * cosP

        val scale = (0.68f + (rz + 1f) * 0.24f).coerceIn(0.58f, 1.18f)
        val sx = cx + rx * sphereR
        val sy = cy + ry * sphereR
        val accent = if (node.noteId == tree.rootNoteId) Color(0xFFF5C469) else TREE_NODE_PALETTE[idx % TREE_NODE_PALETTE.size]
        val rad = ((if (node.noteId == tree.rootNoteId) 23f else 17f) * scale * zoom).coerceIn(10f, 36f)
        RenderedTreeNodeHit(node, Offset(sx, sy), rad, accent, depthZ = rz)
    }

    val byId = projected.associateBy { it.node.noteId }
    // Parent-child arcs
    projected.forEach { hit ->
        val pId = hit.node.parentNoteId ?: return@forEach
        val parent = byId[pId] ?: return@forEach
        val mid = Offset((hit.center.x + parent.center.x) * 0.5f, (hit.center.y + parent.center.y) * 0.5f - 18f)
        val arc = Path().apply {
            moveTo(parent.center.x, parent.center.y)
            quadraticTo(mid.x, mid.y, hit.center.x, hit.center.y)
        }
        val alpha = ((hit.depthZ + parent.depthZ + 2f) * 0.22f).coerceIn(0.14f, 0.72f)
        drawPath(arc, hit.accentColor.copy(alpha = alpha), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }

    // Painter's algorithm depth sort (back to front!)
    val sorted = projected.sortedBy { it.depthZ }
    sorted.forEach { hit ->
        val isFront = hit.depthZ >= -0.15f
        drawNodeMedallion(
            node = hit.node,
            center = hit.center,
            radius = hit.radius,
            accent = hit.accentColor.copy(alpha = if (isFront) 1f else 0.45f),
            isSelected = hit.node.noteId == selectedNodeId,
            bitmap = if (isFront) hit.node.imageUri?.let { bitmaps["${hit.node.noteId}|$it"] } else null,
            labelPaint = labelPaint,
            showLabel = isFront,
        )
    }
    return sorted
}

private fun DrawScope.drawNodeMedallion(
    node: IdeaTreeBranchNode,
    center: Offset,
    radius: Float,
    accent: Color,
    isSelected: Boolean,
    bitmap: ImageBitmap?,
    labelPaint: Paint,
    showLabel: Boolean = true,
) {
    // Selection or glow aura
    drawCircle(
        color = accent.copy(alpha = if (isSelected) 0.42f else 0.22f),
        radius = radius * (if (isSelected) 1.72f else 1.42f),
        center = center,
    )

    if (bitmap != null) {
        val clipCircle = Path().apply { addOval(Rect(center = center, radius = radius)) }
        clipPath(clipCircle) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()),
                dstSize = IntSize((radius * 2f).roundToInt(), (radius * 2f).roundToInt()),
            )
        }
        // Specular liquid glass ring over photo
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.85f), accent),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius),
            ),
            radius = radius,
            center = center,
            style = Stroke(width = if (isSelected) 3.6f else 2.4f),
        )
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.48f), accent, accent.copy(alpha = 0.72f)),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.25f,
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.55f),
            radius = radius,
            center = center,
            style = Stroke(width = if (isSelected) 3.2f else 1.6f),
        )
    }

    if (showLabel) {
        val label = node.displayTitle.take(15)
        labelPaint.textSize = (radius * 0.58f).coerceIn(22f, 34f)
        labelPaint.color = Color(0xFFF5F8FF).toArgb()
        labelPaint.setShadowLayer(6f, 0f, 2f, Color(0xCC040814).toArgb())
        drawContext.canvas.nativeCanvas.drawText(
            label,
            center.x,
            center.y + radius + labelPaint.textSize * 0.98f,
            labelPaint,
        )
    }
}
