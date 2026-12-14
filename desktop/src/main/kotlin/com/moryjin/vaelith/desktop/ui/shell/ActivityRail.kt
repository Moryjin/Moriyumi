package com.moryjin.vaelith.desktop.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.vaelith.desktop.state.DesktopStudio
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme

fun desktopStudioIcon(studio: DesktopStudio): ImageVector = when (studio) {
    DesktopStudio.NOTES -> Icons.Rounded.Description
    DesktopStudio.CALENDAR_KANBAN -> Icons.Rounded.CalendarMonth
    DesktopStudio.IDEA_FOREST -> Icons.Rounded.Park
    DesktopStudio.SOLAR_SYSTEM -> Icons.Rounded.Public
    DesktopStudio.KNOWLEDGE_GRAPH -> Icons.Rounded.Hub
    DesktopStudio.DIAGRAMS -> Icons.Rounded.AccountTree
    DesktopStudio.INK_NOTEBOOK -> Icons.Rounded.Draw
    DesktopStudio.PDF_VIEWER -> Icons.Rounded.PictureAsPdf
    DesktopStudio.FLASHCARDS -> Icons.Rounded.Style
    DesktopStudio.FOCUS -> Icons.Rounded.Timer
    DesktopStudio.ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
    DesktopStudio.ORGANIZE -> Icons.Rounded.FolderCopy
    DesktopStudio.TRASH -> Icons.Rounded.DeleteOutline
    DesktopStudio.SETTINGS -> Icons.Rounded.Settings
}

private val PRIMARY_RAIL_STUDIOS = listOf(
    DesktopStudio.NOTES,
    DesktopStudio.CALENDAR_KANBAN,
    DesktopStudio.IDEA_FOREST,
    DesktopStudio.SOLAR_SYSTEM,
    DesktopStudio.KNOWLEDGE_GRAPH,
    DesktopStudio.DIAGRAMS,
    DesktopStudio.INK_NOTEBOOK,
    DesktopStudio.PDF_VIEWER,
    DesktopStudio.FLASHCARDS,
    DesktopStudio.FOCUS,
    DesktopStudio.ACHIEVEMENTS,
)

private val FOOTER_RAIL_STUDIOS = listOf(
    DesktopStudio.ORGANIZE,
    DesktopStudio.TRASH,
    DesktopStudio.SETTINGS,
)

@Composable
fun ActivityRail(
    activeStudio: DesktopStudio?,
    notesCount: Int,
    trashCount: Int,
    unseenAchievements: Int,
    onSelectStudio: (DesktopStudio) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VaelithDesktopTheme.colors

    Row(
        modifier = modifier
            .width(62.dp)
            .fillMaxHeight()
            .background(c.surface.copy(alpha = if (c.isGlass) 0.78f else 1f)),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PRIMARY_RAIL_STUDIOS.forEach { studio ->
                    val badgeCount = when (studio) {
                        DesktopStudio.NOTES -> notesCount
                        DesktopStudio.ACHIEVEMENTS -> unseenAchievements
                        else -> 0
                    }
                    val accentBadge = studio == DesktopStudio.ACHIEVEMENTS && unseenAchievements > 0
                    ActivityRailItem(
                        studio = studio,
                        selected = activeStudio == studio,
                        badgeCount = badgeCount,
                        highlightBadge = accentBadge,
                        onClick = { onSelectStudio(studio) },
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                thickness = 1.dp,
                color = c.border,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FOOTER_RAIL_STUDIOS.forEach { studio ->
                    val badgeCount = if (studio == DesktopStudio.TRASH) trashCount else 0
                    ActivityRailItem(
                        studio = studio,
                        selected = activeStudio == studio,
                        badgeCount = badgeCount,
                        highlightBadge = false,
                        onClick = { onSelectStudio(studio) },
                    )
                }
            }
        }

        // End divider separating rail from workspace canvas
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(c.border),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActivityRailItem(
    studio: DesktopStudio,
    selected: Boolean,
    badgeCount: Int,
    highlightBadge: Boolean,
    onClick: () -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val itemBg = when {
        selected -> c.surfaceTint
        isHovered -> c.surfaceElevated
        else -> Color.Transparent
    }
    val iconTint = when {
        selected -> c.primary
        isHovered -> c.foreground
        else -> c.muted
    }

    TooltipArea(
        tooltip = {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = c.surfaceElevated,
                shadowElevation = 6.dp,
                modifier = Modifier.border(1.dp, c.border, RoundedCornerShape(8.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = studio.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.foreground,
                    )
                    if (studio.shortcutHint.isNotBlank()) {
                        Text(
                            text = studio.shortcutHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.muted,
                        )
                    }
                }
            }
        },
        delayMillis = 350,
        tooltipPlacement = TooltipPlacement.CursorPoint(
            offset = DpOffset((-12).dp, 8.dp),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .hoverable(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(3.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(c.primary),
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(itemBg)
                    .then(
                        if (selected) {
                            Modifier.border(1.dp, c.primary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = desktopStudioIcon(studio),
                    contentDescription = studio.labelAr,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )

                if (badgeCount > 0) {
                    val badgeText = if (badgeCount > 99) "99+" else badgeCount.toString()
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (highlightBadge) c.primary else c.surfaceElevated)
                            .border(
                                width = 1.dp,
                                color = if (highlightBadge) c.primary else c.border,
                                shape = CircleShape,
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (highlightBadge) c.onPrimary else c.foreground,
                        )
                    }
                }
            }
        }
    }
}
