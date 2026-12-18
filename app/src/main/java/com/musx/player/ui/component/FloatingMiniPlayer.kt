package com.musx.player.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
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
    compactChrome: Boolean = false,
    contentColor: Color = Color.Unspecified,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPreviousClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val viewConfig = LocalViewConfiguration.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val sheetMotion = LocalMusxPlayerSheetMotion.current
    val playerDock = sheetMotion?.dock
    val currentMotion by rememberUpdatedState(sheetMotion)
    val currentOnNext by rememberUpdatedState(onSkipNextClick)
    val currentOnPrevious by rememberUpdatedState(onSkipPreviousClick)
    val currentOnClick by rememberUpdatedState(onClick)

    val offsetXAnimatable = remember { Animatable(0f) }
    val pullLiftPx = remember { mutableFloatStateOf(0f) }
    val liftSettle = remember { arrayOfNulls<Job>(1) }

    val pillPlaced = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val artPlaced = remember { arrayOfNulls<LayoutCoordinates>(1) }
    DisposableEffect(playerDock) {
        onDispose {
            pillPlaced[0]?.let { playerDock?.releaseMiniPill(it) }
            artPlaced[0]?.let { playerDock?.releaseMiniArt(it) }
        }
    }

    val artSize = when {
        isInline -> 30.dp
        compactChrome -> 30.dp
        else -> 34.dp
    }
    val artCornerRadius = 8.dp
    val controlSize = when {
        isInline -> 30.dp
        compactChrome -> 30.dp
        else -> 34.dp
    }
    val skipControlSize = if (compactChrome) 26.dp else controlSize

    val resolvedContentColor = if (contentColor.isSpecified) {
        contentColor
    } else if (MusxTheme.colors.isDark) {
        Color.White
    } else {
        Color.Black
    }

    // Glasmio InteractiveHighlight + glass drag flex on press.
    val pressState = rememberGlasmioPressState { if (isInline) 48f else 64f }
    val playPressState = rememberGlasmioPressState { controlSize.value }
    val nextPressState = rememberGlasmioPressState { controlSize.value }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .graphicsLayer {
                if (sheetMotion?.dragging != true) {
                    applyGlasmioPressScale(
                        pressProgress = pressState.pressProgress,
                        offset = pressState.dragOffset,
                        liftDp = 3.5f,
                    )
                }
                translationY -= pullLiftPx.floatValue
            }
            .onGloballyPositioned { coords ->
                pillPlaced[0] = coords
                playerDock?.reportMiniPill(coords, 22.dp)
            }
            .then(modifier)
            .clipToBounds()
            .drawWithContent {
                drawContent()
                val glow = pressState.glowProgress
                if (glow > 0.002f && sheetMotion?.dragging != true) {
                    val alpha = (glow * 0.16f * (1f - pressState.dissipationProgress * 0.45f)).coerceIn(0f, 1f)
                    val radius = (size.maxDimension * (0.65f + 0.3f * pressState.dissipationProgress)).coerceAtLeast(1f)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = alpha), Color.Transparent),
                            center = pressState.highlightPosition,
                            radius = radius,
                        ),
                    )
                }
            }
            .pointerInput(layoutDirection, viewConfig) {
                val trackThreshold = 60.dp.toPx()
                val liftEase = 72.dp.toPx()
                val maxVelocity = viewConfig.maximumFlingVelocity
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressState.startPress(down.position)
                    val pointer = down.id
                    var start: PointerInputChange? = null
                    var vertical = false
                    try {
                        while (start == null) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointer }
                                ?: return@awaitEachGesture
                            if (!change.pressed || change.isConsumed) return@awaitEachGesture
                            pressState.updatePosition(change.position)
                            val moved = change.position - down.position
                            if (moved.getDistance() < viewConfig.touchSlop) continue
                            vertical = moved.y < 0f && abs(moved.x) < -moved.y * 1.5f
                            if (!vertical && abs(moved.x) < abs(moved.y)) return@awaitEachGesture
                            if (vertical && currentMotion == null) return@awaitEachGesture
                            change.consume()
                            start = change
                        }
                        val slopped = start

                        if (!vertical) {
                            val rtlSign = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                            var dragged = (slopped.position.x - down.position.x) * rtlSign
                            val tracker = VelocityTracker()
                            tracker.addPointerInputChange(down)
                            tracker.addPointerInputChange(slopped)
                            coroutineScope.launch { offsetXAnimatable.snapTo(dragged) }

                            val finished = drag(pointer) { change ->
                                val rawDelta = change.positionChange().x
                                change.consume()
                                pressState.updatePosition(change.position)
                                tracker.addPointerInputChange(change)
                                dragged += rawDelta * rtlSign
                                coroutineScope.launch { offsetXAnimatable.snapTo(dragged) }
                            }

                            if (finished) {
                                val velX = abs(tracker.calculateVelocity().x)
                                val shouldSkip = (abs(dragged) > trackThreshold * 0.6f && velX > 650f) ||
                                    abs(dragged) >= trackThreshold
                                if (shouldSkip) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (dragged > 0f) currentOnPrevious() else currentOnNext()
                                }
                            }
                            coroutineScope.launch {
                                offsetXAnimatable.animateTo(0f, GlasmioControlMotion.TabRestingCenterSpring)
                            }
                            return@awaitEachGesture
                        }

                        val motion = currentMotion ?: return@awaitEachGesture
                        liftSettle[0]?.cancel()
                        val tracker = VelocityTracker()
                        tracker.addPointerInputChange(down)
                        tracker.addPointerInputChange(slopped)
                        motion.startDrag()
                        motion.dragBy(slopped.position.y - down.position.y)
                        var pulled = 0f
                        val finished = drag(pointer) { change ->
                            val deltaY = change.positionChange().y
                            change.consume()
                            tracker.addPointerInputChange(change)
                            pulled = (pulled - deltaY).coerceAtLeast(0f)
                            motion.dragBy(deltaY)
                            pullLiftPx.floatValue = GlasmioControlMotion.rubberBand(pulled, liftEase * 0.55f)
                        }
                        val velY = if (finished) {
                            tracker.calculateVelocity().y.coerceIn(-maxVelocity, maxVelocity)
                        } else {
                            0f
                        }
                        motion.releaseDrag(velY)
                        val fromLift = pullLiftPx.floatValue
                        liftSettle[0] = coroutineScope.launch {
                            animate(
                                initialValue = fromLift,
                                targetValue = 0f,
                                animationSpec = GlasmioControlMotion.sheetSpring(highSpeed = false),
                            ) { value, _ -> pullLiftPx.floatValue = value }
                        }
                    } finally {
                        pressState.endPress()
                    }
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (abs(offsetXAnimatable.value) < 30f && sheetMotion?.dragging != true) {
                            currentOnClick()
                        }
                    },
                )
                .padding(
                    start = if (isInline || compactChrome) 8.dp else 12.dp,
                    end = when {
                        isInline -> 8.dp
                        compactChrome -> 6.dp
                        else -> 12.dp
                    },
                    top = if (isInline || compactChrome) 4.dp else 6.dp,
                    bottom = if (isInline || compactChrome) 4.dp else 6.dp,
                ),
        ) {
            AnimatedContent(
                targetState = song,
                contentKey = { it.id },
                transitionSpec = { musxPageCrossfade(enterMs = 200, exitMs = 150) },
                label = "miniPlayerTrackCrossfade",
                modifier = Modifier.weight(1f),
            ) { displayedSong ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val artShape = ContinuousCornerShape(artCornerRadius)
                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .onGloballyPositioned { coords ->
                                artPlaced[0] = coords
                                playerDock?.reportMiniArt(coords, artCornerRadius)
                            }
                            .graphicsLayer {
                                alpha = if (sheetMotion?.isMiniArtHidden == true) 0f else 1f
                            }
                            .clip(artShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!displayedSong.artworkUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = displayedSong.artworkUrl,
                                contentDescription = displayedSong.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(artSize)
                            )
                        } else {
                            CoverPlaceholder(modifier = Modifier.size(artSize))
                        }
                    }

                    Spacer(Modifier.width(if (isInline || compactChrome) 8.dp else 12.dp))

                    val textAlpha = sheetMotion?.miniContentAlpha ?: 1f
                    if (isInline) {
                        BasicText(
                            text = displayedSong.title,
                            style = MusxTheme.typography.bodyMedium.copy(
                                color = resolvedContentColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { alpha = textAlpha },
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { alpha = textAlpha },
                        ) {
                            BasicText(
                                text = displayedSong.title,
                                style = MusxTheme.typography.rowTitle.copy(
                                    color = resolvedContentColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = displayedSong.artist,
                                style = MusxTheme.typography.bodyMedium.copy(
                                    color = resolvedContentColor.copy(alpha = 0.68f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Play / Pause Icon Button
            val buttonsAlpha = sheetMotion?.miniContentAlpha ?: 1f
            val liquidGlassEnabled = LocalLiquidGlass.current
            Box(
                modifier = Modifier
                    .size(controlSize)
                    .graphicsLayer { alpha = buttonsAlpha }
                    .glasmioPressFeedback(
                        state = playPressState,
                        liftDp = 3f,
                        glowMaxAlpha = if (liquidGlassEnabled) 0.30f else 0.20f,
                        shape = CircleShape,
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPlayPauseClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                // The play/pause vectors fill ~51% of their 960 viewport, the skip
                // vectors ~59%, so equal boxes drew the play glyph smaller than skip
                // next. Each box is now sized for the same drawn height (~12.4 dp).
                val glyphSize = if (isInline || compactChrome) 20.dp else 24.dp
                val spinnerSize = if (isInline || compactChrome) 13.dp else 15.dp
                when {
                    isBuffering -> BufferingSpinner(
                        color = resolvedContentColor,
                        modifier = Modifier.size(spinnerSize)
                    )
                    isPlaying -> MusxIconApplePause(
                        size = glyphSize,
                        tint = resolvedContentColor
                    )
                    else -> MusxIconApplePlay(
                        size = glyphSize,
                        tint = resolvedContentColor
                    )
                }
            }

            if (!isInline) {
                if (!compactChrome) Spacer(Modifier.width(2.dp))
                // Skip Next Icon Button
                Box(
                    modifier = Modifier
                        .size(skipControlSize)
                        .graphicsLayer { alpha = buttonsAlpha }
                        .glasmioPressFeedback(
                            state = nextPressState,
                            liftDp = 3f,
                            glowMaxAlpha = if (liquidGlassEnabled) 0.30f else 0.20f,
                            shape = CircleShape,
                        )
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onSkipNextClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // 21 dp draws the skip glyph at the same height as the 24 dp
                    // play/pause box, so the two controls read as one pair.
                    MusxIconAppleSkipNext(
                        size = if (compactChrome) 18.dp else 21.dp,
                        tint = resolvedContentColor
                    )
                }
            }
        }
    }
}

@Composable
fun BufferingSpinner(
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.dp,
) {
    val transition = rememberInfiniteTransition(label = "buffering_spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )

    Canvas(modifier = modifier.rotate(angle)) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
