package com.musx.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.musx.player.data.model.AccentColor
import com.musx.player.data.model.FontOption
import com.musx.player.data.model.ThemeMode

val LocalMusxColors = staticCompositionLocalOf { DarkPaletteBase }
val LocalMusxTypography = staticCompositionLocalOf { MusxTypography() }
val LocalMusxShapes = staticCompositionLocalOf { MusxShapes() }
val LocalMusxSpacing = staticCompositionLocalOf { MusxSpacing() }

object MusxTheme {
    val colors: MusxColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMusxColors.current

    val typography: MusxTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalMusxTypography.current

    val shapes: MusxShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalMusxShapes.current

    val spacing: MusxSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalMusxSpacing.current
}

@Composable
fun MusxTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.AMBER,
    fontOption: FontOption = FontOption.MUSX_DEFAULT,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colors = createMusxColors(isDark = isDark, accent = accentColor)
    val fontFamily = remember(fontOption) { fontFamilyFor(fontOption) }
    val typography = remember(fontFamily) { MusxTypography(fontFamily = fontFamily) }
    val shapes = MusxShapes()
    val spacing = MusxSpacing()

    CompositionLocalProvider(
        LocalMusxColors provides colors,
        LocalMusxTypography provides typography,
        LocalMusxShapes provides shapes,
        LocalMusxSpacing provides spacing,
        content = content
    )
}
