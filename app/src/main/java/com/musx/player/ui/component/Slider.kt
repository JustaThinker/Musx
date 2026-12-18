package com.musx.player.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.LocalControlLensBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSlider

/**
 * Unified slider backed directly by `:glasmio-ui`'s [GlasmioSlider],
 * adapting cleanly across Haze and Glasmio Liquid Glass via `LocalGlassAppearance`.
 */
@Composable
fun MusxSlider(
    value: Float, // 0f to 1f
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") trackHeight: Dp = 4.dp,
    activeColor: Color = MusxTheme.colors.accent,
    @Suppress("UNUSED_PARAMETER") inactiveColor: Color = MusxTheme.colors.surfaceElevated,
    @Suppress("UNUSED_PARAMETER") thumbColor: Color = Color.White,
) {
    val lensBackdrop = if (LocalLiquidGlass.current) LocalControlLensBackdrop.current else null
    CompositionLocalProvider(
        LocalGlassColors provides LocalGlassColors.current.copy(accent = activeColor),
    ) {
        GlasmioSlider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = true,
            backdrop = lensBackdrop ?: emptyBackdrop(),
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}
