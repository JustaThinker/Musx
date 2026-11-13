package com.musx.player.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.musx.player.data.model.AccentColor

@Immutable
data class MusxColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val divider: Color,
    val isDark: Boolean
)

// BitChord Apple Music Dark
val DarkPaletteBase = MusxColors(
    background = Color(0xFF000000),
    surface = Color(0xFF0D0D0F),
    surfaceElevated = Color(0xFF1C1C1E),
    surfaceBorder = Color(0xFF2C2C2E),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFF5A5A5E),
    accent = Color(0xFFFA2D48), // Apple Music Red
    accentContainer = Color(0x33FA2D48),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFF222226),
    isDark = true
)

// BitChord Apple Music Light
val LightPaletteBase = MusxColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF7F7F9),
    surfaceElevated = Color(0xFFF2F2F7),
    surfaceBorder = Color(0xFFE5E5EA),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFF9E9EA3),
    accent = Color(0xFFFA2D48), // Apple Music Red
    accentContainer = Color(0x22FA2D48),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFFE5E5EA),
    isDark = false
)

fun createMusxColors(isDark: Boolean, accent: AccentColor): MusxColors {
    val base = if (isDark) DarkPaletteBase else LightPaletteBase
    return base.copy(
        accent = accent.primary,
        accentContainer = accent.container,
        onAccent = accent.onPrimary
    )
}
