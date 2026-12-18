package com.musx.player.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class MusxColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val divider: Color,
    val isDark: Boolean,
    val cardBorder: Color = if (isDark) Color(0x14FFFFFF) else Color(0x12000000),
    val error: Color = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30),
    // Aurora is Musx's only color accent, reserved for active playback, progress, and live states.
    val auroraStart: Color = MusxIdentity.AuroraStart,
    val auroraMid: Color = MusxIdentity.AuroraMid,
    val auroraEnd: Color = MusxIdentity.AuroraEnd,
)

val MusxDarkColors = MusxColors(
    background = Color(0xFF000000),
    surface = Color(0xFF121214),
    surfaceVariant = Color(0xFF1C1C20),
    surfaceElevated = Color(0xFF26262B),
    surfaceBorder = Color(0xFF323238),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB3B3B3),
    textTertiary = Color(0xFF73737B),
    accent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFF28282E),
    onAccent = Color(0xFF000000),
    divider = Color(0xFF28282E),
    isDark = true,
    error = Color(0xFFFF453A),
)

val MusxLightColors = MusxColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F6F8),
    surfaceVariant = Color(0xFFEFEFF4),
    surfaceElevated = Color(0xFFEFEFF4),
    surfaceBorder = Color(0xFFE0E0E6),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF5C5C62),
    textTertiary = Color(0xFF8E8E94),
    accent = Color(0xFF000000),
    accentContainer = Color(0xFFE6E6EC),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFFE5E5EA),
    isDark = false,
    error = Color(0xFFFF3B30),
)

/**
 * Derives Material 3's full [ColorScheme]—including every `surfaceContainer*` and
 * `outlineVariant` token—directly from [MusxColors] so Material widgets never fall
 * back to default purple baseline surfaces.
 */
fun MusxColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = textPrimary,
        secondary = auroraMid,
        onSecondary = Color.Black,
        secondaryContainer = surfaceElevated,
        onSecondaryContainer = textPrimary,
        tertiary = auroraStart,
        onTertiary = Color.White,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceDim = background,
        surfaceBright = surfaceElevated,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceBorder,
        outline = surfaceBorder,
        outlineVariant = divider,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        error = error,
        onError = Color.White,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = textPrimary,
        secondary = auroraStart,
        onSecondary = Color.White,
        secondaryContainer = surfaceElevated,
        onSecondaryContainer = textPrimary,
        tertiary = auroraMid,
        onTertiary = Color.Black,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = textSecondary,
        surfaceDim = surfaceVariant,
        surfaceBright = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = Color(0xFFE5E5EC),
        outline = surfaceBorder,
        outlineVariant = divider,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        error = error,
        onError = Color.White,
    )
}
