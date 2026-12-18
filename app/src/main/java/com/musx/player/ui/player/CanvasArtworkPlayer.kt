package com.musx.player.ui.player

import android.content.Context
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.musx.player.data.canvas.CanvasArtwork
import com.musx.player.data.canvas.CanvasCache
import com.musx.player.data.canvas.CanvasHttp
import com.musx.player.data.canvas.CanvasRepository
import com.musx.player.data.canvas.CanvasSettings
import com.musx.player.data.model.Song
import java.util.Locale

/**
 * Looping motion artwork player modeled after LastWave-native's `CanvasArtworkPlayer`:
 * - Silent, zero audio focus, highest supported bitrate capped at 2048px so HLS loops stay crisp.
 * - Portrait/vertical top-alignment (`alignPortraitTop`) and hardware bottom fade (`BlendMode.DST_IN`).
 * - Reports live cover fraction (`onCoverChanged`) so underlying static cover art fades cleanly out.
 */
@OptIn(UnstableApi::class)
@Composable
fun CanvasArtworkPlayer(
    canvas: CanvasArtwork,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    bottomFade: Float = 0f,
    alignPortraitTop: Boolean = true,
    pausedForTransition: Boolean = false,
    onAspectRatioChanged: (Float) -> Unit = {},
    onCoverChanged: (Float) -> Unit = {},
    onRenderedChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current

    remember(context) { CanvasCache.init(context) }

    var url by remember(canvas) { mutableStateOf(canvas.url) }
    var rendered by remember(canvas) { mutableStateOf(false) }
    var clipAspect by remember(canvas) { mutableFloatStateOf(0f) }
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    var textureView by remember(canvas) { mutableStateOf<TextureView?>(null) }

    val currentAlignPortraitTop by rememberUpdatedState(alignPortraitTop)
    val reportAspect by rememberUpdatedState(onAspectRatioChanged)
    val reportCover by rememberUpdatedState(onCoverChanged)
    val reportRendered by rememberUpdatedState(onRenderedChanged)

    val player = remember(canvas) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    CanvasCache.dataSourceFactory(OkHttpDataSource.Factory(CanvasHttp.client)),
                ),
            )
            .build()
            .apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                    .setForceHighestSupportedBitrate(true)
                    .setMaxVideoSize(2048, 2048)
                    .build()
            }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val width = videoSize.width * videoSize.pixelWidthHeightRatio
                val aspect = if (width.isFinite() && width > 0f && videoSize.height > 0) {
                    width / videoSize.height
                } else {
                    0f
                }
                if (aspect != clipAspect) rendered = false
                clipAspect = aspect
                reportAspect(aspect)
                textureView?.applyCoverTransform(clipAspect, currentAlignPortraitTop)
            }

            override fun onPlayerError(error: PlaybackException) {
                val alternate = canvas.fallbackUrl
                if (alternate != null && alternate != url) {
                    url = alternate
                } else {
                    rendered = false
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.stop()
            player.release()
        }
    }

    LaunchedEffect(url) {
        rendered = false
        clipAspect = 0f
        reportAspect(0f)
        val item = MediaItem.Builder().setUri(url)
        mimeTypeOf(url)?.let { item.setMimeType(it) }
        player.setMediaItem(item.build())
        player.prepare()
    }

    LaunchedEffect(isPlaying, pausedForTransition) {
        player.playWhenReady = isPlaying && !pausedForTransition
    }

    val alpha by animateFloatAsState(
        targetValue = if (rendered) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "canvasAlpha",
    )

    LaunchedEffect(rendered) {
        reportRendered(rendered)
    }

    LaunchedEffect(Unit) {
        snapshotFlow { alpha }.collect { reportCover(it) }
    }

    DisposableEffect(Unit) {
        onDispose {
            reportRendered(false)
            reportCover(0f)
            reportAspect(0f)
        }
    }

    AndroidView(
        factory = { viewContext ->
            val texture = TextureView(viewContext).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                isOpaque = false
                this.alpha = 0f
                player.setVideoTextureView(this)
                val delegate = surfaceTextureListener
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surface: android.graphics.SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        delegate?.onSurfaceTextureAvailable(surface, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surface: android.graphics.SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        delegate?.onSurfaceTextureSizeChanged(surface, width, height)
                        rendered = false
                    }

                    override fun onSurfaceTextureDestroyed(surface: android.graphics.SurfaceTexture): Boolean {
                        rendered = false
                        return delegate?.onSurfaceTextureDestroyed(surface) ?: true
                    }

                    override fun onSurfaceTextureUpdated(surface: android.graphics.SurfaceTexture) {
                        delegate?.onSurfaceTextureUpdated(surface)
                        if (!rendered) {
                            textureView?.applyCoverTransform(clipAspect, currentAlignPortraitTop)
                            rendered = true
                        }
                    }
                }
            }
            textureView = texture
            FadingBottomFrame(viewContext).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                addView(texture)
            }
        },
        update = { frame ->
            val view = frame.getChildAt(0) as TextureView
            view.alpha = alpha
            view.applyCoverTransform(clipAspect, alignPortraitTop)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.setBottomFade(bottomFade, bounds)
            } else {
                frame.fadeFraction = bottomFade
            }
        },
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { bounds = it },
    )
}

