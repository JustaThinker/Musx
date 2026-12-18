package com.musx.player.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.neoruaa.glasmio.glass.LocalControlLensBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSwitch

/**
 * Unified toggle switch backed directly by `:glasmio-ui`'s [GlasmioSwitch],
 * adapting cleanly across Haze and Glasmio Liquid Glass via `LocalGlassAppearance`.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val lensBackdrop = if (LocalLiquidGlass.current) LocalControlLensBackdrop.current else null
    GlasmioSwitch(
        checked = checked,
        onCheckedChange = { next -> onCheckedChange?.invoke(next) },
        modifier = modifier,
        enabled = enabled && onCheckedChange != null,
        backdrop = lensBackdrop ?: emptyBackdrop(),
    )
}
