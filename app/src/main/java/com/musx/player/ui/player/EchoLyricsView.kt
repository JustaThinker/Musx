package com.musx.player.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.data.lyrics.LyricAlignment
import com.musx.player.data.lyrics.LyricLine
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val ECHO_LYRICS_TEXT_SIZE = 24f
private const val ECHO_LYRICS_LINE_SPACING = 1.3f

/**
 * Full-screen Apple Music style Lyrics view ported from EchoMusicApp/Echo-Music
 * (`EchoMusicLyrics.kt` + `Lyrics.kt`):
 * - Word-by-word feathered horizontal sweep with vertical lift & subtle bloom.
 * - Distance-based opacity fade (`1f`, `0.65f`, `0.45f`, `0.35f`) and `0.85x` -> `1.0x` scale.
 * - Vertical 64.dp top/bottom `BlendMode.DstIn` fading edge + smooth auto-centering scroll.
 * - Tap line to seek, long-press to select lines for sharing, and Auto-scroll pill on manual scroll.
 */
@Composable
fun EchoLyricsView(
    lines: List<LyricLine>,
    positionMs: Long,
    offsetMs: Long,
    isLoading: Boolean,
    isPlaying: Boolean,
    trackKey: Any?,
    onSeekTo: (Long) -> Unit,
    onShareSelected: (List<LyricLine>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nonEmptyLines = remember(lines) { lines.filter { !it.isGap && it.text.isNotBlank() } }
    val isSynced = remember(nonEmptyLines) { nonEmptyLines.any { it.timeMs > 0L } || nonEmptyLines.size > 1 && nonEmptyLines.drop(1).any { it.timeMs > 0L } }

    val effectivePos = positionMs + offsetMs
    val clock = rememberLyricClock(
        trackKey = trackKey to offsetMs,
        positionMs = effectivePos,
        isPlaying = isPlaying,
    )

    val currentLineIndex by remember(nonEmptyLines) {
        derivedStateOf {
            if (!isSynced || nonEmptyLines.isEmpty()) -1
            else nonEmptyLines.indexOfLast { it.timeMs <= clock.longValue }
        }
    }

    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var isAutoScrollEnabled by remember(trackKey) { mutableStateOf(true) }
    var lastManualScrollTime by remember(trackKey) { mutableLongStateOf(0L) }
    var previousLineIndex by remember(trackKey) { mutableIntStateOf(-1) }
    var isSelectionModeActive by remember(trackKey) { mutableStateOf(false) }
    val selectedIndices = remember(trackKey) { mutableStateListOf<Int>() }

    LaunchedEffect(isAutoScrollEnabled, isSynced, isSelectionModeActive, lazyListState.isScrollInProgress, lastManualScrollTime) {
        if (!isAutoScrollEnabled && isSynced && !isSelectionModeActive && !lazyListState.isScrollInProgress) {
            delay(4000)
            isAutoScrollEnabled = true
        }
    }

    suspend fun centerLine(targetIndex: Int) {
        val safeIdx = targetIndex.coerceIn(0, (nonEmptyLines.size - 1).coerceAtLeast(0))
        val info = lazyListState.layoutInfo
        val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
        val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == safeIdx }
        if (itemInfo != null && viewportHeight > 0) {
            val viewportCenter = info.viewportStartOffset + viewportHeight / 2
            val itemCenter = itemInfo.offset + itemInfo.size / 2
            val delta = (itemCenter - viewportCenter).toFloat()
            if (abs(delta) > 4f) {
                lazyListState.animateScrollBy(
                    value = delta,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
        } else {
            val centerOffset = if (viewportHeight > 0) -(viewportHeight / 3) else 0
            lazyListState.scrollToItem(safeIdx, scrollOffset = centerOffset)
        }
    }

    LaunchedEffect(currentLineIndex, isAutoScrollEnabled, nonEmptyLines.size) {
        if (!isSynced || nonEmptyLines.isEmpty()) return@LaunchedEffect
        if (isAutoScrollEnabled && currentLineIndex >= 0 && currentLineIndex != previousLineIndex) {
            centerLine(currentLineIndex)
        }
        previousLineIndex = currentLineIndex
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize(),
    ) {
        if (isLoading && nonEmptyLines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                repeat(7) { idx ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.78f else 0.55f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                }
            }
        } else if (nonEmptyLines.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No lyrics available",
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(0.5f),
                )
            }
        } else {
            val topPad = maxHeight / 3
            val bottomPad = maxHeight / 2

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                modifier = Modifier
                    .fillMaxSize()
                    .echoVerticalFadingEdge(64.dp)
                    .nestedScroll(
                        remember {
                            object : NestedScrollConnection {
                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource,
                                ): Offset {
                                    if (source == NestedScrollSource.UserInput) {
                                        isAutoScrollEnabled = false
                                        lastManualScrollTime = System.currentTimeMillis()
                                    }
                                    return super.onPostScroll(consumed, available, source)
                                }

                                override suspend fun onPostFling(
                                    consumed: Velocity,
                                    available: Velocity,
                                ): Velocity {
                                    isAutoScrollEnabled = false
                                    lastManualScrollTime = System.currentTimeMillis()
                                    return super.onPostFling(consumed, available)
                                }
                            }
                        }
                    ),
            ) {
                itemsIndexed(
                    items = nonEmptyLines,
                    key = { index, item -> "$index-${item.timeMs}" },
                ) { index, line ->
                    val activeTime = if (currentLineIndex in nonEmptyLines.indices) nonEmptyLines[currentLineIndex].timeMs else -1L
                    val isActiveLine = isSynced && (index == currentLineIndex || (activeTime >= 0L && line.timeMs == activeTime))
                    val isSelected = selectedIndices.contains(index)

                    EchoMusicLyricsLine(
                        line = line,
                        nextLineTimeMs = nonEmptyLines.getOrNull(index + 1)?.timeMs,
                        playbackClockMs = if (isActiveLine) clock.longValue else 0L,
                        isSynced = isSynced,
                        isActive = isActiveLine,
                        distanceFromCurrent = if (currentLineIndex >= 0) abs(index - currentLineIndex) else 10,
                        textColor = Color.White,
                        isSelected = isSelected,
                        isSelectionModeActive = isSelectionModeActive,
                        onClick = {
                            if (isSelectionModeActive) {
                                if (isSelected) {
                                    selectedIndices.remove(index)
                                    if (selectedIndices.isEmpty()) isSelectionModeActive = false
                                } else if (selectedIndices.size < 5) {
                                    selectedIndices.add(index)
                                }
                            } else if (isSynced) {
                                onSeekTo((line.timeMs - offsetMs).coerceAtLeast(0L))
                                isAutoScrollEnabled = true
                                scope.launch { centerLine(index) }
                            }
                        },
                        onLongClick = {
                            if (!isSelectionModeActive) {
                                isSelectionModeActive = true
                                selectedIndices.add(index)
                            } else if (!isSelected && selectedIndices.size < 5) {
                                selectedIndices.add(index)
                            }
                        },
                    )
                }
            }
        }

        // Bottom floating Auto-scroll / Selection actions
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            AnimatedVisibility(
                visible = !isAutoScrollEnabled && isSynced && !isSelectionModeActive,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                FilledTonalButton(
                    onClick = {
                        isAutoScrollEnabled = true
                        scope.launch {
                            if (currentLineIndex >= 0) centerLine(currentLineIndex)
                        }
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.20f),
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Auto-scroll",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Auto-scroll", style = MusxTheme.typography.labelLarge)
                }
            }

            AnimatedVisibility(
                visible = isSelectionModeActive,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = {
                            isSelectionModeActive = false
                            selectedIndices.clear()
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.20f),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                    }
                    FilledTonalButton(
                        onClick = {
                            val picked = selectedIndices.sorted().mapNotNull { nonEmptyLines.getOrNull(it) }
                            if (picked.isNotEmpty()) {
                                onShareSelected(picked)
                            }
                            isSelectionModeActive = false
                            selectedIndices.clear()
                        },
                        enabled = selectedIndices.isNotEmpty(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.26f),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share", style = MusxTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EchoMusicLyricsLine(
    line: LyricLine,
    nextLineTimeMs: Long?,
    playbackClockMs: Long,
    isSynced: Boolean,
    isActive: Boolean,
    distanceFromCurrent: Int,
    textColor: Color,
    isSelected: Boolean,
    isSelectionModeActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val duration = remember(line.timeMs, nextLineTimeMs) {
        if (nextLineTimeMs != null && nextLineTimeMs > line.timeMs) nextLineTimeMs - line.timeMs else 4000L
    }
    val activeDuration = remember(duration) { (duration * 0.95).toLong().coerceAtLeast(300L) }

    val wordData = remember(line.text, line.words, activeDuration) {
        if (line.words.isNotEmpty()) {
            line.words.map { w ->
                val wStart = (w.startMs - line.timeMs).coerceAtLeast(0L)
                val wEnd = (w.endMs - line.timeMs).coerceAtLeast(wStart + 50L)
                Triple(w.text, wStart, wEnd)
            }
        } else {
            val words = line.text.split(" ").filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                listOf(Triple(line.text, 0L, activeDuration))
            } else {
                val totalChars = line.text.length
                var acc = 0L
                words.mapIndexed { idx, w ->
                    val spanChars = if (idx < words.lastIndex) w.length + 1 else w.length
                    val start = acc
                    val wDur = if (totalChars > 0) (activeDuration * spanChars.toFloat() / totalChars).toLong() else activeDuration
                    val end = start + wDur
                    acc += wDur
                    Triple(w, start, end)
                }
            }
        }
    }

    val targetAlpha = when {
        !isSynced || (isSelectionModeActive && isSelected) -> 1f
        isActive -> 1f
        distanceFromCurrent == 1 -> 0.65f
        distanceFromCurrent == 2 -> 0.45f
        else -> 0.35f
    }
    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 300),
        label = "echoLineAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.85f,
        animationSpec = tween(durationMillis = 400),
        label = "echoLineScale",
    )

    val alignment = if (line.alignment == LyricAlignment.End) Alignment.End else Alignment.Start
    val textAlign = if (line.alignment == LyricAlignment.End) TextAlign.Right else TextAlign.Left

    Column(
        horizontalAlignment = alignment,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = animatedAlpha
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(enabled = true, onClick = onClick, onLongClick = onLongClick)
            .background(if (isSelected && isSelectionModeActive) Color.White.copy(alpha = 0.16f) else Color.Transparent)
            .padding(horizontal = 24.dp, vertical = (8 * ECHO_LYRICS_LINE_SPACING).dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (textAlign == TextAlign.Right) Arrangement.End else Arrangement.Start,
            verticalArrangement = Arrangement.spacedBy(
                with(LocalDensity.current) {
                    (ECHO_LYRICS_TEXT_SIZE * (ECHO_LYRICS_LINE_SPACING - 1f)).sp.toDp()
                },
            ),
        ) {
            val lineRelTime = (playbackClockMs - line.timeMs).coerceAtLeast(0L)
            wordData.forEachIndexed { index, (wordText, startRelative, endRelative) ->
                EchoMusicWord(
                    wordText = wordText,
                    startRelative = startRelative,
                    endRelative = endRelative,
                    lineRelTime = lineRelTime,
                    isActive = isActive,
                    textColor = textColor,
                    textSize = ECHO_LYRICS_TEXT_SIZE,
                    lineSpacing = ECHO_LYRICS_LINE_SPACING,
                    agentTextAlign = textAlign,
                )
                if (index != wordData.lastIndex) {
                    val isSpacePassed = !isActive || lineRelTime >= endRelative
                    Text(
                        text = " ",
                        fontSize = ECHO_LYRICS_TEXT_SIZE.sp,
                        color = textColor.copy(alpha = if (isSpacePassed) 1f else 0.40f),
                        lineHeight = (ECHO_LYRICS_TEXT_SIZE * ECHO_LYRICS_LINE_SPACING).sp,
                    )
                }
            }
        }

        line.background?.takeIf { !it.isGap && it.text.isNotBlank() }?.let { bg ->
            Text(
                text = bg.text,
                fontSize = (ECHO_LYRICS_TEXT_SIZE * 0.72f).sp,
                color = textColor.copy(alpha = 0.72f),
                textAlign = textAlign,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
                lineHeight = (ECHO_LYRICS_TEXT_SIZE * 0.72f * ECHO_LYRICS_LINE_SPACING).sp,
            )
        }
    }
}