/**
 * Center-crop transform matching LastWave-native (`alignPortraitTop` keeps heads/subjects visible
 * near the top for portrait clips).
 */
private fun TextureView.applyCoverTransform(clipAspect: Float, alignPortraitTop: Boolean) {
    if (width <= 0 || height <= 0 || !clipAspect.isFinite() || clipAspect <= 0f) {
        setTransform(Matrix())
        return
    }
    val viewAspect = width.toFloat() / height
    val pivotX = width / 2f
    val pivotY = if (alignPortraitTop && clipAspect < 1f) 0f else height / 2f
    val matrix = Matrix().apply {
        if (clipAspect > viewAspect) {
            setScale(clipAspect / viewAspect, 1f, pivotX, pivotY)
        } else {
            setScale(1f, viewAspect / clipAspect, pivotX, pivotY)
        }
    }
    setTransform(matrix)
}

private fun mimeTypeOf(url: String): String? {
    val path = url.substringBefore('?').lowercase(Locale.ROOT)
    return when {
        path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
        path.endsWith(".mp4") -> MimeTypes.VIDEO_MP4
        else -> null
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun TextureView.setBottomFade(fraction: Float, bounds: IntSize) {
    val endY = bounds.height.toFloat().takeIf { it > 0f } ?: height.toFloat()
    if (fraction <= 0.001f || endY <= 0f) {
        setRenderEffect(null)
        return
    }
    val gradient = LinearGradient(
        0f,
        endY * (1f - fraction.coerceAtMost(1f)),
        0f,
        endY,
        android.graphics.Color.BLACK,
        android.graphics.Color.TRANSPARENT,
        Shader.TileMode.CLAMP,
    )
    runCatching {
        setRenderEffect(
            RenderEffect.createBlendModeEffect(
                RenderEffect.createOffsetEffect(0f, 0f),
                RenderEffect.createShaderEffect(gradient),
                BlendMode.DST_IN,
            ),
        )
    }
}

private class FadingBottomFrame(context: Context) : FrameLayout(context) {
    var fadeFraction: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (clamped == field) return
            field = clamped
            gradient = null
            invalidate()
        }

    private val maskPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private var gradient: LinearGradient? = null
    private var gradientHeight = 0

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        gradient = null
    }

    override fun dispatchDraw(canvas: Canvas) {
        val fade = fadeFraction
        val endY = height.toFloat()
        if (fade <= 0.001f || endY <= 0f) {
            super.dispatchDraw(canvas)
            return
        }
        val shader = gradient?.takeIf { gradientHeight == height } ?: LinearGradient(
            0f,
            endY * (1f - fade),
            0f,
            endY,
            android.graphics.Color.BLACK,
            android.graphics.Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        ).also {
            gradient = it
            gradientHeight = height
        }
        maskPaint.shader = shader
        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        super.dispatchDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), maskPaint)
        canvas.restoreToCount(layer)
    }
}

