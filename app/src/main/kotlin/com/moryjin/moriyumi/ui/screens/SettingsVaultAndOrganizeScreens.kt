package com.moryjin.moriyumi.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.model.AiProvider
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierEmptyState
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    vm: MoriyumiViewModel,
    onOpenFolders: () -> Unit,
    onOpenTrash: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()

    var pinInput by remember { mutableStateOf("") }
    var bioToggle by remember(settings.biometricEnabled) { mutableStateOf(settings.biometricEnabled) }
    var autoLockMin by remember(settings.autoLockMinutes) { mutableIntStateOf(settings.autoLockMinutes) }

    var selectedProvider by remember(settings.aiProviderId) { mutableStateOf(AiProvider.fromId(settings.aiProviderId)) }
    var apiKeyInput by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var modelInput by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var backupPass by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(title = "الإعدادات والخزنة", subtitle = "Moriyumi v2.0.0 · Ink & Amber Atelier")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Theme Switcher
            item {
                AtelierCard {
                    Text("مظهر الاستوديو (WCAG AA)", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            MoriyumiThemeMode.DARK to "حبر الليل",
                            MoriyumiThemeMode.LIGHT to "ورق الاستوديو",
                            MoriyumiThemeMode.AMOLED to "AMOLED",
                        ).forEach { (mode, label) ->
                            val active = settings.themeMode == mode
                            if (active) {
                                Button(
                                    onClick = { vm.setThemeMode(mode) },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                    modifier = Modifier.weight(1f),
                                ) { Text(label, style = MaterialTheme.typography.labelMedium) }
                            } else {
                                OutlinedButton(
                                    onClick = { vm.setThemeMode(mode) },
                                    border = BorderStroke(1.dp, c.border),
                                    modifier = Modifier.weight(1f),
                                ) { Text(label, style = MaterialTheme.typography.labelMedium, color = c.foreground) }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("حجم خط المحرّر: ${settings.fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    Slider(
                        value = settings.fontSizeSp,
                        onValueChange = { vm.setFontSize(it) },
                        valueRange = 13f..28f,
                        colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary),
                    )
                }
            }

            // Security Vault (Salted PBKDF2 PIN + Biometric + Real Auto-Lock)
            item {
                AtelierCard(borderColor = if (settings.securityEnabled) c.primary.copy(alpha = 0.5f) else c.border) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = c.primary)
                        Text("خزنة الأمان (PBKDF2 + البصمة)", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (settings.securityEnabled) "القفل مفعّل — الرمز مشفّر بـ PBKDF2 (120k دورة) والقفل التلقائي بعد $autoLockMin دقيقة." else "احمِ ملاحظاتك الخاصة برمز PIN مشفّر وبصمة الجهاز.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text("رمز PIN جديد (4 إلى 8 أرقام)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("السماح بفتح القفل بالبصمة", style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                        Switch(
                            checked = bioToggle,
                            onCheckedChange = { bioToggle = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = c.onPrimary, checkedTrackColor = c.primary),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "فوري", 1 to "١ د", 5 to "٥ د", 15 to "١٥ د").forEach { (m, lbl) ->
                            val sel = autoLockMin == m
                            OutlinedButton(
                                onClick = { autoLockMin = m },
                                border = BorderStroke(1.dp, if (sel) c.primary else c.border),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) c.primary else c.foreground)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    Toast.makeText(context, "أدخل 4 أرقام على الأقل", Toast.LENGTH_SHORT).show()
                                } else {
                                    vm.configurePinLock(pinInput, bioToggle, autoLockMin)
                                    pinInput = ""
                                    Toast.makeText(context, "تم تفعيل خزنة الأمان بنجاح", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            modifier = Modifier.weight(1f),
                        ) { Text(if (settings.securityEnabled) "تحديث الرمز" else "تفعيل القفل") }
                        if (settings.securityEnabled) {
                            OutlinedButton(
                                onClick = {
                                    vm.disableSecurityLock()
                                    Toast.makeText(context, "تم إيقاف القفل", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, c.error),
                            ) { Text("إيقاف", color = c.error) }
                        }
                    }
                }
            }

            // Multi-Provider AI (Offline Smart + BYOK Gemini/OpenAI/Groq/OpenRouter)
            item {
                AtelierCard {
                    Text("إعدادات الذكاء الاصطناعي (محلي أو سحابي BYOK)", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AiProvider.entries, key = { it.id }) { p ->
                            val active = p == selectedProvider
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) c.primary else c.background,
                                border = BorderStroke(1.dp, if (active) c.primary else c.border),
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                    selectedProvider = p
                                    modelInput = p.defaultModel
                                },
                            ) {
                                Text(
                                    text = p.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) c.onPrimary else c.foreground,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                    if (selectedProvider != AiProvider.OFFLINE_SMART) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("مفتاح API الخاص بك (محفوظ محلياً فقط)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            label = { Text("اسم النموذج") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            vm.updateAiConfig(selectedProvider, apiKeyInput, modelInput)
                            Toast.makeText(context, "تم حفظ إعدادات الذكاء الاصطناعي", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = Color(0xFF061E1A)),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("حفظ إعدادات المساعد الذكي") }
                }
            }

            // Encrypted JSON Backup Export + Folders/Trash shortcuts
            item {
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = c.primary)
                        Text("النسخ الاحتياطي المشفّر (AES-256-GCM)", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = backupPass,
                        onValueChange = { backupPass = it },
                        label = { Text("كلمة مرور التشفير (اختياري — اتركها فارغة لـ JSON عادي)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                val exported = vm.exportBackupJson(backupPass.ifBlank { null })
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Moriyumi v2.0 Backup")
                                    putExtra(Intent.EXTRA_TEXT, exported)
                                }
                                context.startActivity(Intent.createChooser(send, "حفظ / مشاركة النسخة الاحتياطية"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("تصدير النسخة الاحتياطية الآن") }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onOpenFolders, border = BorderStroke(1.dp, c.border), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("المجلدات والوسوم", color = c.foreground)
                    }
                    OutlinedButton(onClick = onOpenTrash, border = BorderStroke(1.dp, c.border), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("سلة المحذوفات", color = c.foreground)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }
}

@Composable
fun FoldersAndTagsScreen(
    vm: MoriyumiViewModel,
    onBack: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val folders by vm.folders.collectAsState()
    val tags by vm.tags.collectAsState()
    var newFolderName by remember { mutableStateOf("") }
    var newTagName by remember { mutableStateOf("") }
    val paletteSwatches = listOf("#F2B84B", "#5CD6C0", "#B583F2", "#E87A90", "#63A4FF")
    var chosenColor by remember { mutableStateOf(paletteSwatches.first()) }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(title = "المجلدات والوسوم", subtitle = "${folders.size} مجلد · ${tags.size} وسم", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AtelierCard {
                    Text("إضافة مجلد جديد", style = MaterialTheme.typography.titleSmall, color = c.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        paletteSwatches.forEach { hex ->
                            Surface(
                                shape = CircleShape,
                                color = parseHexColor(hex, c.primary),
                                border = BorderStroke(2.dp, if (chosenColor == hex) c.foreground else Color.Transparent),
                                modifier = Modifier.size(28.dp).clip(CircleShape).clickable { chosenColor = hex },
                            ) {}
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("اسم المجلد") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { vm.createFolder(newFolderName, chosenColor); newFolderName = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        ) { Text("إضافة") }
                    }
                }
            }
            items(folders, key = { it.id }) { f ->
                AtelierCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = parseHexColor(f.colorHex, c.primary))
                            Text(f.name, style = MaterialTheme.typography.titleSmall, color = c.foreground)
                        }
                        IconButton(onClick = { vm.deleteFolder(f.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = c.error)
                        }
                    }
                }
            }
            item {
                AtelierCard {
                    Text("إضافة وسم جديد", style = MaterialTheme.typography.titleSmall, color = c.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTagName,
                            onValueChange = { newTagName = it },
                            label = { Text("اسم الوسم") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { vm.createTag(newTagName, chosenColor); newTagName = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = Color(0xFF061E1A)),
                        ) { Text("إضافة") }
                    }
                }
            }
            items(tags, key = { it.id }) { t ->
                AtelierCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        AtelierChip(label = "#${t.name}", containerColor = c.secondarySoft, contentColor = c.secondary)
                        IconButton(onClick = { vm.deleteTag(t.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الوسم", tint = c.error)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}

@Composable
fun TrashScreen(
    vm: MoriyumiViewModel,
    onBack: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    val trashed by vm.trashedNotes.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "سلة المحذوفات",
            subtitle = "${trashed.size} ملاحظة محذوفة",
            onBack = onBack,
            actions = {
                if (trashed.isNotEmpty()) {
                    OutlinedButton(onClick = { vm.emptyTrash() }, border = BorderStroke(1.dp, c.error)) {
                        Text("إفراغ السلة", color = c.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (trashed.isEmpty()) {
                item { AtelierEmptyState("سلة المحذوفات فارغة", "الملاحظات التي تحذفها تظهر هنا لإمكانية استعادتها لاحقاً.") }
            } else {
                items(trashed, key = { it.id }) { note ->
                    AtelierCard {
                        Text(note.title.ifBlank { "ملاحظة بدون عنوان" }, style = MaterialTheme.typography.titleMedium, color = c.foreground)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.restoreFromTrash(note) }, border = BorderStroke(1.dp, c.primary), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("استعادة", color = c.primary)
                            }
                            OutlinedButton(onClick = { vm.deleteForever(note.id) }, border = BorderStroke(1.dp, c.error), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = c.error, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف نهائي", color = c.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LockScreenOverlay(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onTriggerBiometric: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentAlignment = Alignment.Center,
    ) {
        AtelierDotBackdrop(modifier = Modifier.matchParentSize())
        AtelierCard(
            modifier = Modifier.padding(24.dp),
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
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.primary, modifier = Modifier.size(30.dp))
                    }
                }
                Text("خزنة Moriyumi مقفلة", style = MaterialTheme.typography.headlineSmall, color = c.foreground)
                Text("أدخل رمز PIN المشفّر أو استخدم البصمة للمتابعة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(8); errorMsg = null },
                    label = { Text("رمز PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = c.error)
                }
                Button(
                    onClick = {
                        if (!onVerifyPin(pin)) {
                            errorMsg = "رمز PIN غير صحيح"
                            pin = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح الخزنة") }
                if (biometricEnabled) {
                    OutlinedButton(
                        onClick = onTriggerBiometric,
                        border = BorderStroke(1.dp, c.secondary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = c.secondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح بالبصمة", color = c.secondary)
                    }
                }
            }
        }
    }
}
