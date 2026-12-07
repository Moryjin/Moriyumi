package com.moryjin.moriyumi.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.HeatmapCell
import com.moryjin.moriyumi.core.data.MoriyumiKnowledgeEngine
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.model.formatTimeSpent
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.components.MoriyumiMotion
import com.moryjin.moriyumi.core.ui.components.RollingOdometerText
import com.moryjin.moriyumi.core.ui.components.StaggeredReveal
import com.moryjin.moriyumi.core.ui.theme.LocalReduceMotion
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.launch

/**
 * Daily Notes, 12-Week Writing Contribution Heatmap & Gamification Screen (Zero AI).
 */
@Composable
fun GamificationScreen(
    vm: MoriyumiViewModel,
    onOpenDrawer: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val gam by vm.gamification.collectAsState()
    val notes by vm.activeNotes.collectAsState()
    val totalWritingSec = remember(notes) { notes.sumOf { it.timeSpentSec } }
    val unlockedSet = remember(gam.unlockedStickerIds) { gam.unlockedStickerIds.toSet() }
    val dateKeys = remember { vm.lastDaysKeys(84) }
    val heatmap = remember(notes, dateKeys) { MoriyumiKnowledgeEngine.buildHeatmap(notes, dateKeys) }
    var selectedCell by remember { mutableStateOf<HeatmapCell?>(null) }
    val todayKey = remember { vm.todayDateKey() }

    val animatedProgress by animateFloatAsState(
        targetValue = gam.levelProgress,
        animationSpec = if (reduceMotion) tween(0) else MoriyumiMotion.heroSpring(),
        label = "xpRingProgress",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "اليوميات والإنجازات",
            subtitle = "المستوى ${gam.level} · ${unlockedSet.size} / ${MORIYUMI_STICKERS_POOL.size} شارة",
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
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Daily Note Hero Action Card (Obsidian Daily Notes)
            item {
                StaggeredReveal(index = 0) {
                    AtelierCard(
                        containerColor = c.surfaceTint,
                        borderColor = c.primary.copy(alpha = 0.45f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                                    Text("ملاحظة اليوم", style = MaterialTheme.typography.titleMedium, color = c.primary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("يوميات $todayKey · وثّق أهدافك وأفكارك في ثانية", style = MaterialTheme.typography.bodySmall, color = c.foreground)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        val id = vm.openOrCreateDailyNote(todayKey)
                                        onOpenNote(id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) {
                                Text("افتح اليوم")
                            }
                        }
                    }
                }
            }

            // 12-Week Obsidian Contribution Heatmap
            item {
                StaggeredReveal(index = 1) {
                    AtelierCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("خريطة الالتزام (12 أسبوعاً)", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                            AtelierChip(
                                label = selectedCell?.let { "${it.dateKey}: ${it.wordCount} كلمة" } ?: "اضغط أي مربع",
                                containerColor = c.secondarySoft,
                                contentColor = c.secondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val weeks = remember(heatmap) { heatmap.chunked(7) }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(weeks.size) { weekIdx ->
                                val week = weeks[weekIdx]
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    week.forEach { cell ->
                                        val tileColor = when (cell.intensity) {
                                            0 -> c.surfaceElevated
                                            1 -> c.primary.copy(alpha = 0.28f)
                                            2 -> c.primary.copy(alpha = 0.52f)
                                            3 -> c.primary.copy(alpha = 0.78f)
                                            else -> c.primary
                                        }
                                        val isPicked = selectedCell?.dateKey == cell.dateKey
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(tileColor)
                                                .clickable {
                                                    selectedCell = cell
                                                }
                                                .then(
                                                    if (isPicked) {
                                                        Modifier.padding(1.dp)
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                        if (selectedCell != null) {
                            val picked = selectedCell!!
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${picked.dateKey} · ${picked.noteCount} ملاحظة · ${picked.wordCount} كلمة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.muted,
                                )
                                Text(
                                    text = "افتح يومية هذا التاريخ ←",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            scope.launch {
                                                val id = vm.openOrCreateDailyNote(picked.dateKey)
                                                onOpenNote(id)
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Level & Animated XP Progress Ring Card
            item {
                StaggeredReveal(index = 2) {
                    AtelierCard(borderColor = c.primary.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    drawArc(c.border, -90f, 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                                    drawArc(c.primary, -90f, animatedProgress * 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("المستوى", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                    RollingOdometerText(
                                        value = gam.level,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = c.primary,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                RollingOdometerText(
                                    value = gam.totalXp,
                                    suffix = "نقطة خبرة",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = c.foreground,
                                )
                                Text("المتبقي للمستوى التالي: ${200 - gam.xpIntoCurrentLevel} نقطة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                                AtelierChip(label = "اكتب 40 كلمة لفتح شارة جديدة")
                            }
                        }
                    }
                }
            }

            // Writing Analytics Row with Rolling Odometers
            item {
                StaggeredReveal(index = 3) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AtelierCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                            Text("السلسلة الحالية", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            RollingOdometerText(
                                value = gam.currentStreak,
                                suffix = "يوم",
                                style = MaterialTheme.typography.titleLarge,
                                color = c.primary,
                            )
                            Text("الأطول: ${gam.longestStreak} يوم", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                        AtelierCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                            Text("إجمالي الكلمات", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            RollingOdometerText(
                                value = gam.totalWords,
                                style = MaterialTheme.typography.titleLarge,
                                color = c.secondary,
                            )
                            Text("وقت: ${formatTimeSpent(totalWritingSec)}", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                    }
                }
            }

            // 25 Collectible Stickers Grouped by Rarity
            StickerRarity.entries.reversed().forEach { rarity ->
                val list = MORIYUMI_STICKERS_POOL.filter { it.rarity == rarity }
                val rarityColor = parseHexColor(rarity.colorHex, c.primary)
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("شارات ${rarity.labelAr}", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                        AtelierChip(label = "+${rarity.xpBonus} XP", containerColor = rarityColor.copy(alpha = 0.18f), contentColor = rarityColor)
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(list, key = { it.id }) { st ->
                            val isUnlocked = st.id in unlockedSet
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isUnlocked) c.surface else c.surfaceElevated.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (isUnlocked) rarityColor else c.border),
                                modifier = Modifier.width(116.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isUnlocked) rarityColor.copy(alpha = 0.22f) else c.background,
                                        modifier = Modifier.size(46.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isUnlocked) {
                                                Text(st.badgeCode, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = rarityColor)
                                            } else {
                                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isUnlocked) st.nameAr else "مغلق",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isUnlocked) c.foreground else c.muted,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }
}