@Composable
private fun EchoMusicWord(
    wordText: String,
    startRelative: Long,
    endRelative: Long,
    lineRelTime: Long,
    isActive: Boolean,
    textColor: Color,
    textSize: Float,
    lineSpacing: Float,
    agentTextAlign: TextAlign,
) {
    val wordDuration = (endRelative - startRelative).coerceAtLeast(1L)
    val isWordComplete = !isActive || lineRelTime >= endRelative
    val isWordActive = isActive && lineRelTime in startRelative until endRelative

    val progress = when {
        !isActive -> 0f
        lineRelTime >= endRelative -> 1f
        lineRelTime <= startRelative -> 0f
        else -> ((lineRelTime - startRelative).toFloat() / wordDuration).coerceIn(0f, 1f)
    }

    val baseAlpha = if (isActive) 0.40f else 1f
    val sinProgress = sin(progress * PI).toFloat()
    val activeLift = if (isWordActive) -1.8f * sinProgress else 0f
    val wordScale = if (isWordActive) 1f + 0.018f * sinProgress else 1f
    val density = LocalDensity.current

    Box(
        modifier = Modifier.graphicsLayer {
            if (isWordActive) {
                translationY = activeLift * density.density
                scaleX = wordScale
                scaleY = wordScale
            }
        },
    ) {
        Text(
            text = wordText,
            fontSize = textSize.sp,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
            color = textColor.copy(alpha = baseAlpha),
            lineHeight = (textSize * lineSpacing).sp,
            textAlign = agentTextAlign,
        )

        if (isActive && (isWordComplete || isWordActive)) {
            Text(
                text = wordText,
                fontSize = textSize.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
                lineHeight = (textSize * lineSpacing).sp,
                textAlign = agentTextAlign,
                style = TextStyle(
                    shadow = if (isWordActive) {
                        Shadow(
                            color = textColor.copy(alpha = 0.45f + 0.25f * sinProgress),
                            offset = Offset.Zero,
                            blurRadius = 10f + 8f * sinProgress,
                        )
                    } else {
                        Shadow(
                            color = textColor.copy(alpha = 0.25f),
                            offset = Offset.Zero,
                            blurRadius = 4f,
                        )
                    },
                ),
                modifier = if (isWordActive) {
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val feather = 8.dp.toPx()
                            val sweepEnd = size.width * progress
                            val totalWidth = size.width + feather
                            val stopOpaque = if (totalWidth > 0f) (sweepEnd / totalWidth).coerceIn(0f, 1f) else 1f
                            val stopTrans = if (totalWidth > 0f) ((sweepEnd + feather) / totalWidth).coerceIn(0f, 1f) else 1f
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black,
                                    stopOpaque to Color.Black,
                                    stopTrans to Color.Transparent,
                                    1.0f to Color.Transparent,
                                    startX = 0f,
                                    endX = totalWidth,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                } else {
                    Modifier
                },
            )
        }
    }
}

private fun Modifier.echoVerticalFadingEdge(fadeLength: Dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fadePx = fadeLength.toPx().coerceAtMost(size.height / 2f)
        if (fadePx > 0f) {
            val topFrac = (fadePx / size.height).coerceIn(0f, 0.45f)
            val botFrac = (1f - topFrac).coerceIn(0.55f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    topFrac to Color.Black,
                    botFrac to Color.Black,
                    1.0f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }
