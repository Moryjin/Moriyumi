package com.moryjin.vaelith.desktop.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.awt.Cursor

/**
 * Calibrated Mori Glass radial backdrop with cached shaders (zero per-frame allocations).
 */
@Composable
fun VaelithGlassBackdrop(
    modifier: Modifier = Modifier,
) {
    val c = VaelithDesktopTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val primaryAlpha = if (c.isGlass) 0.16f else if (c.isDark) 0.08f else 0.05f
                val secondaryAlpha = if (c.isGlass) 0.10f else if (c.isDark) 0.05f else 0.04f
                val c1 = Offset(w * 0.82f, h * 0.12f)
                val r1 = (w * 0.62f).coerceAtLeast(1f)
                val b1 = Brush.radialGradient(
                    colors = listOf(c.primary.copy(alpha = primaryAlpha), Color.Transparent),
                    center = c1,
                    radius = r1,
                )
                val c2 = Offset(w * 0.16f, h * 0.72f)
                val r2 = (w * 0.56f).coerceAtLeast(1f)
                val b2 = Brush.radialGradient(
                    colors = listOf(c.secondary.copy(alpha = secondaryAlpha), Color.Transparent),
                    center = c2,
                    radius = r2,
                )
                onDrawBehind {
                    drawCircle(brush = b1, radius = r1, center = c1)
                    drawCircle(brush = b2, radius = r2, center = c2)
                }
            },
    )
}

@Composable
fun vaelithGlassBorderBrush(accentColor: Color = VaelithDesktopTheme.colors.primary): Brush {
    val c = VaelithDesktopTheme.colors
    return remember(accentColor, c.isDark, c.isGlass) {
        val topSpec = if (c.isDark) Color.White.copy(alpha = if (c.isGlass) 0.38f else 0.18f) else Color.White.copy(alpha = 0.85f)
        val midSpec = accentColor.copy(alpha = if (c.isGlass) 0.32f else 0.18f)
        val lowSpec = if (c.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
        Brush.linearGradient(listOf(topSpec, midSpec, lowSpec))
    }
}

@Composable
fun vaelithGlassFillBrush(
    baseColor: Color = VaelithDesktopTheme.colors.surface,
    accentTint: Color = VaelithDesktopTheme.colors.primary,
): Brush {
    val c = VaelithDesktopTheme.colors
    return remember(baseColor, accentTint, c.isDark, c.isGlass) {
        if (c.isGlass) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f),
                    baseColor.copy(alpha = 0.82f),
                    accentTint.copy(alpha = 0.08f),
                ),
            )
        } else if (c.isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.98f),
                    baseColor.copy(alpha = 0.92f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    baseColor.copy(alpha = 0.98f),
                ),
            )
        }
    }
}

