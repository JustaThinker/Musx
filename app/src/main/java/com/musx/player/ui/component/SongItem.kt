package com.musx.player.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme

@Composable
fun MusxSongItem(
    song: Song,
    isPlaying: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(ContinuousCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Artwork container with squircle shape
            MusxArtworkImage(
                artworkUrl = song.artworkUrl,
                modifier = Modifier.size(48.dp),
                shape = ContinuousCornerShape(8.dp)
            )

            // Song title & artist
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BasicText(
                    text = song.title,
                    style = MusxTheme.typography.titleMedium.copy(
                        color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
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

            // Duration & playing equalizer visualizer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isCurrent && isPlaying) {
                    MusxMiniEqualizer(
                        color = MusxTheme.colors.accent,
                        modifier = Modifier.size(width = 16.dp, height = 14.dp)
                    )
                }
                if (song.duration > 0) {
                    BasicText(
                        text = song.formattedDuration,
                        style = MusxTheme.typography.monoTime.copy(
                            color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textTertiary
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun MusxMiniEqualizer(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "equalizer")

    val h1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h3"
    )

    Canvas(modifier = modifier) {
        val totalW = size.width
        val totalH = size.height
        val barW = totalW / 4.5f
        val gap = (totalW - barW * 3) / 2f
        val corner = 2.dp.toPx()

        val bar1H = totalH * h1
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, totalH - bar1H),
            size = Size(barW, bar1H),
            cornerRadius = CornerRadius(corner, corner)
        )

        val bar2H = totalH * h2
        drawRoundRect(
            color = color,
            topLeft = Offset(barW + gap, totalH - bar2H),
            size = Size(barW, bar2H),
            cornerRadius = CornerRadius(corner, corner)
        )

        val bar3H = totalH * h3
        drawRoundRect(
            color = color,
            topLeft = Offset((barW + gap) * 2, totalH - bar3H),
            size = Size(barW, bar3H),
            cornerRadius = CornerRadius(corner, corner)
        )
    }
}
