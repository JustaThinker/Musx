package com.musx.player.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Compact now playing controls docked inside the floating tab bar, mirroring SonicSpace & iOS 26 Apple Music:
 * a wide pill above the tabs when the bar is expanded, and a slim strip between the active tab
 * pill and the search tab when inline.
 *
 * Swiping the artwork/title area horizontally changes the song with spring physics.
 * Tapping the row opens the full Now Playing screen.
 */
@Composable
fun FloatingMiniPlayer(
    song: Song,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    isInline: Boolean,
    contentColor: Color = Color.Unspecified,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPreviousClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()

    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }
    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }

    val artSize = if (isInline) 32.dp else 44.dp
    val artCornerRadius = if (isInline) 8.dp else 10.dp
    val controlSize = if (isInline) 32.dp else 40.dp

    val resolvedContentColor = if (contentColor.isSpecified) {
        contentColor
    } else if (MusxTheme.colors.isDark) {
        Color.White
    } else {
        Color.Black
    }

    // iOS 26 style press response: the whole glass pill grows slightly while touched.
    val pressInteractionSource = remember { MutableInteractionSource() }
    val isPressed by pressInteractionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "accessoryPressScale",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(modifier)
            .clipToBounds()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragStartTime = System.currentTimeMillis()
                        totalDragDistance = 0f
                    },
                    onDragCancel = {
                        coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val adjustedDragAmount =
                            if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                        totalDragDistance += abs(adjustedDragAmount)
                        coroutineScope.launch {
                            offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                        }
                    },
                    onDragEnd = {
                        val dragDuration = System.currentTimeMillis() - dragStartTime
                        val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                        val currentOffset = offsetXAnimatable.value
                        val minDistanceThreshold = 60f
                        val velocityThreshold = 2.5f

                        val shouldChangeSong =
                            (abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                (abs(currentOffset) > 120f)

                        if (shouldChangeSong) {
                            if (currentOffset > 0) {
                                onSkipPreviousClick()
                            } else {
                                onSkipNextClick()
                            }
                        }
                        coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                    },
                )
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .clickable(
                    interactionSource = pressInteractionSource,
                    indication = null,
                    onClick = {
                        if (abs(offsetXAnimatable.value) < 10f && totalDragDistance < 15f) {
                            onClick()
                        }
                    },
                )
                .padding(
                    horizontal = if (isInline) 8.dp else 12.dp,
                    vertical = if (isInline) 4.dp else 6.dp,
                ),
        ) {
            val artShape = ContinuousCornerShape(artCornerRadius)
            Box(
                modifier = Modifier
                    .size(artSize)
                    .clip(artShape),
                contentAlignment = Alignment.Center
            ) {
                if (!song.artworkUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = song.artworkUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(artSize)
                    )
                } else {
                    CoverPlaceholder(modifier = Modifier.size(artSize))
                }
            }

            Spacer(Modifier.width(if (isInline) 8.dp else 12.dp))

            if (isInline) {
                BasicText(
                    text = song.title,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = resolvedContentColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = song.title,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = resolvedContentColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = song.artist,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = resolvedContentColor.copy(alpha = 0.68f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Play / Pause Icon Button
            Box(
                modifier = Modifier
                    .size(controlSize)
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPlayPauseClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    MusxIconPause(
                        size = if (isInline) 18.dp else 22.dp,
                        tint = resolvedContentColor
                    )
                } else {
                    MusxIconPlay(
                        size = if (isInline) 18.dp else 22.dp,
                        tint = resolvedContentColor
                    )
                }
            }

            if (!isInline) {
                Spacer(Modifier.width(2.dp))
                // Skip Next Icon Button
                Box(
                    modifier = Modifier
                        .size(controlSize)
                        .clip(RoundedCornerShape(percent = 50))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSkipNextClick
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    MusxIconSkipNext(
                        size = 22.dp,
                        tint = resolvedContentColor
                    )
                }
            }
        }
    }
}
