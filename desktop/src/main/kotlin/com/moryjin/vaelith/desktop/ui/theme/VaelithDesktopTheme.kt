package com.moryjin.vaelith.desktop.ui.theme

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode

/**
 * VÆLITH Official 3-Layer Color Primitives (Primitive -> Semantic -> Component).
 * Mirrors Android `VaelithTokens.kt` 1:1.
 * Brand Identity: Obsidian Black, Royal Violet, Platinum Silver, Midnight Blue, Soft Ivory.
 */
object VaelithPrimitives {
    val Obsidian950 = Color(0xFF05050A)
    val Obsidian900 = Color(0xFF101019)
    val Obsidian850 = Color(0xFF141522)
    val Midnight800 = Color(0xFF171B31)
    val Midnight700 = Color(0xFF212642)
    val Midnight600 = Color(0xFF2D3354)

    val Violet300 = Color(0xFFC7B5FF)
    val Violet400 = Color(0xFFA78BFA)
    val Violet500 = Color(0xFF8A6AE8)
    val Violet600 = Color(0xFF6D4AE6)

    val Platinum50 = Color(0xFFF2F0F8)
    val Platinum200 = Color(0xFFD9D7E2)
    val Platinum400 = Color(0xFF9E9BB2)
    val Platinum600 = Color(0xFF565368)

    val Ivory50 = Color(0xFFF7F4EE)
    val Ivory100 = Color(0xFFE8E2D8)
    val Ivory200 = Color(0xFFD8D0C2)

    val Emerald400 = Color(0xFF5AD9A8)
    val Emerald700 = Color(0xFF1A7A58)
    val Crimson400 = Color(0xFFF4839A)
    val Crimson700 = Color(0xFFBA2F4B)
}

val VaelithBodyFont: FontFamily = FontFamily(
    Font(resource = "fonts/ibm_plex_sans_arabic_regular.ttf", weight = FontWeight.Normal),
    Font(resource = "fonts/ibm_plex_sans_arabic_medium.ttf", weight = FontWeight.Medium),
    Font(resource = "fonts/ibm_plex_sans_arabic_semibold.ttf", weight = FontWeight.SemiBold),
    Font(resource = "fonts/ibm_plex_sans_arabic_bold.ttf", weight = FontWeight.Bold),
)

val VaelithDisplayFont: FontFamily = FontFamily(
    Font(resource = "fonts/readex_pro_semibold.ttf", weight = FontWeight.SemiBold),
    Font(resource = "fonts/readex_pro_bold.ttf", weight = FontWeight.Bold),
)

@Immutable
data class VaelithDesktopPalette(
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
 * VÆLITH Signature Glass — Obsidian Black, Midnight Blue, Royal Violet & Platinum Silver.
 */
private val MoriGlassPalette = VaelithDesktopPalette(
    background = VaelithPrimitives.Obsidian900,
    surface = Color(0xCC171B31),
    surfaceElevated = Color(0xE0212642),
    surfaceTint = Color(0xD9231E3D),
    primary = VaelithPrimitives.Violet400,
    onPrimary = VaelithPrimitives.Obsidian900,
    secondary = VaelithPrimitives.Platinum200,
    secondarySoft = Color(0x33D9D7E2),
    foreground = VaelithPrimitives.Platinum50,
    muted = VaelithPrimitives.Platinum400,
    border = Color(0x4DD9D7E2),
    success = VaelithPrimitives.Emerald400,
    error = VaelithPrimitives.Crimson400,
    isDark = true,
    isGlass = true,
)

/**
 * VÆLITH Obsidian — Timeless solid architectural dark surface with Soft Ivory ink.
 */
private val AtelierDarkPalette = VaelithDesktopPalette(
    background = VaelithPrimitives.Obsidian900,
    surface = VaelithPrimitives.Midnight800,
    surfaceElevated = VaelithPrimitives.Midnight700,
    surfaceTint = Color(0xFF211C38),
    primary = VaelithPrimitives.Violet400,
    onPrimary = VaelithPrimitives.Obsidian900,
    secondary = VaelithPrimitives.Ivory100,
    secondarySoft = Color(0xFF262432),
    foreground = VaelithPrimitives.Ivory100,
    muted = VaelithPrimitives.Platinum400,
    border = Color(0xFF2A2E47),
    success = VaelithPrimitives.Emerald400,
    error = VaelithPrimitives.Crimson400,
    isDark = true,
)

/**
 * VÆLITH Midnight — Deep celestial blue-obsidian studio for long-form focus.
 */
private val ObsidianVioletPalette = VaelithDesktopPalette(
    background = Color(0xFF0C1022),
    surface = VaelithPrimitives.Midnight800,
    surfaceElevated = VaelithPrimitives.Midnight700,
    surfaceTint = Color(0xFF241E42),
    primary = VaelithPrimitives.Violet300,
    onPrimary = VaelithPrimitives.Obsidian900,
    secondary = VaelithPrimitives.Platinum200,
    secondarySoft = Color(0xFF1E233C),
    foreground = VaelithPrimitives.Platinum50,
    muted = VaelithPrimitives.Platinum400,
    border = VaelithPrimitives.Midnight600,
    success = VaelithPrimitives.Emerald400,
    error = VaelithPrimitives.Crimson400,
    isDark = true,
)

/**
 * VÆLITH Ivory — Warm luxury stone & paper daylight theme (WCAG AA verified).
 */
private val PaperStudioLightPalette = VaelithDesktopPalette(
    background = VaelithPrimitives.Ivory50,
    surface = Color(0xFFFCFBF8),
    surfaceElevated = VaelithPrimitives.Ivory100,
    surfaceTint = Color(0xFFEDE8FA),
    primary = VaelithPrimitives.Violet600,
    onPrimary = Color.White,
    secondary = VaelithPrimitives.Midnight800,
    secondarySoft = Color(0xFFE7E8F2),
    foreground = VaelithPrimitives.Obsidian900,
    muted = VaelithPrimitives.Platinum600,
    border = VaelithPrimitives.Ivory200,
    success = VaelithPrimitives.Emerald700,
    error = VaelithPrimitives.Crimson700,
    isDark = false,
)

/**
 * Microsoft Office Word Classic — Royal Blue ribbon (#185ABD), neutral gray canvas (#F3F2F1),
 * and bright white document sheet (#FFFFFF).
 */
private val OfficeWordPalette = VaelithDesktopPalette(
    background = Color(0xFFF3F2F1),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEBEAE8),
    surfaceTint = Color(0xFFE5EFFA),
    primary = Color(0xFF185ABD),
    onPrimary = Color.White,
    secondary = Color(0xFF2B579A),
    secondarySoft = Color(0xFFDAE6F5),
    foreground = Color(0xFF1B1A19),
    muted = Color(0xFF605E5C),
    border = Color(0xFFD2D0CE),
    success = Color(0xFF107C10),
    error = Color(0xFFA4262C),
    isDark = false,
)

