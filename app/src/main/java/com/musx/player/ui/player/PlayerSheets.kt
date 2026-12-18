package com.musx.player.ui.player

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.musx.player.App
import com.musx.player.R
import com.musx.player.data.lyrics.LyricLine
import com.musx.player.data.lyrics.LyricsSource
import com.musx.player.data.model.Song
import com.musx.player.data.model.UserPlaylist
import com.musx.player.playback.AudioRouting
import com.musx.player.playback.audio.bluetooth.BluetoothTelemetry
import com.musx.player.ui.ProviderState
import com.musx.player.ui.ProviderStatus
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.CoverPlaceholder
import com.musx.player.ui.component.GlasmioControlMotion
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MenuFrostDark
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.liveMenuFrost
import com.musx.player.ui.component.musxGlasmioChipSurface
import com.musx.player.ui.component.musxLiquidGlassSurface
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Reusable Glasmio-styled bottom sheet container driven by Glasmio's `IosSheetMotion`
 * physics (344 ms settling response, vertical drag-to-dismiss with deceleration projection,
 * upward rubber-band resistance, and borderless liquid glass / haze frosting).
 */
@Composable
fun GlasmioBottomSheet(
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
    forceDark: Boolean = false,
    scrollable: Boolean = false,
    headerContent: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val isDark = forceDark || MusxTheme.colors.isDark
    val liquidGlass = LocalLiquidGlass.current
    val liquidBackdrop = LocalLiquidBackdrop.current
    val density = LocalDensity.current.density
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()
    var sheetHeightPx by remember { mutableFloatStateOf(900f) }
    val offsetYPx = remember { Animatable(1200f) }

    LaunchedEffect(Unit) {
        offsetYPx.animateTo(0f, GlasmioControlMotion.sheetSpring(highSpeed = false))
    }

    fun animateDismiss(velocityY: Float = 0f) {
        scope.launch {
            val highSpeed = abs(velocityY) >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density
            offsetYPx.animateTo(
                targetValue = sheetHeightPx.coerceAtLeast(600f) + 64f,
                initialVelocity = velocityY,
                animationSpec = GlasmioControlMotion.sheetSpring(highSpeed = highSpeed),
            )
            onDismiss()
        }
    }

    BackHandler { animateDismiss() }

    val dimFraction = (1f - (offsetYPx.value / sheetHeightPx.coerceAtLeast(300f))).coerceIn(0f, 1f)
    val containerColor = if (isDark) MenuFrostDark else Color(0xFFF6F6FA)
    val sheetShape = ContinuousCornerShape(30.dp)
    val sheetSurfaceMod = when {
        liquidGlass && liquidBackdrop != null -> Modifier.musxLiquidGlassSurface(
            backdrop = liquidBackdrop,
            shape = { sheetShape },
            containerColor = if (isDark) Color(0xFF121212).copy(alpha = 0.50f) else Color(0xFFFAFAFA).copy(alpha = 0.56f),
            overlayColor = Color.Transparent,
            isDark = isDark,
            blurRadius = 12.dp,
            refractionHeight = 20.dp,
            refractionAmount = 24.dp,
            highlightAlpha = if (isDark) 0.85f else 1f,
            innerShadowAlpha = if (isDark) 0.75f else 1f,
            shadowElevation = 20.dp,
        )
        hazeState != null -> Modifier
            .clip(sheetShape)
            .liveMenuFrost(hazeState, containerColor)
            .border(
                width = 0.6.dp,
                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                shape = sheetShape,
            )
        else -> Modifier
            .clip(sheetShape)
            .background(containerColor.copy(alpha = if (isDark) 0.94f else 0.96f))
    }
    val scrollState = if (scrollable) rememberScrollState() else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.42f * dimFraction else 0.26f * dimFraction))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { animateDismiss() },
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { if (it.height > 0) sheetHeightPx = it.height.toFloat() }
                .graphicsLayer { translationY = offsetYPx.value }
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .navigationBarsPadding()
                .then(sheetSurfaceMod)
                .pointerInput(viewConfig, density, scrollState) {
                    val maxVelocity = viewConfig.maximumFlingVelocity
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointer = down.id
                        var start: PointerInputChange? = null
                        while (start == null) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer }
                                ?: return@awaitEachGesture
                            if (!change.pressed || change.isConsumed) return@awaitEachGesture
                            val moved = change.position - down.position
                            if (moved.getDistance() < viewConfig.touchSlop) continue
                            if (abs(moved.y) <= abs(moved.x)) return@awaitEachGesture
                            if (scrollState != null && scrollState.value > 0 && moved.y > 0f) return@awaitEachGesture
                            if (scrollState != null && moved.y < 0f && scrollState.canScrollForward) return@awaitEachGesture
                            change.consume()
                            start = change
                        }
                        val slopped = start
                        val tracker = VelocityTracker()
                        tracker.addPointerInputChange(down)
                        tracker.addPointerInputChange(slopped)
                        var rawOffset = offsetYPx.value + (slopped.position.y - down.position.y)
                        val rubberExtent = (100f * density).coerceAtLeast(80f)
                        scope.launch {
                            offsetYPx.snapTo(
                                if (rawOffset < 0f) GlasmioControlMotion.rubberBand(rawOffset, rubberExtent)
                                else rawOffset,
                            )
                        }
                        val finished = drag(pointer) { change ->
                            val dy = change.positionChange().y
                            change.consume()
                            tracker.addPointerInputChange(change)
                            rawOffset += dy
                            val clamped = if (rawOffset < 0f) {
                                GlasmioControlMotion.rubberBand(rawOffset, rubberExtent)
                            } else {
                                rawOffset
                            }
                            scope.launch { offsetYPx.snapTo(clamped) }
                        }
                        val velY = if (finished) {
                            tracker.calculateVelocity().y.coerceIn(-maxVelocity, maxVelocity)
                        } else {
                            0f
                        }
                        val projected = GlasmioControlMotion.projectedOffset(offsetYPx.value, velY, density)
                        val shouldDismiss = velY >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density ||
                            projected > sheetHeightPx * 0.38f
                        if (shouldDismiss) {
                            animateDismiss(velY)
                        } else {
                            scope.launch {
                                offsetYPx.animateTo(
                                    targetValue = 0f,
                                    initialVelocity = velY,
                                    animationSpec = GlasmioControlMotion.sheetSpring(
                                        highSpeed = abs(velY) >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density,
                                    ),
                                )
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 2.dp)
                    .size(width = 36.dp, height = 4.5.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.18f)),
            )
            headerContent?.invoke(this) { animateDismiss() }
            if (scrollState != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 580.dp)
                        .verticalScroll(scrollState)
                        .padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content { animateDismiss() }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content { animateDismiss() }
                }
            }
        }
    }
}

