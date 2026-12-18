package com.musx.player.ui.screen

import androidx.compose.foundation.clickable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.data.lyrics.LyricLine
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.player.rememberLyricClock
import com.musx.player.ui.theme.MusxTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/** Where the active line sits, as a share of the panel's height. */
private const val ACTIVE_LANE = 0.38f

/**
 * Lyrics for the current track.
 *
 * Stateless about fetching — it renders [lines] and the playhead and reports
 * taps and offset nudges upward — but not about time. The playhead it draws with
 * is [rememberLyricClock]: the player's reading, carried forward a frame at a
 * time and steered by the readings that follow. Reading `positionMs` directly
 * meant a highlight that moved in quarter-second steps, because that is as often
 * as the player reports.
 *
 * Word-synced lines are swept by clipping a bright copy of the line in the draw
 * phase — the same two-copy approach BitChord uses, because colouring an
 * AnnotatedString can only change a whole word at a time and turns the sweep
 * into a flicker.
 */
@Composable
fun LyricsScreen(
    lines: List<LyricLine>,
    positionMs: Long,
    isLoading: Boolean,
    offsetMs: Long,
    onSeekTo: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Which source answered, shown beside the title. Null hides the label. */
    providerLabel: String? = null,
    /** Drives the clock: a paused player holds still instead of running on. */
    isPlaying: Boolean = false,
    /** Changes on a track change (and an offset nudge), starting a new clock. */
    trackKey: Any? = null,
) {
    val effectivePosition = positionMs + offsetMs
    val clock = rememberLyricClock(
        trackKey = listOf(trackKey, offsetMs),
        positionMs = effectivePosition,
        isPlaying = isPlaying,
    )
    // Read inside derivedStateOf so the sixty-a-second clock only recomposes the
    // panel when the *line* changes, not every frame.
    val activeIndex by remember(lines) {
        derivedStateOf {
            if (lines.isEmpty()) -1 else lines.indexOfLast { it.timeMs <= clock.longValue }
        }
    }
    val listState = rememberLazyListState()

    // Scroll so the line being sung lands in the same place on the panel every
    // time, a little above the middle — not at the top edge, which is where
    // `animateScrollToItem(index)` leaves it.
    LaunchedEffect(activeIndex, lines.size) {
        val index = activeIndex
        if (index < 0 || index > lines.lastIndex) return@LaunchedEffect
        val info = listState.layoutInfo
        val viewport = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(0)
        if (viewport == 0) return@LaunchedEffect
        val lane = viewport * ACTIVE_LANE
        val item = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) {
            listState.animateScrollToItem(index, scrollOffset = -lane.roundToInt())
            return@LaunchedEffect
        }
        listState.animateScrollToItem(index, scrollOffset = -lane.roundToInt())
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                BasicText(
                    stringResource(R.string.lyrics_title),
                    style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textTertiary),
                )
                if (!providerLabel.isNullOrBlank()) {
                    BasicText(
                        providerLabel,
                        style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textTertiary.copy(alpha = 0.7f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (offsetMs != 0L) {
                    BasicText(
                        stringResource(R.string.lyrics_offset_label, offsetMs),
                        style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textTertiary),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetOffset)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
                LyricsChip(label = "−0.2") { onNudgeOffset(-200L) }
                LyricsChip(label = "+0.2") { onNudgeOffset(200L) }
                MusxIconButton(onClick = onClose, size = 40.dp) {
                    MusxIconClose(tint = MusxTheme.colors.textSecondary, size = 16.dp)
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                isLoading -> CenterMessage(stringResource(R.string.lyrics_loading))
                lines.isEmpty() -> CenterMessage(
                    stringResource(R.string.lyrics_empty_title),
                    stringResource(R.string.lyrics_empty_message),
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(lines) { index, line ->
                        if (line.isGap) {
                            Spacer(Modifier.height(6.dp))
                        } else {
                            LyricRow(
                                line = line,
                                isActive = index == activeIndex,
                                clock = clock,
                                onClick = { onSeekTo((line.timeMs - offsetMs).coerceAtLeast(0L)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricRow(
    line: LyricLine,
    isActive: Boolean,
    clock: State<Long>,
    onClick: () -> Unit,
) {
    val baseColor = if (isActive) MusxTheme.colors.textPrimary else MusxTheme.colors.textTertiary
    val unsungColor = MusxTheme.colors.textTertiary
    val style = (if (isActive) MusxTheme.typography.titleLarge else MusxTheme.typography.titleMedium)
        .copy(color = baseColor, textAlign = TextAlign.Start)

    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 2.dp)

    if (!line.isWordSynced) {
        BasicText(text = line.text, style = style, modifier = rowModifier)
        return
    }

    // Two copies of the same text stacked: a dim one and a bright one clipped to
    // whatever has been sung. Same string, same style, same constraints, so the
    // two lay out identically and the bright copy lands exactly on top. The clip
    // is recomputed in the draw phase, so a frame costs one clip and one redraw
    // of already-measured text.
    Box(modifier = rowModifier) {
        BasicText(text = line.text, style = style.copy(color = unsungColor))
        BasicText(
            text = line.text,
            style = style,
            modifier = Modifier.drawWithContent {
                val fraction = line.sungFractionAt(clock.value)
                clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() }
            },
        )
    }
}

/** Share of the line's characters already sung, 0..1. */
private fun LyricLine.sungFractionAt(positionMs: Long): Float {
    if (words.isEmpty() || positionMs < timeMs) return 0f
    var total = 0
    var sung = 0
    words.forEach { word ->
        total += word.text.length
        sung += word.charsSungAt(positionMs).toInt().coerceIn(0, word.text.length)
    }
    if (total == 0) return 0f
    return sung.toFloat() / total
}

@Composable
private fun LyricsChip(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
private fun CenterMessage(title: String, message: String? = null) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            title,
            style = MusxTheme.typography.titleMedium.copy(
                color = MusxTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            ),
        )
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            BasicText(
                message,
                style = MusxTheme.typography.bodyMedium.copy(
                    color = MusxTheme.colors.textTertiary,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}
