package com.musx.player.ui.screen

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musx.player.R
import com.musx.player.data.canvas.CanvasSettings
import com.musx.player.data.lyrics.LyricLine
import com.musx.player.data.model.MusxPlaybackState
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.Song
import com.musx.player.data.model.UserPlaylist
import com.musx.player.playback.AudioRouting
import com.musx.player.playback.SleepTimer
import com.musx.player.playback.audio.bluetooth.BluetoothAudioTracker
import com.musx.player.ui.LocalViewModelFactory
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.GlasmioControlMotion
import com.musx.player.ui.component.HeartBurstIcon
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.LocalMusxPlayerSheetMotion
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxIconAppleSkipNext
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconChevronDown
import com.musx.player.ui.component.MusxIconFigmaGrabHandle
import com.musx.player.ui.component.MusxIconFigmaLossless
import com.musx.player.ui.component.MusxIconFigmaLyrics
import com.musx.player.ui.component.MusxIconFigmaQueue
import com.musx.player.ui.component.MusxIconFigmaSkipPrevious
import com.musx.player.ui.component.MusxIconMoreHoriz
import com.musx.player.ui.component.MusxIconPause
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxIconSkipNext
import com.musx.player.ui.component.MusxIconSkipPrevious
import com.musx.player.ui.component.MusxMarqueeText
import com.musx.player.ui.component.MusxPlayerQueue
import com.musx.player.ui.component.musxGlasmioChipSurface
import com.musx.player.ui.component.musxLiquidGlassSurface
import com.musx.player.ui.component.PlayerOptionsSheet
import com.musx.player.ui.component.SleepTimerDialog
import com.musx.player.ui.component.awaitHorizontalControlGesture
import com.musx.player.ui.component.glasmioPressFeedback
import com.musx.player.ui.component.musxPaneSwapTransition
import com.musx.player.ui.component.rememberGlasmioPressState
import com.musx.player.ui.player.AddToPlaylistSheet
import com.musx.player.ui.player.ArtworkMeshBackdrop
import com.musx.player.ui.player.AudioOutputSheet
import com.musx.player.ui.player.CanvasArtworkPlayer
import com.musx.player.ui.player.SongCreditsDrawer
import com.musx.player.ui.player.DefaultArtworkTint
import com.musx.player.ui.player.rememberArtworkTint
import com.musx.player.ui.player.rememberCanvasForSong
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.LyricsMenuViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val DefaultPlayerDarkBase = Color(0xFF101013)

