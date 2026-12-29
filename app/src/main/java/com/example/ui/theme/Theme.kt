package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class DostiAccent(val key: String, val label: String) {
    TEAL("teal", "Teal"),
    SAFFRON("saffron", "Saffron"),
    INDIGO("indigo", "Indigo");

    companion object {
        fun fromKey(raw: String): DostiAccent =
            entries.firstOrNull { it.key == raw } ?: TEAL
    }
}

enum class DostiThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(raw: String): DostiThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

val DostiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun lightScheme(accent: DostiAccent) = when (accent) {
    DostiAccent.TEAL -> lightColorScheme(
        primary = DostiTealPrimary,
        onPrimary = Color.White,
        primaryContainer = DostiTealSoft,
        onPrimaryContainer = DostiTealDark,
        secondary = DostiSaffron,
        onSecondary = Color.White,
        secondaryContainer = DostiSaffronSoft,
        onSecondaryContainer = Color(0xFF78350F),
        tertiary = DostiRose,
        onTertiary = Color.White,
        tertiaryContainer = DostiRoseSoft,
        onTertiaryContainer = Color(0xFF881337),
        background = LightBackground,
        onBackground = LightOnBackground,
        surface = LightSurface,
        onSurface = LightOnBackground,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
    )
    DostiAccent.SAFFRON -> lightColorScheme(
        primary = DostiSaffron,
        onPrimary = Color.White,
        primaryContainer = DostiSaffronSoft,
        onPrimaryContainer = Color(0xFF78350F),
        secondary = DostiTealPrimary,
        onSecondary = Color.White,
        secondaryContainer = DostiTealSoft,
        onSecondaryContainer = DostiTealDark,
        tertiary = DostiRose,
        onTertiary = Color.White,
        tertiaryContainer = DostiRoseSoft,
        onTertiaryContainer = Color(0xFF881337),
        background = LightBackground,
        onBackground = LightOnBackground,
        surface = LightSurface,
        onSurface = LightOnBackground,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
    )
    DostiAccent.INDIGO -> lightColorScheme(
        primary = DostiIndigo,
        onPrimary = Color.White,
        primaryContainer = DostiIndigoSoft,
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondary = DostiTealPrimary,
        onSecondary = Color.White,
        secondaryContainer = DostiTealSoft,
        onSecondaryContainer = DostiTealDark,
        tertiary = DostiRose,
        onTertiary = Color.White,
        tertiaryContainer = DostiRoseSoft,
        onTertiaryContainer = Color(0xFF881337),
        background = LightBackground,
        onBackground = LightOnBackground,
        surface = LightSurface,
        onSurface = LightOnBackground,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
    )
}

private fun darkScheme(accent: DostiAccent) = when (accent) {
    DostiAccent.TEAL -> darkColorScheme(
        primary = DostiTealBright,
        onPrimary = Color(0xFF042F2E),
        primaryContainer = Color(0xFF134E4A),
        onPrimaryContainer = DostiTealSoft,
        secondary = DostiSaffronBright,
        onSecondary = Color(0xFF451A03),
        secondaryContainer = Color(0xFF78350F),
        onSecondaryContainer = DostiSaffronSoft,
        tertiary = Color(0xFFFB7185),
        onTertiary = Color(0xFF4C0519),
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnBackground,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
    )
    DostiAccent.SAFFRON -> darkColorScheme(
        primary = DostiSaffronBright,
        onPrimary = Color(0xFF451A03),
        primaryContainer = Color(0xFF78350F),
        onPrimaryContainer = DostiSaffronSoft,
        secondary = DostiTealBright,
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = Color(0xFF134E4A),
        onSecondaryContainer = DostiTealSoft,
        tertiary = Color(0xFFFB7185),
        onTertiary = Color(0xFF4C0519),
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnBackground,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
    )
    DostiAccent.INDIGO -> darkColorScheme(
        primary = DostiIndigoBright,
        onPrimary = Color(0xFF1E1B4B),
        primaryContainer = Color(0xFF312E81),
        onPrimaryContainer = DostiIndigoSoft,
        secondary = DostiTealBright,
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = Color(0xFF134E4A),
        onSecondaryContainer = DostiTealSoft,
        tertiary = Color(0xFFFB7185),
        onTertiary = Color(0xFF4C0519),
        background = DarkBackground,
        onBackground = DarkOnBackground,
        surface = DarkSurface,
        onSurface = DarkOnBackground,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
    )
}

@Composable
fun DostiTheme(
    themeMode: DostiThemeMode = DostiThemeMode.SYSTEM,
    accent: DostiAccent = DostiAccent.TEAL,
    isUrdu: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        DostiThemeMode.SYSTEM -> isSystemInDarkTheme()
        DostiThemeMode.LIGHT -> false
        DostiThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (isDark) darkScheme(accent) else lightScheme(accent),
        typography = if (isUrdu) DostiUrduTypography else DostiTypography,
        shapes = DostiShapes,
        content = content,
    )
}