/**
 * VÆLITH OLED Void — Pure Obsidian950 background for ultra-deep contrast.
 */
private val ObsidianAmoledPalette = AtelierDarkPalette.copy(
    background = VaelithPrimitives.Obsidian950,
    surface = VaelithPrimitives.Obsidian900,
    surfaceElevated = VaelithPrimitives.Midnight800,
    border = Color(0xFF232538),
)

fun paletteForMode(mode: MoriyumiThemeMode): VaelithDesktopPalette = when (mode) {
    MoriyumiThemeMode.MORI_GLASS -> MoriGlassPalette
    MoriyumiThemeMode.DARK -> AtelierDarkPalette
    MoriyumiThemeMode.OBSIDIAN_VIOLET -> ObsidianVioletPalette
    MoriyumiThemeMode.LIGHT -> PaperStudioLightPalette
    MoriyumiThemeMode.OFFICE_WORD -> OfficeWordPalette
    MoriyumiThemeMode.AMOLED -> ObsidianAmoledPalette
}

val LocalVaelithColors = staticCompositionLocalOf { MoriGlassPalette }
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalUiScale = staticCompositionLocalOf { 1.0f }

object VaelithDesktopTheme {
    val colors: VaelithDesktopPalette
        @Composable get() = LocalVaelithColors.current

    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current

    val uiScale: Float
        @Composable get() = LocalUiScale.current
}

private val VaelithDesktopTypography = Typography(
    headlineLarge = TextStyle(fontFamily = VaelithDisplayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 35.sp),
    headlineMedium = TextStyle(fontFamily = VaelithDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = VaelithDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = VaelithDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = VaelithBodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
private fun animatedThemeColor(target: Color, reduceMotion: Boolean): Color {
    if (reduceMotion) return target
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 320),
        label = "vaelithDesktopThemeColor",
    )
    return color
}

@Composable
fun VaelithDesktopTheme(
    mode: MoriyumiThemeMode = MoriyumiThemeMode.MORI_GLASS,
    reduceMotion: Boolean = false,
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val baseDensity = LocalDensity.current
    val clampedScale = uiScale.coerceIn(0.75f, 1.40f)
    val scaledDensity = Density(
        density = baseDensity.density * clampedScale,
        fontScale = baseDensity.fontScale,
    )
    val target = paletteForMode(mode)

    val palette = VaelithDesktopPalette(
        background = animatedThemeColor(target.background, reduceMotion),
        surface = animatedThemeColor(target.surface, reduceMotion),
        surfaceElevated = animatedThemeColor(target.surfaceElevated, reduceMotion),
        surfaceTint = animatedThemeColor(target.surfaceTint, reduceMotion),
        primary = animatedThemeColor(target.primary, reduceMotion),
        onPrimary = animatedThemeColor(target.onPrimary, reduceMotion),
        secondary = animatedThemeColor(target.secondary, reduceMotion),
        secondarySoft = animatedThemeColor(target.secondarySoft, reduceMotion),
        foreground = animatedThemeColor(target.foreground, reduceMotion),
        muted = animatedThemeColor(target.muted, reduceMotion),
        border = animatedThemeColor(target.border, reduceMotion),
        success = animatedThemeColor(target.success, reduceMotion),
        error = animatedThemeColor(target.error, reduceMotion),
        isDark = target.isDark,
        isGlass = target.isGlass,
    )

    val colorScheme = if (palette.isDark) {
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
        LocalVaelithColors provides palette,
        LocalReduceMotion provides reduceMotion,
        LocalUiScale provides clampedScale,
        LocalDensity provides scaledDensity,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VaelithDesktopTypography,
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