/**
 * Default Musx Now Playing screen modeled after the Figma Track View canvas
 * while preserving Musx's artwork-derived mesh backdrop, Aurora active states,
 * Google Sans Flex typography, and squircle geometry.
 */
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
    onSelectQueueSong: (Song, List<Song>) -> Unit = { _, _ -> },
    onJumpTo: (Int) -> Unit = {},
    onRemoveFromQueue: (Int) -> Unit = {},
    onMoveInQueue: (Int, Int) -> Unit = { _, _ -> },
    onClearQueue: () -> Unit = {},
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    playbackSpeed: Float = 1f,
    onPlaybackSpeedChange: (Float) -> Unit = {},
    crossfadeSeconds: Int = 0,
    onCrossfadeChange: (Int) -> Unit = {},
    onToggleAutoplay: () -> Unit = {},
    onShare: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    showQualityOnPlayer: Boolean = false,
    animatedCanvas: Boolean = CanvasSettings.canvasEnabled,
    onArtistClick: (() -> Unit)? = null,
    onAlbumClick: (() -> Unit)? = null,
    localPlaylists: List<UserPlaylist> = emptyList(),
    onAddToPlaylist: ((String, Song) -> Unit)? = null,
    onCreatePlaylistAndAdd: ((String, Song) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val song = state.currentSong ?: return
    val context = LocalContext.current
    val viewConfig = LocalViewConfiguration.current
    val sheetMotion = LocalMusxPlayerSheetMotion.current
    val playerDock = sheetMotion?.dock
    val playerHaze = remember { HazeState() }
    val liquidGlass = LocalLiquidGlass.current
    val playerBackdrop = rememberLayerBackdrop()
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var systemVolume by remember(audioManager) {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }

    var showOptions by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showAudioOutput by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(true) }

    BackHandler(enabled = showLyrics || showQueue) {
        if (showLyrics) showLyrics = false else showQueue = false
    }

    val lyricsViewModel: LyricsMenuViewModel = viewModel(factory = LocalViewModelFactory.current)
    val lyrics by lyricsViewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsSource by lyricsViewModel.source.collectAsStateWithLifecycle()
    val lyricsLoading by lyricsViewModel.isLoading.collectAsStateWithLifecycle()
    val lyricsOffset by lyricsViewModel.timingOffsetMs.collectAsStateWithLifecycle()

    LaunchedEffect(song.id, showLyrics, sheetMotion?.isExpanded) {
        if (showLyrics) {
            lyricsViewModel.loadLyrics(song)
        } else if (sheetMotion == null || sheetMotion.isExpanded) {
            // Delay slightly so quick skips past tracks don't fan out requests to lyric sources.
            delay(650)
            lyricsViewModel.loadLyrics(song)
        }
    }

    val bluetoothTracker = remember(context) { BluetoothAudioTracker(context) }
    val bluetoothTelemetry by bluetoothTracker.telemetry.collectAsStateWithLifecycle()
    DisposableEffect(bluetoothTracker) {
        bluetoothTracker.start()
        onDispose { bluetoothTracker.stop() }
    }

    val activeOutput = rememberActiveAudioOutput(context, showAudioOutput, bluetoothTelemetry.isConnected)
    val sleepMinutes by SleepTimer.minutes.collectAsState()
    val sleepAfterTrack by SleepTimer.afterTrack.collectAsState()
    val sleepLabel = when {
        sleepAfterTrack -> stringResource(R.string.player_sleep_end_of_song)
        sleepMinutes != null -> stringResource(R.string.player_sleep_short_label, sleepMinutes ?: 0)
        else -> null
    }

    val sourceLabel = when {
        song.localUri != null -> stringResource(R.string.player_playing_from_device)
        !song.isOnline -> stringResource(R.string.player_playing_from_download)
        !song.playbackSource.isNullOrBlank() ->
            stringResource(R.string.player_playing_from_source, song.playbackSource)
        else -> stringResource(R.string.player_playing_from_youtube)
    }
    val headerSourceTitle = song.playbackSource?.takeIf { it.isNotBlank() }
        ?: song.album.takeIf { it.isNotBlank() }
        ?: sourceLabel

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val currentMotion by rememberUpdatedState(sheetMotion)
    val canSwipeDown by rememberUpdatedState(!showLyrics && !showQueue)
    val currentPosition = if (isScrubbing) (scrubFraction * state.duration).toLong() else state.currentPosition
    val displayProgress = if (state.duration > 0) {
        if (isScrubbing) scrubFraction else (state.currentPosition.toFloat() / state.duration.toFloat())
    } else {
        0f
    }

    val artworkCardTint = rememberArtworkTint(song.artworkUrl, fallback = DefaultArtworkTint)
    val animatedCardTint by animateColorAsState(
        targetValue = artworkCardTint,
        animationSpec = tween(420),
        label = "lyricsCardTint",
    )
    val topAmbientTint by animateColorAsState(
        targetValue = lerp(artworkCardTint, DefaultPlayerDarkBase, 0.45f),
        animationSpec = tween(420),
        label = "playerAmbientTint",
    )

    val activePane = when {
        showLyrics -> 1
        showQueue -> 2
        else -> 0
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DefaultPlayerDarkBase)
            .pointerInput(viewConfig) {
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
                        if (!canSwipeDown || moved.y <= 0f || moved.y < abs(moved.x) * 1.15f) {
                            return@awaitEachGesture
                        }
                        change.consume()
                        start = change
                    }
                    val slopped = start
                    val motion = currentMotion
                    if (motion != null) {
                        val tracker = VelocityTracker()
                        tracker.addPointerInputChange(down)
                        tracker.addPointerInputChange(slopped)
                        motion.startDrag()
                        motion.dragBy(slopped.position.y - down.position.y)
                        val finished = drag(pointer) { change ->
                            val deltaY = change.positionChange().y
                            change.consume()
                            tracker.addPointerInputChange(change)
                            motion.dragBy(deltaY)
                        }
                        val velY = if (finished) {
                            tracker.calculateVelocity().y.coerceIn(-maxVelocity, maxVelocity)
                        } else {
                            0f
                        }
                        motion.releaseDrag(velY)
                    } else {
                        var totalDown = slopped.position.y - down.position.y
                        val finished = drag(pointer) { change ->
                            totalDown += change.positionChange().y
                            change.consume()
                        }
                        if (finished && totalDown > 140f) onCollapse()
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        // Artwork backdrop inside hazeSource so modal sheets blur it cleanly.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = playerHaze),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (liquidGlass) {
                            Modifier
                                .layerBackdrop(playerBackdrop)
                                .trackBackdropPosition(playerBackdrop)
                        } else Modifier
                    ),
            ) {
                ArtworkMeshBackdrop(
                    artworkUrl = song.artworkUrl,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                Brush.verticalGradient(
                                    0f to topAmbientTint.copy(alpha = 0.26f),
                                    0.48f to DefaultPlayerDarkBase.copy(alpha = 0.62f),
                                    0.85f to DefaultPlayerDarkBase.copy(alpha = 0.90f),
                                    1f to DefaultPlayerDarkBase.copy(alpha = 0.97f),
                                )
                            )
                        },
                )
            }

            CompositionLocalProvider(
                LocalLiquidBackdrop provides (if (liquidGlass) playerBackdrop else null),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (activePane != 0) {
                    NowPlayingHeader(
                        title = when (activePane) {
                            1 -> song.title
                            else -> stringResource(R.string.player_up_next)
                        },
                        subtitle = if (activePane == 1) song.artist else null,
                        collapseDescription = stringResource(
                            if (activePane == 2) R.string.player_queue_close else R.string.action_collapse_player
                        ),
                        onCollapseClick = {
                            when {
                                showLyrics -> showLyrics = false
                                showQueue -> showQueue = false
                                else -> onCollapse()
                            }
                        },
                        onTitleClick = null,
                        onMoreClick = { showOptions = true },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        MusxIconButton(
                            onClick = onCollapse,
                            size = 48.dp,
                            contentDescription = stringResource(R.string.action_collapse_player),
                            modifier = Modifier.align(Alignment.CenterStart),
                        ) {
                            MusxIconChevronDown(tint = Color.White.copy(alpha = 0.85f), size = 20.dp)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .height(48.dp)
                                .width(96.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onCollapse,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            MusxIconFigmaGrabHandle(
                                tint = Color.White.copy(alpha = 0.25f),
                                width = 54.dp,
                                height = 5.dp,
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = activePane,
                    transitionSpec = { musxPaneSwapTransition() },
                    label = "nowPlayingPane",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { pane ->
                    when (pane) {
                        1 -> Column(Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 8.dp),
                            ) {
                                LyricsScreen(
                                    lines = lyrics,
                                    positionMs = state.currentPosition,
                                    isLoading = lyricsLoading,
                                    offsetMs = lyricsOffset,
                                    onSeekTo = onSeekTo,
                                    onNudgeOffset = { lyricsViewModel.adjustOffset(it) },
                                    onResetOffset = { lyricsViewModel.resetOffset() },
                                    onClose = { showLyrics = false },
                                    providerLabel = lyricsSource?.label,
                                    isPlaying = state.isPlaying,
                                    trackKey = song.videoId,
                                )
                            }
                            CompactSubPaneTransport(
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                progress = displayProgress,
                                onSeekTo = { f ->
                                    if (state.duration > 0) onSeekTo((f * state.duration).toLong())
                                },
                                onPlayPause = onPlayPause,
                                onSkipPrevious = onSkipPrevious,
                                onSkipNext = onSkipNext,
                            )
                        }

                        2 -> Column(Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 8.dp),
                            ) {
                                MusxPlayerQueue(
                                    queue = state.queue,
                                    currentIndex = state.currentQueueIndex,
                                    isPlaying = state.isPlaying,
                                    autoplayEnabled = state.autoplayEnabled,
                                    onJumpTo = onJumpTo,
                                    onRemove = onRemoveFromQueue,
                                    onMove = onMoveInQueue,
                                    onClear = onClearQueue,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            CompactSubPaneTransport(
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                progress = displayProgress,
                                onSeekTo = { f ->
                                    if (state.duration > 0) onSeekTo((f * state.duration).toLong())
                                },
                                onPlayPause = onPlayPause,
                                onSkipPrevious = onSkipPrevious,
                                onSkipNext = onSkipNext,
                            )
                        }

                        else -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val artSide = minOf(maxWidth, maxHeight).coerceIn(200.dp, 354.dp)
                                val artSlotPlaced = remember { arrayOfNulls<LayoutCoordinates>(1) }
                                DisposableEffect(playerDock) {
                                    onDispose { artSlotPlaced[0]?.let { playerDock?.releasePlayerArt(it) } }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(artSide)
                                        .aspectRatio(1f)
                                        .onGloballyPositioned { coords ->
                                            artSlotPlaced[0] = coords
                                            playerDock?.reportPlayerArt(coords, 10.dp, edgeFade = false)
                                        }
                                        .graphicsLayer {
                                            alpha = if (sheetMotion?.isPlayerArtHidden == true) 0f else 1f
                                        }
                                        .shadow(
                                            elevation = 24.dp,
                                            shape = RoundedCornerShape(10.dp),
                                            ambientColor = Color.Black.copy(alpha = 0.35f),
                                            spotColor = Color.Black.copy(alpha = 0.45f),
                                        )
                                        .clip(RoundedCornerShape(10.dp)),
                                ) {
                                    MusxArtworkImage(
                                        artworkUrl = song.artworkUrl,
                                        modifier = Modifier.fillMaxSize(),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    val canvas = rememberCanvasForSong(
                                        song = song,
                                        enabled = animatedCanvas,
                                    )
                                    canvas?.let { clip ->
                                        CanvasArtworkPlayer(
                                            canvas = clip,
                                            isPlaying = state.isPlaying,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            NowPlayingTrackHeader(
                                title = song.title,
                                artist = song.artist,
                                isFavorite = isFavorite,
                                onToggleFavorite = onToggleFavorite,
                                onArtistClick = onArtistClick,
                                onMoreClick = { showOptions = true },
                                liquidGlass = liquidGlass,
                                backdrop = playerBackdrop,
                            )

                            Spacer(Modifier.height(18.dp))

                            state.errorMessage?.let { message ->
                                BasicText(
                                    text = message,
                                    style = MusxTheme.typography.bodyMedium.copy(
                                        color = MusxTheme.colors.auroraEnd,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                )
                            }

                            NowPlayingScrubber(
                                progress = displayProgress,
                                currentPositionMs = currentPosition,
                                durationMs = state.duration,
                                audioFormatLabel = if (showQualityOnPlayer) state.audioFormatLabel else "",
                                showRemaining = showRemainingTime,
                                onToggleRemaining = { showRemainingTime = !showRemainingTime },
                                onQualityClick = { showCredits = true },
                                onScrub = { fraction ->
                                    isScrubbing = true
                                    scrubFraction = fraction
                                },
                                onScrubEnd = {
                                    if (state.duration > 0) onSeekTo((scrubFraction * state.duration).toLong())
                                    isScrubbing = false
                                },
                            )

                            Spacer(Modifier.height(22.dp))

                            NowPlayingTransportRow(
                                isPlaying = state.isPlaying,
                                isBuffering = state.isBuffering,
                                onSkipPrevious = onSkipPrevious,
                                onPlayPause = onPlayPause,
                                onSkipNext = onSkipNext,
                            )

                            Spacer(Modifier.height(26.dp))

                            NowPlayingVolumeBar(
                                volume = systemVolume,
                                onVolumeChange = { newVolume ->
                                    systemVolume = newVolume
                                    val newStep = (newVolume * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                },
                            )

                            Spacer(Modifier.height(12.dp))

                            NowPlayingBottomDock(
                                lyricsActive = showLyrics,
                                queueActive = showQueue,
                                activeDevice = activeOutput,
                                bluetoothDeviceName = bluetoothTelemetry.deviceName.takeIf { bluetoothTelemetry.isConnected },
                                sleepTimerLabel = sleepLabel,
                                onLyricsClick = {
                                    showQueue = false
                                    showLyrics = true
                                },
                                onOutputClick = { showAudioOutput = true },
                                onQueueClick = {
                                    showLyrics = false
                                    showQueue = true
                                },
                            )
                        }
                    }
                }
            }
            }
        }
    }

    GlasmioBackdropProvider(backdrop = if (liquidGlass) playerBackdrop else emptyBackdrop()) {
    CompositionLocalProvider(LocalLiquidBackdrop provides if (liquidGlass) playerBackdrop else null) {
        if (showOptions) {
            PlayerOptionsSheet(
                onDismiss = { showOptions = false },
                playbackSpeed = playbackSpeed,
                onPlaybackSpeedChange = onPlaybackSpeedChange,
                crossfadeSeconds = crossfadeSeconds,
                onCrossfadeChange = onCrossfadeChange,
                autoplayEnabled = state.autoplayEnabled,
                onToggleAutoplay = onToggleAutoplay,
                onShare = onShare,
                onOpenEqualizer = onOpenEqualizer,
                onOpenLyrics = {
                    showOptions = false
                    showLyrics = true
                },
                shuffleEnabled = state.shuffleEnabled,
                onToggleShuffle = onToggleShuffle,
                repeatMode = state.repeatMode,
                onCycleRepeat = onCycleRepeat,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onOpenCredits = {
                    showOptions = false
                    showCredits = true
                },
                onAddToPlaylist = if (onAddToPlaylist != null && onCreatePlaylistAndAdd != null) {
                    {
                        showOptions = false
                        showAddToPlaylist = true
                    }
                } else null,
                sleepTimerLabel = sleepLabel,
                onOpenSleepTimer = { showSleepTimer = true },
                hazeState = playerHaze,
            )
        }

        if (showAddToPlaylist && onAddToPlaylist != null && onCreatePlaylistAndAdd != null) {
            AddToPlaylistSheet(
                songs = listOf(song),
                playlists = localPlaylists,
                onSelectPlaylist = { pl -> onAddToPlaylist(pl.id, song) },
                onCreatePlaylist = { title -> onCreatePlaylistAndAdd(title, song) },
                onDismiss = { showAddToPlaylist = false },
                hazeState = playerHaze,
            )
        }

        if (showAudioOutput) {
            AudioOutputSheet(
                onDismiss = { showAudioOutput = false },
                hazeState = playerHaze,
                onOpenPipeline = onOpenEqualizer,
            )
        }

        if (showCredits) {
            SongCreditsDrawer(
                hazeState = playerHaze,
                song = song,
                audioFormatLabel = state.audioFormatLabel,
                bluetoothTelemetry = bluetoothTelemetry,
                crossfadeSeconds = crossfadeSeconds,
                playbackSpeed = playbackSpeed,
                onOpenLyrics = {
                    showCredits = false
                    showLyrics = true
                },
                onDismiss = { showCredits = false },
            )
        }

        if (showSleepTimer) {
            SleepTimerDialog(onDismiss = { showSleepTimer = false })
        }
    }
    }
}

@Composable
private fun NowPlayingHeader(
    title: String,
    subtitle: String?,
    collapseDescription: String,
    onCollapseClick: () -> Unit,
    onTitleClick: (() -> Unit)?,
    onMoreClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusxIconButton(
            onClick = onCollapseClick,
            size = 44.dp,
            contentDescription = collapseDescription,
        ) {
            MusxIconChevronDown(tint = Color.White, size = 20.dp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .then(
                    if (onTitleClick != null) {
                        Modifier
                            .clip(ContinuousCornerShape(8.dp))
                            .clickable(onClick = onTitleClick)
                            .padding(vertical = 4.dp)
                    } else {
                        Modifier
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MusxMarqueeText(
                text = title,
                style = MusxTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                ),
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!subtitle.isNullOrBlank()) {
                BasicText(
                    text = subtitle,
                    style = MusxTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MusxIconButton(
            onClick = onMoreClick,
            size = 44.dp,
            contentDescription = stringResource(R.string.player_option_more),
        ) {
            MusxIconMoreHoriz(tint = Color.White, size = 20.dp)
        }
    }
}

@Composable
private fun NowPlayingTrackHeader(
    title: String,
    artist: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onArtistClick: (() -> Unit)?,
    onMoreClick: () -> Unit,
    liquidGlass: Boolean,
    backdrop: LayerBackdrop,
) {
    val actionModifier: Modifier = if (liquidGlass) {
        Modifier.musxLiquidGlassSurface(
            backdrop = backdrop,
            shape = { CircleShape },
            containerColor = Color(0xFF121212).copy(alpha = 0.40f),
            overlayColor = Color.Transparent,
            isDark = true,
            blurRadius = 8.dp,
            refractionHeight = 14.dp,
            refractionAmount = 20.dp,
            highlightAlpha = 0.85f,
            innerShadowAlpha = 0.75f,
        )
    } else {
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            MusxMarqueeText(
                text = title,
                style = MusxTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.43).sp,
                    color = Color.White,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            MusxMarqueeText(
                text = artist,
                style = MusxTheme.typography.rowTitle.copy(
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.72f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onArtistClick != null && artist.isNotBlank()) {
                            Modifier.clickable(onClick = onArtistClick)
                        } else {
                            Modifier
                        }
                    ),
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .then(actionModifier)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add),
                    tint = if (isFavorite) MusxTheme.colors.auroraEnd else Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .then(actionModifier)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center,
            ) {
                MusxIconMoreHoriz(tint = Color.White, size = 16.dp)
            }
        }
    }
}

@Composable
private fun NowPlayingScrubber(
    progress: Float,
    currentPositionMs: Long,
    durationMs: Long,
    audioFormatLabel: String,
    showRemaining: Boolean,
    onToggleRemaining: () -> Unit,
    onQualityClick: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val activeFraction = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)

    val liftAnim = remember { Animatable(0f, 0.001f) }
    var liftStarted by remember { mutableStateOf<TimeMark?>(null) }
    var releaseJob by remember { mutableStateOf<Job?>(null) }

    fun pressThumb() {
        releaseJob?.cancel()
        releaseJob = null
        if (liftStarted == null) liftStarted = TimeSource.Monotonic.markNow()
        scope.launch { liftAnim.animateTo(1f, GlasmioControlMotion.ControlLiftSpring) }
    }

    fun releaseThumb() {
        val started = liftStarted
        liftStarted = null
        releaseJob?.cancel()
        releaseJob = scope.launch {
            while (started != null && started.elapsedNow() < GlasmioControlMotion.MinimumLiftMillis.milliseconds) {
                withFrameNanos { }
            }
            liftAnim.animateTo(0f, GlasmioControlMotion.ControlUnliftSpring)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(ltr) {
                    fun fractionAt(x: Float): Float {
                        val raw = (x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        return if (ltr) raw else 1f - raw
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pressThumb()
                        var didDrag = false
                        try {
                            awaitHorizontalControlGesture(
                                down = down,
                                onTap = { up ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val fraction = fractionAt(up.position.x)
                                    dragFraction = fraction
                                    currentOnScrub(fraction)
                                    currentOnScrubEnd()
                                },
                                onDrag = { _, position, _ ->
                                    if (!didDrag) {
                                        didDrag = true
                                        isDragging = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    val fraction = fractionAt(position.x)
                                    if (fraction != dragFraction) {
                                        dragFraction = fraction
                                        currentOnScrub(fraction)
                                    }
                                },
                                onDragEnd = { _, _ ->
                                    if (didDrag) {
                                        isDragging = false
                                        currentOnScrubEnd()
                                    }
                                    didDrag = false
                                },
                            )
                        } finally {
                            if (isDragging) {
                                isDragging = false
                                currentOnScrubEnd()
                            }
                            releaseThumb()
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val lift = liftAnim.value.coerceIn(0f, 1.25f)
                val trackPx = (7f + 3.5f * lift).dp.toPx()
                val radiusPx = trackPx / 2f
                val centerY = size.height / 2f
                val top = centerY - radiusPx
                val filledW = (size.width * activeFraction).coerceIn(0f, size.width)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, trackPx),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
                if (filledW > 0f) {
                    val left = if (ltr) 0f else size.width - filledW
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(left, top),
                        size = Size(filledW, trackPx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = formatTime(currentPositionMs),
                style = MusxTheme.typography.monoTime.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC2C2C2),
                ),
            )
            if (audioFormatLabel.isNotBlank()) {
                val badgeGlass = LocalLiquidGlass.current
                val badgeShape = RoundedCornerShape(percent = 50)
                Row(
                    modifier = Modifier
                        .musxGlasmioChipSurface(
                            shape = badgeShape,
                            backgroundColor = if (badgeGlass) Color(0xFF121212).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.26f),
                            isDark = true,
                            liquidGlass = badgeGlass,
                        )
                        .clickable(onClick = onQualityClick)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MusxIconFigmaLossless(
                        tint = Color.White,
                        width = 14.dp,
                        height = 7.5.dp,
                    )
                    BasicText(
                        text = audioFormatLabel,
                        style = MusxTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        ),
                        maxLines = 1,
                    )
                }
            }
            val rightLabel = if (showRemaining && durationMs > 0L) {
                "-${formatTime((durationMs - currentPositionMs).coerceAtLeast(0L))}"
            } else {
                formatTime(durationMs)
            }
            BasicText(
                text = rightLabel,
                style = MusxTheme.typography.monoTime.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFC2C2C2),
                ),
                modifier = Modifier.clickable(onClick = onToggleRemaining),
            )
        }
    }
}

@Composable
private fun NowPlayingTransportRow(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onSkipPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    val playPressState = rememberGlasmioPressState { 64f }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MusxIconButton(
            onClick = onSkipPrevious,
            size = 48.dp,
            contentDescription = stringResource(R.string.action_previous_track),
        ) {
            MusxIconFigmaSkipPrevious(tint = Color.White, size = 34.dp)
        }

        Spacer(Modifier.width(40.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .glasmioPressFeedback(
                    state = playPressState,
                    liftDp = 4f,
                    glowMaxAlpha = 0.16f,
                    shape = CircleShape,
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onPlayPause,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isBuffering -> BufferingSpinner(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(30.dp),
                )
                else -> Image(
                    painter = painterResource(
                        if (isPlaying) R.drawable.echo_pause_applemusic
                        else R.drawable.echo_play_applemusic,
                    ),
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(66.dp),
                )
            }
        }

        Spacer(Modifier.width(40.dp))

        MusxIconButton(
            onClick = onSkipNext,
            size = 48.dp,
            contentDescription = stringResource(R.string.action_next_track),
        ) {
            MusxIconAppleSkipNext(tint = Color.White, size = 34.dp)
        }
    }
}

@Composable
private fun NowPlayingVolumeBar(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
) {
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val currentOnVolumeChange by rememberUpdatedState(onVolumeChange)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(volume) }
    val activeFraction = if (isDragging) dragFraction else volume.coerceIn(0f, 1f)

    val liftAnim = remember { Animatable(0f, 0.001f) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.echo_volume_mute),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .pointerInput(ltr) {
                    fun fractionAt(x: Float): Float {
                        val raw = (x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        return if (ltr) raw else 1f - raw
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        scope.launch { liftAnim.animateTo(1f, GlasmioControlMotion.ControlLiftSpring) }
                        var didDrag = false
                        try {
                            awaitHorizontalControlGesture(
                                down = down,
                                onTap = { up ->
                                    val f = fractionAt(up.position.x)
                                    dragFraction = f
                                    currentOnVolumeChange(f)
                                },
                                onDrag = { _, position, _ ->
                                    didDrag = true
                                    isDragging = true
                                    val f = fractionAt(position.x)
                                    dragFraction = f
                                    currentOnVolumeChange(f)
                                },
                                onDragEnd = { _, _ ->
                                    isDragging = false
                                    didDrag = false
                                },
                            )
                        } finally {
                            isDragging = false
                            scope.launch { liftAnim.animateTo(0f, GlasmioControlMotion.ControlUnliftSpring) }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
                val lift = liftAnim.value.coerceIn(0f, 1.25f)
                val trackPx = (7f + 3f * lift).dp.toPx()
                val radiusPx = trackPx / 2f
                val top = (size.height - trackPx) / 2f
                val filledW = (size.width * activeFraction).coerceIn(0f, size.width)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, trackPx),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
                if (filledW > 0f) {
                    val left = if (ltr) 0f else size.width - filledW
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(left, top),
                        size = Size(filledW, trackPx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Icon(
            painter = painterResource(R.drawable.echo_volume_up),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun NowPlayingBottomDock(
    lyricsActive: Boolean,
    queueActive: Boolean,
    activeDevice: AudioRouting.Device?,
    bluetoothDeviceName: String?,
    sleepTimerLabel: String?,
    onLyricsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    val isExternal = activeDevice != null && activeDevice.kind != AudioRouting.Kind.PHONE
    val deviceLabel = bluetoothDeviceName?.takeIf { isExternal && it.isNotBlank() }
        ?: activeDevice?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.audio_output_this_phone)
    val routeCaption = sleepTimerLabel ?: deviceLabel

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onLyricsClick),
            contentAlignment = Alignment.Center,
        ) {
            MusxIconFigmaLyrics(
                tint = if (lyricsActive) Color.White else Color.White.copy(alpha = 0.65f),
                width = 21.5.dp,
                height = 20.dp,
            )
        }

        Column(
            modifier = Modifier
                .weight(2.2f)
                .height(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onOutputClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (isExternal) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = stringResource(R.string.audio_output_title),
                    tint = MusxTheme.colors.auroraMid,
                    modifier = Modifier.size(21.dp),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.echo_speaker_apple),
                    contentDescription = stringResource(R.string.audio_output_title),
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = routeCaption,
                style = MusxTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = Color(0xFFEBEBF5).copy(alpha = 0.60f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onQueueClick),
            contentAlignment = Alignment.Center,
        ) {
            MusxIconFigmaQueue(
                tint = if (queueActive) Color.White else Color.White.copy(alpha = 0.65f),
                size = 21.dp,
            )
        }
    }
}

@Composable
private fun CompactSubPaneTransport(
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onSeekTo: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var scrubbing by remember { mutableStateOf(false) }
        var scrubFraction by remember { mutableFloatStateOf(progress) }
        val activeFraction = if (scrubbing) scrubFraction else progress.coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        scrubbing = true
                        scrubFraction = (down.position.x / size.width).coerceIn(0f, 1f)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (change.pressed) {
                                scrubFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            }
                        } while (event.changes.any { it.pressed })
                        scrubbing = false
                        onSeekTo(scrubFraction)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                val trackH = if (scrubbing) 6.dp.toPx() else 3.dp.toPx()
                val radius = trackH / 2f
                val top = (size.height - trackH) / 2f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(radius, radius),
                )
                if (activeFraction > 0f) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(0f, top),
                        size = Size(size.width * activeFraction, trackH),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MusxIconButton(
                onClick = onSkipPrevious,
                size = 44.dp,
                contentDescription = stringResource(R.string.action_previous_track),
            ) {
                MusxIconSkipPrevious(tint = Color.White, size = 24.dp)
            }
            Spacer(Modifier.width(24.dp))
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isBuffering -> BufferingSpinner(
                        color = DefaultPlayerDarkBase,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    isPlaying -> MusxIconPause(tint = DefaultPlayerDarkBase, size = 24.dp)
                    else -> MusxIconPlay(tint = DefaultPlayerDarkBase, size = 24.dp)
                }
            }
            Spacer(Modifier.width(24.dp))
            MusxIconButton(
                onClick = onSkipNext,
                size = 44.dp,
                contentDescription = stringResource(R.string.action_next_track),
            ) {
                MusxIconSkipNext(tint = Color.White, size = 24.dp)
            }
        }
    }
}

