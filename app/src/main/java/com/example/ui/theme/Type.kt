package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.FontScalePreset
import com.example.data.prefs.LumaFontStyle

val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val NunitoFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val CaveatFamily = FontFamily(Font(R.font.caveat, FontWeight.Normal))
val OswaldFamily = FontFamily(Font(R.font.oswald, FontWeight.Normal))

fun buildLumaTypography(
    fontStyle: LumaFontStyle,
    scalePreset: FontScalePreset
): Typography {
    val s = scalePreset.multiplier
    val (displayFamily, bodyFamily) = when (fontStyle) {
        LumaFontStyle.LUMA_SANS -> SpaceGroteskFamily to PlusJakartaSansFamily
        LumaFontStyle.EDITORIAL_SERIF -> PlayfairDisplayFamily to PlusJakartaSansFamily
        LumaFontStyle.CASUAL_ROUNDED -> NunitoFamily to NunitoFamily
        LumaFontStyle.MONOSPACE -> JetBrainsMonoFamily to JetBrainsMonoFamily
        LumaFontStyle.HANDWRITTEN -> CaveatFamily to PlusJakartaSansFamily
        LumaFontStyle.CONDENSED -> OswaldFamily to PlusJakartaSansFamily
    }

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (32f * s).sp,
            lineHeight = (36f * s).sp,
            letterSpacing = (-0.9f).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * s).sp,
            lineHeight = (29f * s).sp,
            letterSpacing = (-0.5f).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * s).sp,
            lineHeight = (25f * s).sp,
            letterSpacing = (-0.3f).sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (23f * s).sp,
            letterSpacing = (-0.2f).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = (-0.1f).sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * s).sp,
            lineHeight = (18.5f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (19.5f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (17f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13f * s).sp,
            lineHeight = (17f * s).sp,
            letterSpacing = 0.1f.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11.5f * s).sp,
            lineHeight = (15f * s).sp,
            letterSpacing = 0.2f.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (10.5f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.25f.sp
        )
    )
}
