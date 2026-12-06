package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.prefs.AccentPalette

// Architectural Minimalist Light Canvas
val PorcelainBg = Color(0xFFF6F6F4)
val PureCardSurface = Color(0xFFFFFFFF)
val SoftSurfaceVariant = Color(0xFFEDEDEA)
val SubtleBorderLight = Color(0xFFE3E3DF)
val CharcoalText = Color(0xFF101216)
val MutedTextLight = Color(0xFF666B73)

// True Sleek Obsidian Dark Canvas (OLED battery-friendly)
val DeepInkBg = Color(0xFF090B0E)
val ElevatedDarkCard = Color(0xFF12151B)
val DarkSurfaceVariant = Color(0xFF1B1F28)
val SubtleBorderDark = Color(0xFF262B36)
val IvoryTextDark = Color(0xFFF5F6FA)
val MutedTextDark = Color(0xFF939AA8)

// Semantic Status & Precision Accents
val LumaEmerald = Color(0xFF10B981)
val LumaRoyalBlue = Color(0xFF3B82F6)
val LumaSkyBlue = Color(0xFF0EA5E9)
val LumaTeal = Color(0xFF14B8A6)
val LumaViolet = Color(0xFF8B5CF6)
val LumaLavender = Color(0xFFA78BFA)
val LumaCoral = Color(0xFFF46B55)
val LumaWarmOrange = Color(0xFFF59E0B)
val LumaSoftPink = Color(0xFFEC4899)
val LumaNeutralGrey = Color(0xFF64748B)
val LumaAmber = Color(0xFFEAB308)
val LumaDanger = Color(0xFFEF4444)

fun parseHexColor(hex: String?, fallback: Color = LumaEmerald): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    } catch (_: Exception) {
        fallback
    }
}

fun buildLumaColorScheme(palette: AccentPalette, darkTheme: Boolean): ColorScheme {
    val (lightPrimary, lightSecondary, lightTertiary, darkPrimary, darkSecondary, darkTertiary) = when (palette) {
        AccentPalette.EUCALYPTUS -> AccentSpec(
            Color(0xFF111815), Color(0xFF0F766E), Color(0xFFE07A5F),
            Color(0xFF4ADE80), Color(0xFF38BDF8), Color(0xFFFB923C)
        )
        AccentPalette.ROYAL_BLUE -> AccentSpec(
            Color(0xFF2563EB), Color(0xFF0D9488), Color(0xFF7C3AED),
            Color(0xFF60A5FA), Color(0xFF2DD4BF), Color(0xFFA78BFA)
        )
        AccentPalette.SKY_TEAL -> AccentSpec(
            Color(0xFF0284C7), Color(0xFF0D9488), Color(0xFFF43F5E),
            Color(0xFF38BDF8), Color(0xFF2DD4BF), Color(0xFFFB7185)
        )
        AccentPalette.SOFT_LAVENDER -> AccentSpec(
            Color(0xFF6D28D9), Color(0xFF0EA5E9), Color(0xFFEC4899),
            Color(0xFFA78BFA), Color(0xFF38BDF8), Color(0xFFF472B6)
        )
        AccentPalette.WARM_TERRACOTTA -> AccentSpec(
            Color(0xFFC2410C), Color(0xFF0F766E), Color(0xFFD97706),
            Color(0xFFFB923C), Color(0xFF34D399), Color(0xFFFBBF24)
        )
        AccentPalette.CORAL_ROSE -> AccentSpec(
            Color(0xFFE11D48), Color(0xFF2563EB), Color(0xFFD97706),
            Color(0xFFFB7185), Color(0xFF60A5FA), Color(0xFFFBBF24)
        )
        AccentPalette.COBALT_AMBER -> AccentSpec(
            Color(0xFF1D4ED8), Color(0xFFD97706), Color(0xFF0D9488),
            Color(0xFF60A5FA), Color(0xFFFBBF24), Color(0xFF2DD4BF)
        )
        AccentPalette.PLUM_GOLD -> AccentSpec(
            Color(0xFF7E22CE), Color(0xFFCA8A04), Color(0xFF0D9488),
            Color(0xFFC084FC), Color(0xFFFACC15), Color(0xFF2DD4BF)
        )
    }

    return if (darkTheme) {
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = Color(0xFF090B0E),
            primaryContainer = darkPrimary.copy(alpha = 0.16f),
            onPrimaryContainer = darkPrimary,
            secondary = darkSecondary,
            onSecondary = Color(0xFF090B0E),
            secondaryContainer = darkSecondary.copy(alpha = 0.16f),
            onSecondaryContainer = darkSecondary,
            tertiary = darkTertiary,
            onTertiary = Color(0xFF090B0E),
            tertiaryContainer = darkTertiary.copy(alpha = 0.16f),
            onTertiaryContainer = darkTertiary,
            background = DeepInkBg,
            onBackground = IvoryTextDark,
            surface = ElevatedDarkCard,
            onSurface = IvoryTextDark,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = MutedTextDark,
            surfaceContainerLowest = DeepInkBg,
            surfaceContainerLow = Color(0xFF0E1015),
            surfaceContainer = ElevatedDarkCard,
            surfaceContainerHigh = DarkSurfaceVariant,
            surfaceContainerHighest = Color(0xFF222733),
            outline = SubtleBorderDark,
            outlineVariant = SubtleBorderDark.copy(alpha = 0.65f),
            error = Color(0xFFF87171),
            onError = Color(0xFF1F0909)
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lightPrimary.copy(alpha = 0.09f),
            onPrimaryContainer = lightPrimary,
            secondary = lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = lightSecondary.copy(alpha = 0.10f),
            onSecondaryContainer = lightSecondary,
            tertiary = lightTertiary,
            onTertiary = Color.White,
            tertiaryContainer = lightTertiary.copy(alpha = 0.11f),
            onTertiaryContainer = lightTertiary,
            background = PorcelainBg,
            onBackground = CharcoalText,
            surface = PureCardSurface,
            onSurface = CharcoalText,
            surfaceVariant = SoftSurfaceVariant,
            onSurfaceVariant = MutedTextLight,
            surfaceContainerLowest = PureCardSurface,
            surfaceContainerLow = Color(0xFFFBFBF9),
            surfaceContainer = PorcelainBg,
            surfaceContainerHigh = SoftSurfaceVariant,
            surfaceContainerHighest = Color(0xFFE7E7E3),
            outline = SubtleBorderLight,
            outlineVariant = SubtleBorderLight.copy(alpha = 0.7f),
            error = LumaDanger,
            onError = Color.White
        )
    }
}

private data class AccentSpec(
    val lp: Color,
    val ls: Color,
    val lt: Color,
    val dp: Color,
    val ds: Color,
    val dt: Color
)
