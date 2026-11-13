package com.musx.player.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

/**
 * BitChord style frosted glass mini player pill riding above the floating navigation bar.
 */
@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    hazeState: HazeState?,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MusxTheme.colors.isDark
    val accent = MusxTheme.colors.accent
    val pillShape = ContinuousCornerShape(20.dp)

    val glassBackground = if (isDark) {
        Color(0xDD14151C)
    } else {
        Color(0xF0FFFFFF)
    }

    val hazeModifier = if (hazeState != null) {
        Modifier.hazeChild(state = hazeState, style = HazeStyle(backgroundColor = glassBackground, tint = null))
    } else {
        Modifier
    }

    val glassBorder = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(pillShape)
            .then(hazeModifier)
            .background(glassBackground)
            .border(0.75.dp, glassBorder, pillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thin progress line along top edge
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            ) {
                val w = size.width
                val h = size.height
                val activeW = (w * progress.coerceIn(0f, 1f)).coerceAtLeast(0f)

                if (activeW > 0f) {
                    drawLine(
                        color = accent,
                        start = Offset(0f, h / 2f),
                        end = Offset(activeW, h / 2f),
                        strokeWidth = h
                    )
                }
            }

            // Main mini-player content
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Squircle artwork
                MusxArtworkImage(
                    artworkUrl = song.artworkUrl,
                    modifier = Modifier.size(42.dp),
                    shape = ContinuousCornerShape(8.dp)
                )

                // Title and artist
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    BasicText(
                        text = song.title,
                        style = MusxTheme.typography.titleMedium.copy(
                            color = MusxTheme.colors.textPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = song.artist,
                        style = MusxTheme.typography.bodyMedium.copy(
                            color = MusxTheme.colors.textSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isBuffering) {
                        BufferingSpinner(
                            color = accent,
                            modifier = Modifier.size(36.dp)
                        )
                    } else {
                        MusxIconButton(
                            onClick = onPlayPauseClick,
                            size = 38.dp,
                            backgroundColor = MusxTheme.colors.accentContainer
                        ) {
                            if (isPlaying) {
                                MusxIconPause(tint = accent, size = 18.dp)
                            } else {
                                MusxIconPlay(tint = accent, size = 18.dp)
                            }
                        }
                    }

                    MusxIconButton(
                        onClick = onSkipNextClick,
                        size = 38.dp
                    ) {
                        MusxIconSkipNext(tint = MusxTheme.colors.textPrimary, size = 20.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun BufferingSpinner(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "buffering_spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    Canvas(modifier = modifier.rotate(angle)) {
        val stroke = 2.dp.toPx()
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}
