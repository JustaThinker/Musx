package com.musx.player.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.ui.theme.MusxTheme
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.LocalControlLensBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl

/**
 * Unified segmented control backed directly by `:glasmio-ui`'s [GlasmioSegmentedControl],
 * supporting both compact label-measured and full-width layouts seamlessly across
 * Haze and Glasmio Liquid Glass modes.
 */
@Composable
fun <T> MusxSlidingPill(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    useGlass: Boolean = true,
) {
    if (options.isEmpty()) return
    val liquidGlass = useGlass && LocalLiquidGlass.current
    val surfaceBackdrop = if (liquidGlass) LocalLiquidBackdrop.current else null
    val lensBackdrop = if (liquidGlass) (LocalControlLensBackdrop.current ?: surfaceBackdrop) else null
    val isDark = MusxTheme.colors.isDark
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val baseModifier = if (fillWidth) {
        modifier.fillMaxWidth()
    } else {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val labelStyle = MusxTheme.typography.labelSmall.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        val measuredWidth = remember(options, density, measurer, labelStyle) {
            val maxTextPx = options.maxOfOrNull { option ->
                measurer.measure(
                    text = labelOf(option),
                    style = labelStyle,
                    softWrap = false,
                    maxLines = 1,
                ).size.width
            } ?: 0
            val segmentDp = with(density) { maxTextPx.toDp() } + 30.dp
            (segmentDp * options.size).coerceAtLeast(160.dp)
        }
        modifier.width(measuredWidth)
    }

    val resolvedModifier = if (liquidGlass && surfaceBackdrop != null) {
        baseModifier.musxLiquidGlassSurface(
            backdrop = surfaceBackdrop,
            shape = { pillShape },
            isDark = isDark,
            blurRadius = 8.dp,
            refractionHeight = 14.dp,
            refractionAmount = 18.dp,
            shadowElevation = 8.dp,
        )
    } else if (liquidGlass) {
        baseModifier.musxGlasmioChipSurface(
            shape = pillShape,
            backgroundColor = if (isDark) Color(0xFF121212).copy(alpha = 0.44f) else Color(0xFFFAFAFA).copy(alpha = 0.48f),
            isDark = isDark,
            liquidGlass = true,
        )
    } else {
        baseModifier
    }

    val appearance = LocalGlassAppearance.current
    val providedAppearance = if (useGlass) appearance else appearance.copy(liquidGlassEnabled = false)

    CompositionLocalProvider(LocalGlassAppearance provides providedAppearance) {
        GlasmioSegmentedControl(
            items = options.map { it to labelOf(it) },
            selected = selected,
            onSelected = onSelect,
            modifier = resolvedModifier,
            backdrop = lensBackdrop ?: emptyBackdrop(),
            height = 34.dp,
        )
    }
}
