package com.musx.player.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.musx.player.data.model.ThemeMode

val LocalMusxColors = staticCompositionLocalOf { MusxDarkColors }
val LocalMusxTypography = staticCompositionLocalOf { MusxTypography() }
val LocalMusxShapes = staticCompositionLocalOf { MusxShapes() }
val LocalMusxSpacing = staticCompositionLocalOf { MusxSpacing() }

object MusxTheme {
    val identity: MusxIdentity get() = MusxIdentity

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
    content: @Composable () -> Unit,
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colors = remember(isDark) { if (isDark) MusxDarkColors else MusxLightColors }
    val materialColorScheme = remember(colors) { colors.toMaterialColorScheme() }
    val typography = remember { MusxTypography() }
    val shapes = remember { MusxShapes() }
    val spacing = remember { MusxSpacing() }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val material3Typography = remember { typography.toMaterial3Typography() }

    MaterialTheme(
        colorScheme = materialColorScheme,
        typography = material3Typography,
    ) {
        CompositionLocalProvider(
            LocalMusxColors provides colors,
            LocalMusxTypography provides typography,
            LocalMusxShapes provides shapes,
            LocalMusxSpacing provides spacing,
            content = content,
        )
    }
}

private fun MusxTypography.toMaterial3Typography(): Typography = Typography(
    displayLarge = headline.copy(fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = headline.copy(fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = headline.copy(fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = headline.copy(fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = headline,
    headlineSmall = headline.copy(fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = rowTitle,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall,
)
