package com.musx.player.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.ui.theme.MusxTheme

@Composable
fun <E> ChipsRow(
    chips: List<Pair<E, String>>,
    currentValue: E?,
    onValueUpdate: (E) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MusxTheme.colors.surfaceVariant,
    horizontalPadding: androidx.compose.ui.unit.Dp = PAGE_GUTTER,
    showSelectedIcon: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val liquidGlass = LocalLiquidGlass.current
    val isDark = MusxTheme.colors.isDark
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingContent != null) {
            Spacer(Modifier.width(horizontalPadding))
            leadingContent()
            Spacer(Modifier.width(8.dp))
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingContent == null) {
                Spacer(Modifier.width(horizontalPadding))
            }

            chips.forEach { (value, label) ->
                val isSelected = currentValue == value
                val pressState = rememberGlasmioPressState { 96f }
                val chipBg = when {
                    isSelected -> if (liquidGlass) MusxTheme.colors.accent.copy(alpha = 0.82f) else MusxTheme.colors.accent
                    liquidGlass -> if (isDark) Color(0xFF121212).copy(alpha = 0.40f) else Color(0xFFFAFAFA).copy(alpha = 0.48f)
                    else -> containerColor
                }
                val contentTint = if (isSelected) MusxTheme.colors.onAccent else MusxTheme.colors.textPrimary

                Row(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(34.dp)
                        .glasmioPressFeedback(
                            state = pressState,
                            liftDp = if (liquidGlass) 4f else 2f,
                            glowColor = if (isSelected && !isDark) Color.Black else Color.White,
                            glowMaxAlpha = if (liquidGlass) 0.30f else 0.14f,
                            shape = CircleShape,
                        )
                        .musxGlasmioChipSurface(
                            shape = CircleShape,
                            backgroundColor = chipBg,
                            isDark = isDark,
                            liquidGlass = liquidGlass,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onValueUpdate(value)
                            },
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSelected && showSelectedIcon) {
                        Icon(
                            imageVector = Icons.Rounded.Done,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    }
                    Text(
                        text = label,
                        style = MusxTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = contentTint,
                        maxLines = 1,
                    )
                }
            }

            Spacer(
                Modifier.width(
                    if (trailingContent != null) 4.dp else (horizontalPadding - 8.dp).coerceAtLeast(0.dp)
                )
            )
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(4.dp))
            trailingContent()
            Spacer(Modifier.width(horizontalPadding))
        }
    }
}