/**
 * Shared Haze-blurred bottom sheet container for Player sub-sheets, driven by Glasmio's
 * `IosSheetMotion` physics (344 ms settling response, vertical drag-to-dismiss with
 * deceleration projection and bounded upward rubber-band resistance).
 */
@Composable
fun PlayerHazeDrawer(
    hazeState: HazeState,
    title: String,
    onDismiss: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlasmioBottomSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        forceDark = true,
        headerContent = { dismiss ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MusxTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                if (trailing != null) {
                    trailing()
                } else {
                    Text(
                        text = "Done",
                        style = MusxTheme.typography.labelLarge,
                        color = MusxTheme.colors.accent,
                        modifier = Modifier.clickable { dismiss() },
                    )
                }
            }
        },
        content = { _ -> content() },
    )
}

@Composable
fun LyricsProviderSheet(
    hazeState: HazeState,
    currentSource: LyricsSource?,
    states: List<ProviderState>,
    onSelect: (LyricsSource) -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerHazeDrawer(hazeState = hazeState, title = "Lyrics Source", onDismiss = onDismiss) {
        val offered = remember { LyricsSource.entries.filter { !it.hidden } }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(offered, key = { it.name }) { src ->
                val active = currentSource == src
                val pState = states.firstOrNull { it.source == src }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousCornerShape(14.dp))
                        .background(
                            if (active) MusxTheme.colors.accent.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .clickable {
                            onSelect(src)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = src.label,
                            style = MusxTheme.typography.bodyLarge,
                            color = if (active) MusxTheme.colors.accent else Color.White,
                        )
                        val statusText = when (pState?.status) {
                            ProviderStatus.FOUND -> if (pState.wordSynced) "Word-synced available" else "Synced / text available"
                            ProviderStatus.MISS -> "No lyrics found"
                            ProviderStatus.RUNNING -> "Checking..."
                            else -> src.detail
                        }
                        Text(
                            text = statusText,
                            style = MusxTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                    if (active) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MusxTheme.colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LyricsOffsetSheet(
    hazeState: HazeState,
    offsetMs: Long,
    onAdjust: (Long) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    PlayerHazeDrawer(hazeState = hazeState, title = "Lyrics Sync", onDismiss = onDismiss) {
        Text(
            text = "Current offset: ${if (offsetMs > 0) "+" else ""}${offsetMs} ms",
            style = MusxTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(-500L to "-0.5s", -200L to "-0.2s", 200L to "+0.2s", 500L to "+0.5s").forEach { (delta, label) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { onAdjust(delta) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MusxTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
        MusxButton(
            text = "Reset timing",
            onClick = onReset,
            variant = MusxButtonVariant.CONTAINER,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun LyricsShareSheet(
    hazeState: HazeState,
    song: Song,
    lines: List<LyricLine>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val selectedIndices = remember(song.videoId) { mutableStateListOf<Int>() }
    val cleanLines = remember(lines) { lines.filter { !it.isGap && it.text.isNotBlank() } }

    PlayerHazeDrawer(
        hazeState = hazeState,
        title = "Share Lyrics",
        onDismiss = onDismiss,
        trailing = {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MusxTheme.colors.accent)
                    .clickable {
                        val picked = if (selectedIndices.isNotEmpty()) {
                            selectedIndices.sorted().mapNotNull { cleanLines.getOrNull(it)?.text }
                        } else {
                            cleanLines.take(4).map { it.text }
                        }
                        val shareBody = buildString {
                            picked.forEach { appendLine(it) }
                            appendLine()
                            append("— ${song.title} • ${song.artist}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Lyrics"))
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.IosShare, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Share", style = MusxTheme.typography.labelLarge, color = Color.White)
            }
        },
    ) {
        if (cleanLines.isEmpty()) {
            Text(
                text = "No lyrics loaded to share yet.",
                style = MusxTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(cleanLines) { idx, line ->
                    val chosen = idx in selectedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ContinuousCornerShape(12.dp))
                            .background(
                                if (chosen) MusxTheme.colors.accent.copy(alpha = 0.25f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .clickable {
                                if (chosen) selectedIndices.remove(idx)
                                else if (selectedIndices.size < 5) selectedIndices.add(idx)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = line.text,
                            style = MusxTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (chosen) {
                            Icon(Icons.Rounded.Check, null, tint = MusxTheme.colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SongCreditsDrawer(
    hazeState: HazeState,
    song: Song,
    audioFormatLabel: String,
    bluetoothTelemetry: BluetoothTelemetry,
    crossfadeSeconds: Int,
    playbackSpeed: Float,
    onOpenLyrics: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) { (context.applicationContext as App).graph.preferences }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val eqEnabled by prefs.equalizerEnabled.collectAsStateWithLifecycle()
    val eqPreset by prefs.equalizerPreset.collectAsStateWithLifecycle()
    val loudnessNorm by prefs.loudnessNormalization.collectAsStateWithLifecycle()

    PlayerHazeDrawer(
        hazeState = hazeState,
        title = stringResource(R.string.credits_title),
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(ContinuousCornerShape(12.dp)),
            ) {
                val art = song.artworkUrl?.highResArtwork()
                if (!art.isNullOrBlank()) {
                    AsyncImage(
                        model = art,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CoverPlaceholder(Modifier.fillMaxSize())
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = song.title,
                    style = MusxTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        song.artist.takeIf { it.isNotBlank() },
                        song.album.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                    style = MusxTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .clickable {
                    onDismiss()
                    onOpenLyrics()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Lyrics, null, tint = MusxTheme.colors.auroraMid, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.credits_view_lyrics),
                style = MusxTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }

        CreditsCardGroup(
            title = stringResource(R.string.credits_track_info),
            rows = buildList {
                if (song.artist.isNotBlank()) add("Artist" to song.artist)
                if (song.album.isNotBlank()) add("Album" to song.album)
                if (song.duration > 0L) add("Duration" to song.formattedDuration)
                val sourceText = when {
                    song.localUri != null -> "On Device"
                    song.isDownloaded -> "Downloaded"
                    !song.playbackSource.isNullOrBlank() -> song.playbackSource
                    else -> "YouTube Music"
                }
                add("Source" to sourceText)
            },
        )

        CreditsCardGroup(
            title = stringResource(R.string.credits_audio_chain),
            rows = buildList {
                if (audioFormatLabel.isNotBlank()) add("Stream / Format" to audioFormatLabel)
                val activeOutput = AudioRouting.outputs(audioManager).firstOrNull { it.isActive }
                if (activeOutput != null) {
                    val outputName = activeOutput.name.ifBlank { context.getString(R.string.audio_output_this_phone) }
                    val cap = AudioRouting.capabilitiesLabel(audioManager, activeOutput.id)
                    add("Output" to if (!cap.isNullOrBlank()) "$outputName · $cap" else outputName)
                }
                if (bluetoothTelemetry.isConnected && bluetoothTelemetry.hasNamedCodec) {
                    val rateStr = bluetoothTelemetry.sampleRateHz?.let { " · ${it / 1000} kHz" } ?: ""
                    val bitsStr = bluetoothTelemetry.bitDepth?.let { " · $it-bit" } ?: ""
                    add("Bluetooth Codec" to "${bluetoothTelemetry.codecName}$bitsStr$rateStr")
                }
                add("Equalizer" to if (eqEnabled) eqPreset.displayName else "Off")
                add("Crossfade" to if (crossfadeSeconds > 0) "${crossfadeSeconds}s" else "Off")
                add("Loudness Norm" to if (loudnessNorm) "Active" else "Off")
                if (kotlin.math.abs(playbackSpeed - 1f) > 0.01f) {
                    add("Speed" to "${playbackSpeed}×")
                }
            },
        )
    }
}

@Composable
private fun CreditsCardGroup(
    title: String,
    rows: List<Pair<String, String>>,
) {
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(),
            style = MusxTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            rows.forEachIndexed { index, (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MusxTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = value,
                        style = MusxTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }
            }
        }
    }
}

/**
 * Unified playlist picker + inline custom playlist creator rendered inside [GlasmioBottomSheet]
 * for adding any song, currently-playing track, or full album/collection to a custom playlist.
 */
@Composable
fun AddToPlaylistSheet(
    songs: List<Song>,
    playlists: List<UserPlaylist>,
    onSelectPlaylist: (UserPlaylist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
) {
    val context = LocalContext.current
    val isDark = MusxTheme.colors.isDark
    val liquidGlass = LocalLiquidGlass.current
    var creatingNew by remember { mutableStateOf(playlists.isEmpty()) }
    var newTitle by remember { mutableStateOf("") }
    val heading = if (songs.size > 1) {
        "Add ${songs.size} tracks to playlist"
    } else {
        "Add to playlist"
    }

    GlasmioBottomSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        headerContent = { dismiss ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = heading,
                    style = MusxTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MusxTheme.colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.action_close),
                    style = MusxTheme.typography.labelLarge,
                    color = MusxTheme.colors.accent,
                    modifier = Modifier.clickable { dismiss() },
                )
            }
        },
    ) { dismiss ->
        if (creatingNew) {
            val fieldShape = ContinuousCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .musxGlasmioChipSurface(
                        shape = fieldShape,
                        backgroundColor = if (isDark) Color(0xFF121212).copy(alpha = 0.36f) else Color.White.copy(alpha = 0.65f),
                        isDark = isDark,
                        liquidGlass = liquidGlass,
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousCornerShape(10.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (newTitle.isEmpty()) {
                        Text(
                            text = stringResource(R.string.library_new_playlist_hint),
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        singleLine = true,
                        cursorBrush = SolidColor(MusxTheme.colors.accent),
                        textStyle = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (playlists.isNotEmpty()) {
                        MusxButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = { creatingNew = false },
                            variant = MusxButtonVariant.GLASS,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    MusxButton(
                        text = stringResource(R.string.library_new_playlist),
                        onClick = {
                            val clean = newTitle.trim()
                            if (clean.isNotEmpty()) {
                                onCreatePlaylist(clean)
                                Toast.makeText(context, "Added to \"$clean\"", Toast.LENGTH_SHORT).show()
                                dismiss()
                            }
                        },
                        enabled = newTitle.isNotBlank(),
                        variant = MusxButtonVariant.FILLED,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            val addShape = ContinuousCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .musxGlasmioChipSurface(
                        shape = addShape,
                        backgroundColor = MusxTheme.colors.accentContainer.copy(alpha = if (liquidGlass) 0.45f else 1f),
                        isDark = isDark,
                        liquidGlass = liquidGlass,
                    )
                    .clickable { creatingNew = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(ContinuousCornerShape(10.dp))
                        .background(MusxTheme.colors.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MusxTheme.colors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.library_new_playlist),
                    style = MusxTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MusxTheme.colors.accent,
                )
            }
        }

        if (playlists.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(playlists, key = { it.id }) { pl ->
                    val rowShape = ContinuousCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .musxGlasmioChipSurface(
                                shape = rowShape,
                                backgroundColor = if (isDark) Color(0xFF121212).copy(alpha = 0.36f) else Color.White.copy(alpha = 0.56f),
                                isDark = isDark,
                                liquidGlass = liquidGlass,
                            )
                            .clickable {
                                onSelectPlaylist(pl)
                                Toast.makeText(context, "Added to \"${pl.title}\"", Toast.LENGTH_SHORT).show()
                                dismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MusxArtworkImage(
                            artworkUrl = pl.thumbnailUrl,
                            modifier = Modifier.size(44.dp),
                            shape = ContinuousCornerShape(10.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.title,
                                style = MusxTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MusxTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${pl.trackCount} songs",
                                style = MusxTheme.typography.bodySmall,
                                color = MusxTheme.colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = MusxTheme.colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
