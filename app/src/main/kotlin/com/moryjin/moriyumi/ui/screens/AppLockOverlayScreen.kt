package com.moryjin.moriyumi.ui.screens

import com.moryjin.moriyumi.core.model.tr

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
                    text = if (recoveryMode) tr("استرداد خزنة VÆLITH") else tr("خزنة VÆLITH مقفلة"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.foreground,
                )
                if (!recoveryMode) {
                    Text(tr("أدخل الرمز السري أو استخدم البصمة للمتابعة"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(12); errorMsg = null },
                        label = { Text(tr("الرمز السري")) },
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
                                    errorMsg = res.errorMessage ?: tr("الرمز السري غير صحيح")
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
                            Text(tr("فتح الخزنة"))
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
                            Text(tr("فتح بالبصمة"), color = c.secondary)
                        }
                    }
                    if (recoveryKeyEnabled && onRecoverWithKey != null) {
                        TextButton(onClick = { recoveryMode = true; errorMsg = null }) {
                            Text(tr("نسيت الرمز السري؟ استخدام مفتاح الاسترداد"), color = c.muted)
                        }
                    }
                } else {
                    Text(tr("أدخل مفتاح الاسترداد ورمزاً سرياً جديداً (6 أرقام على الأقل)"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    OutlinedTextField(
                        value = recoveryKeyInput,
                        onValueChange = { recoveryKeyInput = it; errorMsg = null },
                        label = { Text(tr("مفتاح الاسترداد")) },
                        singleLine = true,
                        enabled = !verifying,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = recoveryNewPin,
                        onValueChange = { recoveryNewPin = it.filter { ch -> ch.isDigit() }.take(12); errorMsg = null },
                        label = { Text(tr("الرمز السري الجديد (6 أرقام على الأقل)")) },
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
                                    errorMsg = err.message ?: tr("مفتاح الاسترداد غير صحيح")
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (verifying) tr("جارٍ التحقق...") else tr("استرداد وفتح الخزنة")) }
                    TextButton(onClick = { recoveryMode = false; errorMsg = null }) {
                        Text(tr("العودة إلى الرمز السري"), color = c.muted)
                    }
                }
            }
        }
    }
}
