package com.musx.player.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.musx.player.MainActivity
import com.musx.player.R
import com.musx.player.data.model.OutputPcmMode
import com.musx.player.data.model.Song
import com.musx.player.data.repository.AuthStore
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.scrobbling.LastFM
import com.musx.player.data.scrobbling.ListenBrainzManager
import com.musx.player.data.scrobbling.ScrobbleManager
import com.musx.player.playback.audio.DirectAudioProbe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.math.PI
import kotlin.math.cos

class PlaybackService : MediaSessionService(), MediaSession.Callback {

    private var mediaSession: MediaSession? = null
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var authStore: AuthStore
    private lateinit var scrobbleManager: ScrobbleManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pauseOnAudioBecomingNoisy = true
    private var becomingNoisyReceiver: BroadcastReceiver? = null
    private var isReceiverRegistered = false

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private lateinit var equalizerProcessor: EqualizerProcessor
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private lateinit var spatialAudioProcessor: SpatialAudioProcessor
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private lateinit var loudnessProcessor: LoudnessProcessor
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private lateinit var loudnessAudioProcessor: LoudnessAudioProcessor

    private val audioManager: AudioManager by lazy { getSystemService(AudioManager::class.java) }
    private var audioDeviceCallback: AudioDeviceCallback? = null

