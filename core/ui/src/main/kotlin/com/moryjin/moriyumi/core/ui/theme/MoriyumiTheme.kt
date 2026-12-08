package com.moryjin.moriyumi.core.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.ui.R

val MoriyumiBodyFont = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

val MoriyumiDisplayFont = FontFamily(
    Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold),
)

@Immutable
data class MoriyumiPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceTint: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val secondarySoft: Color,
    val foreground: Color,
    val muted: Color,
    val border: Color,
    val success: Color,
    val error: Color,
    val isDark: Boolean,
    val isGlass: Boolean = false,
)

/**
 * Moriyumi v6.0 «ريماي» Signature Liquid Glass — "موري غلاس" (Mori Glass).
 */
private val MoriGlass = MoriyumiPalette(
    background = Color(0xFF070C18),
    surface = Color(0xB8141E33),
    surfaceElevated = Color(0xCC1C2A45),
    surfaceTint = Color(0xCC172C42),
    primary = Color(0xFF7BE3FF),
    onPrimary = Color(0xFF041A24),
    secondary = Color(0xFFF5C469),
    secondarySoft = Color(0x402C2415),
    foreground = Color(0xFFF4F8FF),
    muted = Color(0xFFA7B7D4),
    border = Color(0x559FD8FF),
    success = Color(0xFF66E6B0),
    error = Color(0xFFFF8EA1),
    isDark = true,
    isGlass = true,
)

/**
 * Moriyumi Signature Identity — "حبر الليل والعنبر" (Ink & Amber Atelier).
 */
private val AtelierDark = MoriyumiPalette(
    background = Color(0xFF0D0E12),
    surface = Color(0xFF161820),
    surfaceElevated = Color(0xFF20232E),
    surfaceTint = Color(0xFF262015),
    primary = Color(0xFFF2B84B),
    onPrimary = Color(0xFF1B1406),
    secondary = Color(0xFF5CD6C0),
    secondarySoft = Color(0xFF152928),
    foreground = Color(0xFFF4F3EE),
    muted = Color(0xFFA6AAB5),
    border = Color(0xFF2B2F3D),
    success = Color(0xFF62D89C),
    error = Color(0xFFFF8F8F),
    isDark = true,
)

/**
 * Obsidian-Inspired Identity — "بنفسجي أوبسيديان" (Obsidian Violet Graphite).
 */
private val ObsidianViolet = MoriyumiPalette(
    background = Color(0xFF121218),
    surface = Color(0xFF1B1B25),
    surfaceElevated = Color(0xFF242434),
    surfaceTint = Color(0xFF2A2144),
    primary = Color(0xFFA882FF),
    onPrimary = Color(0xFF140D26),
    secondary = Color(0xFF63E2D4),
    secondarySoft = Color(0xFF162B2D),
    foreground = Color(0xFFF3F1FA),
    muted = Color(0xFFA2A0B8),
    border = Color(0xFF302E44),
    success = Color(0xFF6BE0A5),
    error = Color(0xFFFF8E9E),
    isDark = true,
)

private val PaperStudioLight = MoriyumiPalette(
    background = Color(0xFFF8F5EE),
    surface = Color(0xFFFFFDF9),
    surfaceElevated = Color(0xFFEFE9DC),
    surfaceTint = Color(0xFFF9EED8),
    primary = Color(0xFFB57414),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF1A7A6E),
    secondarySoft = Color(0xFFE3F2EF),
    foreground = Color(0xFF181A20),
    muted = Color(0xFF585D6A),
    border = Color(0xFFE2DACA),
    success = Color(0xFF1E7B52),
    error = Color(0xFFC23B3B),
    isDark = false,
)

private val ObsidianAmoled = AtelierDark.copy(
    background = Color(0xFF040507),
    surface = Color(0xFF0E1016),
    surfaceElevated = Color(0xFF171A24),
    border = Color(0xFF232734),
)

val LocalMoriyumiColors = staticCompositionLocalOf { AtelierDark }
val LocalReduceMotion = staticCompositionLocalOf { false }

object MoriyumiTheme {
    val colors: MoriyumiPalette
        @Composable get() = LocalMoriyumiColors.current

    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current
}

private val MoriyumiTypography = Typography(
    headlineLarge = TextStyle(fontFamily = MoriyumiDisplayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 35.sp),
    headlineMedium = TextStyle(fontFamily = MoriyumiDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = MoriyumiDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = MoriyumiDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = MoriyumiBodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
private fun animatedColor(target: Color, reduceMotion: Boolean): Color {
    if (reduceMotion) return target
    val color by animateColorAsState(targetValue = target, animationSpec = tween(durationMillis = 360), label = "themeColor")
    return color
}

@Composable
fun MoriyumiAppTheme(
    mode: MoriyumiThemeMode = MoriyumiThemeMode.MORI_GLASS,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val target = when (mode) {
        MoriyumiThemeMode.MORI_GLASS -> MoriGlass
        MoriyumiThemeMode.DARK -> AtelierDark
        MoriyumiThemeMode.OBSIDIAN_VIOLET -> ObsidianViolet
        MoriyumiThemeMode.LIGHT -> PaperStudioLight
        MoriyumiThemeMode.AMOLED -> ObsidianAmoled
    }

    val palette = MoriyumiPalette(
        background = animatedColor(target.background, reduceMotion),
        surface = animatedColor(target.surface, reduceMotion),
        surfaceElevated = animatedColor(target.surfaceElevated, reduceMotion),
        surfaceTint = animatedColor(target.surfaceTint, reduceMotion),
        primary = animatedColor(target.primary, reduceMotion),
        onPrimary = animatedColor(target.onPrimary, reduceMotion),
        secondary = animatedColor(target.secondary, reduceMotion),
        secondarySoft = animatedColor(target.secondarySoft, reduceMotion),
        foreground = animatedColor(target.foreground, reduceMotion),
        muted = animatedColor(target.muted, reduceMotion),
        border = animatedColor(target.border, reduceMotion),
        success = animatedColor(target.success, reduceMotion),
        error = animatedColor(target.error, reduceMotion),
        isDark = target.isDark,
        isGlass = target.isGlass,
    )

    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = Color(0xFF061E1A),
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.surface,
            onSurface = palette.foreground,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.error,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.surface,
            onSurface = palette.foreground,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.error,
        )
    }

    CompositionLocalProvider(
        LocalMoriyumiColors provides palette,
        LocalReduceMotion provides reduceMotion,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MoriyumiTypography,
            content = content,
        )
    }
}

fun parseHexColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return fallback
    return when (clean.length) {
        6 -> Color(0xFF000000L or parsed)
        8 -> Color(parsed)
        else -> fallback
    }
}
