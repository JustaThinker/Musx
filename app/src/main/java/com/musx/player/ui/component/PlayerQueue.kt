package com.musx.player.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.QueueTier
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.R
import kotlin.math.abs
import kotlin.math.roundToInt

private val QUEUE_ROW_MOTION = tween<IntOffset>(durationMillis = 200, easing = FastOutSlowInEasing)

data class QueueTrack(val timelineIndex: Int, val song: Song, val key: String)

enum class QueueSection { USER, CONTEXT, AUTOPLAY }

class QueueTracks(
    val nowPlaying: QueueTrack?,
    val user: List<QueueTrack>,
    val context: List<QueueTrack>,
    val autoplay: List<QueueTrack>,
    val history: List<QueueTrack> = emptyList(),
) {
    operator fun get(section: QueueSection): List<QueueTrack> = when (section) {
        QueueSection.USER -> user
        QueueSection.CONTEXT -> context
        QueueSection.AUTOPLAY -> autoplay
    }

    companion object {
        val EMPTY = QueueTracks(null, emptyList(), emptyList(), emptyList())
    }
}

fun splitQueue(queue: List<Song>, currentIndex: Int, showHistory: Boolean = false): QueueTracks {
    if (currentIndex !in queue.indices) return QueueTracks.EMPTY
    val seen = HashMap<String, Int>()
    val occurrence = IntArray(queue.size) { i ->
        val id = queue[i].videoId.ifBlank { queue[i].id }
        seen.getOrDefault(id, 0).also { seen[id] = it + 1 }
    }
    val usedKeys = HashSet<String>()
    fun track(index: Int, prefix: String): QueueTrack {
        val song = queue[index]
        val songId = song.videoId.ifBlank { song.id }
        val base = prefix + "_" + (song.queueEntryId ?: "${songId}#${occurrence[index]}")
        var key = base
        var repeat = 1
        while (!usedKeys.add(key)) key = base + "~" + repeat++
        return QueueTrack(index, song, key)
    }

    val user = ArrayList<QueueTrack>()
    val context = ArrayList<QueueTrack>()
    val autoplay = ArrayList<QueueTrack>()
    for (index in currentIndex + 1 until queue.size) {
        when (queue[index].queueTier) {
            QueueTier.USER_QUEUE -> user += track(index, "user")
            QueueTier.CONTEXT -> context += track(index, "context")
            QueueTier.AUTOPLAY -> autoplay += track(index, "autoplay")
        }
    }
    val history = if (showHistory) (0 until currentIndex).map { track(it, "history") } else emptyList()
    return QueueTracks(track(currentIndex, "np"), user, context, autoplay, history)
}

private fun LazyItemScope.queueMotion(): Modifier =
    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = QUEUE_ROW_MOTION)

private val QUEUE_EDGE_SCROLL_ZONE = 40.dp
private val QUEUE_EDGE_SCROLL_SPEED = 340.dp

fun edgeScrollSpeed(
    top: Float,
    bottom: Float,
    viewportStart: Int,
    viewportEnd: Int,
    zone: Float,
    speed: Float,
): Float {
    if (zone <= 0f) return 0f
    val intoStart = (viewportStart + zone) - top
    val intoEnd = bottom - (viewportEnd - zone)
    val reach = when {
        intoStart > 0f && intoEnd <= 0f -> -intoStart
        intoEnd > 0f && intoStart <= 0f -> intoEnd
        else -> return 0f
    }
    val ramp = speed * (0.2f + 0.8f * (abs(reach) / zone).coerceAtMost(1f))
    return if (reach < 0f) -ramp else ramp
}

internal class QueueDrag(private val listState: LazyListState) {
    var tracks = QueueTracks.EMPTY
    var onMove: (Int, Int) -> Unit = { _, _ -> }
    var onActiveChange: (Boolean) -> Unit = {}
    var edgeZone = 0f
    var edgeSpeed = 0f

    var held by mutableStateOf<QueueTrack?>(null)
        private set
    var heldTop by mutableFloatStateOf(0f)
        private set

