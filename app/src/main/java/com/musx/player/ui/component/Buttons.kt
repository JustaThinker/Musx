package com.musx.player.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme

enum class MusxButtonVariant {
    FILLED,
    OUTLINED,
    GHOST,
    CONTAINER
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed && enabled) 0.95f else 1f, label = "btn_scale")

    val bg = when (variant) {
        MusxButtonVariant.FILLED -> if (enabled) MusxTheme.colors.accent else MusxTheme.colors.surfaceElevated
        MusxButtonVariant.OUTLINED -> Color.Transparent
        MusxButtonVariant.GHOST -> Color.Transparent
        MusxButtonVariant.CONTAINER -> MusxTheme.colors.accentContainer
    }

    val textColor = when (variant) {
        MusxButtonVariant.FILLED -> if (enabled) MusxTheme.colors.onAccent else MusxTheme.colors.textTertiary
        MusxButtonVariant.OUTLINED -> MusxTheme.colors.textPrimary
        MusxButtonVariant.GHOST -> MusxTheme.colors.textSecondary
        MusxButtonVariant.CONTAINER -> MusxTheme.colors.accent
    }

    val borderModifier = if (variant == MusxButtonVariant.OUTLINED) {
        Modifier.border(1.dp, MusxTheme.colors.surfaceBorder, shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .then(borderModifier)
            .background(bg, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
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
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed && enabled) 0.90f else 1f, label = "icon_btn_scale")

    val borderMod = if (borderColor != Color.Transparent) {
        Modifier.border(1.dp, borderColor, shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(shape)
            .then(borderMod)
            .background(backgroundColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
