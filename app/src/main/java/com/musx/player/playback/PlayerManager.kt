package com.musx.player.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musx.player.data.model.MusxPlaybackState
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val youTubeRepository: YouTubeRepository
) {

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _playbackState = MutableStateFlow(MusxPlaybackState())
    val playbackState: StateFlow<MusxPlaybackState> = _playbackState.asStateFlow()

    private var originalQueue: List<Song> = emptyList()
    private var activeQueue: List<Song> = emptyList()
    private var currentIndex: Int = -1

    private var progressTickerJob: Job? = null
    private var resolveJob: Job? = null

    init {
        initializeController()
    }

    private fun initializeController() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                setupControllerListener()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupControllerListener() {
        controller?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playbackState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startProgressTicker()
                } else {
                    stopProgressTicker()
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                val isBuffering = state == Player.STATE_BUFFERING
                _playbackState.update {
                    it.copy(
                        isBuffering = isBuffering,
                        duration = controller?.duration?.coerceAtLeast(0L) ?: it.duration
                    )
                }

                if (state == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                syncPlaybackPosition()
            }
        })
    }

    private fun startProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = scope.launch {
            while (isActive) {
                syncPlaybackPosition()
                delay(250)
            }
        }
    }

    private fun stopProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
        syncPlaybackPosition()
    }

    private fun syncPlaybackPosition() {
        val currentMs = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val totalMs = controller?.duration?.let { if (it > 0) it else _playbackState.value.currentSong?.duration ?: 0L } ?: 0L
        _playbackState.update {
            it.copy(
                currentPosition = currentMs,
                duration = totalMs
            )
        }
    }

    fun playSong(song: Song, queue: List<Song>) {
        originalQueue = queue
        val isShuffle = _playbackState.value.shuffleEnabled
        activeQueue = if (isShuffle) {
            val shuffled = queue.toMutableList()
            shuffled.remove(song)
            shuffled.shuffle()
            listOf(song) + shuffled
        } else {
            queue
        }

        currentIndex = activeQueue.indexOfFirst { it.id == song.id }
        if (currentIndex == -1) {
            activeQueue = listOf(song) + activeQueue
            currentIndex = 0
        }

        loadAndPlayCurrentSong()
    }

    fun playQueue(queue: List<Song>, startIndex: Int = 0) {
        if (queue.isEmpty()) return
        originalQueue = queue
        activeQueue = queue
        currentIndex = startIndex.coerceIn(0, queue.size - 1)
        loadAndPlayCurrentSong()
    }

    private fun loadAndPlayCurrentSong() {
        val song = activeQueue.getOrNull(currentIndex) ?: return
        val currentController = controller ?: return

        resolveJob?.cancel()

        _playbackState.update {
            it.copy(
                currentSong = song,
                currentQueueIndex = currentIndex,
                queue = activeQueue,
                duration = song.duration,
                currentPosition = 0L,
                isBuffering = true,
                isPlaying = true
            )
        }

        resolveJob = scope.launch {
            val resolvedStreamUrl = if (!song.streamUrl.isNullOrBlank()) {
                song.streamUrl
            } else if (song.localUri != null) {
                song.localUri.toString()
            } else {
                youTubeRepository.resolveAudioStream(song.videoId)
            }

            if (resolvedStreamUrl.isNullOrBlank()) {
                _playbackState.update { it.copy(isBuffering = false, isPlaying = false) }
                return@launch
            }

            val metadata = MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .setArtworkUri(song.artworkUrl?.let { Uri.parse(it) } ?: song.localUri)
                .build()

            val mediaItem = MediaItem.Builder()
                .setUri(resolvedStreamUrl)
                .setMediaId(song.id)
                .setMediaMetadata(metadata)
                .build()

            currentController.setMediaItem(mediaItem)
            currentController.prepare()
            currentController.play()

            _playbackState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = true
                )
            }
            startProgressTicker()
        }
    }

    fun playPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.playbackState == Player.STATE_IDLE && _playbackState.value.currentSong != null) {
                loadAndPlayCurrentSong()
            } else {
                ctrl.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = controller ?: return
        val clamped = positionMs.coerceIn(0L, _playbackState.value.duration)
        ctrl.seekTo(clamped)
        _playbackState.update { it.copy(currentPosition = clamped) }
    }

    fun skipNext() {
        if (activeQueue.isEmpty()) return
        val nextIdx = currentIndex + 1
        if (nextIdx < activeQueue.size) {
            currentIndex = nextIdx
            loadAndPlayCurrentSong()
        } else if (_playbackState.value.repeatMode == RepeatMode.ALL) {
            currentIndex = 0
            loadAndPlayCurrentSong()
        }
    }

    fun skipPrevious() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3000L) {
            seekTo(0L)
            return
        }
        if (activeQueue.isEmpty()) return
        val prevIdx = currentIndex - 1
        if (prevIdx >= 0) {
            currentIndex = prevIdx
            loadAndPlayCurrentSong()
        } else if (_playbackState.value.repeatMode == RepeatMode.ALL) {
            currentIndex = activeQueue.size - 1
            loadAndPlayCurrentSong()
        } else {
            seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val newShuffle = !_playbackState.value.shuffleEnabled
        val currentSong = _playbackState.value.currentSong

        if (newShuffle) {
            if (currentSong != null) {
                val shuffled = originalQueue.toMutableList()
                shuffled.remove(currentSong)
                shuffled.shuffle()
                activeQueue = listOf(currentSong) + shuffled
                currentIndex = 0
            } else {
                activeQueue = originalQueue.shuffled()
                currentIndex = 0
            }
        } else {
            activeQueue = originalQueue
            if (currentSong != null) {
                currentIndex = activeQueue.indexOfFirst { it.id == currentSong.id }.coerceAtLeast(0)
            }
        }

        _playbackState.update {
            it.copy(
                shuffleEnabled = newShuffle,
                queue = activeQueue,
                currentQueueIndex = currentIndex
            )
        }
    }

    fun cycleRepeatMode() {
        val nextMode = _playbackState.value.repeatMode.next()
        _playbackState.update { it.copy(repeatMode = nextMode) }
    }

    private fun handleTrackEnded() {
        when (_playbackState.value.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                controller?.play()
            }
            RepeatMode.ALL -> {
                skipNext()
            }
            RepeatMode.OFF -> {
                if (currentIndex + 1 < activeQueue.size) {
                    skipNext()
                } else {
                    _playbackState.update { it.copy(isPlaying = false, currentPosition = 0L) }
                }
            }
        }
    }

    fun release() {
        stopProgressTicker()
        resolveJob?.cancel()
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
    }
}