    private var heldSection: QueueSection? = null
    private var heldCenter = 0f
    private var heldSize = 0f
    private var autoScrollSpeed = 0f
    var autoScrollDir by mutableIntStateOf(0)
        private set
    private var awaiting: Int? = null

    fun start(key: String, section: QueueSection) {
        val row = tracks[section].firstOrNull { it.key == key } ?: return
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        held = row
        heldSection = section
        heldSize = item.size.toFloat()
        heldCenter = item.offset + heldSize / 2f
        heldTop = item.offset.toFloat()
        onActiveChange(true)
    }

    fun end(key: String) {
        if (held?.key != key) return
        held = null
        heldSection = null
        setAutoScroll(0f)
        onActiveChange(false)
    }

    fun scrolled() {
        val key = held?.key ?: return
        val section = heldSection ?: return
        aimAutoScroll(heldTop, key, tracks[section])
    }

    fun drag(deltaY: Float) {
        val key = held?.key ?: return
        val section = heldSection ?: return
        val rows = tracks[section]
        val info = listState.layoutInfo
        val items = info.visibleItemsInfo
        val half = heldSize / 2f

        var center = heldCenter + deltaY
        rows.firstOrNull()?.let { first ->
            items.firstOrNull { it.key == first.key }?.let { center = center.coerceAtLeast(it.offset + half) }
        }
        rows.lastOrNull()?.let { last ->
            items.firstOrNull { it.key == last.key }?.let { center = center.coerceAtMost(it.offset + it.size - half) }
        }
        heldCenter = center
        val top = center - half
        val minTop = info.viewportStartOffset.toFloat()
        heldTop = top.coerceIn(minTop, (info.viewportEndOffset - heldSize).toFloat().coerceAtLeast(minTop))

        val dragged = items.firstOrNull { it.key == key } ?: return setAutoScroll(0f)
        aimAutoScroll(top, key, rows)

        awaiting?.let {
            if (dragged.index != it) return
            awaiting = null
        }
        val target = items
            .filter { item -> item.key != key && rows.any { it.key == item.key } }
            .minByOrNull { abs(it.offset + it.size / 2f - center) }
            ?: return

        if (abs(center - (target.offset + target.size / 2f)) > target.size / 2f) return
        if (target.index == listState.firstVisibleItemIndex && listState.canScrollBackward) return
        val from = rows.firstOrNull { it.key == key }?.timelineIndex ?: return
        val to = rows.firstOrNull { it.key == target.key }?.timelineIndex ?: return
        onMove(from, to)
        awaiting = target.index
    }

    private fun aimAutoScroll(top: Float, key: String, rows: List<QueueTrack>) {
        val info = listState.layoutInfo
        val speed = edgeScrollSpeed(
            top = top,
            bottom = top + heldSize,
            viewportStart = info.viewportStartOffset,
            viewportEnd = info.viewportEndOffset,
            zone = edgeZone,
            speed = edgeSpeed,
        )
        val blocked = when {
            speed < 0f -> rows.firstOrNull()?.key == key || !listState.canScrollBackward
            speed > 0f -> rows.lastOrNull()?.key == key || !listState.canScrollForward
            else -> true
        }
        setAutoScroll(if (blocked) 0f else speed)
    }

    private fun setAutoScroll(speed: Float) {
        autoScrollSpeed = speed
        val direction = when {
            speed > 0f -> 1
            speed < 0f -> -1
            else -> 0
        }
        if (autoScrollDir != direction) autoScrollDir = direction
    }
}

