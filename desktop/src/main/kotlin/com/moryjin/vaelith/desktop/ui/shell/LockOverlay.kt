package com.moryjin.vaelith.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.window.WindowScope
import com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithDisplayFont
import com.moryjin.vaelith.desktop.ui.theme.VaelithEmblemCanvas
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassBackdrop
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton

/**
 * Full-screen PIN-only vault lock overlay for VÆLITH Desktop.
 * Supports Enter key submission and displays mode context (Standard vs Portable).
 */
@Composable
fun LockOverlay(
    isPortableMode: Boolean,
    errorMessage: String?,
    onUnlock: (String) -> Unit,
    windowScope: WindowScope? = null,
    onMinimize: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = VaelithDesktopTheme.colors
    var pin by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val submitUnlock = {
        val candidate = pin.trim()
        if (candidate.isNotEmpty()) {
            onUnlock(candidate)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        VaelithGlassBackdrop()

        if (windowScope != null) {
            with(windowScope) {
                WindowDraggableArea(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = MoriyumiReleaseInfo.DISPLAY_TAG_FULL,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.muted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (onMinimize != null) {
                                IconButton(onClick = onMinimize, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Minimize, contentDescription = "تصغير", tint = c.muted, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (onClose != null) {
                                IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = c.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        VaelithGlassCard(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(22.dp),
            containerColor = c.surfaceElevated,
            contentPadding = PaddingValues(28.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                VaelithEmblemCanvas(size = 56.dp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = MoriyumiReleaseInfo.BRAND_NAME,
                fontFamily = VaelithDisplayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 2.sp,
                color = c.foreground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = MoriyumiReleaseInfo.DISPLAY_TAG_AR,
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.surfaceTint,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isPortableMode) Icons.Rounded.Usb else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = c.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isPortableMode) "وضع الخزنة المحمولة — رمز PIN مطلوب" else "الخزنة مقفلة برمز PIN",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it },
                singleLine = true,
                label = { Text("رمز PIN للخزنة") },
                placeholder = { Text("أدخل رمز الدخول...") },
                visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitUnlock() },
                ),
                trailingIcon = {
                    IconButton(onClick = { pinVisible = !pinVisible }) {
                        Icon(
                            imageVector = if (pinVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (pinVisible) "إخفاء الرمز" else "إظهار الرمز",
                            tint = c.muted,
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.primary,
                    unfocusedBorderColor = c.border,
                    focusedTextColor = c.foreground,
                    unfocusedTextColor = c.foreground,
                    focusedLabelColor = c.primary,
                    unfocusedLabelColor = c.muted,
                    cursorColor = c.primary,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (
                            event.type == KeyEventType.KeyDown &&
                            (event.key == Key.Enter || event.key == Key.NumPadEnter)
                        ) {
                            submitUnlock()
                            true
                        } else {
                            false
                        }
                    },
            )

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.error.copy(alpha = 0.14f))
                        .border(1.dp, c.error.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = c.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.error,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            VaelithPrimaryButton(
                text = "فتح الخزنة",
                icon = Icons.Rounded.LockOpen,
                enabled = pin.isNotBlank(),
                onClick = submitUnlock,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
