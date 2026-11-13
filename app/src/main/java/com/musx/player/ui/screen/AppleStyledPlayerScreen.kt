package com.musx.player.ui.screen

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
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

/** BitChord-inspired full-bleed player using Musx's existing playback actions. */
@Composable
fun AppleStyledPlayerScreen(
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
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember(audioManager) {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(state.progress) }
    var showQueue by remember { mutableStateOf(false) }
    val progress = if (isScrubbing) scrubFraction else state.progress
    val position = if (isScrubbing) (scrubFraction * state.duration).toLong() else state.currentPosition
    val foreground = Color.White
    val muted = Color.White.copy(alpha = 0.58f)
    val bg = Brush.verticalGradient(listOf(Color(0xCC101014), Color(0xF20B0B0E), Color(0xFF08080A)))

    Box(modifier.fillMaxSize().background(Color.Black)) {
        // BitChord's backdrop takes its color and texture from the active sleeve.
        MusxArtworkImage(song.artworkUrl, Modifier.fillMaxSize().blur(64.dp))
        Box(Modifier.fillMaxSize().background(bg))

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp).padding(top = 12.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                MusxIconButton(onClick = onCollapse, size = 42.dp, backgroundColor = Color.White.copy(alpha = 0.12f)) {
                    MusxIconChevronDown(tint = foreground, size = 20.dp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText("PLAYING FROM", style = MusxTheme.typography.labelSmall.copy(color = muted, letterSpacing = androidx.compose.ui.unit.TextUnit(1.4f, androidx.compose.ui.unit.TextUnitType.Sp)))
                    BasicText("YouTube Music", style = MusxTheme.typography.labelLarge.copy(color = foreground), maxLines = 1)
                }
                // Keep the familiar source artwork control in the header as a direct route to Up Next.
                MusxIconButton(onClick = { showQueue = !showQueue }, size = 42.dp, backgroundColor = if (showQueue) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f)) {
                    MusxIconLibrary(tint = foreground, size = 18.dp)
                }
            }

            if (showQueue) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText("Up Next", style = MusxTheme.typography.titleLarge.copy(color = foreground))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(state.queue, key = { index, item -> "${item.id}_$index" }) { _, item ->
                            MusxSongItem(song = item, isPlaying = state.isPlaying, isCurrent = item.id == song.id, onClick = { onSelectQueueSong(item, state.queue) })
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BoxWithArtwork(song = song)
                    Spacer(Modifier.height(28.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            BasicText(song.title, style = MusxTheme.typography.titleLarge.copy(color = foreground), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(song.artist, style = MusxTheme.typography.bodyLarge.copy(color = muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // Decorative sleeve disc matching BitChord's translucent track actions.
                        Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            BasicText("♪", style = MusxTheme.typography.titleMedium.copy(color = foreground))
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MusxSlider(
                    value = progress,
                    onValueChange = { scrubFraction = it; isScrubbing = true },
                    onValueChangeFinished = { onSeekTo((scrubFraction * state.duration).toLong()); isScrubbing = false },
                    trackHeight = 2.dp,
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.28f),
                    thumbColor = Color.White
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 1.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(playerTime(position), style = MusxTheme.typography.labelSmall.copy(color = muted))
                    BasicText("-${playerTime((state.duration - position).coerceAtLeast(0L))}", style = MusxTheme.typography.labelSmall.copy(color = muted))
                }
            }

            Spacer(Modifier.height(11.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                MusxIconButton(onClick = onSkipPrevious, size = 58.dp) { MusxIconSkipPrevious(tint = foreground, size = 30.dp) }
                MusxIconButton(onClick = onPlayPause, size = 78.dp) {
                    if (state.isPlaying) MusxIconPause(tint = foreground, size = 34.dp) else MusxIconPlay(tint = foreground, size = 34.dp)
                }
                MusxIconButton(onClick = onSkipNext, size = 58.dp) { MusxIconSkipNext(tint = foreground, size = 30.dp) }
            }

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                VolumeGlyph(isLow = true, tint = muted)
                Spacer(Modifier.size(10.dp))
                MusxSlider(
                    value = volume,
                    onValueChange = { fraction ->
                        volume = fraction
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction * maxVolume).toInt().coerceIn(0, maxVolume), 0)
                    },
                    onValueChangeFinished = {},
                    trackHeight = 5.dp,
                    activeColor = Color.White.copy(alpha = 0.8f),
                    inactiveColor = Color.White.copy(alpha = 0.25f),
                    thumbColor = Color.White
                )
                Spacer(Modifier.size(10.dp))
                VolumeGlyph(isLow = false, tint = muted)
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.size(46.dp))
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)).padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusxIconButton(onClick = onToggleShuffle, size = 42.dp, backgroundColor = if (state.shuffleEnabled) Color.White.copy(alpha = 0.18f) else Color.Transparent) {
                        MusxIconShuffle(tint = if (state.shuffleEnabled) foreground else muted, size = 19.dp)
                    }
                    Box(Modifier.size(width = 1.dp, height = 22.dp).background(Color.White.copy(alpha = 0.18f)))
                    MusxIconButton(onClick = onCycleRepeat, size = 42.dp, backgroundColor = if (state.repeatMode != RepeatMode.OFF) Color.White.copy(alpha = 0.18f) else Color.Transparent) {
                        Box(contentAlignment = Alignment.Center) {
                            MusxIconRepeat(tint = if (state.repeatMode != RepeatMode.OFF) foreground else muted, size = 19.dp)
                            if (state.repeatMode == RepeatMode.ONE) BasicText("1", style = MusxTheme.typography.labelSmall.copy(color = foreground))
                        }
                    }
                }
                MusxIconButton(onClick = { showQueue = !showQueue }, size = 46.dp, backgroundColor = if (showQueue) Color.White.copy(alpha = 0.2f) else Color.Transparent) {
                    MusxIconLibrary(tint = if (showQueue) foreground else muted, size = 20.dp)
                }
            }
        }
    }
}

@Composable
private fun BoxWithArtwork(song: Song) {
    Box(Modifier.fillMaxWidth(0.9f).aspectRatio(1f)) {
        MusxArtworkImage(song.artworkUrl, Modifier.fillMaxSize(), ContinuousCornerShape(20.dp))
    }
}

@Composable
private fun VolumeGlyph(isLow: Boolean, tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val speaker = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.40f); lineTo(w * 0.34f, h * 0.40f)
            lineTo(w * 0.62f, h * 0.18f); lineTo(w * 0.62f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.60f); lineTo(w * 0.12f, h * 0.60f); close()
        }
        drawPath(speaker, tint)
        val p = androidx.compose.ui.graphics.Path().apply {
            if (isLow) {
                moveTo(w * 0.72f, h * 0.38f); quadraticTo(w * 0.88f, h * 0.5f, w * 0.72f, h * 0.62f)
            } else {
                moveTo(w * 0.70f, h * 0.26f); quadraticTo(w * 0.98f, h * 0.5f, w * 0.70f, h * 0.74f)
                moveTo(w * 0.78f, h * 0.12f); quadraticTo(w * 1.16f, h * 0.5f, w * 0.78f, h * 0.88f)
            }
        }
        drawPath(p, tint, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun playerTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes % 60, seconds)
    else String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