/**
 * Extracts a contrast-safe muted tint for the bottom Lyrics card from [artworkUrl] off the main
 * thread, keeping white text readable regardless of sleeve brightness.
 */


/**
 * Tracks the currently active system audio output route so external Bluetooth, wired, or USB
 * devices appear immediately in the utility strip and refresh when connected or switched.
 */
@Composable
private fun rememberActiveAudioOutput(
    context: Context,
    sheetOpen: Boolean,
    btConnected: Boolean,
): AudioRouting.Device? {
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var deviceTick by remember { mutableIntStateOf(0) }
    val selectedId by AudioRouting.selectedId.collectAsStateWithLifecycle()

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                deviceTick++
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                deviceTick++
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    return remember(audioManager, sheetOpen, btConnected, selectedId, deviceTick) {
        AudioRouting.outputs(audioManager).firstOrNull { it.isActive }
    }
}

private fun previewLyricsFor(lines: List<LyricLine>, positionMs: Long): List<String> {
    val clean = lines.filter { !it.isGap && it.text.isNotBlank() }
    if (clean.isEmpty()) return emptyList()
    val hasTimestamps = clean.any { it.timeMs > 0L }
    if (!hasTimestamps) return clean.take(2).map { it.text }
    val activeIdx = clean.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    return clean.drop(activeIdx).take(2).map { it.text }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes % 60, seconds)
    else String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
