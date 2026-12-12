package com.moryjin.moriyumi.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MotionPhotosAuto
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.MoriyumiNoteTools
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.ui.components.AtelierCard
import com.moryjin.moriyumi.core.ui.components.AtelierChip
import com.moryjin.moriyumi.core.ui.components.AtelierDotBackdrop
import com.moryjin.moriyumi.core.ui.components.AtelierEmptyState
import com.moryjin.moriyumi.core.ui.components.AtelierTopBar
import com.moryjin.moriyumi.core.ui.components.StaggeredReveal
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: MoriyumiViewModel,
    onOpenDrawer: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenFocusTimer: () -> Unit = {},
) {
    val c = MoriyumiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsState()

    var vaultNameInput by remember(settings.vaultName) { mutableStateOf(settings.vaultName) }
    var currentPinInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var pinBusy by remember { mutableStateOf(false) }
    var generatedRecoveryKey by remember { mutableStateOf<String?>(null) }
    var showRecoveryConfirmDialog by remember { mutableStateOf(false) }
    var bioToggle by remember(settings.biometricEnabled) { mutableStateOf(settings.biometricEnabled) }
    var autoLockMin by remember(settings.autoLockMinutes) { mutableIntStateOf(settings.autoLockMinutes) }

    var backupPass by remember { mutableStateOf("") }
    var backupFeedback by remember { mutableStateOf("") }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val payload = vm.exportBackupJson(backupPass.ifBlank { null })
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                    ?: error("تعذر فتح الملف للحفظ")
                backupFeedback = if (backupPass.isNotBlank()) "تم حفظ النسخة الاحتياطية المشفّرة بنجاح." else "تم حفظ ملف النسخة الاحتياطية بنجاح."
            }.onFailure {
                backupFeedback = "تعذر حفظ النسخة: ${it.message ?: "خطأ غير متوقع"}"
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("الملف فارغ")
                vm.importBackupJson(raw, backupPass.ifBlank { null }).getOrThrow()
            }.onSuccess { restoredCount ->
                backupFeedback = "تمت استعادة النسخة الاحتياطية بنجاح ($restoredCount ملاحظة)."
                Toast.makeText(context, "تمت الاستعادة بنجاح ($restoredCount ملاحظة)", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                backupFeedback = err.message ?: "تعذرت استعادة الملف — تأكد من كلمة المرور."
            }
        }
    }

    val obsidianZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    vm.exportVaultAsObsidianZip(out)
                } ?: error("تعذر إنشاء ملف ZIP")
                backupFeedback = "تم تصدير كامل الخزنة كملفات Markdown (.zip) متوافقة مع Obsidian!"
            }.onFailure {
                backupFeedback = "تعذر تصدير ZIP: ${it.message ?: "خطأ غير متوقع"}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AtelierTopBar(
            title = "الإعدادات والخزنة",
            subtitle = "خزنة محلية 100% بلا إنترنت · خصوصية كاملة",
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
            // 100% Pure Offline Privacy Badge
            item {
                StaggeredReveal(index = 0) {
                    AtelierCard(containerColor = c.secondarySoft, borderColor = c.secondary.copy(alpha = 0.45f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = c.secondary, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("خزنة محلية نقية بدون إنترنت", style = MaterialTheme.typography.titleSmall, color = c.secondary)
                                Text(
                                    text = "لا يطلب فاليث (VÆLITH) أي إذن للاتصال بالإنترنت. جميع ملاحظاتك وروابطك ورسومك المعرفية تبقى على جهازك وحدك.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.foreground,
                                )
                            }
                        }
                    }
                }
            }

            // Vault Identity, 4 Calibrated Themes & Motion Choreography Settings
            item {
                StaggeredReveal(index = 1) {
                    AtelierCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = c.primary)
                            Text("هوية الخزنة والمظاهر", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = vaultNameInput,
                                onValueChange = { vaultNameInput = it },
                                label = { Text("اسم الخزنة") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    vm.setVaultName(vaultNameInput)
                                    Toast.makeText(context, "تم تحديث اسم الخزنة", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) { Text("حفظ") }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("اختر المظهر (مع انتقال لوني سلس)", style = MaterialTheme.typography.labelMedium, color = c.muted)
                        Spacer(modifier = Modifier.height(8.dp))

                        val classicSwatches = listOf(
                            Triple(MoriyumiThemeMode.DARK, Color(0xFF161820), Color(0xFFF2B84B)),
                            Triple(MoriyumiThemeMode.OBSIDIAN_VIOLET, Color(0xFF1B1B25), Color(0xFFA882FF)),
                            Triple(MoriyumiThemeMode.LIGHT, Color(0xFFF8F5EE), Color(0xFFB57414)),
                            Triple(MoriyumiThemeMode.AMOLED, Color(0xFF040507), Color(0xFFF2B84B)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Featured Mori Glass (Liquid Glass) Theme Hero Swatch
                            val glassActive = settings.themeMode == MoriyumiThemeMode.MORI_GLASS
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (glassActive) c.surfaceTint else c.background.copy(alpha = 0.6f),
                                border = BorderStroke(if (glassActive) 2.dp else 1.dp, if (glassActive) c.primary else c.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { vm.setThemeMode(MoriyumiThemeMode.MORI_GLASS) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF0E1B33)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(Color(0xFF7BE3FF)))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${MoriyumiThemeMode.MORI_GLASS.labelAr} · Liquid Glass ✨",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (glassActive) c.primary else c.foreground,
                                        )
                                        Text(
                                            text = MoriyumiThemeMode.MORI_GLASS.subtitleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.muted,
                                        )
                                    }
                                    if (glassActive) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            classicSwatches.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { (mode, bgPreview, accentPreview) ->
                                        val active = settings.themeMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (active) c.surfaceTint else c.background.copy(alpha = 0.6f),
                                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) c.primary else c.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { vm.setThemeMode(mode) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(bgPreview),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(11.dp)
                                                            .clip(CircleShape)
                                                            .background(accentPreview),
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = mode.labelAr,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (active) c.primary else c.foreground,
                                                        maxLines = 1,
                                                    )
                                                }
                                                if (active) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("حجم خط المحرّر: ${settings.fontSizeSp.toInt()}", style = MaterialTheme.typography.labelMedium, color = c.muted)
                        Slider(
                            value = settings.fontSizeSp,
                            onValueChange = { vm.setFontSize(it) },
                            valueRange = 13f..28f,
                            colors = SliderDefaults.colors(thumbColor = c.primary, activeTrackColor = c.primary),
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.MotionPhotosAuto, contentDescription = null, tint = c.secondary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("وضع الحركة الهادئة", style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                                    Text("يقلل الرسوم المتحركة والفيزياء لتوفير البطارية", style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                            Switch(
                                checked = settings.reduceMotion,
                                onCheckedChange = { vm.setReduceMotion(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = c.onPrimary, checkedTrackColor = c.primary),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("إنجازات هادئة بلا مقاطعة", style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                                    Text("تفتح الإنجازات بصمت في صالة الإنجازات دون تنبيهات أثناء الكتابة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                            Switch(
                                checked = settings.quietAchievements,
                                onCheckedChange = { vm.setQuietAchievements(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = c.onPrimary, checkedTrackColor = c.primary),
                            )
                        }
                    }
                }
            }

            // Security Vault (Salted PIN + Biometric + Real Auto-Lock)
            item {
                StaggeredReveal(index = 2) {
                    AtelierCard(borderColor = if (settings.securityEnabled) c.primary.copy(alpha = 0.5f) else c.border) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = c.primary)
                            Text("خزنة الأمان والقفل", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (settings.securityEnabled) "القفل مفعّل — رمزك محمي بـ PBKDF2 600k ومفتاح Keystore، والقفل التلقائي بعد $autoLockMin دقيقة." else "احمِ ملاحظاتك الخاصة برمز سري (6 أرقام على الأقل) وبصمة جهازك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        if (settings.pinUpgradeRecommended) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, c.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "توصية أمنية: رمزك الحالي أقصر من 6 أرقام — يُنصح بتحديثه إلى 6 أرقام على الأقل لحماية أقوى.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.primary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (settings.securityEnabled) {
                            OutlinedTextField(
                                value = currentPinInput,
                                onValueChange = { currentPinInput = it.filter { ch -> ch.isDigit() }.take(12) },
                                label = { Text("الرمز السري الحالي (مطلوب للتعديل أو الإيقاف)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(12) },
                            label = { Text("رمز سري جديد (6 إلى 12 رقم)") },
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
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("حماية معاينة التطبيقات الأخيرة", style = MaterialTheme.typography.bodyMedium, color = c.foreground)
                            Text(
                                "عند تفعيل القفل تُخفى معاينة التطبيق في قائمة التطبيقات الأخيرة على أندرويد 13+ مع إبقاء لقطات الشاشة مسموحة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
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
                                enabled = !pinBusy,
                                onClick = {
                                    if (pinInput.length < 6) {
                                        Toast.makeText(context, "أدخل 6 أرقام على الأقل للرمز الجديد", Toast.LENGTH_SHORT).show()
                                    } else {
                                        pinBusy = true
                                        scope.launch {
                                            val res = vm.configurePinLock(
                                                newPin = pinInput,
                                                biometricEnabled = bioToggle,
                                                autoLockMinutes = autoLockMin,
                                                currentPin = currentPinInput.ifBlank { null },
                                            )
                                            pinBusy = false
                                            res.onSuccess {
                                                pinInput = ""
                                                currentPinInput = ""
                                                Toast.makeText(context, "تم تفعيل/تحديث خزنة الأمان بنجاح", Toast.LENGTH_SHORT).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "تعذر تحديث الرمز", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                modifier = Modifier.weight(1f),
                            ) { Text(if (pinBusy) "جارٍ التشفير..." else if (settings.securityEnabled) "تحديث الرمز" else "تفعيل القفل") }
                            if (settings.securityEnabled) {
                                OutlinedButton(
                                    enabled = !pinBusy,
                                    onClick = {
                                        pinBusy = true
                                        scope.launch {
                                            val res = vm.disableSecurityLock(currentPinInput)
                                            pinBusy = false
                                            res.onSuccess {
                                                currentPinInput = ""
                                                pinInput = ""
                                                Toast.makeText(context, "تم إيقاف القفل بنجاح", Toast.LENGTH_SHORT).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "الرمز الحالي مطلوب للإيقاف", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, c.error),
                                ) { Text("إيقاف", color = c.error) }
                            }
                        }
                        if (settings.securityEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                enabled = !pinBusy,
                                onClick = { showRecoveryConfirmDialog = true },
                                border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (settings.recoveryKeyEnabled) "إعادة توليد مفتاح الاسترداد الاختياري" else "تفعيل مفتاح استرداد اختياري للطوارئ",
                                    color = c.secondary,
                                )
                            }
                        }
                    }
                }
            }

            // Encrypted Backup Export & Restore
            item {
                StaggeredReveal(index = 3) {
                    AtelierCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = c.primary)
                            Text("النسخ الاحتياطي المشفّر", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = backupPass,
                            onValueChange = { backupPass = it },
                            label = { Text("كلمة مرور حماية النسخة (اختياري)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (backupFeedback.isNotBlank()) {
                            Text(
                                text = backupFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.primary,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                                    exportFileLauncher.launch("moriyumi-backup-$stamp.json")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                                modifier = Modifier.weight(1f),
                            ) { Text("حفظ نسخة احتياطية") }
                            OutlinedButton(
                                onClick = { importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                                border = BorderStroke(1.dp, c.primary),
                                modifier = Modifier.weight(1f),
                            ) { Text("استعادة نسخة", color = c.primary) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        // Dedicated Google Drive Cloud Backup & Restore (Zero Network Permissions — Native Drive / SAF!)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = c.surfaceElevated,
                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = c.secondary, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("النسخ الاحتياطي عبر Google Drive", style = MaterialTheme.typography.titleSmall, color = c.foreground)
                                        val lastDriveLabel = if (settings.lastDriveBackupAtMs > 0L) {
                                            "آخر نسخة لـ Drive: " + java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.US)
                                                .format(java.util.Date(settings.lastDriveBackupAtMs))
                                        } else {
                                            "يحفظ خزنتك (ملاحظات + أشجار + خطاطات) مباشرة في Google Drive دون أي صلاحية إنترنت داخل التطبيق"
                                        }
                                        Text(lastDriveLabel, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                                                val exported = vm.exportBackupJson(backupPass.ifBlank { null })
                                                MoriyumiNoteTools.shareBackupToGoogleDrive(context, exported, stamp)
                                                    .onSuccess {
                                                        vm.recordDriveBackupSuccess()
                                                        backupFeedback = "تم إرسال النسخة إلى Google Drive بنجاح"
                                                    }
                                                    .onFailure {
                                                        Toast.makeText(context, "اختر Google Drive من قائمة الحفظ", Toast.LENGTH_SHORT).show()
                                                        exportFileLauncher.launch("Moriyumi_Drive_Backup_$stamp.json")
                                                    }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.background),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("نسخ إلى Drive", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                        },
                                        border = BorderStroke(1.dp, c.secondary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("استعادة من Drive", style = MaterialTheme.typography.labelMedium, color = c.secondary)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                                obsidianZipLauncher.launch("moriyumi-obsidian-vault-$stamp.zip")
                            },
                            border = BorderStroke(1.dp, c.secondary),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("تصدير الخزنة كـ Obsidian Markdown (.zip)", color = c.secondary) }
                        Spacer(modifier = Modifier.height(6.dp))
                        val safMirrorLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.OpenDocumentTree(),
                        ) { treeUri ->
                            if (treeUri == null) return@rememberLauncherForActivityResult
                            scope.launch {
                                vm.mirrorVaultMarkdownToSafFolder(treeUri)
                                    .onSuccess { cnt ->
                                        backupFeedback = "تمت مزامنة $cnt ملف Markdown (.md) في المجلد المحلي بنجاح (جاهز لـ Syncthing / Obsidian)"
                                    }
                                    .onFailure { err ->
                                        backupFeedback = "تعذرت المزامنة المحلية: ${err.message}"
                                    }
                            }
                        }
                        OutlinedButton(
                            onClick = { safMirrorLauncher.launch(null) },
                            border = BorderStroke(1.dp, c.primary),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("📂 مزامنة مجلد Markdown محلي (Syncthing / Obsidian)", color = c.primary) }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val exported = vm.exportBackupJson(backupPass.ifBlank { null })
                                        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val outFile = File(exportDir, "moriyumi_backup_${System.currentTimeMillis()}.json")
                                        outFile.writeText(exported, Charsets.UTF_8)
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "Vaelith Backup")
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(send, "مشاركة ملف النسخة الاحتياطية"))
                                    }.onFailure { err ->
                                        backupFeedback = "تعذرت مشاركة النسخة: ${err.message}"
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("مشاركة ملف النسخة الاحتياطية", color = c.foreground) }
                    }
                }
            }

            // Quick Organization Buttons
            item {
                if (showRecoveryConfirmDialog) {
                    AlertDialog(
                        onDismissRequest = { showRecoveryConfirmDialog = false },
                        containerColor = c.surface,
                        title = { Text("تحذير هام — مفتاح الاسترداد", color = c.foreground) },
                        text = {
                            Text(
                                text = "يسمح لك مفتاح الاسترداد باسترجاع ملاحظاتك السرية المشفّرة إذا نسيت الرمز السري.\n\n⚠️ تحذير صريح: احفظه في مكان آمن خارج الجهاز؛ نسيان الرمز السري وفقدان مفتاح الاسترداد معاً يعني تعذر استرجاع الملاحظات السرية نهائياً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.muted,
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showRecoveryConfirmDialog = false
                                    scope.launch {
                                        vm.enableRecoveryKey()
                                            .onSuccess { key -> generatedRecoveryKey = key }
                                            .onFailure { err ->
                                                Toast.makeText(context, err.message ?: "افتح الخزنة بالرمز السري أولاً", Toast.LENGTH_LONG).show()
                                            }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) { Text("أفهم — ولّد المفتاح") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRecoveryConfirmDialog = false }) { Text("إلغاء", color = c.muted) }
                        },
                    )
                }
                val recKey = generatedRecoveryKey
                if (recKey != null) {
                    AlertDialog(
                        onDismissRequest = { generatedRecoveryKey = null },
                        containerColor = c.surface,
                        title = { Text("مفتاح الاسترداد الخاص بك (يُعرض مرة واحدة)", color = c.primary) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "احتفظ بهذا المفتاح في مكان آمن الآن ولن يُعرض مجدداً:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.background,
                                    border = BorderStroke(1.dp, c.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = recKey,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.foreground,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = ClipData.newPlainText("Vaelith Recovery Key", recKey).apply {
                                        description.extras = android.os.PersistableBundle().apply {
                                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                                putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
                                            } else {
                                                putBoolean("android.content.extra.IS_SENSITIVE", true)
                                            }
                                        }
                                    }
                                    cm?.setPrimaryClip(clip)
                                    Toast.makeText(context, "تم نسخ مفتاح الاسترداد كعنصر حساس", Toast.LENGTH_SHORT).show()
                                    generatedRecoveryKey = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            ) { Text("نسخ وإغلاق") }
                        },
                        dismissButton = {
                            TextButton(onClick = { generatedRecoveryKey = null }) { Text("إغلاق", color = c.muted) }
                        },
                    )
                }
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

            // Focus Writing Timer, Daily Word Goal & Guided Tour Assistant Card (v5.1)
            item {
                AtelierCard(borderColor = c.primary.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Text("مؤقت الكتابة الصارم، الهدف اليومي، ومساعد الجولة", style = MaterialTheme.typography.titleSmall, color = c.primary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضبط هدفك اليومي للكلمات والتصعيد التلقائي والستريك، وخصّص رسالة العودة للكتابة في المؤقت، أو أعد تشغيل جولة المساعد التعريفية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenFocusTimer,
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("المؤقت والهدف اليومي", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { vm.replayOnboardingTour() },
                            border = BorderStroke(1.dp, c.secondary),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("إعادة جولة المساعد", style = MaterialTheme.typography.labelMedium, color = c.secondary)
                        }
                    }
                }
            }

            // Zero-Permission Smart Check for Updates Card (v7.0 «رين»)
            item {
                AtelierCard(borderColor = c.secondary.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🔄 التحقق من التحديثات", style = MaterialTheme.typography.titleSmall, color = c.secondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "إصدارك المثبّت: ${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.DISPLAY_TAG_AR} (Build ${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.VERSION_CODE}) · يتم الفحص عبر متصفحك دون إضافة أي إذن إنترنت للتطبيق.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val checkUrl = "https://moryjin.github.io/Moriyumi/?check_update=${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.VERSION_NAME}&code=${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.VERSION_CODE}"
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(checkUrl)))
                            }.onFailure {
                                Toast.makeText(context, "تعذر فتح المتصفح للتحقق من التحديثات", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.background),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("التحقق من وجود تحديث جديد الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // About, Lead Developer & Contributors Credit Card (v7.0.0 «رين» / Ren)
            item {
                AtelierCard(containerColor = c.surfaceTint.copy(alpha = 0.72f), borderColor = c.primary.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                            Text("عن فاليث (VÆLITH) والمطوّر والمساهمين", style = MaterialTheme.typography.titleSmall, color = c.primary)
                        }
                        AtelierChip(
                            label = com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.DISPLAY_TAG_AR,
                            containerColor = c.primary.copy(alpha = 0.18f),
                            contentColor = c.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, c.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("المطوّر ومؤسس المشروع", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            Text(
                                text = "${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.DEVELOPER_AR} (${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.DEVELOPER_EN})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo.DISPLAY_TAG_FULL} (المعروف سابقاً باسم Moriyumi) — هوية VÆLITH المعمارية، محرر ملاحظات متقدم، قوائم مهام وكانبان وتقويم وتذكيرات محلية، تشفير AES-256-GCM للملاحظات السرية، دفاتر الحبر وقارئ PDF، بطاقات الحفظ SM-2، شجرة المهارات والأفكار، والمجموعة الشمسية التفاعلية ثلاثية الأبعاد — يعمل محلياً بالكامل بدون إذن إنترنت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.foreground,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("المساهمون في الميزات والأفكار:", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AtelierChip(label = "مروان ابلول (v7 رين)", containerColor = c.primary.copy(alpha = 0.24f), contentColor = c.primary)
                        AtelierChip(label = "morax21hp (v6 ريماي)", containerColor = c.secondary.copy(alpha = 0.24f), contentColor = c.secondary)
                        AtelierChip(label = "رانيا طلحان", containerColor = c.primary.copy(alpha = 0.18f), contentColor = c.primary)
                        AtelierChip(label = "زياد مفرح", containerColor = c.secondary.copy(alpha = 0.18f), contentColor = c.secondary)
                        AtelierChip(label = "ريان فلكي", containerColor = c.primary.copy(alpha = 0.18f), contentColor = c.primary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("مكتشفو الأخطاء وتحسين الجودة:", style = MaterialTheme.typography.labelMedium, color = c.muted)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AtelierChip(label = "محمد أمين", containerColor = c.secondary.copy(alpha = 0.18f), contentColor = c.secondary)
                        AtelierChip(label = "موسى علي", containerColor = c.primary.copy(alpha = 0.18f), contentColor = c.primary)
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
    val ctx = LocalContext.current
    val folderScope = rememberCoroutineScope()
    val folders by vm.folders.collectAsState()
    val tags by vm.tags.collectAsState()
    val summaries by vm.activeSummaries.collectAsState()
    val folderCounts = remember(summaries) { summaries.groupingBy { it.folderId }.eachCount() }
    var newFolderName by remember { mutableStateOf("") }
    var newTagName by remember { mutableStateOf("") }
    val paletteSwatches = listOf("#F2B84B", "#A882FF", "#5CD6C0", "#E87A90", "#63A4FF")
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
                val countInFolder = folderCounts[f.id] ?: 0
                AtelierCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = parseHexColor(f.colorHex, c.primary))
                            Column {
                                Text(f.name, style = MaterialTheme.typography.titleSmall, color = c.foreground)
                                Text("$countInFolder فصل/ملاحظة", style = MaterialTheme.typography.labelSmall, color = c.muted)
                            }
                        }
                        if (countInFolder > 0) {
                            TextButton(
                                onClick = {
                                    folderScope.launch {
                                        vm.compileFolderIntoBookNote(f.id, f.name)
                                        Toast.makeText(ctx, "تم تجميع «${f.name}» ككتاب منسّق في ملاحظاتك!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ) { Text("📚 كتاب", color = c.primary, style = MaterialTheme.typography.labelSmall) }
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
    recoveryKeyEnabled: Boolean = false,
    onVerifyPin: suspend (String) -> MoriyumiViewModel.PinVerifyResult,
    onTriggerBiometric: () -> Unit,
    onRecoverWithKey: (suspend (String, String) -> Result<Unit>)? = null,
) {
    val c = MoriyumiTheme.colors
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryKeyInput by remember { mutableStateOf("") }
    var recoveryNewPin by remember { mutableStateOf("") }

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
                Surface(shape = CircleShape, color = c.surfaceTint, modifier = Modifier.size(72.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = com.moryjin.moriyumi.core.ui.R.drawable.ic_vaelith_emblem),
                            contentDescription = "VÆLITH",
                            modifier = Modifier.size(46.dp),
                        )
                    }
                }
                Text(
                    text = if (recoveryMode) "استرداد خزنة VÆLITH" else "خزنة VÆLITH مقفلة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.foreground,
                )
                if (!recoveryMode) {
                    Text("أدخل الرمز السري أو استخدم البصمة للمتابعة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(12); errorMsg = null },
                        label = { Text("الرمز السري") },
                        singleLine = true,
                        enabled = !verifying,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = c.error)
                    }
                    Button(
                        enabled = !verifying && pin.isNotBlank(),
                        onClick = {
                            verifying = true
                            errorMsg = null
                            val candidate = pin
                            scope.launch {
                                val res = onVerifyPin(candidate)
                                verifying = false
                                if (!res.success) {
                                    errorMsg = res.errorMessage ?: "الرمز السري غير صحيح"
                                    pin = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.onPrimary)
                        } else {
                            Text("فتح الخزنة")
                        }
                    }
                    if (biometricEnabled) {
                        OutlinedButton(
                            enabled = !verifying,
                            onClick = onTriggerBiometric,
                            border = BorderStroke(1.dp, c.secondary),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = c.secondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فتح بالبصمة", color = c.secondary)
                        }
                    }
                    if (recoveryKeyEnabled && onRecoverWithKey != null) {
                        TextButton(onClick = { recoveryMode = true; errorMsg = null }) {
                            Text("نسيت الرمز السري؟ استخدام مفتاح الاسترداد", color = c.muted)
                        }
                    }
                } else {
                    Text("أدخل مفتاح الاسترداد ورمزاً سرياً جديداً (6 أرقام على الأقل)", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    OutlinedTextField(
                        value = recoveryKeyInput,
                        onValueChange = { recoveryKeyInput = it; errorMsg = null },
                        label = { Text("مفتاح الاسترداد") },
                        singleLine = true,
                        enabled = !verifying,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = recoveryNewPin,
                        onValueChange = { recoveryNewPin = it.filter { ch -> ch.isDigit() }.take(12); errorMsg = null },
                        label = { Text("الرمز السري الجديد (6 أرقام على الأقل)") },
                        singleLine = true,
                        enabled = !verifying,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = c.error)
                    }
                    Button(
                        enabled = !verifying && recoveryKeyInput.isNotBlank() && recoveryNewPin.length >= 6,
                        onClick = {
                            val recoverFn = onRecoverWithKey ?: return@Button
                            verifying = true
                            errorMsg = null
                            scope.launch {
                                val res = recoverFn(recoveryKeyInput.trim(), recoveryNewPin)
                                verifying = false
                                res.onFailure { err ->
                                    errorMsg = err.message ?: "مفتاح الاسترداد غير صحيح"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (verifying) "جارٍ التحقق..." else "استرداد وفتح الخزنة") }
                    TextButton(onClick = { recoveryMode = false; errorMsg = null }) {
                        Text("العودة إلى الرمز السري", color = c.muted)
                    }
                }
            }
        }
    }
}
