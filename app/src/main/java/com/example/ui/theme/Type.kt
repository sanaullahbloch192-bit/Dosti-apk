package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

// Bundled open-licensed Nastaleeq typeface for Urdu script across all devices.
// To swap in a licensed Jameel Noori Nastaleeq TTF, place it in res/font/ and replace R.font.noto_nastaliq_urdu below.
val NastaleeqFontFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Medium),
    Font(R.font.noto_nastaliq_urdu, FontWeight.SemiBold),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Bold),
)

private val UrduUnicodeRegex = Regex("[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF]")

fun containsUrdu(text: String): Boolean = UrduUnicodeRegex.containsMatchIn(text)

fun urduAdaptedStyle(base: TextStyle, text: String, forceUrdu: Boolean = false): TextStyle {
    return if (forceUrdu || containsUrdu(text)) {
        base.copy(
            fontFamily = NastaleeqFontFamily,
            lineHeight = (base.fontSize.value * 1.95f).sp,
            letterSpacing = 0.sp,
        )
    } else {
        base
    }
}

val DostiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
)

val DostiUrduTypography = Typography(
    displayLarge = DostiTypography.displayLarge.copy(fontFamily = NastaleeqFontFamily, fontSize = 30.sp, lineHeight = 58.sp, letterSpacing = 0.sp),
    headlineLarge = DostiTypography.headlineLarge.copy(fontFamily = NastaleeqFontFamily, fontSize = 24.sp, lineHeight = 46.sp, letterSpacing = 0.sp),
    headlineMedium = DostiTypography.headlineMedium.copy(fontFamily = NastaleeqFontFamily, fontSize = 20.sp, lineHeight = 38.sp, letterSpacing = 0.sp),
    titleLarge = DostiTypography.titleLarge.copy(fontFamily = NastaleeqFontFamily, fontSize = 18.sp, lineHeight = 34.sp, letterSpacing = 0.sp),
    titleMedium = DostiTypography.titleMedium.copy(fontFamily = NastaleeqFontFamily, fontSize = 16.sp, lineHeight = 30.sp, letterSpacing = 0.sp),
    titleSmall = DostiTypography.titleSmall.copy(fontFamily = NastaleeqFontFamily, fontSize = 14.sp, lineHeight = 26.sp, letterSpacing = 0.sp),
    bodyLarge = DostiTypography.bodyLarge.copy(fontFamily = NastaleeqFontFamily, fontSize = 16.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
    bodyMedium = DostiTypography.bodyMedium.copy(fontFamily = NastaleeqFontFamily, fontSize = 14.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    bodySmall = DostiTypography.bodySmall.copy(fontFamily = NastaleeqFontFamily, fontSize = 12.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
    labelLarge = DostiTypography.labelLarge.copy(fontFamily = NastaleeqFontFamily, fontSize = 14.sp, lineHeight = 26.sp, letterSpacing = 0.sp),
    labelMedium = DostiTypography.labelMedium.copy(fontFamily = NastaleeqFontFamily, fontSize = 12.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    labelSmall = DostiTypography.labelSmall.copy(fontFamily = NastaleeqFontFamily, fontSize = 11.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
)
