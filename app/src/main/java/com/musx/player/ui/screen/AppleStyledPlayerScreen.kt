package com.musx.player.ui.screen

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconChevronDown
import com.musx.player.ui.component.MusxIconFigmaGrabHandle
import com.musx.player.ui.component.MusxIconFigmaLossless
import com.musx.player.ui.component.MusxIconFigmaLyrics
import com.musx.player.ui.component.MusxIconFigmaQueue
import com.musx.player.ui.component.MusxIconFigmaSkipPrevious
import com.musx.player.ui.component.MusxIconMoreHoriz
import com.musx.player.ui.component.MusxIconRepeat
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxMarqueeText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.musx.player.R
import com.musx.player.data.canvas.CanvasSettings
import com.musx.player.data.model.MusxPlaybackState
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.Song
import com.musx.player.data.model.UserPlaylist
import com.musx.player.playback.AudioRouting
import com.musx.player.playback.SleepTimer
import com.musx.player.playback.audio.bluetooth.BluetoothAudioTracker
import com.musx.player.ui.LocalViewModelFactory
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.GlasmioControlMotion
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.LocalMusxPlayerSheetMotion
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxPlayerQueue
import com.musx.player.ui.component.MusxSlider
import com.musx.player.ui.component.PlayerOptionsSheet
import com.musx.player.ui.component.glasmioPressFeedback
import com.musx.player.ui.component.musxGlasmioChipSurface
import com.musx.player.ui.component.musxLiquidGlassSurface
import com.musx.player.ui.component.rememberGlasmioPressState
import com.musx.player.ui.player.AddToPlaylistSheet
import com.musx.player.ui.player.AudioOutputSheet
import com.musx.player.ui.player.CanvasArtworkPlayer
import com.musx.player.ui.player.EchoLyricsView
import com.musx.player.ui.player.EchoPlayerSliderTrack
import com.musx.player.ui.player.LyricsOffsetSheet
import com.musx.player.ui.player.LyricsProviderSheet
import com.musx.player.ui.player.LyricsShareSheet
import com.musx.player.ui.player.PlayerHazeDrawer
import com.musx.player.ui.player.SongCreditsDrawer
import com.musx.player.ui.player.highResArtwork
import com.musx.player.ui.player.rememberCanvasForSong
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.LyricsMenuViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Figma Now Playing (335:1352) + Echo-Music Player tokens
private val PlayerHorizontalPadding = 24.dp
private val ThumbnailCornerRadius = 10.dp