@Composable
fun rememberCanvasForSong(song: Song?, enabled: Boolean): CanvasArtwork? {
    val cached = remember(song, enabled) {
        if (!enabled || song == null) null else CanvasRepository.cached(song)
    }
    val resolved by produceState<CanvasArtwork?>(initialValue = cached, song, enabled) {
        value = cached
        if (!enabled || song == null) {
            value = null
            return@produceState
        }
        value = CanvasRepository.canvasFor(song) ?: cached
    }
    return resolved
}

@Composable
fun rememberCanvasForAlbum(
    album: String?,
    artist: String?,
    songs: List<Song> = emptyList(),
    preferredSong: Song? = null,
    enabled: Boolean = CanvasSettings.canvasEnabled,
): CanvasArtwork? {
    val sample = remember(songs, enabled) {
        if (!enabled) emptyList() else songs.take(5)
    }
    val cached = remember(preferredSong, sample, enabled) {
        if (!enabled) null
        else preferredSong?.let { CanvasRepository.cached(it) }
            ?: sample.firstNotNullOfOrNull { CanvasRepository.cached(it) }
    }
    val resolved by produceState<CanvasArtwork?>(initialValue = cached, album, artist, preferredSong, sample, enabled) {
        value = cached
        if (!enabled) {
            value = null
            return@produceState
        }
        preferredSong?.let { active ->
            CanvasRepository.canvasFor(active)?.let {
                value = it
                return@produceState
            }
        }
        if (!album.isNullOrBlank() && !artist.isNullOrBlank()) {
            CanvasRepository.canvasForAlbum(album, artist)?.let {
                value = it
                return@produceState
            }
        }
        firstSongCanvas(sample)?.let { value = it }
    }
    return resolved
}

private suspend fun firstSongCanvas(songs: List<Song>): CanvasArtwork? {
    for (song in songs) {
        CanvasRepository.canvasFor(song)?.let { return it }
    }
    return null
}

@Composable
fun rememberCanvasForPlaylist(
    title: String?,
    author: String?,
    songs: List<Song>,
    enabled: Boolean = CanvasSettings.canvasEnabled,
): CanvasArtwork? {
    val sample = remember(songs, enabled) {
        if (!enabled) emptyList() else songs.take(3)
    }
    val cached = remember(sample, enabled) {
        if (!enabled) null else sample.firstNotNullOfOrNull { CanvasRepository.cached(it) }
    }
    val resolved by produceState<CanvasArtwork?>(initialValue = cached, title, author, sample, enabled) {
        value = cached
        if (!enabled) {
            value = null
            return@produceState
        }
        if (!title.isNullOrBlank() && !author.isNullOrBlank() && !author.equals("YouTube Music", ignoreCase = true)) {
            CanvasRepository.canvasForAlbum(title, author)?.let {
                value = it
                return@produceState
            }
        }
        firstSongCanvas(sample)?.let { value = it }
    }
    return resolved
}

@Composable
fun rememberCanvasForArtist(
    artistName: String?,
    topSongs: List<Song>,
    enabled: Boolean = CanvasSettings.canvasEnabled,
): CanvasArtwork? {
    val sample = remember(topSongs, enabled) {
        if (!enabled) emptyList() else topSongs.take(3)
    }
    val cached = remember(sample, enabled) {
        if (!enabled) null else sample.firstNotNullOfOrNull { CanvasRepository.cached(it) }
    }
    val resolved by produceState<CanvasArtwork?>(initialValue = cached, artistName, sample, enabled) {
        value = cached
        if (!enabled || sample.isEmpty()) return@produceState
        firstSongCanvas(sample)?.let { value = it }
    }
    return resolved
}

private val GOOGLE_THUMB_PARAMS = Regex("""=[ws]\d+(?:-h\d+)?[^\s]*$""")

fun String?.highResArtwork(): String? {
    val raw = this?.takeIf { it.isNotBlank() } ?: return null
    return if (raw.contains("googleusercontent.com") || raw.contains("ggpht.com")) {
        if (GOOGLE_THUMB_PARAMS.containsMatchIn(raw)) {
            raw.replace(GOOGLE_THUMB_PARAMS, "=w1200-h1200-l90-rj")
        } else {
            "$raw=w1200-h1200-l90-rj"
        }
    } else {
        raw
    }
}