@Composable
private fun rememberQueueDrag(
    listState: LazyListState,
    tracks: QueueTracks,
    onMove: (Int, Int) -> Unit,
    onActiveChange: (Boolean) -> Unit,
): QueueDrag {
    val drag = remember(listState) { QueueDrag(listState) }
    drag.tracks = tracks
    drag.onMove = onMove
    drag.onActiveChange = onActiveChange
    with(LocalDensity.current) {
        drag.edgeZone = QUEUE_EDGE_SCROLL_ZONE.toPx()
        drag.edgeSpeed = QUEUE_EDGE_SCROLL_SPEED.toPx()
    }
    val direction = drag.autoScrollDir
    LaunchedEffect(drag, direction) {
        if (direction == 0) return@LaunchedEffect
        listState.scroll {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
                previous = now
                if (scrollBy(drag.autoScrollDir * 300f * seconds) == 0f) break
                drag.scrolled()
            }
        }
    }
    return drag
}

/**
 * Rich interactive Queue Component based on bitchord's 3-tier queue architecture.
 */
@Composable
fun MusxPlayerQueue(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    autoplayEnabled: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    showHistory: Boolean = false,
) {
    val listState = rememberLazyListState()
    val tracks = remember(queue, currentIndex, showHistory) { splitQueue(queue, currentIndex, showHistory) }
    val drag = rememberQueueDrag(listState, tracks, onMove, {})
    val nowPlaying = tracks.nowPlaying
    val contextSong = tracks.context.firstOrNull()?.song
    val contextTitle = contextSong?.playbackSource?.takeIf { it.isNotBlank() }
        ?: contextSong?.album?.takeIf { it.isNotBlank() }
        ?: nowPlaying?.song?.playbackSource?.takeIf { it.isNotBlank() }
        ?: nowPlaying?.song?.album?.takeIf { it.isNotBlank() }

    var hasScrolledOnce by remember { mutableStateOf(false) }
    LaunchedEffect(currentIndex, nowPlaying?.key, showHistory) {
        val nowPlayingRow = if (tracks.history.isEmpty()) 0 else tracks.history.size + 1
        val scrolledAway = listState.firstVisibleItemIndex != nowPlayingRow || listState.firstVisibleItemScrollOffset != 0
        if (drag.held == null && nowPlaying != null && scrolledAway) {
            if (hasScrolledOnce) {
                listState.animateScrollToItem(nowPlayingRow)
            } else {
                listState.scrollToItem(nowPlayingRow)
                hasScrolledOnce = true
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Queue Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = stringResource(R.string.queue_header_count, queue.size),
                    style = MusxTheme.typography.titleLarge.copy(color = Color.White),
                )
                if (tracks.user.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(onClick = onClear)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        BasicText(
                            text = stringResource(R.string.queue_clear_user),
                            style = MusxTheme.typography.labelSmall.copy(color = Color.White),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // History Section
                if (tracks.history.isNotEmpty()) {
                    item(key = "header-history") {
                        QueueSectionHeading(title = stringResource(R.string.queue_previously_played))
                    }
                    items(tracks.history, key = { it.key }) { track ->
                        InlineQueueRow(
                            song = track.song,
                            isCurrent = false,
                            isPlaying = false,
                            onClick = { onJumpTo(track.timelineIndex) },
                            onRemove = { onRemove(track.timelineIndex) },
                            modifier = queueMotion(),
                        )
                    }
                }

                // Now Playing
                if (nowPlaying != null) {
                    item(key = "header-now-playing") {
                        QueueSectionHeading(title = stringResource(R.string.queue_now_playing))
                    }
                    item(key = nowPlaying.key) {
                        InlineQueueRow(
                            song = nowPlaying.song,
                            isCurrent = true,
                            isPlaying = isPlaying,
                            onClick = { onJumpTo(nowPlaying.timelineIndex) },
                            onRemove = { onRemove(nowPlaying.timelineIndex) },
                            modifier = queueMotion(),
                        )
                    }
                }

                // Next in Queue (User Queue)
                if (tracks.user.isNotEmpty()) {
                    item(key = "header-user-queue") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 6.dp)
                                .then(queueMotion()),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = stringResource(R.string.queue_next),
                                style = MusxTheme.typography.titleMedium.copy(color = Color.White.copy(alpha = 0.8f)),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onClear)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                BasicText(
                                    text = stringResource(R.string.action_clear),
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.accent),
                                )
                            }
                        }
                    }
                    queueSection(tracks.user, QueueSection.USER, drag, onJumpTo, onRemove)
                }

                // Context (Album / Playlist / Source)
                if (tracks.context.isNotEmpty()) {
                    item(key = "header-context") {
                        QueueSectionHeading(
                            title = if (contextTitle != null) stringResource(R.string.queue_next_from, contextTitle) else stringResource(R.string.queue_up_next),
                            modifier = queueMotion(),
                        )
                    }
                    queueSection(tracks.context, QueueSection.CONTEXT, drag, onJumpTo, onRemove)
                }

                // Autoplay Section
                if (autoplayEnabled || tracks.autoplay.isNotEmpty()) {
                    item(key = "autoplay-heading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 8.dp)
                                .then(queueMotion()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                BasicText(
                                    text = stringResource(R.string.queue_autoplay),
                                    style = MusxTheme.typography.titleMedium.copy(color = Color.White),
                                )
                                BasicText(
                                    text = stringResource(if (tracks.autoplay.isNotEmpty()) R.string.queue_autoplay_similar_description else R.string.queue_autoplay_fill_description),
                                    style = MusxTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.55f)),
                                )
                            }
                        }
                    }
                    queueSection(tracks.autoplay, QueueSection.AUTOPLAY, drag, onJumpTo, onRemove)
                }
            }
        }

        // Lifted row during drag
        drag.held?.let { held ->
            Box(Modifier.matchParentSize()) {
                InlineQueueRow(
                    song = held.song,
                    isCurrent = false,
                    isPlaying = false,
                    onClick = {},
                    onRemove = {},
                    draggable = true,
                    lifted = true,
                    modifier = Modifier.offset { IntOffset(0, drag.heldTop.roundToInt()) },
                )
            }
        }
    }
}

