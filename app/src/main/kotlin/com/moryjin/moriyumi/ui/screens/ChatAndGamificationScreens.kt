package com.moryjin.moriyumi.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.model.AiProvider
import com.moryjin.moriyumi.core.model.ChatRole
import com.moryjin.moriyumi.core.model.MORIYUMI_STICKERS_POOL
import com.moryjin.moriyumi.core.model.StickerRarity
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor

@Composable
fun AiChatScreen(vm: MoriyumiViewModel) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val messages by vm.chatMessages.collectAsState()
    val settings by vm.settings.collectAsState()
    val busy by vm.aiBusy.collectAsState()
    val provider = AiProvider.fromId(settings.aiProviderId)
    var draft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "المساعد الذكي",
            subtitle = "${provider.labelAr} · يمكنك حفظ أي إجابة كملاحظة",
            actions = {
                if (messages.isNotEmpty()) {
                    IconButton(onClick = { vm.clearChat() }) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "مسح المحادثة", tint = c.muted)
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    AtelierCard(containerColor = c.surfaceTint, borderColor = c.primary.copy(alpha = 0.35f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.primary)
                            Text("مساعد Moriyumi جاهز الآن", style = MaterialTheme.typography.titleMedium, color = c.primary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "اسألني لتلخيص الأفكار، اقتراح عناوين، أو تنظيم خططك. يمكنك ربط مفتاح Gemini أو OpenAI أو Groq من الإعدادات في أي وقت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.foreground,
                        )
                    }
                }
                item {
                    val quickPrompts = listOf(
                        "اقترح لي خطة منظمة ليومي في 5 نقاط",
                        "كيف ألخص ملاحظاتي بشكل أفضل؟",
                        "أعطني فكرة لمشروع أسبوعي منتج",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { prompt ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.surface,
                                border = BorderStroke(1.dp, c.border),
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { vm.sendAiChat(prompt) },
                            ) {
                                Text(prompt, style = MaterialTheme.typography.labelMedium, color = c.foreground, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == ChatRole.USER
                    AtelierCard(
                        containerColor = if (isUser) c.surfaceTint else c.surface,
                        borderColor = if (isUser) c.primary.copy(alpha = 0.45f) else c.border,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AtelierChip(
                                label = if (isUser) "أنت" else msg.providerLabel,
                                containerColor = if (isUser) c.primary else c.secondarySoft,
                                contentColor = if (isUser) c.onPrimary else c.secondary,
                            )
                            if (!isUser) {
                                IconButton(
                                    onClick = {
                                        vm.saveChatAnswerAsNote(msg.content)
                                        Toast.makeText(context, "تم حفظ الإجابة كملاحظة جديدة", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "حفظ كملاحظة", tint = c.primary, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                    }
                }
            }
            if (busy) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }

        // Chat Input Bar (sits above floating bottom nav)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب رسالتك للمساعد الذكي...", color = c.muted) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.border,
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    focusedTextColor = c.foreground,
                    unfocusedTextColor = c.foreground,
                ),
            )
            Surface(
                shape = CircleShape,
                color = c.primary,
                modifier = Modifier.size(48.dp),
            ) {
                IconButton(
                    onClick = {
                        if (draft.isNotBlank() && !busy) {
                            vm.sendAiChat(draft)
                            draft = ""
                        }
                    },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = c.onPrimary)
                }
            }
        }
    }
}

@Composable
fun GamificationScreen(vm: MoriyumiViewModel) {
    val c = MoriyumiTheme.colors
    val gam by vm.gamification.collectAsState()
    val notes by vm.activeNotes.collectAsState()
    val totalWritingSec = remember(notes) { notes.sumOf { it.timeSpentSec } }
    val unlockedSet = remember(gam.unlockedStickerIds) { gam.unlockedStickerIds.toSet() }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "إنجازات الكتابة",
            subtitle = "المستوى ${gam.level} · ${unlockedSet.size} / ${MORIYUMI_STICKERS_POOL.size} شارة مفتوحة",
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Level & XP Progress Ring Card
            item {
                AtelierCard(containerColor = c.surfaceTint, borderColor = c.primary.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                drawArc(c.border, -90f, 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(c.primary, -90f, gam.levelProgress * 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("LVL", style = MaterialTheme.typography.labelSmall, color = c.muted)
                                Text("${gam.level}", style = MaterialTheme.typography.headlineSmall, color = c.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${gam.totalXp} نقطة خبرة (XP)", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                            Text("المتبقي للمستوى التالي: ${200 - gam.xpIntoCurrentLevel} XP", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            AtelierChip(label = "اكتب 40 كلمة لفتح شارة عشوائية جديدة")
                        }
                    }
                }
            }

            // Writing Analytics Row
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AtelierCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        Text("السلسلة الحالية", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        Text("${gam.currentStreak} يوم", style = MaterialTheme.typography.titleLarge, color = c.primary)
                        Text("الأطول: ${gam.longestStreak} يوم", style = MaterialTheme.typography.labelSmall, color = c.muted)
                    }
                    AtelierCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        Text("إجمالي الكلمات", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        Text("${gam.totalWords}", style = MaterialTheme.typography.titleLarge, color = c.secondary)
                        Text("وقت: ${com.moryjin.moriyumi.core.model.formatTimeSpent(totalWritingSec)}", style = MaterialTheme.typography.labelSmall, color = c.muted)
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
