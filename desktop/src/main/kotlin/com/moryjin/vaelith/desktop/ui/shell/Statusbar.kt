package com.moryjin.vaelith.desktop.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme

@Composable
fun Statusbar(
    wordCount: Int,
    readingMinutes: Int,
    saveStatusText: String,
    focusCountdownText: String?,
    ambientPresetLabel: String?,
    storageMode: VaultStorageMode,
    onFocusClick: () -> Unit,
    onAmbientClick: () -> Unit,
    uiScale: Float = 1.0f,
    onZoomOut: () -> Unit = {},
    onZoomIn: () -> Unit = {},
    onResetZoom: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = VaelithDesktopTheme.colors
    val modeIcon = when (storageMode) {
        VaultStorageMode.PORTABLE -> Icons.Rounded.Usb
        VaultStorageMode.STANDARD -> Icons.Rounded.VerifiedUser
    }
    val modeLabel = when (storageMode) {
        VaultStorageMode.PORTABLE -> "وضع محمول"
        VaultStorageMode.STANDARD -> "خزنة محلية مشفّرة"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface.copy(alpha = if (c.isGlass) 0.86f else 1f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(c.border),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Start side (right in RTL): vault mode, save status, word stats
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatusMetricChip(
                    icon = modeIcon,
                    text = modeLabel,
                    tint = if (storageMode == VaultStorageMode.PORTABLE) c.primary else c.success,
                )
                StatusMetricChip(
                    icon = Icons.Rounded.CheckCircleOutline,
                    text = saveStatusText,
                    tint = c.muted,
                )
                StatusMetricChip(
                    icon = Icons.AutoMirrored.Rounded.Subject,
                    text = "$wordCount كلمة • ${readingMinutes.coerceAtLeast(1)} د قراءة",
                    tint = c.muted,
                )
            }

            // End side (left in RTL): focus timer, ambient audio, release tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusActionChip(
                    icon = Icons.Rounded.Timer,
                    text = focusCountdownText ?: "جلسة التركيز",
                    highlighted = !focusCountdownText.isNullOrBlank(),
                    onClick = onFocusClick,
                )
                StatusActionChip(
                    icon = Icons.Rounded.GraphicEq,
                    text = ambientPresetLabel ?: "الأصوات الهادئة",
                    highlighted = !ambientPresetLabel.isNullOrBlank(),
                    onClick = onAmbientClick,
                )
                StatusZoomControls(
                    uiScale = uiScale,
                    onZoomOut = onZoomOut,
                    onZoomIn = onZoomIn,
                    onResetZoom = onResetZoom,
                )
                Text(
                    text = MoriyumiReleaseInfo.DISPLAY_TAG_AR,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatusMetricChip(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = VaelithDesktopTheme.colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusActionChip(
    icon: ImageVector,
    text: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        highlighted -> c.surfaceTint
        isHovered -> c.surfaceElevated
        else -> Color.Transparent
    }
    val contentColor = if (highlighted) c.primary else c.muted

    Row(
        modifier = Modifier
            .hoverable(interactionSource)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = contentColor,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusZoomControls(
    uiScale: Float,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetZoom: () -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val pct = (uiScale * 100f).toInt()
    val highlighted = pct != 100
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) c.surfaceTint else Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "تصغير الواجهة",
            tint = c.muted,
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onZoomOut),
        )
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) c.primary else c.muted,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onResetZoom)
                .padding(horizontal = 3.dp),
        )
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "تكبير الواجهة",
            tint = c.muted,
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onZoomIn),
        )
    }
}