    private var activeListenSong: Song? = null
    private var activeListenStartWallMs: Long = 0L
    private var activeListenAccumulatedMs: Long = 0L
    private var activeListenResumeElapsedMs: Long = 0L
    private var lastPlayingNowMediaId: String? = null
    private var volumeFadeInJob: Job? = null

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "playback_channel"
        private const val STREAM_URI_SCHEME = "musx"
        private const val STREAM_URI_VIDEO_ID = "videoId"
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val graph = (application as com.musx.player.App).graph
        preferencesRepository = graph.preferences
        authStore = graph.authStore
        scrobbleManager = ScrobbleManager(serviceScope).apply {
            usePrimaryArtistOnly = preferencesRepository.lastFmPrimaryArtistOnly.value
        }
        syncLastFmConfiguration()
        AudioCache.init(applicationContext, preferencesRepository)
        pauseOnAudioBecomingNoisy = preferencesRepository.pauseOnHeadsetDisconnect.value

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        val youTubeRepository = graph.youTube
        val resolver = ResolvingDataSource.Resolver { dataSpec ->
            if (dataSpec.uri.scheme != STREAM_URI_SCHEME) {
                dataSpec
            } else {
                val videoId = dataSpec.key
                    ?: dataSpec.uri.getQueryParameter(STREAM_URI_VIDEO_ID)
                    ?: throw IOException("Missing YouTube video id")
                if (preferencesRepository.wifiOnlyStreaming.value && !isWifiConnected()) {
                    throw IOException("Wi-Fi-only streaming is enabled. Connect to Wi-Fi to play this track.")
                }
                if (videoId.startsWith("saavn:")) {
                    val saavnId = videoId.removePrefix("saavn:")
                    val streamUrl = runBlocking {
                        com.musx.player.data.jiosaavn.JioSaavnService.getStreamUrl(saavnId)?.url
                    } ?: throw IOException("Could not resolve JioSaavn audio stream for: $saavnId")
                    dataSpec.buildUpon()
                        .setUri(Uri.parse(streamUrl))
                        .setKey(videoId)
                        .build()
                } else {
                    val selectedQuality = if (preferencesRepository.dataSaver.value) {
                        com.musx.player.data.model.AudioQuality.LOW
                    } else preferencesRepository.audioQuality.value
                    val streamUrl = runBlocking { youTubeRepository.resolveAudioStream(videoId, selectedQuality) }
                        ?: throw IOException("Could not resolve audio stream for video: $videoId")
                    val mediaHeaders = com.musx.player.data.innertube.PlayerClient.forStreamUrl(streamUrl).mediaHeaders()
                    dataSpec.buildUpon()
                        .setUri(Uri.parse(streamUrl))
                        .setHttpRequestHeaders(mediaHeaders)
                        .setKey(videoId)
                        .build()
                }
            }
        }
        val mediaHttpClient = OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(15, 10, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
        val okHttpDataSourceFactory = OkHttpDataSource.Factory(mediaHttpClient)
        // RemoteDataSourceFactory sits under the resolver so `smb://` tracks reach
        // the SMB data source, and WebDAV tracks carry their Basic credentials.
        // Everything else — including the YouTube URLs the resolver rewrites —
        // falls through to Media3's OkHttp data source for HTTP/2 pooling.
        val resolvingFactory = ResolvingDataSource.Factory(
            RemoteDataSourceFactory(
                context = this,
                upstream = DefaultDataSource.Factory(this, okHttpDataSourceFactory),
                onHttpForbidden = { videoId, streamUrl ->
                    youTubeRepository.invalidateStreamCache(videoId, failedStreamUrl = streamUrl)
                    if (!AudioCache.isOffline()) {
                        AudioCache.discardByKey(videoId)
                    }
                },
            ),
            resolver,
        )
        val cacheDataSourceFactory = AudioCache.getDataSourceFactory(resolvingFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(cacheDataSourceFactory)
        val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 60_000,
                /* maxBufferMs = */ 300_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 5_000
            )
            .setBackBuffer(
                /* backBufferDurationMs = */ 120_000,
                /* retainBackBufferFromKeyframe = */ true
            )
            .build()
        equalizerProcessor = EqualizerProcessor()
        spatialAudioProcessor = SpatialAudioProcessor()
        loudnessProcessor = LoudnessProcessor()
        loudnessAudioProcessor = LoudnessAudioProcessor(loudnessProcessor)
        // Apply initial DSP state from saved preferences
        equalizerProcessor.setTuning(
            enabled = preferencesRepository.equalizerEnabled.value,
            curve = manualCurve(preferencesRepository.equalizerPreset.value.bands),
            balance = 0f
        )
        spatialAudioProcessor.enabled = preferencesRepository.spatialAudio.value
        updateLoudnessProcessorState()
        audioDeviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                applyAudioRouting()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                applyAudioRouting()
            }
        }
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper()))
        val floatBootEnabled = shouldEnableFloatOutputForActiveRoute()
        // Build a custom RenderersFactory that injects our DSP AudioProcessors into the audio pipeline
        val musxRenderersFactory = object : androidx.media3.exoplayer.DefaultRenderersFactory(this) {
            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun buildAudioSink(
                context: android.content.Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink {
                val useFloat = enableFloatOutput || floatBootEnabled
                return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                    .setAudioProcessorChain(
                        androidx.media3.exoplayer.audio.DefaultAudioSink.DefaultAudioProcessorChain(
                            equalizerProcessor,
                            spatialAudioProcessor,
                            loudnessAudioProcessor
                        )
                    )
                    .setEnableFloatOutput(useFloat)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }.apply {
            if (floatBootEnabled) {
                setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                    androidx.media3.exoplayer.mediacodec.MediaCodecSelector.DEFAULT
                        .getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
                        .filterNot { AudioOutputPolicy.isUnsafeFloatFlacDecoder(it.name) }
                }
            }
        }
        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, preferencesRepository.handleAudioFocus.value)
            .setHandleAudioBecomingNoisy(false)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setRenderersFactory(musxRenderersFactory)
            .build()
        exoPlayer.skipSilenceEnabled = preferencesRepository.skipSilence.value
        applyAudioRouting()

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(this)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            private fun currentSong(): Song? {
                val item = exoPlayer.currentMediaItem ?: return null
                val song = item.toSong()
                val playerDuration = exoPlayer.duration.takeIf { it > 0L }
                return if (song.duration <= 0L && playerDuration != null) {
                    song.copy(duration = playerDuration)
                } else {
                    song
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) registerBecomingNoisyReceiver()
                val song = currentSong()
                noteListenPlayStateChanged(isPlaying, song)
                if (isLastFmScrobbleActive()) {
                    scrobbleManager.onPlayerStateChanged(
                        isPlaying = isPlaying,
                        song = song,
                        durationMs = exoPlayer.duration.takeIf { it > 0L } ?: song?.duration,
                    )
                } else if (!isPlaying) {
                    scrobbleManager.onSongPause()
                }
                if (isPlaying && song != null) {
                    submitListenBrainzPlayingNowIfNeeded(song)
                }
                if (!isPlaying && volumeFadeInJob?.isActive != true) {
                    exoPlayer.volume = 1f
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                    reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                    reason == Player.DISCONTINUITY_REASON_SKIP
                ) {
                    volumeFadeInJob?.cancel()
                    exoPlayer.volume = 1f
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                QueueCoordinator.consumePlayedUserQueue(exoPlayer)
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && SleepTimer.afterTrack.value) {
                    exoPlayer.pause()
                    SleepTimer.cancel()
                }
                scrobbleManager.onSongStop()
                finishCurrentListenAndSubmit()
                lastPlayingNowMediaId = null

                volumeFadeInJob?.cancel()
                val fadeSec = preferencesRepository.crossfadeSeconds.value
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && fadeSec > 0) {
                    val fadeInDurationMs = (fadeSec * 450L).coerceIn(300L, 2_500L)
                    exoPlayer.volume = 0.02f
                    volumeFadeInJob = serviceScope.launch {
                        val started = SystemClock.elapsedRealtime()
                        while (isActive) {
                            val elapsed = (SystemClock.elapsedRealtime() - started).coerceAtLeast(0L)
                            val t = (elapsed.toFloat() / fadeInDurationMs.toFloat()).coerceIn(0f, 1f)
                            exoPlayer.volume = 0.02f + 0.98f * t
                            if (t >= 1f) break
                            delay(40L)
                        }
                        exoPlayer.volume = 1f
                    }
                } else {
                    exoPlayer.volume = 1f
                }

                val song = currentSong()
                if (song != null) {
                    AudioCache.notePlayed(song, null)
                    song.artworkUrl?.let { artUrl ->
                        runCatching {
                            val request = coil3.request.ImageRequest.Builder(applicationContext)
                                .data(artUrl)
                                .build()
                            coil3.SingletonImageLoader.get(applicationContext).enqueue(request)
                        }
                    }
                    startTrackingListen(song)
                    if (exoPlayer.isPlaying) {
                        submitListenBrainzPlayingNowIfNeeded(song)
                        if (isLastFmScrobbleActive()) {
                            scrobbleManager.onSongStart(
                                song = song,
                                durationMs = exoPlayer.duration.takeIf { it > 0L } ?: song.duration,
                            )
                        }
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val readyDuration = exoPlayer.duration.takeIf { it > 0L }
                    val song = currentSong()
                    if (readyDuration != null && song != null) {
                        if (activeListenSong?.id == song.id && (activeListenSong?.duration ?: 0L) <= 0L) {
                            activeListenSong = activeListenSong?.copy(duration = readyDuration)
                        }
                        if (exoPlayer.isPlaying && isLastFmScrobbleActive()) {
                            scrobbleManager.onDurationResolved(song, readyDuration)
                        }
                    }
                }
                if (playbackState == Player.STATE_ENDED && SleepTimer.afterTrack.value) {
                    exoPlayer.pause()
                    SleepTimer.cancel()
                }
                if (playbackState == Player.STATE_ENDED) {
                    scrobbleManager.onSongStop()
                    finishCurrentListenAndSubmit()
                    lastPlayingNowMediaId = null
                    volumeFadeInJob?.cancel()
                    exoPlayer.volume = 1f
                }
            }
        })

        serviceScope.launch {
            preferencesRepository.pauseOnHeadsetDisconnect.collectLatest { pauseOnAudioBecomingNoisy = it }
        }
        serviceScope.launch {
            preferencesRepository.handleAudioFocus.collectLatest { enabled ->
                exoPlayer.setAudioAttributes(audioAttributes, enabled)
            }
        }
        serviceScope.launch {
            preferencesRepository.skipSilence.collectLatest { enabled -> exoPlayer.skipSilenceEnabled = enabled }
        }
        serviceScope.launch {
            preferencesRepository.playbackSpeed.collectLatest { speed ->
                exoPlayer.setPlaybackSpeed(speed)
            }
        }
        serviceScope.launch {
            SleepTimer.deadline.collectLatest { deadline ->
                if (deadline == null) return@collectLatest
                delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                if (SleepTimer.deadline.value == deadline) {
                    exoPlayer.pause()
                    SleepTimer.cancel()
                }
            }
        }
        // DSP processor observers
        serviceScope.launch {
            preferencesRepository.equalizerEnabled.collectLatest { enabled ->
                equalizerProcessor.setTuning(
                    enabled = enabled,
                    curve = manualCurve(preferencesRepository.equalizerPreset.value.bands),
                    balance = 0f
                )
            }
        }
        serviceScope.launch {
            preferencesRepository.equalizerPreset.collectLatest { preset ->
                equalizerProcessor.setTuning(
                    enabled = preferencesRepository.equalizerEnabled.value,
                    curve = manualCurve(preset.bands),
                    balance = 0f
                )
            }
        }
        serviceScope.launch {
            preferencesRepository.spatialAudio.collectLatest { enabled ->
                spatialAudioProcessor.enabled = enabled
            }
        }
        serviceScope.launch {
            preferencesRepository.loudnessNormalization.collectLatest {
                updateLoudnessProcessorState()
            }
        }
        serviceScope.launch {
            preferencesRepository.loudnessOffOnSpeaker.collectLatest {
                updateLoudnessProcessorState()
            }
        }
        serviceScope.launch {
            AudioRouting.selectedId.collectLatest {
                applyAudioRouting()
            }
        }
        serviceScope.launch {
            authStore.lastFmSession.collectLatest {
                syncLastFmConfiguration()
            }
        }
        serviceScope.launch {
            preferencesRepository.lastFmEnabled.collectLatest { enabled ->
                syncLastFmConfiguration()
                if (!enabled) scrobbleManager.onSongStop()
            }
        }
        serviceScope.launch {
            preferencesRepository.lastFmPrimaryArtistOnly.collectLatest { primaryOnly ->
                scrobbleManager.usePrimaryArtistOnly = primaryOnly
            }
        }
        serviceScope.launch {
            preferencesRepository.incognitoMode.collectLatest { incognito ->
                if (incognito) scrobbleManager.onSongStop()
            }
        }
        serviceScope.launch {
            preferencesRepository.crossfadeSeconds.collectLatest { fadeSec ->
                if (fadeSec <= 0) {
                    volumeFadeInJob?.cancel()
                    exoPlayer.volume = 1f
                    return@collectLatest
                }
                while (isActive) {
                    if (exoPlayer.isPlaying && exoPlayer.repeatMode != Player.REPEAT_MODE_ONE) {
                        val duration = exoPlayer.duration
                        val pos = exoPlayer.currentPosition
                        val hasNext = exoPlayer.hasNextMediaItem() || exoPlayer.repeatMode == Player.REPEAT_MODE_ALL
                        val fadeOutMs = (fadeSec * 1000L).coerceAtMost((duration / 3L).coerceAtLeast(0L))
                        if (duration > 6_000L && fadeOutMs >= 500L && hasNext && pos >= 0L) {
                            val remaining = (duration - pos).coerceAtLeast(0L)
                            if (remaining in 1L..fadeOutMs && volumeFadeInJob?.isActive != true) {
                                val t = ((fadeOutMs - remaining).toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f)
                                val gain = cos(t * (PI / 2.0)).toFloat().coerceIn(0.02f, 1f)
                                exoPlayer.volume = gain
                            } else if (volumeFadeInJob?.isActive != true && exoPlayer.volume != 1f) {
                                exoPlayer.volume = 1f
                            }
                        } else if (volumeFadeInJob?.isActive != true && exoPlayer.volume != 1f) {
                            exoPlayer.volume = 1f
                        }
                    }
                    delay(80L)
                }
            }
        }
    }

    private fun applyAudioRouting() {
        val chosenId = AudioRouting.selectedId.value
        val targetDevice = AudioRouting.infoFor(audioManager, chosenId)
        if (chosenId != null && targetDevice == null) {
            AudioRouting.forget()
        }
        if (::exoPlayer.isInitialized) {
            exoPlayer.setPreferredAudioDevice(targetDevice)
        }
        updateLoudnessProcessorState()
    }

    private fun shouldEnableFloatOutputForActiveRoute(): Boolean {
        val activeInfo = AudioRouting.activeDeviceInfo(audioManager) ?: return false
        val routeKind = AudioRouting.kindOf(activeInfo.type) ?: return false
        val probe = DirectAudioProbe.probeDirectSupport(
            audioManager = audioManager,
            sampleRateHz = 48_000,
            channelCount = 2,
            activeDevice = activeInfo,
        )
        return AudioOutputPolicy.shouldUseFloatOutput(
            requestedMode = preferencesRepository.outputPcmMode.value,
            routeKind = routeKind,
            advertisesPcmFloat = probe.supportsFloat,
        )
    }

    private fun isSpeakerOutputActive(): Boolean =
        AudioRouting.outputs(audioManager).firstOrNull { it.isActive }?.kind == AudioRouting.Kind.PHONE

    private fun updateLoudnessProcessorState() {
        loudnessProcessor.enabled = preferencesRepository.loudnessNormalization.value &&
            !(preferencesRepository.loudnessOffOnSpeaker.value && isSpeakerOutputActive())
    }

    private fun isLastFmScrobbleActive(): Boolean =
        preferencesRepository.lastFmEnabled.value &&
            !preferencesRepository.incognitoMode.value &&
            LastFM.isInitialized() &&
            !LastFM.sessionKey.isNullOrBlank()

    private fun syncLastFmConfiguration() {
        val session = authStore.lastFmSession.value
        val apiKey = session?.effectiveApiKey.orEmpty()
        val secret = session?.effectiveApiSecret.orEmpty()
        val endpoint = session?.endpoint?.ifBlank { LastFM.DEFAULT_API_ENDPOINT } ?: LastFM.DEFAULT_API_ENDPOINT
        val sessionKey = session?.sessionKey?.takeIf { it.isNotBlank() }
        if (apiKey.isNotBlank() && secret.isNotBlank()) {
            LastFM.configure(
                endpoint = endpoint,
                apiKey = apiKey,
                secret = secret,
                sessionKey = sessionKey,
            )
        } else {
            LastFM.clearSession()
        }
    }

    private fun submitListenBrainzPlayingNowIfNeeded(song: Song) {
        if (!preferencesRepository.listenBrainzEnabled.value || preferencesRepository.incognitoMode.value) return
        val token = preferencesRepository.listenBrainzToken.value.trim()
        if (token.isBlank()) return
        val key = song.id.ifBlank { "${song.title}|${song.artist}" }
        if (lastPlayingNowMediaId == key) return
        lastPlayingNowMediaId = key
        val primaryOnly = preferencesRepository.lastFmPrimaryArtistOnly.value
        serviceScope.launch {
            ListenBrainzManager.submitPlayingNow(
                token = token,
                song = song,
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMsOverride = exoPlayer.duration.takeIf { it > 0L },
                primaryArtistOnly = primaryOnly,
            )
        }
    }

    private fun startTrackingListen(song: Song) {
        activeListenSong = song
        activeListenAccumulatedMs = 0L
        if (exoPlayer.isPlaying) {
            activeListenStartWallMs = System.currentTimeMillis()
            activeListenResumeElapsedMs = SystemClock.elapsedRealtime()
        } else {
            activeListenStartWallMs = 0L
            activeListenResumeElapsedMs = 0L
        }
    }

    private fun noteListenPlayStateChanged(isPlaying: Boolean, song: Song?) {
        if (isPlaying) {
            if (activeListenSong == null && song != null) {
                activeListenSong = song
                activeListenAccumulatedMs = 0L
            }
            if (activeListenStartWallMs == 0L) {
                activeListenStartWallMs = System.currentTimeMillis()
            }
            if (activeListenResumeElapsedMs == 0L) {
                activeListenResumeElapsedMs = SystemClock.elapsedRealtime()
            }
        } else if (activeListenResumeElapsedMs > 0L) {
            activeListenAccumulatedMs += (SystemClock.elapsedRealtime() - activeListenResumeElapsedMs).coerceAtLeast(0L)
            activeListenResumeElapsedMs = 0L
        }
    }

    private fun finishCurrentListenAndSubmit() {
        val finished = activeListenSong ?: return
        if (activeListenResumeElapsedMs > 0L) {
            activeListenAccumulatedMs += (SystemClock.elapsedRealtime() - activeListenResumeElapsedMs).coerceAtLeast(0L)
            activeListenResumeElapsedMs = 0L
        }
        val listenedMs = activeListenAccumulatedMs
        val startWallMs = activeListenStartWallMs
        val endWallMs = (startWallMs + listenedMs).coerceAtLeast(startWallMs)
        val minThresholdMs = if (finished.duration > 0L) {
            minOf(30_000L, finished.duration / 2L).coerceAtLeast(5_000L)
        } else {
            30_000L
        }
        activeListenSong = null
        activeListenStartWallMs = 0L
        activeListenAccumulatedMs = 0L
        activeListenResumeElapsedMs = 0L

        if (listenedMs >= minThresholdMs &&
            startWallMs > 0L &&
            preferencesRepository.listenBrainzEnabled.value &&
            !preferencesRepository.incognitoMode.value
        ) {
            val token = preferencesRepository.listenBrainzToken.value.trim()
            if (token.isNotBlank()) {
                val primaryOnly = preferencesRepository.lastFmPrimaryArtistOnly.value
                serviceScope.launch {
                    ListenBrainzManager.submitFinished(
                        token = token,
                        song = finished,
                        startMs = startWallMs,
                        endMs = endWallMs,
                        primaryArtistOnly = primaryOnly,
                    )
                }
            }
        }
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand.customAction) {
            ACTION_TOGGLE_SHUFFLE -> {
                QueueShuffle.toggle(exoPlayer, preferencesRepository)
            }
            ACTION_TOGGLE_AUTOPLAY -> {
                val current = preferencesRepository.autoplay.value
                preferencesRepository.setAutoplay(!current)
            }
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    private fun isWifiConnected(): Boolean {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerBecomingNoisyReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        becomingNoisyReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (pauseOnAudioBecomingNoisy && intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(becomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(becomingNoisyReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun unregisterBecomingNoisyReceiver() {
        if (!isReceiverRegistered) return
        becomingNoisyReceiver?.let { receiver -> runCatching { unregisterReceiver(receiver) } }
        isReceiverRegistered = false
        becomingNoisyReceiver = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (preferencesRepository.stopOnTaskRemoved.value) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            SleepTimer.cancel()
            stopSelf()
        }
    }

    override fun onDestroy() {
        scrobbleManager.destroy()
        finishCurrentListenAndSubmit()
        volumeFadeInJob?.cancel()
        audioDeviceCallback?.let { runCatching { audioManager.unregisterAudioDeviceCallback(it) } }
        audioDeviceCallback = null
        unregisterBecomingNoisyReceiver()
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