private fun LazyListScope.queueSection(
    rows: List<QueueTrack>,
    section: QueueSection,
    drag: QueueDrag,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    items(rows, key = { it.key }) { track ->
        val held = drag.held?.key == track.key
        if (held) {
            DisposableEffect(Unit) { onDispose { drag.end(track.key) } }
        }
        InlineQueueRow(
            song = track.song,
            isCurrent = false,
            isPlaying = false,
            onClick = { onJumpTo(track.timelineIndex) },
            onRemove = { onRemove(track.timelineIndex) },
            draggable = true,
            onDragStart = { drag.start(track.key, section) },
            onDrag = drag::drag,
            onDragEnd = { drag.end(track.key) },
            modifier = if (held) Modifier.alpha(0f) else queueMotion(),
        )
    }
}

@Composable
private fun QueueSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = title,
        style = MusxTheme.typography.titleMedium.copy(color = Color.White.copy(alpha = 0.78f)),
        modifier = modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun InlineQueueRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    draggable: Boolean = false,
    lifted: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ContinuousCornerShape(8.dp))
            .background(if (lifted) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (draggable) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 44.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() },
                            onDrag = { change, amount ->
                                change.consume()
                                onDrag(amount.y)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.DragHandle,
                    contentDescription = stringResource(R.string.accessibility_queue_drag),
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        MusxArtworkImage(
            artworkUrl = song.artworkUrl,
            modifier = Modifier.size(44.dp),
            shape = ContinuousCornerShape(6.dp),
        )

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            BasicText(
                text = song.title,
                style = MusxTheme.typography.rowTitle.copy(
                    color = if (isCurrent) MusxTheme.colors.accent else Color.White,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = song.artist,
                style = MusxTheme.typography.bodyMedium.copy(
                    color = Color.White.copy(alpha = 0.55f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isCurrent) {
            if (isPlaying) {
                MusxMiniEqualizer(
                    color = MusxTheme.colors.accent,
                    modifier = Modifier.size(width = 18.dp, height = 16.dp),
                )
            } else {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.accessibility_current_track),
                    tint = MusxTheme.colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        // Remove from queue button
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.accessibility_queue_remove),
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