/**
 * Apple-styled Player UI cloned directly from EchoMusicApp/Echo-Music
 * (`PlayerBackgroundStyle.APPLE_MUSIC` + `!useNewPlayerDesign` controls + `EchoMusicLyrics` +
 * `Queue` bottom dock), while keeping Musx's current `MusxPlayerQueue` view style.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    hideVolumeBar: Boolean = false,
    showQualityOnPlayer: Boolean = false,
    animatedCanvas: Boolean = CanvasSettings.canvasEnabled,
    localPlaylists: List<UserPlaylist> = emptyList(),
    onAddToPlaylist: ((String, Song) -> Unit)? = null,
    onCreatePlaylistAndAdd: ((String, Song) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val song = state.currentSong ?: return
    val context = LocalContext.current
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

    val bluetoothTracker = remember(context) { BluetoothAudioTracker(context) }
    val bluetoothTelemetry by bluetoothTracker.telemetry.collectAsStateWithLifecycle()
    DisposableEffect(bluetoothTracker) {
        bluetoothTracker.start()
        onDispose { bluetoothTracker.stop() }
    }

    var showInlineLyrics by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }

    var showOptions by remember { mutableStateOf(false) }
    var showAudioOutputSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showLyricsMenuSheet by remember { mutableStateOf(false) }
    var showLyricsSourceSheet by remember { mutableStateOf(false) }
    var showLyricsOffsetSheet by remember { mutableStateOf(false) }
    var showLyricsShareSheet by remember { mutableStateOf(false) }
    var showCreditsSheet by remember { mutableStateOf(false) }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }

    val lyricsViewModel: LyricsMenuViewModel = viewModel(factory = LocalViewModelFactory.current)
    val lyricsLines by lyricsViewModel.lyrics.collectAsStateWithLifecycle()
    val lyricsLoading by lyricsViewModel.isLoading.collectAsStateWithLifecycle()
    val lyricsOffset by lyricsViewModel.timingOffsetMs.collectAsStateWithLifecycle()
    val lyricsSource by lyricsViewModel.source.collectAsStateWithLifecycle()
    val providerStates by lyricsViewModel.providers.collectAsStateWithLifecycle()

    LaunchedEffect(song.videoId) {
        lyricsViewModel.loadLyrics(song)
    }

    LaunchedEffect(showInlineLyrics) {
        if (!showInlineLyrics) isFullScreen = false
    }

    BackHandler(enabled = isFullScreen || showInlineLyrics || showQueue) {
        when {
            isFullScreen -> isFullScreen = false
            showInlineLyrics -> showInlineLyrics = false
            showQueue -> showQueue = false
        }
    }

    // Sleep timer countdown ticker
    val sleepMinutes by SleepTimer.minutes.collectAsState()
    val sleepAfterTrack by SleepTimer.afterTrack.collectAsState()
    var sleepRemainingMs by remember { mutableLongStateOf(SleepTimer.remainingMs() ?: 0L) }
    val sleepTimerEnabled = sleepMinutes != null || sleepAfterTrack
    LaunchedEffect(sleepTimerEnabled, sleepMinutes, sleepAfterTrack) {
        while (sleepTimerEnabled) {
            sleepRemainingMs = SleepTimer.remainingMs() ?: 0L
            delay(1000L)
        }
    }

    // Scrubber drag tracking (Echo-Music Player.kt)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember(song.id) { mutableLongStateOf(0L) }
    val effectiveDuration = state.duration.coerceAtLeast(1L)
    val effectivePosition = if (isScrubbing) scrubMs else state.currentPosition.coerceIn(0L, effectiveDuration)

    // Canvas artwork resolution
    val rawCanvas = rememberCanvasForSong(
        song = song,
        enabled = animatedCanvas,
    )
    val canvas = remember(rawCanvas) {
        rawCanvas?.let { if (!it.portraitUrl.isNullOrBlank()) it.copy(url = it.portraitUrl) else it }
    }
    var canvasCover by remember(song.videoId, canvas) { mutableFloatStateOf(0f) }
    val stillImageAlpha = if (canvasCover >= 0.95f) 0f else (1f - canvasCover).coerceIn(0f, 1f)

    // Audio routing device check
    val outputs = remember(audioManager, showAudioOutputSheet, bluetoothTelemetry) {
        AudioRouting.outputs(audioManager)
    }
    val activeOutput = outputs.firstOrNull { it.isActive } ?: outputs.firstOrNull()
    val btOrExternalName: String? = when {
        bluetoothTelemetry.isConnected && !bluetoothTelemetry.deviceName.isNullOrBlank() ->
            bluetoothTelemetry.deviceName
        activeOutput != null && activeOutput.kind != AudioRouting.Kind.PHONE ->
            activeOutput.name
        else -> null
    }
    val isBluetoothOrHeadset = bluetoothTelemetry.isConnected ||
        activeOutput?.kind == AudioRouting.Kind.BLUETOOTH ||
        activeOutput?.kind == AudioRouting.Kind.WIRED ||
        activeOutput?.kind == AudioRouting.Kind.USB

    val TextBackgroundColor = Color.White
    val textButtonColor = Color.White
    val iconButtonColor = Color.Black

    val sheetMotion = LocalMusxPlayerSheetMotion.current
    val playerDock = sheetMotion?.dock
    val viewConfig = LocalViewConfiguration.current
    val currentMotion by rememberUpdatedState(sheetMotion)
    val canSwipeDismiss by rememberUpdatedState(!showInlineLyrics && !showQueue)
    val appleArtPlaced = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val appleLyricsThumbPlaced = remember { arrayOfNulls<LayoutCoordinates>(1) }
    DisposableEffect(playerDock, showInlineLyrics, showQueue) {
        onDispose {
            appleArtPlaced[0]?.let { playerDock?.releasePlayerArt(it) }
            appleLyricsThumbPlaced[0]?.let { playerDock?.releasePlayerArt(it) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121216))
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
                        if (!canSwipeDismiss || moved.y <= 0f || moved.y < abs(moved.x) * 1.15f) {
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
                        var verticalDragAccum = slopped.position.y - down.position.y
                        val finished = drag(pointer) { change ->
                            verticalDragAccum += change.positionChange().y
                            change.consume()
                        }
                        if (finished && verticalDragAccum > 140f) {
                            when {
                                isFullScreen -> isFullScreen = false
                                else -> onCollapse()
                            }
                        }
                    }
                }
            },
    ) {
        // Haze source wraps Echo-Music background + controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = playerHaze),
        ) {
            // 1. Echo-Music PlayerBackgroundStyle.APPLE_MUSIC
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
                AnimatedContent(
                    targetState = song.artworkUrl.highResArtwork(),
                    transitionSpec = { fadeIn(tween(1200)).togetherWith(fadeOut(tween(1200))) },
                    label = "appleMusicBackground",
                ) { thumbnailUrl ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbnailUrl)
                                    .size(128, 128)
                                    .allowHardware(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(150.dp),
                            )
                        }

                        // Figma Track View vertical gradient scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.55f to Color.Black.copy(alpha = if (showInlineLyrics || showQueue) 0.42f else 0.28f),
                                        1.0f to Color.Black.copy(alpha = if (showInlineLyrics || showQueue) 0.58f else 0.52f),
                                    ),
                                ),
                        )
                    }
                }
            }

            // 2. Echo-Music Main Vertical Player Layout
            CompositionLocalProvider(
                LocalLiquidBackdrop provides (if (liquidGlass) playerBackdrop else null),
            ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                // Top area: Artwork spacer + Floating Pill OR Lyrics View OR Current Musx Queue View
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.weight(1f),
                ) {
                    AnimatedContent(
                        targetState = when {
                            showQueue -> 2
                            showInlineLyrics -> 1
                            else -> 0
                        },
                        label = "playerMainPane",
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.fillMaxSize(),
                    ) { mode ->
                        when (mode) {
                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding(),
                                ) {
                                    EchoLyricsView(
                                        lines = lyricsLines,
                                        positionMs = state.currentPosition,
                                        offsetMs = lyricsOffset,
                                        isLoading = lyricsLoading,
                                        isPlaying = state.isPlaying,
                                        trackKey = song.videoId,
                                        onSeekTo = onSeekTo,
                                        onShareSelected = { showLyricsShareSheet = true },
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    val sourceChipLabel = buildString {
                                        append(lyricsSource?.label ?: "Source")
                                        if (lyricsOffset != 0L) {
                                            append(" · ")
                                            if (lyricsOffset > 0L) append("+")
                                            append("${lyricsOffset}ms")
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 24.dp, bottom = 12.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .clickable { showLyricsSourceSheet = true }
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = sourceChipLabel,
                                            style = MusxTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            2 -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(horizontal = 24.dp, vertical = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "UP NEXT",
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = Color.White.copy(alpha = 0.72f),
                                                letterSpacing = 1.2.sp,
                                            ),
                                        )
                                        Text(
                                            text = "Close",
                                            style = MusxTheme.typography.labelLarge,
                                            color = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.clickable { showQueue = false },
                                        )
                                    }

                                    // 4-pill Apple Music × Musx mode strip: Shuffle | Repeat | Autoplay | Crossfade Mix
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        QueueModePill(
                                            contentDescription = stringResource(R.string.action_shuffle),
                                            active = state.shuffleEnabled,
                                            auroraHighlight = false,
                                            onClick = onToggleShuffle,
                                            modifier = Modifier.weight(1f),
                                        ) { tint ->
                                            MusxIconShuffle(tint = tint, size = 18.dp)
                                        }
                                        QueueModePill(
                                            contentDescription = stringResource(R.string.player_repeat_all),
                                            active = state.repeatMode != RepeatMode.OFF,
                                            auroraHighlight = false,
                                            onClick = onCycleRepeat,
                                            badgeText = if (state.repeatMode == RepeatMode.ONE) "1" else null,
                                            modifier = Modifier.weight(1f),
                                        ) { tint ->
                                            MusxIconRepeat(tint = tint, size = 18.dp)
                                        }
                                        QueueModePill(
                                            icon = Icons.Rounded.AllInclusive,
                                            contentDescription = stringResource(R.string.player_option_autoplay),
                                            active = state.autoplayEnabled,
                                            auroraHighlight = false,
                                            onClick = onToggleAutoplay,
                                            modifier = Modifier.weight(1f),
                                        )
                                        QueueModePill(
                                            icon = Icons.Rounded.GraphicEq,
                                            contentDescription = stringResource(R.string.player_option_automix),
                                            active = crossfadeSeconds > 0,
                                            auroraHighlight = true,
                                            badgeText = if (crossfadeSeconds > 0) "${crossfadeSeconds}s" else null,
                                            onClick = { onCrossfadeChange(if (crossfadeSeconds > 0) 0 else 6) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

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
                            }
                            else -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(horizontal = PlayerHorizontalPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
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
                                            MusxIconChevronDown(
                                                tint = Color.White.copy(alpha = 0.85f),
                                                size = 20.dp,
                                            )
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
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val artSide = minOf(maxWidth, maxHeight).coerceIn(200.dp, 354.dp)
                                        Box(
                                            modifier = Modifier
                                                .size(artSide)
                                                .aspectRatio(1f)
                                                .onGloballyPositioned { coords ->
                                                    if (!showInlineLyrics && !showQueue) {
                                                        appleArtPlaced[0] = coords
                                                        playerDock?.reportPlayerArt(coords, ThumbnailCornerRadius, edgeFade = false)
                                                    }
                                                }
                                                .graphicsLayer {
                                                    alpha = if (sheetMotion?.isPlayerArtHidden == true) 0f else 1f
                                                }
                                                .shadow(
                                                    elevation = 24.dp,
                                                    shape = RoundedCornerShape(ThumbnailCornerRadius),
                                                    ambientColor = Color.Black.copy(alpha = 0.35f),
                                                    spotColor = Color.Black.copy(alpha = 0.45f),
                                                )
                                                .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(song.artworkUrl.highResArtwork())
                                                    .allowHardware(true)
                                                    .build(),
                                                contentDescription = song.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer { alpha = stillImageAlpha },
                                            )
                                            if (canvas != null) {
                                                CanvasArtworkPlayer(
                                                    canvas = canvas,
                                                    isPlaying = state.isPlaying,
                                                    alignPortraitTop = true,
                                                    onCoverChanged = { canvasCover = it },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Controls Content (exact Echo-Music Player.kt dimensions & hierarchy)
                Column(modifier = Modifier.fillMaxWidth()) {
                    val playPauseRoundness by animateDpAsState(
                        targetValue = if (state.isPlaying) 24.dp else 36.dp,
                        animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                        label = "playPauseRoundness",
                    )

                    // Song Header Row (56.dp mini cover in Lyrics mode + Title/Artist + Action buttons)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayerHorizontalPadding),
                    ) {
                        AnimatedContent(targetState = showInlineLyrics, label = "ThumbnailAnimation") { lyricsOpen ->
                            if (lyricsOpen) {
                                Row {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .onGloballyPositioned { coords ->
                                                appleLyricsThumbPlaced[0] = coords
                                                playerDock?.reportPlayerArt(coords, ThumbnailCornerRadius, edgeFade = false)
                                            }
                                            .graphicsLayer {
                                                alpha = if (sheetMotion?.isPlayerArtHidden == true) 0f else 1f
                                            }
                                            .clip(RoundedCornerShape(ThumbnailCornerRadius))
                                            .clickable { onPlayPause() },
                                    ) {
                                        AsyncImage(
                                            model = song.artworkUrl.highResArtwork(),
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        if (isFullScreen && !state.isPlaying) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.4f)),
                                            )
                                            Icon(
                                                painter = painterResource(R.drawable.echo_play_applemusic),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                            } else {
                                Spacer(modifier = Modifier.width(0.dp))
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = song.title,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "echoTitle",
                            ) { title ->
                                MusxMarqueeText(
                                    text = title,
                                    style = MusxTheme.typography.titleLarge.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 23.sp,
                                        letterSpacing = (-0.43).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextBackgroundColor,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Spacer(Modifier.height(2.dp))

                            MusxMarqueeText(
                                text = song.artist,
                                style = MusxTheme.typography.titleMedium.copy(
                                    color = TextBackgroundColor.copy(alpha = 0.72f),
                                    fontSize = 16.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Figma 335:1352 Star + Ellipsis 28.dp circular glass buttons
                        val rightTopPress = rememberGlasmioPressState { 28f }
                        val rightEndPress = rememberGlasmioPressState { 28f }
                        val actionGlassMod: Modifier = if (liquidGlass) {
                            Modifier.musxLiquidGlassSurface(
                                backdrop = playerBackdrop,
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
                            Modifier.clip(CircleShape).background(textButtonColor.copy(alpha = 0.16f))
                        }
                        AnimatedContent(targetState = showInlineLyrics, label = "RightTopButton") { lyricsOpen ->
                            if (lyricsOpen) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .glasmioPressFeedback(
                                            state = rightTopPress,
                                            liftDp = 3f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .then(actionGlassMod)
                                        .clickable { isFullScreen = !isFullScreen },
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isFullScreen) R.drawable.echo_fullscreen_exit
                                            else R.drawable.echo_fullscreen,
                                        ),
                                        contentDescription = if (isFullScreen) "Exit fullscreen" else "Enter fullscreen",
                                        tint = textButtonColor,
                                        modifier = Modifier.align(Alignment.Center).size(18.dp),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .glasmioPressFeedback(
                                            state = rightTopPress,
                                            liftDp = 3f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .then(actionGlassMod)
                                        .clickable(onClick = onToggleFavorite),
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add),
                                        tint = if (isFavorite) MusxTheme.colors.auroraEnd else textButtonColor,
                                        modifier = Modifier.align(Alignment.Center).size(15.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.size(12.dp))

                        AnimatedContent(targetState = showInlineLyrics, label = "RightEndButton") { lyricsOpen ->
                            if (lyricsOpen) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .glasmioPressFeedback(
                                            state = rightEndPress,
                                            liftDp = 3f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .then(actionGlassMod)
                                        .clickable { showLyricsMenuSheet = true },
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.echo_more_horiz),
                                        contentDescription = "Lyrics menu",
                                        tint = textButtonColor,
                                        modifier = Modifier.align(Alignment.Center).size(18.dp),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .glasmioPressFeedback(
                                            state = rightEndPress,
                                            liftDp = 3f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .then(actionGlassMod)
                                        .clickable { showOptions = true },
                                ) {
                                    MusxIconMoreHoriz(
                                        tint = textButtonColor,
                                        size = 16.dp,
                                        modifier = Modifier.align(Alignment.Center),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(if (showQueue) 0.dp else 4.dp))

                    // Figma 335:1352 7.dp pill Scrubber with 48dp invisible touch target & Glasmio lift spring
                    val trackInteractionSource = remember { MutableInteractionSource() }
                    val isTrackDragged by trackInteractionSource.collectIsDraggedAsState()
                    val isTrackPressed by trackInteractionSource.collectIsPressedAsState()
                    val isTrackActive = isTrackDragged || isTrackPressed

                    val trackLift by animateFloatAsState(
                        targetValue = if (isTrackActive) 1f else 0f,
                        animationSpec = if (isTrackActive) GlasmioControlMotion.ControlLiftSpring
                        else GlasmioControlMotion.ControlUnliftSpring,
                        label = "echoTrackLift",
                    )
                    val trackHeight = (7f + 3.5f * trackLift.coerceIn(0f, 1.25f)).dp

                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 48.dp) {
                        Slider(
                            value = effectivePosition.toFloat(),
                            valueRange = 0f..effectiveDuration.toFloat(),
                            onValueChange = {
                                isScrubbing = true
                                scrubMs = it.toLong()
                            },
                            onValueChangeFinished = {
                                onSeekTo(scrubMs)
                                isScrubbing = false
                            },
                            interactionSource = trackInteractionSource,
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                EchoPlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = trackHeight,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                    ),
                                )
                            },
                            modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                        )
                    }

                    // Time Row (Elapsed left + Figma Lossless badge center + -Remaining right)
                    val hasQualityTag = showQualityOnPlayer && state.audioFormatLabel.isNotBlank()
                    val remainingLabel = if (state.duration > 0L) {
                        "-${formatEchoTime((state.duration - effectivePosition).coerceAtLeast(0L))}"
                    } else {
                        "-0:00"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayerHorizontalPadding + 2.dp),
                    ) {
                        Text(
                            text = formatEchoTime(effectivePosition),
                            style = MusxTheme.typography.monoTime.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color(0xFFC2C2C2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (hasQualityTag) {
                            val badgeShape = RoundedCornerShape(percent = 50)
                            Row(
                                modifier = Modifier
                                    .musxGlasmioChipSurface(
                                        shape = badgeShape,
                                        backgroundColor = if (liquidGlass) Color(0xFF121212).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.26f),
                                        isDark = true,
                                        liquidGlass = liquidGlass,
                                    )
                                    .clickable { showCreditsSheet = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                MusxIconFigmaLossless(
                                    tint = Color.White,
                                    width = 14.dp,
                                    height = 7.5.dp,
                                )
                                Text(
                                    text = state.audioFormatLabel,
                                    style = MusxTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }

                        Text(
                            text = remainingLabel,
                            style = MusxTheme.typography.monoTime.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color(0xFFC2C2C2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.height(if (showQueue) 8.dp else 18.dp))

                    // Figma 335:1352 Transport + Volume Slider
                    AnimatedVisibility(
                        visible = !isFullScreen,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) +
                            slideOutVertically(targetOffsetY = { it }) +
                            fadeOut(),
                    ) {
                        Column {
                            val prevPressState = rememberGlasmioPressState { 48f }
                            val playPressState = rememberGlasmioPressState { if (showQueue) 64f else 72f }
                            val nextPressState = rememberGlasmioPressState { 48f }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerHorizontalPadding),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (showQueue) 44.dp else 48.dp)
                                        .glasmioPressFeedback(
                                            state = prevPressState,
                                            liftDp = 4f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .clip(CircleShape)
                                        .clickable(onClick = onSkipPrevious),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MusxIconFigmaSkipPrevious(
                                        tint = TextBackgroundColor,
                                        size = if (showQueue) 28.dp else 34.dp,
                                    )
                                }

                                Spacer(Modifier.width(if (showQueue) 32.dp else 40.dp))

                                Box(
                                    modifier = Modifier
                                        .size(if (showQueue) 60.dp else 68.dp)
                                        .glasmioPressFeedback(
                                            state = playPressState,
                                            liftDp = 5f,
                                            glowMaxAlpha = 0.18f,
                                            shape = RoundedCornerShape(playPauseRoundness),
                                        )
                                        .clip(RoundedCornerShape(playPauseRoundness))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onPlayPause,
                                        ),
                                ) {
                                    if (state.isBuffering) {
                                        BufferingSpinner(
                                            color = TextBackgroundColor,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(if (showQueue) 26.dp else 30.dp),
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(
                                                if (state.isPlaying) R.drawable.echo_pause_applemusic
                                                else R.drawable.echo_play_applemusic,
                                            ),
                                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                                            colorFilter = ColorFilter.tint(TextBackgroundColor),
                                            modifier = Modifier.align(Alignment.Center).size(if (showQueue) 54.dp else 66.dp),
                                        )
                                    }
                                }

                                Spacer(Modifier.width(if (showQueue) 32.dp else 40.dp))

                                Box(
                                    modifier = Modifier
                                        .size(if (showQueue) 44.dp else 48.dp)
                                        .glasmioPressFeedback(
                                            state = nextPressState,
                                            liftDp = 4f,
                                            glowMaxAlpha = 0.22f,
                                            shape = CircleShape,
                                        )
                                        .clip(CircleShape)
                                        .clickable(onClick = onSkipNext),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.apple_skip_next),
                                        contentDescription = "Next",
                                        tint = TextBackgroundColor,
                                        modifier = Modifier.size(if (showQueue) 28.dp else 34.dp),
                                    )
                                }
                            }

                            if (!hideVolumeBar && !showQueue) {
                                Spacer(modifier = Modifier.height(16.dp))

                                val volumeInteractionSource = remember { MutableInteractionSource() }
                                val isVolumeDragged by volumeInteractionSource.collectIsDraggedAsState()
                                val isVolumePressed by volumeInteractionSource.collectIsPressedAsState()
                                val isVolumeActive = isVolumeDragged || isVolumePressed

                                val volumeLift by animateFloatAsState(
                                    targetValue = if (isVolumeActive) 1f else 0f,
                                    animationSpec = if (isVolumeActive) GlasmioControlMotion.ControlLiftSpring
                                    else GlasmioControlMotion.ControlUnliftSpring,
                                    label = "volumeLift",
                                )
                                val volumeTrackHeight = (7f + 3f * volumeLift.coerceIn(0f, 1.25f)).dp
                                val volumeIconScale = 1f + 0.15f * volumeLift.coerceIn(0f, 1.2f)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = PlayerHorizontalPadding + 4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.echo_volume_mute),
                                        contentDescription = null,
                                        tint = textButtonColor.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .size(17.dp)
                                            .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale),
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Slider(
                                        value = systemVolume,
                                        onValueChange = { newVolume ->
                                            systemVolume = newVolume
                                            val newStep = (newVolume * maxVolume).roundToInt().coerceIn(0, maxVolume)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                        },
                                        modifier = Modifier.weight(1f),
                                        interactionSource = volumeInteractionSource,
                                        thumb = {},
                                        track = { sliderState ->
                                            EchoPlayerSliderTrack(
                                                sliderState = sliderState,
                                                colors = SliderDefaults.colors(
                                                    activeTrackColor = Color.White,
                                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                                ),
                                                trackHeight = volumeTrackHeight,
                                            )
                                        },
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Icon(
                                        painter = painterResource(R.drawable.echo_volume_up),
                                        contentDescription = null,
                                        tint = textButtonColor.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .size(17.dp)
                                            .graphicsLayer(scaleX = volumeIconScale, scaleY = volumeIconScale),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(if (showQueue) 0.dp else 8.dp))
                }

                // Figma 335:1352 Bottom Dock: 3-column [Lyrics | Audio Output + Device Label | Queue]
                AnimatedVisibility(
                    visible = !isFullScreen,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) +
                        slideOutVertically(targetOffsetY = { it }) +
                        fadeOut(),
                ) {
                    val outputBaseName = btOrExternalName ?: activeOutput?.name ?: stringResource(R.string.audio_output_this_phone)
                    val outputLabel = when {
                        sleepTimerEnabled -> "Sleep"
                        bluetoothTelemetry.isConnected && bluetoothTelemetry.hasNamedCodec -> {
                            val rateStr = bluetoothTelemetry.sampleRateHz?.let { " ${it / 1000}kHz" } ?: ""
                            "$outputBaseName$rateStr"
                        }
                        else -> outputBaseName
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = if (showQueue) 6.dp else 10.dp),
                    ) {
                        // Left: Figma Lyrics icon
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showInlineLyrics = !showInlineLyrics
                                    if (showInlineLyrics) showQueue = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            MusxIconFigmaLyrics(
                                tint = if (showInlineLyrics) TextBackgroundColor else TextBackgroundColor.copy(alpha = 0.70f),
                                width = 21.5.dp,
                                height = 20.dp,
                            )
                        }

                        // Center: Audio Output Route + compact device caption (Figma 335:1352)
                        Column(
                            modifier = Modifier
                                .weight(2.2f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable { showAudioOutputSheet = true },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (isBluetoothOrHeadset) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = "Audio output",
                                    tint = if (bluetoothTelemetry.isHighRes) MusxTheme.colors.auroraMid
                                    else TextBackgroundColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(21.dp),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.echo_speaker_apple),
                                    contentDescription = "Audio output",
                                    tint = TextBackgroundColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = outputLabel,
                                style = MusxTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (bluetoothTelemetry.isHighRes) MusxTheme.colors.auroraMid
                                else Color(0xFFEBEBF5).copy(alpha = 0.60f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Right: Apple Queue icon
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    showQueue = !showQueue
                                    if (showQueue) showInlineLyrics = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            MusxIconFigmaQueue(
                                tint = if (showQueue) TextBackgroundColor else TextBackgroundColor.copy(alpha = 0.70f),
                                size = 21.dp,
                            )
                        }
                    }
                }
            }
            }
        }

        // ---- Haze-blurred Player Sheets & Dialogs ---------------------------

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
                        showInlineLyrics = true
                        showQueue = false
                    },
                    shuffleEnabled = state.shuffleEnabled,
                    onToggleShuffle = onToggleShuffle,
                    repeatMode = state.repeatMode,
                    onCycleRepeat = onCycleRepeat,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onOpenCredits = { showCreditsSheet = true },
                    onAddToPlaylist = if (onAddToPlaylist != null && onCreatePlaylistAndAdd != null) {
                        {
                            showOptions = false
                            showAddToPlaylistSheet = true
                        }
                    } else null,
                    hazeState = playerHaze,
                )
            }

            if (showAddToPlaylistSheet && onAddToPlaylist != null && onCreatePlaylistAndAdd != null) {
                AddToPlaylistSheet(
                    songs = listOf(song),
                    playlists = localPlaylists,
                    onSelectPlaylist = { pl -> onAddToPlaylist(pl.id, song) },
                    onCreatePlaylist = { title -> onCreatePlaylistAndAdd(title, song) },
                    onDismiss = { showAddToPlaylistSheet = false },
                    hazeState = playerHaze,
                )
            }

            if (showCreditsSheet) {
                SongCreditsDrawer(
                    hazeState = playerHaze,
                    song = song,
                    audioFormatLabel = state.audioFormatLabel,
                    bluetoothTelemetry = bluetoothTelemetry,
                    crossfadeSeconds = crossfadeSeconds,
                    playbackSpeed = playbackSpeed,
                    onOpenLyrics = {
                        showInlineLyrics = true
                        showQueue = false
                    },
                    onDismiss = { showCreditsSheet = false },
                )
            }

            if (showAudioOutputSheet) {
                AudioOutputSheet(
                    onDismiss = { showAudioOutputSheet = false },
                    hazeState = playerHaze,
                )
            }

            if (showSleepTimerSheet) {
                EchoSleepTimerDrawer(
                    hazeState = playerHaze,
                    onDismiss = { showSleepTimerSheet = false },
                )
            }

            if (showLyricsMenuSheet) {
                PlayerHazeDrawer(
                    hazeState = playerHaze,
                    title = "Lyrics Options",
                    onDismiss = { showLyricsMenuSheet = false },
                ) {
                    LyricsMenuOptionRow(
                        title = "Lyrics Source",
                        subtitle = lyricsSource?.label ?: "Automatic",
                        onClick = {
                            showLyricsMenuSheet = false
                            showLyricsSourceSheet = true
                        },
                    )
                    LyricsMenuOptionRow(
                        title = "Sync & Timing Offset",
                        subtitle = "${if (lyricsOffset > 0) "+" else ""}${lyricsOffset} ms",
                        onClick = {
                            showLyricsMenuSheet = false
                            showLyricsOffsetSheet = true
                        },
                    )
                    LyricsMenuOptionRow(
                        title = "Share Lyrics",
                        subtitle = "Select and send lines",
                        onClick = {
                            showLyricsMenuSheet = false
                            showLyricsShareSheet = true
                        },
                    )
                }
            }

            if (showLyricsSourceSheet) {
                LyricsProviderSheet(
                    hazeState = playerHaze,
                    currentSource = lyricsSource,
                    states = providerStates,
                    onSelect = { source -> lyricsViewModel.loadFromSource(song, source) },
                    onDismiss = { showLyricsSourceSheet = false },
                )
            }

            if (showLyricsOffsetSheet) {
                LyricsOffsetSheet(
                    hazeState = playerHaze,
                    offsetMs = lyricsOffset,
                    onAdjust = { delta -> lyricsViewModel.adjustOffset(delta) },
                    onReset = { lyricsViewModel.resetOffset() },
                    onDismiss = { showLyricsOffsetSheet = false },
                )
            }

            if (showLyricsShareSheet) {
                LyricsShareSheet(
                    hazeState = playerHaze,
                    song = song,
                    lines = lyricsLines,
                    onDismiss = { showLyricsShareSheet = false },
                )
            }
        }
        }
    }
}

@Composable
private fun EchoSleepTimerDrawer(
    hazeState: HazeState,
    onDismiss: () -> Unit,
) {
    val activeMinutes by SleepTimer.minutes.collectAsState()
    val afterTrack by SleepTimer.afterTrack.collectAsState()
    var customFraction by remember { mutableFloatStateOf(0.15f) }
    val customMinutes = SleepTimer.minutesAt(customFraction)

    PlayerHazeDrawer(hazeState = hazeState, title = "Sleep Timer", onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SleepTimer.PRESETS.forEach { preset ->
                val selected = activeMinutes == preset && !afterTrack
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) MusxTheme.colors.accent
                            else Color.White.copy(alpha = 0.12f),
                        )
                        .clickable {
                            SleepTimer.start(preset)
                            onDismiss()
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${preset}m", style = MusxTheme.typography.labelLarge, color = Color.White)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Custom duration", style = MusxTheme.typography.bodyMedium, color = Color.White)
                Text("${customMinutes} min", style = MusxTheme.typography.labelLarge, color = MusxTheme.colors.accent)
            }
            MusxSlider(
                value = customFraction,
                onValueChange = { customFraction = it },
                onValueChangeFinished = {},
                trackHeight = 4.dp,
            )
        }

        MusxButton(
            text = if (afterTrack) "Ends with current track (Active)" else "Stop after current track",
            onClick = {
                SleepTimer.startAfterTrack()
                onDismiss()
            },
            variant = MusxButtonVariant.CONTAINER,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeMinutes != null || afterTrack) {
                MusxButton(
                    text = "Cancel",
                    onClick = {
                        SleepTimer.cancel()
                        onDismiss()
                    },
                    variant = MusxButtonVariant.CONTAINER,
                    modifier = Modifier.weight(1f),
                )
            }
            MusxButton(
                text = "Start ${customMinutes}m",
                onClick = {
                    SleepTimer.start(customMinutes)
                    onDismiss()
                },
                variant = MusxButtonVariant.FILLED,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LyricsMenuOptionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, style = MusxTheme.typography.bodyLarge, color = Color.White)
        Text(text = subtitle, style = MusxTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.68f))
    }
}

@Composable
private fun QueueModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    auroraHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    QueueModePill(
        contentDescription = contentDescription,
        active = active,
        auroraHighlight = auroraHighlight,
        onClick = onClick,
        modifier = modifier,
        badgeText = badgeText,
    ) { contentTint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentTint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun QueueModePill(
    contentDescription: String,
    active: Boolean,
    auroraHighlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    iconContent: @Composable (Color) -> Unit,
) {
    val pillShape = CircleShape
    val bgModifier = when {
        active && auroraHighlight -> Modifier.background(MusxTheme.identity.aurora, pillShape)
        active -> Modifier.background(Color.White, pillShape)
        else -> Modifier.background(Color.White.copy(alpha = 0.14f), pillShape)
    }
    val contentTint = when {
        active && auroraHighlight -> Color.White
        active -> Color.Black
        else -> Color.White.copy(alpha = 0.85f)
    }

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(pillShape)
            .then(bgModifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .semantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        iconContent(contentTint)
        if (!badgeText.isNullOrBlank()) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = badgeText,
                style = MusxTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                ),
                color = contentTint,
                maxLines = 1,
            )
        }
    }
}

private fun isSpeakerDeviceName(name: String): Boolean {
    val n = name.lowercase(Locale.ROOT)
    return n.contains("speaker") || n.contains("homepod") || n.contains("soundbar") || n.contains("jbl") || n.contains("nest")
}

private fun isBudsDeviceName(name: String): Boolean {
    val n = name.lowercase(Locale.ROOT)
    return n.contains("airpod") || n.contains("buds") || n.contains("pod") || n.contains("earbud")
}

private fun formatEchoTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
