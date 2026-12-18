package com.musx.player.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme

@OptIn(androidx.media3.common.util.UnstableApi::class, ExperimentalFoundationApi::class)
@Composable
fun MusxSongItem(
    song: Song,
    isPlaying: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    rank: Int? = null,
    highlightTopRanks: Boolean = true,
    subtitleText: String = song.artist,
    subtitleSuffix: String? = null,
    durationText: String? = null,
    showDivider: Boolean = true,
    compactAlbumRow: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = GlasmioControlMotion.buttonFlexSpec(pressed = isPressed, longDimensionDp = 320f),
        label = "song_item_scale",
    )
    val artShape = remember { RoundedCornerShape(6.dp) }
    val dividerStart = remember(rank, compactAlbumRow) {
        when {
            compactAlbumRow -> 20.dp + 24.dp + 12.dp
            rank != null -> 20.dp + 20.dp + 12.dp + 44.dp + 12.dp
            else -> 20.dp + 44.dp + 12.dp
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider && compactAlbumRow) {
            HorizontalDivider(
                modifier = Modifier.padding(start = dividerStart, end = 20.dp),
                thickness = 0.5.dp,
                color = if (MusxTheme.colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(ContinuousCornerShape(8.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                    onLongClick = onLongClick?.let { longAction ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longAction()
                        }
                    },
                )
                .padding(horizontal = 20.dp, vertical = if (compactAlbumRow) 10.dp else 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (rank != null) {
                    Box(
                        modifier = Modifier.widthIn(min = if (compactAlbumRow) 24.dp else 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (compactAlbumRow && isCurrent && isPlaying) {
                            SearchPlayingBars(Modifier.size(15.dp))
                        } else {
                            BasicText(
                                text = rank.toString(),
                                style = MusxTheme.typography.labelLarge.copy(
                                    fontSize = if (compactAlbumRow) 15.sp else 13.sp,
                                    fontWeight = if (compactAlbumRow) FontWeight.Normal else FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = when {
                                        isCurrent -> MusxTheme.colors.accent
                                        highlightTopRanks && rank <= 3 -> MusxTheme.colors.accent
                                        compactAlbumRow -> if (MusxTheme.colors.isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF8E8E93)
                                        else -> MusxTheme.colors.textTertiary
                                    },
                                    textAlign = TextAlign.Center,
                                ),
                            )
                        }
                    }
                }
                if (!compactAlbumRow) {
                    // Artwork container matching Playlist/Top Songs list
                    Box(modifier = Modifier.size(44.dp)) {
                        MusxArtworkImage(
                            artworkUrl = song.artworkUrl,
                            modifier = Modifier.matchParentSize(),
                            shape = artShape,
                        )
                        if (isCurrent && isPlaying) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(artShape)
                                    .background(Color.Black.copy(alpha = 0.52f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                SearchPlayingBars(Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Song title (& artist when not compact album row)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = song.title,
                        style = MusxTheme.typography.rowTitle.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!compactAlbumRow) {
                        val subStyle = MusxTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            color = MusxTheme.colors.textSecondary,
                        )
                        if (subtitleSuffix.isNullOrEmpty()) {
                            BasicText(
                                text = subtitleText,
                                style = subStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = subtitleText,
                                    style = subStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                BasicText(
                                    text = subtitleSuffix,
                                    style = subStyle,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Duration & overflow actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val resolvedDuration = durationText ?: song.formattedDuration.takeIf { song.duration > 0 }
                    if (!compactAlbumRow && !resolvedDuration.isNullOrBlank()) {
                        BasicText(
                            text = resolvedDuration,
                            style = MusxTheme.typography.monoTime.copy(
                                color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textTertiary,
                            ),
                        )
                    }

                    if (onPlayNext != null || onAddToQueue != null || onToggleFavorite != null) {
                        var showMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showMenu = true
                                },
                                modifier = Modifier.size(38.dp),
                            ) {
                                MusxIconMoreHoriz(
                                    tint = MusxTheme.colors.textSecondary,
                                    size = 19.dp,
                                )
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier.background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(12.dp)),
                            ) {
                                onPlayNext?.let { action ->
                                    DropdownMenuItem(
                                        text = {
                                            BasicText(
                                                stringResource(R.string.action_play_next),
                                                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                                            )
                                        },
                                        leadingIcon = {
                                            MusxIconPlayNext(
                                                tint = MusxTheme.colors.textSecondary,
                                                size = 18.dp,
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            action()
                                        },
                                    )
                                }
                                onAddToQueue?.let { action ->
                                    DropdownMenuItem(
                                        text = {
                                            BasicText(
                                                stringResource(R.string.action_add_to_queue),
                                                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                                            )
                                        },
                                        leadingIcon = {
                                            MusxIconQueueAdd(
                                                tint = MusxTheme.colors.textSecondary,
                                                size = 18.dp,
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            action()
                                        },
                                    )
                                }
                                onToggleFavorite?.let { action ->
                                    DropdownMenuItem(
                                        text = {
                                            BasicText(
                                                stringResource(if (isFavorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites),
                                                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                                            )
                                        },
                                        leadingIcon = {
                                            if (isFavorite) {
                                                MusxIconFavorite(
                                                    tint = MusxTheme.colors.accent,
                                                    size = 18.dp,
                                                )
                                            } else {
                                                MusxIconFavoriteBorder(
                                                    tint = MusxTheme.colors.textSecondary,
                                                    size = 18.dp,
                                                )
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            action()
                                        },
                                    )
                                }
                            }
                        }
                    } else if (onLongClick != null) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLongClick()
                            },
                            modifier = Modifier.size(38.dp),
                        ) {
                            MusxIconMoreHoriz(
                                tint = MusxTheme.colors.textSecondary,
                                size = 19.dp,
                            )
                        }
                    }
                }
            }
        }
        if (showDivider && !compactAlbumRow) {
            HorizontalDivider(
                modifier = Modifier.padding(start = dividerStart, end = 20.dp),
                thickness = 0.5.dp,
                color = MusxTheme.colors.divider,
            )
        }
    }
}

@Composable
fun MusxMiniEqualizer(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "equalizer")

    val h1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "h1",
    )
    val h2 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "h2",
    )
    val h3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "h3",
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
            cornerRadius = CornerRadius(corner, corner),
        )

        val bar2H = totalH * h2
        drawRoundRect(
            color = color,
            topLeft = Offset(barW + gap, totalH - bar2H),
            size = Size(barW, bar2H),
            cornerRadius = CornerRadius(corner, corner),
        )

        val bar3H = totalH * h3
        drawRoundRect(
            color = color,
            topLeft = Offset((barW + gap) * 2, totalH - bar3H),
            size = Size(barW, bar3H),
            cornerRadius = CornerRadius(corner, corner),
        )
    }
}