@Composable
fun VaelithGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = VaelithDesktopTheme.colors.surface,
    accentColor: Color = VaelithDesktopTheme.colors.primary,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val fillBrush = vaelithGlassFillBrush(containerColor, accentColor)
    val rimBrush = vaelithGlassBorderBrush(accentColor)
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (c.isGlass) {
                    Modifier
                        .background(fillBrush, shape)
                        .border(BorderStroke(1.dp, rimBrush), shape)
                } else {
                    Modifier
                        .background(containerColor, shape)
                        .border(BorderStroke(1.dp, c.border), shape)
                },
            )
            .then(clickModifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

private data class EmblemPolygon(
    val color: Color,
    val points: List<Pair<Float, Float>>,
)

/**
 * Exact 17-polygon vector geometry copied 1:1 from Android `ic_vaelith_emblem.xml`
 * (64x64 viewport).
 */
private val VAELITH_EMBLEM_POLYGONS: List<EmblemPolygon> = listOf(
    EmblemPolygon(Color(0xFFF2F0F8), listOf(11.53f to 22.14f, 20.27f to 22.14f, 21.42f to 24.21f, 15.44f to 24.21f)),
    EmblemPolygon(Color(0xFFD9D7E2), listOf(11.53f to 22.14f, 15.44f to 24.21f, 23.95f to 38.93f, 22.57f to 41.69f)),
    EmblemPolygon(Color(0xFFA78BFA), listOf(15.44f to 24.21f, 18.43f to 24.21f, 25.45f to 36.28f, 23.95f to 38.93f)),
    EmblemPolygon(Color(0xFF4B3598), listOf(18.43f to 24.21f, 19.81f to 24.21f, 26.25f to 35.02f, 25.45f to 36.28f)),
    EmblemPolygon(Color(0xFFF2F0F8), listOf(52.47f to 22.14f, 43.73f to 22.14f, 42.58f to 24.21f, 48.56f to 24.21f)),
    EmblemPolygon(Color(0xFFD9D7E2), listOf(52.47f to 22.14f, 48.56f to 24.21f, 40.05f to 38.93f, 41.43f to 41.69f)),
    EmblemPolygon(Color(0xFFA78BFA), listOf(48.56f to 24.21f, 45.57f to 24.21f, 38.56f to 36.28f, 40.05f to 38.93f)),
    EmblemPolygon(Color(0xFF4B3598), listOf(45.57f to 24.21f, 44.19f to 24.21f, 37.75f to 35.02f, 38.56f to 36.28f)),
    EmblemPolygon(Color(0xFFF2F0F8), listOf(33.61f to 28.58f, 42.12f to 15.24f, 46.72f to 12.94f, 35.22f to 31.34f)),
    EmblemPolygon(Color(0xFFA78BFA), listOf(35.22f to 31.34f, 46.72f to 12.94f, 45.80f to 18.23f, 36.94f to 34.10f)),
    EmblemPolygon(Color(0xFF7A5CE0), listOf(36.94f to 34.10f, 45.80f to 18.23f, 45.00f to 19.61f, 36.25f to 35.25f)),
    EmblemPolygon(Color(0xFFC7B5FF), listOf(17.28f to 12.94f, 21.88f to 15.24f, 37.75f to 41.69f, 35.45f to 41.69f)),
    EmblemPolygon(Color(0xFFF2F0F8), listOf(17.28f to 12.94f, 35.45f to 41.69f, 32.92f to 41.69f, 18.20f to 18.23f)),
    EmblemPolygon(Color(0xFFA78BFA), listOf(35.45f to 41.69f, 37.75f to 41.69f, 32.00f to 51.58f, 32.00f to 47.67f)),
    EmblemPolygon(Color(0xFF7A5CE0), listOf(32.92f to 41.69f, 35.45f to 41.69f, 32.00f to 47.67f, 32.00f to 44.91f)),
    EmblemPolygon(Color(0xFFD9D7E2), listOf(32.00f to 51.58f, 25.10f to 40.08f, 26.94f to 37.09f, 32.00f to 45.60f)),
    EmblemPolygon(Color(0xFFF2F0F8), listOf(26.94f to 37.09f, 28.09f to 38.93f, 32.00f to 45.60f, 32.00f to 48.13f)),
)

/**
 * Custom vector VÆLITH crystal emblem drawn in Compose [Canvas], matching Android's
 * `ic_vaelith_emblem.xml` facet-for-facet.
 */
@Composable
fun VaelithEmblemCanvas(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 64f
        val sy = this.size.height / 64f
        val path = Path()
        for (poly in VAELITH_EMBLEM_POLYGONS) {
            path.reset()
            val first = poly.points.first()
            path.moveTo(first.first * sx, first.second * sy)
            for (i in 1 until poly.points.size) {
                val pt = poly.points[i]
                path.lineTo(pt.first * sx, pt.second * sy)
            }
            path.close()
            drawPath(path = path, color = poly.color)
        }
    }
}

@Composable
fun VaelithIconPill(
    icon: ImageVector,
    label: String? = null,
    contentDescription: String? = label,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val c = VaelithDesktopTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val containerColor = when {
        active -> c.surfaceTint
        isHovered && onClick != null -> c.surfaceElevated
        else -> c.surface.copy(alpha = if (c.isGlass) 0.72f else 1f)
    }
    val borderColor = if (active) c.primary.copy(alpha = 0.65f) else c.border
    val contentColor = if (active) c.primary else c.foreground

    Surface(
        modifier = modifier
            .hoverable(interactionSource)
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (label.isNullOrBlank()) 8.dp else 10.dp,
                vertical = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun VaelithPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = VaelithDesktopTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.primary,
            contentColor = c.onPrimary,
            disabledContainerColor = c.surfaceElevated,
            disabledContentColor = c.muted,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * RTL-aware desktop split pane with a draggable vertical divider clamped between
 * [minStartWidth] and [maxStartWidth].
 */
@Composable
fun ResizableSplitPane(
    initialStartWidth: Dp = 300.dp,
    minStartWidth: Dp = 200.dp,
    maxStartWidth: Dp = 520.dp,
    modifier: Modifier = Modifier,
    startPane: @Composable BoxScope.() -> Unit,
    endPane: @Composable BoxScope.() -> Unit,
) {
    val c = VaelithDesktopTheme.colors
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var startWidth by remember(initialStartWidth, minStartWidth, maxStartWidth) {
        mutableStateOf(initialStartWidth.coerceIn(minStartWidth, maxStartWidth))
    }
    var isDragging by remember { mutableStateOf(false) }
    val dividerInteraction = remember { MutableInteractionSource() }
    val isHovered by dividerInteraction.collectIsHoveredAsState()
    val resizeCursor = remember { PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)) }

    Row(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .width(startWidth)
                .fillMaxHeight(),
            content = startPane,
        )

        Box(
            modifier = Modifier
                .width(6.dp)
                .fillMaxHeight()
                .hoverable(dividerInteraction)
                .pointerHoverIcon(resizeCursor)
                .pointerInput(layoutDirection, minStartWidth, maxStartWidth) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val directionSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                            val deltaDp = with(density) { (dragAmount * directionSign).toDp() }
                            startWidth = (startWidth + deltaDp).coerceIn(minStartWidth, maxStartWidth)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(if (isDragging || isHovered) 2.dp else 1.dp)
                    .fillMaxHeight()
                    .background(
                        if (isDragging || isHovered) c.primary.copy(alpha = 0.85f) else c.border,
                    ),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            content = endPane,
        )
    }
}
