package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme

enum class MusxButtonVariant {
    FILLED,
    OUTLINED,
    GHOST,
    CONTAINER,
    GLASS
}

@Composable
fun MusxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MusxButtonVariant = MusxButtonVariant.FILLED,
    icon: (@Composable () -> Unit)? = null,
    shape: Shape = MusxTheme.shapes.pill,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var longDimensionDp by remember { mutableFloatStateOf(120f) }
    val pressState = rememberGlasmioPressState { longDimensionDp }

    val isDark = MusxTheme.colors.isDark
    val isGlassActive = LocalLiquidGlass.current
    val bg = when (variant) {
        MusxButtonVariant.FILLED -> if (enabled) MusxTheme.colors.accent else MusxTheme.colors.surfaceElevated
        MusxButtonVariant.OUTLINED -> Color.Transparent
        MusxButtonVariant.GHOST -> Color.Transparent
        MusxButtonVariant.CONTAINER -> MusxTheme.colors.accentContainer
        MusxButtonVariant.GLASS -> when {
            isGlassActive && isDark -> Color(0xFF121212).copy(alpha = 0.42f)
            isGlassActive -> Color(0xFFFAFAFA).copy(alpha = 0.48f)
            isDark -> Color.White.copy(alpha = 0.16f)
            else -> MusxTheme.colors.surfaceElevated
        }
    }

    val textColor = when (variant) {
        MusxButtonVariant.FILLED -> if (enabled) MusxTheme.colors.onAccent else MusxTheme.colors.textTertiary
        MusxButtonVariant.OUTLINED -> MusxTheme.colors.textPrimary
        MusxButtonVariant.GHOST -> MusxTheme.colors.textSecondary
        MusxButtonVariant.CONTAINER -> MusxTheme.colors.accent
        MusxButtonVariant.GLASS -> if (enabled) MusxTheme.colors.textPrimary else MusxTheme.colors.textTertiary
    }

    val liquidBackdrop = if (isGlassActive) LocalLiquidBackdrop.current else null
    val useGlassSurface = liquidBackdrop != null && variant != MusxButtonVariant.GHOST

    val borderModifier = when (variant) {
        MusxButtonVariant.OUTLINED -> Modifier.border(1.dp, MusxTheme.colors.surfaceBorder, shape)
        else -> Modifier
    }

    val surfaceModifier = if (useGlassSurface) {
        Modifier.musxLiquidGlassSurface(
            backdrop = requireNotNull(liquidBackdrop),
            shape = { shape },
            containerColor = when (variant) {
                MusxButtonVariant.GLASS -> Color.Unspecified
                MusxButtonVariant.OUTLINED -> Color(0xFF121212).copy(alpha = if (isDark) 0.28f else 0.08f)
                else -> bg
            },
            overlayColor = Color.Transparent,
            isDark = isDark,
            blurRadius = if (variant == MusxButtonVariant.FILLED) 6.dp else 8.dp,
            refractionHeight = 14.dp,
            refractionAmount = 18.dp,
            surfaceAlpha = when (variant) {
                MusxButtonVariant.GLASS, MusxButtonVariant.OUTLINED -> Float.NaN
                MusxButtonVariant.FILLED -> 0.82f
                else -> if (isDark) 0.44f else 0.56f
            },
            shadowElevation = 10.dp,
        )
    } else {
        Modifier
            .then(
                if (isGlassActive && variant != MusxButtonVariant.GHOST) {
                    Modifier.musxGlasmioChipSurface(
                        shape = shape,
                        backgroundColor = if (variant == MusxButtonVariant.OUTLINED) Color(0xFF121212).copy(alpha = 0.28f) else bg,
                        isDark = isDark,
                        liquidGlass = true,
                    )
                } else {
                    Modifier.clip(shape).then(borderModifier).background(bg, shape)
                }
            )
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .onSizeChanged {
                longDimensionDp = maxOf(it.width, it.height) / density.density
            }
            .glasmioPressFeedback(
                state = pressState,
                enabled = enabled,
                liftDp = 4f,
                glowColor = if (isDark || variant == MusxButtonVariant.FILLED) Color.White else Color.Black,
                glowMaxAlpha = when {
                    LocalLiquidGlass.current -> 0.30f
                    variant == MusxButtonVariant.GLASS -> 0.24f
                    else -> 0.16f
                },
                shape = shape,
            )
            .then(surfaceModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = MusxTheme.spacing.lg, vertical = MusxTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MusxTheme.spacing.sm)
        ) {
            icon?.invoke()
            BasicText(
                text = text,
                style = MusxTheme.typography.labelLarge.copy(color = textColor)
            )
        }
    }
}

@Composable
fun MusxIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = MusxTheme.shapes.pill,
    backgroundColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    enabled: Boolean = true,
    useLiquidGlass: Boolean = false,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pressState = rememberGlasmioPressState { size.value }
    val isDark = MusxTheme.colors.isDark
    val isGlassActive = LocalLiquidGlass.current
    val liquidBackdrop = if (isGlassActive && (useLiquidGlass || backgroundColor != Color.Transparent)) {
        LocalLiquidBackdrop.current
    } else null

    val isNeutralGlassTint = backgroundColor == Color.Transparent ||
        backgroundColor == MusxTheme.colors.surfaceElevated ||
        backgroundColor == MusxTheme.colors.surface ||
        backgroundColor == MusxTheme.colors.surfaceVariant ||
        (isDark && backgroundColor.red > 0.85f && backgroundColor.green > 0.85f && backgroundColor.blue > 0.85f && backgroundColor.alpha < 0.5f)

    val surfaceMod = if (liquidBackdrop != null) {
        Modifier.musxLiquidGlassSurface(
            backdrop = liquidBackdrop,
            shape = { shape },
            containerColor = if (isNeutralGlassTint) Color.Unspecified else backgroundColor,
            overlayColor = Color.Transparent,
            isDark = isDark,
            blurRadius = 8.dp,
            refractionHeight = 14.dp,
            refractionAmount = 18.dp,
            surfaceAlpha = if (isNeutralGlassTint) Float.NaN else backgroundColor.alpha.coerceAtLeast(if (isDark) 0.40f else 0.44f),
            shadowElevation = 9.dp,
        )
    } else {
        Modifier
            .then(
                if (isGlassActive && (useLiquidGlass || backgroundColor != Color.Transparent)) {
                    Modifier.musxGlasmioChipSurface(
                        shape = shape,
                        backgroundColor = if (isNeutralGlassTint && isDark) Color(0xFF121212).copy(alpha = 0.42f) else backgroundColor,
                        isDark = isDark,
                        liquidGlass = true,
                    )
                } else {
                    Modifier.clip(shape).background(backgroundColor, shape)
                }
            )
    }

    Box(
        modifier = modifier
            .size(size)
            .glasmioPressFeedback(
                state = pressState,
                enabled = enabled,
                liftDp = 4f,
                glowColor = if (isDark) Color.White else Color.Black,
                glowMaxAlpha = if (LocalLiquidGlass.current) 0.30f else 0.20f,
                shape = shape,
            )
            .then(surfaceMod)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .then(
                if (contentDescription != null) Modifier.semantics {
                    this.contentDescription = contentDescription
                    role = Role.Button
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
