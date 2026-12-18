package com.musx.player.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.musx.player.ui.theme.MusxTheme
import io.github.neoruaa.glasmio.glass.CrossWindowBackdrop
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import kotlinx.coroutines.launch

/**
 * Musx Standardized Dialog System
 *
 * Provides consistent typography, spacing, padding, corner shapes, and
 * background containers across all dialogs and popup cards in Musx.
 */
object MusxDialogDefaults {
    val ContainerShape: Shape = ContinuousCornerShape(22.dp)
    val ItemShape: Shape = ContinuousCornerShape(12.dp)
    val InnerCardShape: Shape = ContinuousCornerShape(16.dp)

    val DialogWidth: Dp = 330.dp
    val PaddingHorizontal: Dp = 16.dp
    val PaddingVertical: Dp = 16.dp

    val ItemPaddingHorizontal: Dp = 12.dp
    val ItemPaddingVertical: Dp = 9.dp

    val HeaderSpacing: Dp = 4.dp
    val ContentSpacing: Dp = 8.dp

    val DividerThickness: Dp = 0.5.dp
}

/**
 * Base dialog container enforcing consistent scrim, corner shape, surface color,
 * elevation shadow, Glasmio `IosAlertMotion` entrance, and click-away behavior.
 */
@Composable
fun MusxDialogContainer(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MusxDialogDefaults.ContainerShape,
    width: Dp = MusxDialogDefaults.DialogWidth,
    contentAlignment: Alignment = Alignment.Center,
    topMargin: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val scale = remember { Animatable(GlasmioControlMotion.AlertInitialScale) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val timing = tween<Float>(
            durationMillis = GlasmioControlMotion.AlertDurationMillis,
            easing = GlasmioControlMotion.AlertTiming,
        )
        launch { scale.animateTo(1f, timing) }
        launch { alpha.animateTo(1f, timing) }
    }

    val liquidGlass = LocalLiquidGlass.current
    val parentBackdrop = LocalLiquidBackdrop.current
    val isDark = MusxTheme.colors.isDark

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val crossBackdrop = remember(parentBackdrop, liquidGlass) {
            if (liquidGlass) (parentBackdrop as? LayerBackdrop)?.let(::CrossWindowBackdrop) else null
        }
        val surfaceMod = if (crossBackdrop != null) {
            Modifier.musxLiquidGlassSurface(
                backdrop = crossBackdrop,
                shape = { shape },
                containerColor = if (isDark) Color(0xFF121212).copy(alpha = 0.54f) else Color(0xFFFAFAFA).copy(alpha = 0.60f),
                overlayColor = Color.Transparent,
                isDark = isDark,
                blurRadius = 12.dp,
                refractionHeight = 18.dp,
                refractionAmount = 22.dp,
                highlightAlpha = if (isDark) 0.85f else 1f,
                innerShadowAlpha = if (isDark) 0.75f else 1f,
                shadowElevation = 18.dp,
            )
        } else {
            Modifier
                .shadow(16.dp, shape = shape, spotColor = Color.Black.copy(alpha = 0.35f))
                .clip(shape)
        }

        GlasmioBackdropProvider(backdrop = crossBackdrop ?: emptyBackdrop()) {
        CompositionLocalProvider(LocalLiquidBackdrop provides crossBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (if (liquidGlass) 0.44f else 0.55f) * alpha.value))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    ),
                contentAlignment = contentAlignment
            ) {
                Surface(
                    modifier = modifier
                        .then(
                            if (topMargin > 0.dp) Modifier.padding(top = topMargin) else Modifier
                        )
                        .width(width)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            this.alpha = alpha.value
                        }
                        .then(surfaceMod)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = shape,
                    color = if (crossBackdrop != null) Color.Transparent else MusxTheme.colors.surfaceElevated,
                    tonalElevation = if (crossBackdrop != null) 0.dp else 6.dp
                ) {
                    content()
                }
            }
        }
        }
    }
}

/**
 * Standardized dialog title + description header.
 */
@Composable
fun MusxDialogHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    textAlign: TextAlign = TextAlign.Start
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MusxDialogDefaults.HeaderSpacing),
        horizontalAlignment = if (textAlign == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start
    ) {
        BasicText(
            text = title,
            style = MusxTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MusxTheme.colors.textPrimary,
                textAlign = textAlign
            )
        )
        if (!subtitle.isNullOrBlank()) {
            BasicText(
                text = subtitle,
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = MusxTheme.colors.textSecondary,
                    textAlign = textAlign
                )
            )
        }
    }
}

/**
 * Standardized thin divider for dialog sections.
 */
@Composable
fun MusxDialogDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = MusxDialogDefaults.DividerThickness,
        color = MusxTheme.colors.divider.copy(alpha = 0.4f)
    )
}
