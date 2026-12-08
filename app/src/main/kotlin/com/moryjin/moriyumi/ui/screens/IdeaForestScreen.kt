package com.moryjin.moriyumi.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.IdeaTreeGrowthEngine
import com.moryjin.moriyumi.core.model.IdeaTreeStage
import com.moryjin.moriyumi.core.model.IdeaTreeStatus
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Moriyumi v5.0 — Seed-to-Bloom Idea Forest Screen:
 * Watch a single seed idea sprout into a sapling, pause until you branch it into sub-ideas,
 * evolve into a living tree, and unlock Silver (500w) & Golden Mythic (1,000w) Tree Rewards!
 */
@Composable
fun IdeaForestScreen(
    vm: MoriyumiViewModel,
    onOpenNote: (String) -> Unit,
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
    var selectedTreeId by remember(trees) { mutableStateOf(trees.firstOrNull()?.treeId) }
    val activeTree = trees.firstOrNull { it.treeId == selectedTreeId } ?: trees.firstOrNull()

    var showPlantDialog by remember { mutableStateOf(false) }
    var seedTitleInput by remember { mutableStateOf("") }
    var seedGoalInput by remember { mutableIntStateOf(500) }
    var branchParentNote by remember { mutableStateOf<NoteItem?>(null) }
    var branchTitleInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(c.background)) {
        AtelierTopBar(
            title = "غابة الأفكار",
            subtitle = "بذرة ← شتلة ← شجرة (500–1000 كلمة)",
            onBack = onBack,
            actions = {
                Button(
                    onClick = { showPlantDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("بذرة جديدة", style = MaterialTheme.typography.labelLarge)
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
                        Surface(shape = CircleShape, color = c.surfaceTint, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Park, contentDescription = null, tint = c.primary, modifier = Modifier.size(34.dp))
                            }
                        }
                        Text("ازرع أول بذرة فكرة الآن 🌱", style = MaterialTheme.typography.headlineSmall, color = c.foreground, textAlign = TextAlign.Center)
                        Text(
                            "اكتب فكرة أساسية واحدة لتنبت شتلة، ثم فرّع منها أفكاراً فرعية لتنمو شجرة كاملة منسّقة (500 إلى 1,000+ كلمة) وتستلم مكافأة الإزهار والملصق الأسطوري!",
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
                            Text("زراعة أول بذرة فكرة")
                        }
                    }
                }
            }
        } else {
            // Tree selector strip when multiple trees exist
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(trees, key = { it.treeId }) { tree ->
                    val active = tree.treeId == activeTree?.treeId
                    Surface(
                        onClick = { selectedTreeId = tree.treeId },
                        shape = RoundedCornerShape(50),
                        color = if (active) c.primary else c.surface,
                        border = BorderStroke(1.dp, if (active) c.primary else c.border),
                    ) {
                        Text(
                            text = "${tree.stage.badgeAr} · ${tree.rootTitle.take(20)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) c.onPrimary else c.foreground,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            if (activeTree != null) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideTablet = maxWidth >= 760.dp
                    if (isWideTablet) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(modifier = Modifier.weight(1.05f).fillMaxHeight()) {
                                TreeHeroCanvasCard(
                                    tree = activeTree,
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
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 84.dp),
                            ) {
                                item {
                                    TreeGrowthGuidanceCard(
                                        tree = activeTree,
                                        onOpenRoot = { onOpenNote(activeTree.rootNoteId) },
                                        onAddRootBranch = {
                                            branchParentNote = notes.firstOrNull { it.id == activeTree.rootNoteId }
                                        },
                                    )
                                }
                                items(activeTree.nodes, key = { it.noteId }) { node ->
                                    val fullNote = notes.firstOrNull { it.id == node.noteId }
                                    TreeBranchNodeCard(
                                        node = node,
                                        onOpen = { onOpenNote(node.noteId) },
                                        onBranchFromHere = { if (fullNote != null) branchParentNote = fullNote },
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                TreeHeroCanvasCard(
                                    tree = activeTree,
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
                                    },
                                )
                            }
                            item {
                                Text("جذور وأغصان الشجرة (${activeTree.nodes.size})", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                            }
                            items(activeTree.nodes, key = { it.noteId }) { node ->
                                val fullNote = notes.firstOrNull { it.id == node.noteId }
                                TreeBranchNodeCard(
                                    node = node,
                                    onOpen = { onOpenNote(node.noteId) },
                                    onBranchFromHere = { if (fullNote != null) branchParentNote = fullNote },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPlantDialog) {
        AlertDialog(
            onDismissRequest = { showPlantDialog = false },
            containerColor = c.surface,
            title = { Text("زراعة بذرة فكرة جديدة 🌱", color = c.foreground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = seedTitleInput,
                        onValueChange = { seedTitleInput = it },
                        label = { Text("عنوان البذرة الأساسية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("هدف كلمات الشجرة الكاملة للمكافأة:", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(500 to "500 فضّي", 750 to "750 متقدم", 1000 to "1,000 ذهبي").forEach { (goal, lbl) ->
                            val active = seedGoalInput == goal
                            Surface(
                                onClick = { seedGoalInput = goal },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) c.primary else c.surfaceElevated,
                                border = BorderStroke(1.dp, if (active) c.primary else c.border),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) c.onPrimary else c.foreground,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = seedTitleInput.trim().ifBlank { "بذرة فكرة جديدة" }
                        val goal = seedGoalInput
                        showPlantDialog = false
                        seedTitleInput = ""
                        scope.launch {
                            val newId = vm.plantSeedIdea(title, goal)
                            selectedTreeId = newId
                            onOpenNote(newId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                ) {
                    Text("ازرع وابدأ الكتابة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlantDialog = false }) { Text("إلغاء", color = c.muted) }
            },
        )
    }

    branchParentNote?.let { parent ->
        AlertDialog(
            onDismissRequest = { branchParentNote = null },
            containerColor = c.surface,
            title = { Text("تفريع غصن فكرة جديد 🌿", color = c.foreground) },
            text = {
                OutlinedTextField(
                    value = branchTitleInput,
                    onValueChange = { branchTitleInput = it },
                    label = { Text("عنوان الفكرة الفرعية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bTitle = branchTitleInput.trim().ifBlank { "غصن متفرّع" }
                        branchParentNote = null
                        branchTitleInput = ""
                        scope.launch {
                            val id = vm.growBranchNote(parent, bTitle)
                            onOpenNote(id)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.background),
                ) {
                    Text("إنشاء الغصن والكتابة")
                }
            },
            dismissButton = {
                TextButton(onClick = { branchParentNote = null }) { Text("إلغاء", color = c.muted) }
            },
        )
    }
}

@Composable
private fun TreeHeroCanvasCard(
    tree: IdeaTreeStatus,
    onClaimReward: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val animGrowth by animateFloatAsState(
        targetValue = tree.overallProgress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 220f),
        label = "botanicalGrowth",
    )
    val infinite = rememberInfiniteTransition(label = "treeGlow")
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse),
        label = "treeSway",
    )
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "blossomShimmer",
    )

    AtelierCard(
        containerColor = c.surface,
        borderColor = when (tree.stage) {
            IdeaTreeStage.BLOOMING_GOLD -> Color(0xFFF2B84B)
            IdeaTreeStage.BLOOMING_SILVER -> c.secondary
            else -> c.border
        },
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tree.rootTitle, style = MaterialTheme.typography.titleLarge, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${tree.totalSubstantiveWords} / ${tree.wordGoal} كلمة حقيقية · ${tree.nodes.size} عقدة",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.muted,
                )
            }
            AtelierChip(
                label = tree.stage.badgeAr,
                containerColor = if (tree.stage.stageIndex >= 3) c.surfaceTint else c.surfaceElevated,
                contentColor = if (tree.stage.stageIndex >= 3) c.primary else c.secondary,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Live 60fps Botanical Growth Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1024), Color(0xFF121C36), Color(0xFF15292B)),
                    ),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val groundY = h * 0.84f

                // Horizon soil mound
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF28423D), Color(0xFF111C26)),
                        center = Offset(cx, groundY + 14f),
                        radius = w * 0.45f,
                    ),
                    topLeft = Offset(cx - w * 0.42f, groundY - 12f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.24f),
                )

                // Stage-coupled living trunk & organic branches
                val trunkHeight = h * (0.14f + animGrowth * 0.50f)
                val topY = groundY - trunkHeight
                val swayPx = sway * 6f * animGrowth

                val trunkColor = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFF2B84B) else Color(0xFF8C6B43)
                val stemColor = Color(0xFF5CD6C0)

                // Seed crystal at root
                val seedPath = Path().apply {
                    moveTo(cx, groundY - 18f)
                    lineTo(cx + 15f, groundY + 2f)
                    lineTo(cx, groundY + 18f)
                    lineTo(cx - 15f, groundY + 2f)
                    close()
                }
                drawPath(seedPath, color = Color(0xFFA882FF))
                drawPath(seedPath, color = Color(0xFFF2B84B), style = Stroke(width = 2.5f))

                if (animGrowth > 0.06f) {
                    val trunkPath = Path().apply {
                        moveTo(cx, groundY - 8f)
                        cubicTo(
                            cx - 4f, groundY - trunkHeight * 0.4f,
                            cx + swayPx * 0.5f, groundY - trunkHeight * 0.72f,
                            cx + swayPx, topY,
                        )
                    }
                    drawPath(
                        path = trunkPath,
                        color = if (tree.stage == IdeaTreeStage.SEED) stemColor else trunkColor,
                        style = Stroke(width = (5f + animGrowth * 10f), cap = StrokeCap.Round),
                    )
                }

                // Draw primary branches based on actual child notes!
                val primaries = tree.nodes.filter { it.depth == 1 }.take(6)
                val branchCount = primaries.size.coerceAtLeast(if (tree.stage.stageIndex >= 1) 2 else 0)
                for (i in 0 until branchCount) {
                    val side = if (i % 2 == 0) -1f else 1f
                    val tier = (i / 2)
                    val startY = groundY - trunkHeight * (0.48f + tier * 0.16f).coerceAtMost(0.88f)
                    val reachX = side * (w * (0.16f + (i % 3) * 0.06f)) * (0.45f + animGrowth * 0.55f)
                    val endX = cx + reachX + swayPx
                    val endY = startY - h * (0.10f + (tier * 0.04f))
                    val branchPath = Path().apply {
                        moveTo(cx + swayPx * 0.35f, startY)
                        cubicTo(cx + reachX * 0.45f, startY - 10f, cx + reachX * 0.8f, endY + 12f, endX, endY)
                    }
                    val hasRealNote = i < primaries.size
                    val bColor = if (hasRealNote) Color(0xFF5CD6C0) else Color(0xFF5CD6C0).copy(alpha = 0.28f)
                    drawPath(branchPath, color = bColor, style = Stroke(width = if (hasRealNote) 6f else 3f, cap = StrokeCap.Round))

                    // Leaf / Blossom tip
                    val tipR = if (hasRealNote) 11f + (animGrowth * 5f) else 6f
                    val blossomColor = when {
                        tree.stage == IdeaTreeStage.BLOOMING_GOLD -> Color(0xFFFFD166)
                        tree.stage == IdeaTreeStage.BLOOMING_SILVER -> Color(0xFFF472B6)
                        hasRealNote -> Color(0xFF34D399)
                        else -> Color(0xFF64748B)
                    }
                    drawCircle(color = blossomColor.copy(alpha = 0.28f), radius = tipR * 1.9f, center = Offset(endX, endY))
                    drawCircle(color = blossomColor, radius = tipR, center = Offset(endX, endY))
                }

                // Crown blossom + celebratory firefly particles when Blooming!
                if (tree.stage.stageIndex >= 2) {
                    val crownColor = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFFFD166) else Color(0xFF5CD6C0)
                    drawCircle(color = crownColor.copy(alpha = 0.25f), radius = 34f, center = Offset(cx + swayPx, topY))
                    drawCircle(color = crownColor, radius = 15f, center = Offset(cx + swayPx, topY))
                }
                if (tree.stage.stageIndex >= 3) {
                    for (p in 0 until 16) {
                        val ang = shimmer + p * 0.42f
                        val px = cx + cos(ang) * (w * 0.32f * ((p % 4 + 1) / 4f))
                        val py = topY + 24f + sin(ang * 1.3f) * (h * 0.26f)
                        val col = if (tree.stage == IdeaTreeStage.BLOOMING_GOLD) Color(0xFFFFE599) else Color(0xFFF9A8D4)
                        drawCircle(color = col.copy(alpha = 0.72f), radius = 3.5f + (p % 3), center = Offset(px, py))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { animGrowth },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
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
        containerColor = c.surfaceElevated,
        borderColor = c.secondary.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
            Text("الخطوة التالية لتطوير الشجرة", style = MaterialTheme.typography.titleSmall, color = c.foreground)
        }
        Spacer(Modifier.height(6.dp))
        Text(tree.nextMilestoneHintAr, style = MaterialTheme.typography.bodySmall, color = c.muted)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenRoot,
                border = BorderStroke(1.dp, c.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text("فتح البذرة", color = c.primary)
            }
            Button(
                onClick = onAddRootBranch,
                colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.background),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("تفريع غصن")
            }
        }
    }
}

@Composable
private fun TreeBranchNodeCard(
    node: com.moryjin.moriyumi.core.model.IdeaTreeBranchNode,
    onOpen: () -> Unit,
    onBranchFromHere: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val indent = (node.depth * 14).coerceAtMost(42).dp
    val roleBadge = when (node.depth) {
        0 -> "🌱 البذرة الأساسية"
        1 -> "🌿 غصن رئيسي"
        else -> "🍃 غصن ثانوي"
    }
    AtelierCard(
        modifier = Modifier.padding(start = indent),
        contentPadding = PaddingValues(12.dp),
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(roleBadge, style = MaterialTheme.typography.labelSmall, color = if (node.depth == 0) c.primary else c.secondary)
                Text(node.displayTitle, style = MaterialTheme.typography.titleSmall, color = c.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${node.substantiveWords} كلمة حقيقية", style = MaterialTheme.typography.labelSmall, color = c.muted)
            }
            OutlinedButton(
                onClick = onBranchFromHere,
                border = BorderStroke(1.dp, c.border),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = c.secondary, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(3.dp))
                Text("تفريع", style = MaterialTheme.typography.labelSmall, color = c.secondary)
            }
        }
    }
}
