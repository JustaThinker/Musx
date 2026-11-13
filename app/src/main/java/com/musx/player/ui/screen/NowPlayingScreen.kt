package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.MusxPlaybackState
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconChevronDown
import com.musx.player.ui.component.MusxIconLibrary
import com.musx.player.ui.component.MusxIconPause
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxIconRepeat
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxIconSkipNext
import com.musx.player.ui.component.MusxIconSkipPrevious
import com.musx.player.ui.component.MusxSlider
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.theme.MusxTheme
import java.util.Locale

/** Original Musx player, preserved as the default player style. */
@Composable
fun NowPlayingScreen(
    state: MusxPlaybackState,
    onCollapse: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectQueueSong: (Song, List<Song>) -> Unit,
    modifier: Modifier = Modifier
) {
    val song = state.currentSong ?: return
    val accent = MusxTheme.colors.accent
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var showQueue by remember { mutableStateOf(false) }
    val currentPosition = if (isScrubbing) (scrubFraction * state.duration).toLong() else state.currentPosition
    val displayProgress = if (state.duration > 0) {
        if (isScrubbing) scrubFraction else (state.currentPosition.toFloat() / state.duration.toFloat())
    } else 0f
    val bgGradient = Brush.verticalGradient(
        listOf(accent.copy(alpha = 0.35f), MusxTheme.colors.surfaceElevated.copy(alpha = 0.85f), MusxTheme.colors.background)
    )

    Box(
        modifier = modifier.fillMaxSize().background(MusxTheme.colors.background).background(bgGradient)
            .padding(horizontal = 24.dp).padding(top = 28.dp, bottom = 32.dp)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MusxIconButton(onClick = onCollapse, size = 40.dp, backgroundColor = Color.White.copy(alpha = 0.08f), borderColor = Color.White.copy(alpha = 0.12f)) {
                    MusxIconChevronDown(tint = MusxTheme.colors.textPrimary, size = 20.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText("PLAYING FROM YOUTUBE", style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textTertiary, letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)))
                    BasicText(song.artist, style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                MusxIconButton(onClick = { showQueue = !showQueue }, size = 40.dp, backgroundColor = if (showQueue) MusxTheme.colors.accentContainer else Color.White.copy(alpha = 0.08f), borderColor = if (showQueue) MusxTheme.colors.accent else Color.White.copy(alpha = 0.12f)) {
                    MusxIconLibrary(tint = if (showQueue) MusxTheme.colors.accent else MusxTheme.colors.textPrimary, size = 18.dp)
                }
            }
            if (showQueue) {
                Column(Modifier.weight(1f).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText("Playing Queue (${state.queue.size} songs)", style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary))
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(state.queue, key = { index, qSong -> "${qSong.id}_$index" }) { _, qSong ->
                            MusxSongItem(song = qSong, isPlaying = state.isPlaying, isCurrent = qSong.id == song.id, onClick = { onSelectQueueSong(qSong, state.queue) })
                        }
                    }
                }
            } else {
                Column(Modifier.weight(1f).padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.fillMaxWidth(0.88f).aspectRatio(1f)) {
                        MusxArtworkImage(song.artworkUrl, Modifier.fillMaxSize(), ContinuousCornerShape(28.dp))
                    }
                    Spacer(Modifier.height(28.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText(song.title, style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BasicText(song.artist, style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textSecondary, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    MusxSlider(value = displayProgress, onValueChange = { fraction -> isScrubbing = true; scrubFraction = fraction }, onValueChangeFinished = { onSeekTo((scrubFraction * state.duration).toLong()); isScrubbing = false })
                    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText(formatTime(currentPosition), style = MusxTheme.typography.monoTime.copy(color = MusxTheme.colors.textSecondary))
                        BasicText(formatTime(state.duration), style = MusxTheme.typography.monoTime.copy(color = MusxTheme.colors.textTertiary))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MusxIconButton(onClick = onToggleShuffle, size = 46.dp, backgroundColor = if (state.shuffleEnabled) MusxTheme.colors.accentContainer else Color.Transparent) {
                        MusxIconShuffle(tint = if (state.shuffleEnabled) MusxTheme.colors.accent else MusxTheme.colors.textSecondary, size = 20.dp)
                    }
                    MusxIconButton(onClick = onSkipPrevious, size = 50.dp) { MusxIconSkipPrevious(tint = MusxTheme.colors.textPrimary, size = 26.dp) }
                    MusxIconButton(onClick = onPlayPause, size = 68.dp, shape = ContinuousCornerShape(24.dp), backgroundColor = MusxTheme.colors.accent) {
                        if (state.isPlaying) MusxIconPause(tint = MusxTheme.colors.onAccent, size = 28.dp) else MusxIconPlay(tint = MusxTheme.colors.onAccent, size = 28.dp)
                    }
                    MusxIconButton(onClick = onSkipNext, size = 50.dp) { MusxIconSkipNext(tint = MusxTheme.colors.textPrimary, size = 26.dp) }
                    MusxIconButton(onClick = onCycleRepeat, size = 46.dp, backgroundColor = if (state.repeatMode != RepeatMode.OFF) MusxTheme.colors.accentContainer else Color.Transparent) {
                        Box(contentAlignment = Alignment.Center) {
                            MusxIconRepeat(tint = if (state.repeatMode != RepeatMode.OFF) MusxTheme.colors.accent else MusxTheme.colors.textSecondary, size = 20.dp)
                            if (state.repeatMode == RepeatMode.ONE) BasicText("1", style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.accent, fontSize = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp)), modifier = Modifier.padding(bottom = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes % 60, seconds)
    else String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
