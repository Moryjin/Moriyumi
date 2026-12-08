package com.moryjin.moriyumi.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme

/**
 * Moriyumi v6.0 «ريماي» — Mori Glass (Liquid Glass) Design Primitives.
 * Delivers luminous refractive edges, layered frosted translucency, and depth cues
 * consistently across Android API 24–35 while preserving contrast and 60/120fps fluidity.
 */
@Composable
fun MoriGlassBackdrop(
    modifier: Modifier = Modifier,
) {
    val c = MoriyumiTheme.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val primaryAlpha = if (c.isGlass) 0.24f else if (c.isDark) 0.10f else 0.08f
        val secondaryAlpha = if (c.isGlass) 0.18f else if (c.isDark) 0.08f else 0.06f

        // Top-end liquid prism orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.primary.copy(alpha = primaryAlpha), Color.Transparent),
                center = Offset(w * 0.84f, h * 0.12f),
                radius = w * 0.72f,
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.84f, h * 0.12f),
        )
        // Mid-start warm amber/violet refractive orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.secondary.copy(alpha = secondaryAlpha), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.56f),
                radius = w * 0.68f,
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.14f, h * 0.56f),
        )
        if (c.isGlass) {
            // Subtle bottom horizon glow for Liquid Glass depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6B7CFF).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.55f, h * 0.92f),
                    radius = w * 0.75f,
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.55f, h * 0.92f),
            )
        }
    }
}

@Composable
fun moriGlassBorderBrush(accentColor: Color = MoriyumiTheme.colors.primary): Brush {
    val c = MoriyumiTheme.colors
    val topSpec = if (c.isDark) Color.White.copy(alpha = if (c.isGlass) 0.42f else 0.22f) else Color.White.copy(alpha = 0.85f)
    val midSpec = accentColor.copy(alpha = if (c.isGlass) 0.34f else 0.20f)
    val lowSpec = if (c.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    return Brush.linearGradient(listOf(topSpec, midSpec, lowSpec))
}

@Composable
fun moriGlassFillBrush(
    baseColor: Color = MoriyumiTheme.colors.surface,
    accentTint: Color = MoriyumiTheme.colors.primary,
): Brush {
    val c = MoriyumiTheme.colors
    return if (c.isGlass) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                baseColor.copy(alpha = 0.78f),
                accentTint.copy(alpha = 0.08f),
            ),
        )
    } else if (c.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                baseColor.copy(alpha = 0.96f),
                baseColor.copy(alpha = 0.90f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                baseColor.copy(alpha = 0.96f),
            ),
        )
    }
}

@Composable
fun MoriGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = MoriyumiTheme.colors.surface,
    accentColor: Color = MoriyumiTheme.colors.primary,
    shadowElevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fillBrush = moriGlassFillBrush(containerColor, accentColor)
    val rimBrush = moriGlassBorderBrush(accentColor)
    Box(
        modifier = modifier
            .then(if (shadowElevation > 0.dp) Modifier.shadow(shadowElevation, shape, clip = false) else Modifier)
            .then(if (onClick != null) Modifier.tactilePressScale(interaction, pressedScale = 0.975f) else Modifier)
            .clip(shape)
            .background(fillBrush, shape)
            .border(BorderStroke(1.dp, rimBrush), shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

@Composable
fun MoriGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MoriyumiTheme.colors.surface,
    accentColor: Color = MoriyumiTheme.colors.primary,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    MoriGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        containerColor = containerColor,
        accentColor = accentColor,
        shadowElevation = if (MoriyumiTheme.colors.isGlass) 10.dp else 4.dp,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(contentPadding), content = content)
    }
}
