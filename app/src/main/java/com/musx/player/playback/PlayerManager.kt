package com.musx.player.playback

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.model.MusxPlaybackState
import com.musx.player.data.model.PlaybackSourceType
import com.musx.player.data.model.QueueTier
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Headless orchestrator and UI facade over the service-owned Media3 playlist. */
class PlayerManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(preferencesRepository),
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(context)),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val snapshotStore = PlaybackSnapshotStore(context.applicationContext)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val _playbackState = MutableStateFlow(
        MusxPlaybackState(
            shuffleEnabled = preferencesRepository.shuffleEnabled.value,
            repeatMode = preferencesRepository.repeatMode.value,
            playbackSpeed = preferencesRepository.playbackSpeed.value,
            autoplayEnabled = preferencesRepository.autoplay.value,
        )
    )
    val playbackState: StateFlow<MusxPlaybackState> = _playbackState.asStateFlow()

    private var originalQueue: List<Song> = emptyList()
    private var activeQueue: List<Song> = emptyList()
    private var currentIndex: Int = -1
    private var progressTickerJob: Job? = null
    private var resolveJob: Job? = null
    private var lastSnapshotPositionMs = -SNAPSHOT_INTERVAL_MS
    private var pendingPlayAction: (() -> Unit)? = null
    private var isAutoplayLoading = false
    private var lastAutoplaySeedId: String? = null
    private var lastRecordedSongId: String? = null
    private var lastPrefetchedVideoId: String? = null
    private var currentSongPlayStartMs: Long = 0L
    private var currentHistoryRowId: Long? = null
    private var accumulatedPlayMs: Long = 0L
    private var playingSegmentStartMs: Long = 0L
    private var lastFlushedHistoryMs: Long = 0L
    private var lastTrackedSong: Song? = null
    private var activeRemotePlayback: YouTubeRepository.ActivePlaybackTracking? = null
    private var remoteAtrSent: Boolean = false
    private var remoteTrackingJob: Job? = null
    /** How many times each track has been retried, so a broken stream stops. */
    private val recoveries = mutableMapOf<String, Int>()
    /** The track the current retry belongs to, so the retry's own transition does not reset it. */
    private var retryingMediaId: String? = null
    private var retryJob: Job? = null

    init {
        initializeController()
    }

    private fun initializeController() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }
                .onSuccess { connected ->
                    controller = connected
                    setupControllerListener(connected)
                    applyPreferences(connected)
                    if (pendingPlayAction != null) {
                        val action = pendingPlayAction
                        pendingPlayAction = null
                        action?.invoke()
                    } else if (connected.mediaItemCount > 0) {
                        readQueueFromController(connected)
                        syncPlaybackState(connected)
                    } else {
                        restoreLastQueue(connected)
                    }
                }
                .onFailure { error -> _playbackState.update { it.copy(errorMessage = error.message ?: "Playback service unavailable") } }
        }, MoreExecutors.directExecutor())
    }

    private fun setupControllerListener(player: MediaController) {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playbackState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    if (playingSegmentStartMs == 0L) playingSegmentStartMs = System.currentTimeMillis()
                    startProgressTicker()
                } else {
                    flushListeningProgress(isPausingOrEnding = true)
                    stopProgressTicker()
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                _playbackState.update {
                    it.copy(
                        isBuffering = state == Player.STATE_BUFFERING,
                        duration = player.duration.takeIf { duration -> duration > 0L } ?: it.duration,
                        errorMessage = if (state == Player.STATE_READY) null else it.errorMessage,
                    )
                }
                syncPlaybackState(player)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // A retry is a seek on the same item, not the queue moving on, so
                // it must not refill its own attempt budget.
                if (mediaItem?.mediaId != retryingMediaId) {
                    retryJob?.cancel()
                    recoveries.clear()
                }
                retryingMediaId = null
                QueueCoordinator.consumePlayedUserQueue(player)
                readQueueFromController(player)
                syncPlaybackState(player)
                persistSnapshot(force = true)
                checkAutoplayRefill()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                readQueueFromController(player)
                syncPlaybackState(player)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                syncPlaybackState(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                // A failed stream is not a failed track. Invalidate the cached stream URL
                // (so fallback clients rotate), drop potentially partial/hybrid cache spans
                // when appropriate, and retry playback at the interrupted position.
                val index = player.currentMediaItemIndex
                val mediaId = player.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }
                val key = mediaId ?: "index:$index"
                val attempts = (recoveries[key] ?: 0) + 1
                recoveries[key] = attempts

                val httpStatus = extractHttpStatusCode(error)
                val isCorruptionOrRange = isCorruptionOrRangeError(error, httpStatus)
                val maxAttempts = if (isCorruptionOrRange) MAX_CORRUPTION_RECOVERIES else MAX_RECOVERIES

                if (mediaId != null) {
                    youTubeRepository.invalidateStreamCache(mediaId)
                    if (shouldDiscardAudioCacheOnRetry(httpStatus, isCorruptionOrRange, attempts)) {
                        discardTrackCache(mediaId)
                    }
                }

                if (attempts <= maxAttempts && isRetryable(error, httpStatus)) {
                    retryingMediaId = key
                    val wasPlaying = player.playWhenReady
                    val position = if (httpStatus == 416 ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
                    ) {
                        0L
                    } else {
                        player.currentPosition.coerceAtLeast(0L)
                    }
                    val delayMs = (RECOVERY_DELAY_MS * attempts).coerceAtMost(MAX_RECOVERY_DELAY_MS)
                    Log.w(
                        TAG,
                        "playback failed (${error.errorCodeName}, http=$httpStatus), retry $attempts of $maxAttempts in ${delayMs}ms",
                    )
                    _playbackState.update { it.copy(isBuffering = true, errorMessage = null) }
                    retryJob?.cancel()
                    retryJob = scope.launch {
                        delay(delayMs)
                        val live = controller ?: return@launch
                        if (live.currentMediaItemIndex != index) return@launch
                        if (mediaId != null && live.currentMediaItem?.mediaId != mediaId) return@launch
                        live.seekTo(index, position)
                        live.playWhenReady = wasPlaying
                        live.prepare()
                        if (wasPlaying) live.play()
                    }
                    return
                }
                retryJob?.cancel()
                retryingMediaId = null
                Log.w(TAG, "playback failed (${error.errorCodeName}, http=$httpStatus), giving up after $attempts attempts")
                _playbackState.update {
                    it.copy(isPlaying = false, isBuffering = false, errorMessage = playbackErrorMessage(error))
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val fmt = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO }
                    ?.takeIf { it.length > 0 }
                    ?.getTrackFormat(0)
                val label = formatAudioTrackBadge(fmt)
                _playbackState.update { it.copy(audioFormatLabel = label) }
            }
        })

        scope.launch {
            preferencesRepository.playbackSpeed.collectLatest { speed ->
                player.setPlaybackSpeed(speed)
                _playbackState.update { it.copy(playbackSpeed = speed) }
            }
        }
        scope.launch {
            preferencesRepository.repeatMode.collectLatest { mode ->
                player.repeatMode = mode.toMedia3()
                _playbackState.update { it.copy(repeatMode = mode) }
            }
        }
        scope.launch {
            preferencesRepository.shuffleEnabled.collectLatest { enabled ->
                if (enabled != _playbackState.value.shuffleEnabled) applyShuffle(enabled)
            }
        }
        scope.launch {
            preferencesRepository.autoplay.collectLatest { enabled ->
                _playbackState.update { it.copy(autoplayEnabled = enabled) }
                if (enabled) checkAutoplayRefill()
            }
        }
    }

    private fun applyPreferences(player: MediaController) {
        player.setPlaybackSpeed(preferencesRepository.playbackSpeed.value)
        player.repeatMode = preferencesRepository.repeatMode.value.toMedia3()
        player.shuffleModeEnabled = false // physical list shuffle order
        val savedShuffle = preferencesRepository.shuffleEnabled.value
        QueueShuffle.setEnabled(savedShuffle)
        _playbackState.update {
            it.copy(
                playbackSpeed = preferencesRepository.playbackSpeed.value,
                repeatMode = preferencesRepository.repeatMode.value,
                shuffleEnabled = savedShuffle,
                autoplayEnabled = preferencesRepository.autoplay.value,
            )
        }
    }

    private fun restoreLastQueue(player: MediaController) {
        val snapshot = snapshotStore.load() ?: return
        originalQueue = snapshot.originalQueue
        activeQueue = snapshot.queue
        currentIndex = snapshot.index
        player.setMediaItems(activeQueue.map { it.toMediaItem() }, currentIndex, snapshot.positionMs)
        player.prepare()
        player.playWhenReady = false
        syncPlaybackState(player)
    }

    private fun readQueueFromController(player: MediaController) {
        if (player.mediaItemCount <= 0) {
            activeQueue = emptyList()
            currentIndex = -1
            return
        }
        val mapped = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toSong() }
        activeQueue = mapped
        currentIndex = player.currentMediaItemIndex.takeIf { it in mapped.indices } ?: currentIndex.coerceIn(mapped.indices)
        if (originalQueue.isEmpty()) originalQueue = mapped
    }

    private fun syncPlaybackState(player: MediaController) {
        val index = player.currentMediaItemIndex
        val rawSong = if (index in activeQueue.indices) activeQueue[index] else player.currentMediaItem?.toSong()
        val playerDuration = player.duration.takeIf { it > 0L }
        val song = if (rawSong != null && rawSong.duration <= 0L && playerDuration != null) {
            rawSong.copy(duration = playerDuration).also { updated ->
                if (index in activeQueue.indices) {
                    activeQueue = activeQueue.toMutableList().apply { set(index, updated) }
                }
                if (!preferencesRepository.incognitoMode.value) {
                    preferencesRepository.updateHistorySongDuration(updated.id, playerDuration)
                    scope.launch { libraryRepository.updateSongDuration(updated.id, playerDuration) }
                }
            }
        } else {
            rawSong
        }
        if (song != null && player.isPlaying) {
            val songKey = song.videoId.ifBlank { song.id }
            if (lastRecordedSongId != songKey) {
                val isIncognito = preferencesRepository.incognitoMode.value
                val prevRemote = activeRemotePlayback
                val prevAtrSent = remoteAtrSent
                val prevListenedMs = flushListeningProgress(isPausingOrEnding = true)
                if (!isIncognito && prevRemote != null && prevListenedMs > 0L) {
                    val sec = (prevListenedMs / 1000L).coerceAtLeast(1L)
                    scope.launch(Dispatchers.IO) {
                        youTubeRepository.reportPlaybackProgress(
                            session = prevRemote,
                            listenedSeconds = sec,
                            atrSent = prevAtrSent,
                            isFinal = true,
                        )
                    }
                }
                remoteTrackingJob?.cancel()
                activeRemotePlayback = null
                remoteAtrSent = false
                lastRecordedSongId = songKey
                lastTrackedSong = song
                currentHistoryRowId = null
                accumulatedPlayMs = 0L
                playingSegmentStartMs = System.currentTimeMillis()
                lastFlushedHistoryMs = 0L
                currentSongPlayStartMs = System.currentTimeMillis()
                if (!isIncognito) {
                    preferencesRepository.addPlayedSong(song)
                    scope.launch {
                        val rowId = libraryRepository.recordPlay(song, 0L)
                        if (lastRecordedSongId == songKey) {
                            currentHistoryRowId = rowId
                            if (accumulatedPlayMs > 0L) {
                                libraryRepository.updatePlayDuration(rowId, accumulatedPlayMs)
                            }
                        }
                    }
                    if (song.isOnline && song.videoId.isNotBlank()) {
                        val videoId = song.videoId
                        remoteTrackingJob = scope.launch(Dispatchers.IO) {
                            val session = youTubeRepository.reportPlaybackStart(videoId) ?: return@launch
                            activeRemotePlayback = session
                            val atrDelayMs = (session.atrAfterSeconds.coerceIn(3L, 20L)) * 1000L
                            delay(atrDelayMs)
                            val elapsedSec = ((System.currentTimeMillis() - currentSongPlayStartMs) / 1000L)
                                .coerceAtLeast(session.atrAfterSeconds)
                            val sent = youTubeRepository.reportPlaybackProgress(
                                session = session,
                                listenedSeconds = elapsedSec,
                                atrSent = false,
                                isFinal = false,
                            )
                            remoteAtrSent = sent
                        }
                    }
                }
            }
        }
        if (index in activeQueue.indices) currentIndex = index
        val position = player.currentPosition.coerceAtLeast(0L)

        // Gapless Pre-fetching: Pre-resolve stream URL for next track in queue when 15s remain
        val effectiveDuration = playerDuration ?: song?.duration ?: 0L
        if (effectiveDuration > 0L && effectiveDuration - position in 1L..15000L) {
            val nextSong = activeQueue.getOrNull(currentIndex + 1)
            if (nextSong != null && nextSong.isOnline && nextSong.videoId.isNotBlank()) {
                val nextVideoId = nextSong.videoId
                if (lastPrefetchedVideoId != nextVideoId) {
                    lastPrefetchedVideoId = nextVideoId
                    val selectedQuality = if (preferencesRepository.dataSaver.value) {
                        com.musx.player.data.model.AudioQuality.LOW
                    } else {
                        preferencesRepository.audioQuality.value
                    }
                    scope.launch(Dispatchers.IO) {
                        runCatching { youTubeRepository.resolveAudioStream(nextVideoId, selectedQuality) }
                    }
                }
            }
        }

        _playbackState.update {
            it.copy(
                currentSong = song,
                currentPosition = position,
                duration = playerDuration ?: song?.duration ?: 0L,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                currentQueueIndex = currentIndex,
                queue = activeQueue,
                errorMessage = if (song != null) it.errorMessage else null,
            )
        }
    }

    private fun flushListeningProgress(isPausingOrEnding: Boolean): Long {
        if (playingSegmentStartMs > 0L) {
            val now = System.currentTimeMillis()
            accumulatedPlayMs += (now - playingSegmentStartMs).coerceAtLeast(0L)
            playingSegmentStartMs = if (isPausingOrEnding) 0L else now
        }
        val rowId = currentHistoryRowId
        val totalMs = accumulatedPlayMs
        if (!preferencesRepository.incognitoMode.value &&
            rowId != null &&
            (isPausingOrEnding || totalMs - lastFlushedHistoryMs >= 5_000L) &&
            totalMs > lastFlushedHistoryMs
        ) {
            lastFlushedHistoryMs = totalMs
            scope.launch {
                libraryRepository.updatePlayDuration(rowId, totalMs)
            }
        }
        return totalMs
    }

    private fun startProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = scope.launch {
            while (isActive) {
                controller?.let {
                    syncPlaybackState(it)
                    flushListeningProgress(isPausingOrEnding = false)
                    persistSnapshot()
                }
                delay(PROGRESS_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressTicker() {
        progressTickerJob?.cancel()
        progressTickerJob = null
        controller?.let { syncPlaybackState(it); persistSnapshot(force = true) }
    }

    private fun persistSnapshot(force: Boolean = false) {
        if (activeQueue.isEmpty() || currentIndex !in activeQueue.indices) return
        val position = controller?.currentPosition?.coerceAtLeast(0L) ?: _playbackState.value.currentPosition
        if (!force && position - lastSnapshotPositionMs < SNAPSHOT_INTERVAL_MS) return
        lastSnapshotPositionMs = position
        snapshotStore.save(activeQueue, currentIndex, position, originalQueue)
    }

    // ---- Queue & Playback Actions -------------------------------------------

    fun playSong(song: Song, queue: List<Song> = listOf(song), source: QueueSource? = null) {
        if (!preferencesRepository.incognitoMode.value) {
            preferencesRepository.addPlayedSong(song)
        }
        val playbackSrc = source ?: QueueSource(
            title = song.album.ifBlank { song.artist },
            type = if (queue.size > 1) PlaybackSourceType.ALBUM else PlaybackSourceType.HOME,
        )

        if (queue.size > 1) {
            val rawIndex = queue.indexOfFirst { it.id == song.id || it.videoId == song.videoId }
            val effectiveQueue = if (rawIndex >= 0) queue else listOf(song) + queue
            val selected = if (rawIndex >= 0) rawIndex else 0
            val contextResult = QueueCoordinator.buildContextQueue(
                currentTimeline = activeQueue,
                currentIndex = currentIndex,
                newContextSongs = effectiveQueue,
                selectedIndex = selected,
                contextSource = playbackSrc,
            )
            originalQueue = contextResult.timeline
            val startIndex = contextResult.startIndex
            if (preferencesRepository.shuffleEnabled.value) {
                activeQueue = QueueTimeline.shuffledStartingOrder(originalQueue, startIndex)
                currentIndex = 0
            } else {
                activeQueue = originalQueue
                currentIndex = startIndex
            }
        } else {
            val oneOffTimeline = QueueCoordinator.buildOneOffQueue(
                currentTimeline = activeQueue,
                currentIndex = currentIndex,
                tappedSong = song,
                source = playbackSrc,
            )
            originalQueue = oneOffTimeline
            activeQueue = oneOffTimeline
            currentIndex = 0
        }

        installQueue(playWhenReady = true, startPositionMs = 0L)
        checkAutoplayRefill()
    }

    fun playQueue(queue: List<Song>, startIndex: Int = 0, source: QueueSource? = null) {
        if (queue.isEmpty()) return
        val selected = startIndex.coerceIn(queue.indices)
        playSong(queue[selected], queue, source)
    }

    fun addToQueue(song: Song) {
        val player = controller
        if (player == null || player.mediaItemCount == 0) {
            playSong(song, listOf(song))
            return
        }
        val cur = player.currentMediaItemIndex
        val at = QueueCoordinator.findUserQueueInsertionIndex(activeQueue, cur, isNext = false)
        val currentSong = if (cur in activeQueue.indices) activeQueue[cur] else null
        val queued = song.copy(
            radioName = currentSong?.radioName,
            playbackSource = currentSong?.playbackSource ?: "Queue",
            playbackSourceType = currentSong?.playbackSourceType ?: PlaybackSourceType.QUEUE,
            playbackSourceId = currentSong?.playbackSourceId,
        ).asQueueEntry(QueueTier.USER_QUEUE)

        player.addMediaItem(at, queued.toMediaItem())
        readQueueFromController(player)
        syncPlaybackState(player)
    }

    fun playNext(song: Song) {
        val player = controller
        if (player == null || player.mediaItemCount == 0) {
            playSong(song, listOf(song))
            return
        }
        val cur = player.currentMediaItemIndex
        val at = QueueCoordinator.findUserQueueInsertionIndex(activeQueue, cur, isNext = true)
        val currentSong = if (cur in activeQueue.indices) activeQueue[cur] else null
        val queued = song.copy(
            radioName = currentSong?.radioName,
            playbackSource = currentSong?.playbackSource ?: "Queue",
            playbackSourceType = currentSong?.playbackSourceType ?: PlaybackSourceType.QUEUE,
            playbackSourceId = currentSong?.playbackSourceId,
        ).asQueueEntry(QueueTier.USER_QUEUE)

        player.addMediaItem(at, queued.toMediaItem())
        readQueueFromController(player)
        syncPlaybackState(player)
    }

    fun removeFromQueue(index: Int) {
        val player = controller ?: return
        if (index !in 0 until player.mediaItemCount) return
        if (index == player.currentMediaItemIndex && player.mediaItemCount == 1) {
            stop()
            return
        }
        player.removeMediaItem(index)
        readQueueFromController(player)
        syncPlaybackState(player)
        checkAutoplayRefill()
    }

    fun moveInQueue(from: Int, to: Int) {
        val player = controller ?: return
        val count = player.mediaItemCount
        if (from !in 0 until count || to !in 0 until count || from == to) return
        player.moveMediaItem(from, to)
        readQueueFromController(player)
        syncPlaybackState(player)
    }

    fun clearUserQueue() {
        val player = controller ?: return
        QueueCoordinator.clearUserQueue(player)
        readQueueFromController(player)
        syncPlaybackState(player)
        checkAutoplayRefill()
    }

    fun jumpToQueueItem(index: Int) {
        val player = controller ?: return
        if (index !in 0 until player.mediaItemCount) return
        retryJob?.cancel()
        retryingMediaId = null
        recoveries.clear()
        QueueCoordinator.jumpToQueueItem(
            player = player,
            targetIndex = index,
            cachedTimeline = activeQueue,
            positionMs = 0L,
            play = true,
        )
        readQueueFromController(player)
        syncPlaybackState(player)
    }

    fun toggleAutoplay() {
        val next = !_playbackState.value.autoplayEnabled
        preferencesRepository.setAutoplay(next)
        _playbackState.update { it.copy(autoplayEnabled = next) }
        if (next) checkAutoplayRefill()
    }

    private fun checkAutoplayRefill() {
        val player = controller ?: return
        if (!_playbackState.value.autoplayEnabled) return
        if (_playbackState.value.repeatMode == RepeatMode.ONE || _playbackState.value.repeatMode == RepeatMode.ALL) return
        val count = player.mediaItemCount
        val cur = player.currentMediaItemIndex
        if (count == 0 || cur < 0) return
        val remainingAhead = count - (cur + 1)
        if (remainingAhead >= 3) return
        if (isAutoplayLoading) return

        val seedSong = activeQueue.lastOrNull { it.queueTier != QueueTier.AUTOPLAY }
            ?: if (cur in activeQueue.indices) activeQueue[cur] else null
            ?: return
        if (seedSong.videoId == lastAutoplaySeedId && remainingAhead > 0) return

        isAutoplayLoading = true
        lastAutoplaySeedId = seedSong.videoId
        scope.launch(Dispatchers.IO) {
            try {
                val response = youTubeRepository.radio(seedSong.videoId).getOrNull().orEmpty()
                if (response.isNotEmpty()) {
                    val candidateSongs = response.map { it.copy(playbackSource = "Radio • ${seedSong.title}") }
                    val newTracks = QueueBuilder.extend(
                        existing = activeQueue,
                        candidates = candidateSongs,
                        limit = 10,
                        preferVideos = seedSong.isVideo,
                    ).map { it.asQueueEntry(QueueTier.AUTOPLAY) }

                    if (newTracks.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            val currentCtrl = controller ?: return@withContext
                            val startAddIndex = currentCtrl.mediaItemCount
                            val mediaItems = newTracks.map { it.toMediaItem() }
                            currentCtrl.addMediaItems(startAddIndex, mediaItems)
                            readQueueFromController(currentCtrl)
                            syncPlaybackState(currentCtrl)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("Musx:PlayerManager", "Autoplay refill failed: ${e.message}")
            } finally {
                isAutoplayLoading = false
            }
        }
    }

    private fun installQueue(playWhenReady: Boolean, startPositionMs: Long) {
        val player = controller
        if (player == null) {
            pendingPlayAction = { installQueue(playWhenReady, startPositionMs) }
            return
        }
        if (activeQueue.isEmpty() || currentIndex !in activeQueue.indices) return
        resolveJob?.cancel()
        retryJob?.cancel()
        recoveries.clear()
        retryingMediaId = null
        activeQueue[currentIndex].videoId.takeIf { it.isNotBlank() }?.let {
            youTubeRepository.clearStreamFailures(it)
        }
        snapshotStore.save(activeQueue, currentIndex, startPositionMs, originalQueue)
        _playbackState.update {
            it.copy(
                currentSong = activeQueue[currentIndex],
                currentQueueIndex = currentIndex,
                queue = activeQueue,
                duration = activeQueue[currentIndex].duration,
                currentPosition = startPositionMs,
                isBuffering = true,
                isPlaying = playWhenReady,
                errorMessage = null,
            )
        }
        player.setMediaItems(activeQueue.map { it.toMediaItem() }, currentIndex, startPositionMs.coerceAtLeast(0L))
        player.prepare()
        player.playWhenReady = playWhenReady
        if (playWhenReady) player.play()
    }

    fun playPause() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else {
            if (player.mediaItemCount == 0) {
                restoreLastQueue(player)
                player.playWhenReady = true
                player.play()
            } else {
                // After a failure the player waits in STATE_IDLE, where play()
                // does nothing at all. The listener asked for this track again,
                // so it gets a fresh budget.
                if (player.playbackState == Player.STATE_IDLE) {
                    retryJob?.cancel()
                    recoveries.clear()
                    retryingMediaId = null
                    player.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }?.let { mediaId ->
                        youTubeRepository.clearStreamFailures(mediaId)
                        youTubeRepository.invalidateStreamCache(mediaId, excludeFailedClient = false)
                    }
                    _playbackState.update { it.copy(errorMessage = null, isBuffering = true) }
                    player.prepare()
                }
                player.play()
            }
        }
    }

    private fun extractHttpStatusCode(error: Throwable?): Int? {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) {
                return cause.responseCode
            }
            cause = cause.cause
        }
        return null
    }

    private fun isCorruptionOrRangeError(error: PlaybackException, httpStatus: Int?): Boolean =
        httpStatus == 416 ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE

    private fun shouldDiscardAudioCacheOnRetry(
        httpStatus: Int?,
        isCorruptionOrRange: Boolean,
        attempts: Int,
    ): Boolean = httpStatus == 403 || httpStatus == 410 || isCorruptionOrRange || attempts >= 2

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun discardTrackCache(videoId: String) {
        if (!AudioCache.isOffline()) {
            AudioCache.discardByKey(videoId)
        }
    }

    /** Whether another attempt could resolve a working stream or recover from a transient drop. */
    private fun isRetryable(error: PlaybackException, httpStatus: Int?): Boolean {
        if (httpStatus == 404 || httpStatus == 403 || httpStatus == 410 || httpStatus == 416) {
            return httpStatus != 404
        }
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> false
            else -> true
        }
    }

    /** A short line for the player: what went wrong, in words a listener can use. */
    private fun playbackErrorMessage(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> "No connection. Check your network, then press play."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "YouTube did not send this track. Press play to try again."
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "This track is not available."
        else -> "This track could not be played (${error.errorCodeName})"
    }

    fun stop() {
        val player = controller ?: return
        resolveJob?.cancel()
        retryJob?.cancel()
        retryingMediaId = null
        recoveries.clear()
        val prevRemote = activeRemotePlayback
        val prevAtrSent = remoteAtrSent
        val totalListenedMs = flushListeningProgress(isPausingOrEnding = true)
        remoteTrackingJob?.cancel()
        activeRemotePlayback = null
        remoteAtrSent = false
        currentHistoryRowId = null
        accumulatedPlayMs = 0L
        playingSegmentStartMs = 0L
        lastFlushedHistoryMs = 0L
        if (prevRemote != null && !preferencesRepository.incognitoMode.value && totalListenedMs > 0L) {
            val sec = (totalListenedMs / 1000L).coerceAtLeast(1L)
            scope.launch(Dispatchers.IO) {
                youTubeRepository.reportPlaybackProgress(prevRemote, sec, prevAtrSent, isFinal = true)
            }
        }
        player.stop()
        player.clearMediaItems()
        activeQueue = emptyList()
        originalQueue = emptyList()
        currentIndex = -1
        snapshotStore.clear()
        SleepTimer.cancel()
        _playbackState.value = MusxPlaybackState(
            shuffleEnabled = preferencesRepository.shuffleEnabled.value,
            repeatMode = preferencesRepository.repeatMode.value,
            playbackSpeed = preferencesRepository.playbackSpeed.value,
            autoplayEnabled = preferencesRepository.autoplay.value,
        )
    }

    fun seekTo(positionMs: Long) {
        val player = controller ?: return
        val duration = _playbackState.value.duration
        val clamped = if (duration > 0) positionMs.coerceIn(0L, duration) else positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _playbackState.update { it.copy(currentPosition = clamped) }
        persistSnapshot(force = true)
    }

    fun skipNext() {
        val player = controller ?: return
        val next = PlaybackQueuePolicy.nextIndex(
            player.currentMediaItemIndex,
            player.mediaItemCount,
            player.repeatMode == Player.REPEAT_MODE_ALL,
        ) ?: return
        retryJob?.cancel()
        retryingMediaId = null
        player.seekTo(next, 0L)
    }

    fun skipPrevious() {
        val player = controller ?: return
        val previous = PlaybackQueuePolicy.previousIndex(
            player.currentMediaItemIndex,
            player.mediaItemCount,
            player.currentPosition,
            player.repeatMode == Player.REPEAT_MODE_ALL,
        ) ?: return
        retryJob?.cancel()
        retryingMediaId = null
        player.seekTo(previous, 0L)
    }

    fun toggleShuffle() {
        val enabled = !preferencesRepository.shuffleEnabled.value
        preferencesRepository.setShuffleEnabled(enabled)
        applyShuffle(enabled)
    }

    private fun applyShuffle(enabled: Boolean) {
        _playbackState.update { it.copy(shuffleEnabled = enabled) }
        val player = controller
        if (player == null || activeQueue.isEmpty()) {
            QueueShuffle.setEnabled(enabled)
            return
        }
        QueueShuffle.setShuffle(player, enabled, preferencesRepository)
        readQueueFromController(player)
        syncPlaybackState(player)
        _playbackState.update { it.copy(shuffleEnabled = enabled) }
    }

    fun cycleRepeatMode() {
        preferencesRepository.setRepeatMode(preferencesRepository.repeatMode.value.next())
    }

    fun setPlaybackSpeed(speed: Float) = preferencesRepository.setPlaybackSpeed(speed)

    fun release() {
        stopProgressTicker()
        resolveJob?.cancel()
        retryJob?.cancel()
        persistSnapshot(force = true)
        controllerFuture?.let(MediaController::releaseFuture)
        controller = null
        scope.cancel()
    }

    private fun RepeatMode.toMedia3(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    @OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun formatAudioTrackBadge(format: Format?): String {
        if (format == null) return ""
        val mime = format.sampleMimeType.orEmpty().lowercase()
        val codec = when {
            mime.contains("alac") -> "ALAC"
            mime.contains("flac") -> "FLAC"
            mime.contains("opus") -> "OPUS"
            mime.contains("mp4a") || mime.contains("aac") -> "AAC"
            mime.contains("mpeg") || mime.contains("mp3") -> "MP3"
            mime.contains("vorbis") -> "VORBIS"
            mime.isNotBlank() -> mime.substringAfter("audio/").uppercase()
            else -> ""
        }
        val bitrate = format.bitrate.takeIf { it > 0 } ?: format.averageBitrate.takeIf { it > 0 } ?: 0
        val bitrateStr = when {
            bitrate > 0 -> "${bitrate / 1000} kbps"
            (codec == "FLAC" || codec == "ALAC") && format.sampleRate > 0 ->
                "%.1f kHz".format(java.util.Locale.ROOT, format.sampleRate / 1000f).replace(".0 kHz", " kHz")
            else -> ""
        }
        return listOf(codec, bitrateStr).filter { it.isNotEmpty() }.joinToString(" • ")
    }

    private companion object {
        const val TAG = "PlayerManager"
        const val PROGRESS_INTERVAL_MS = 250L
        const val SNAPSHOT_INTERVAL_MS = 5_000L

        /** How many times one track is retried before the failure is reported. */
        const val MAX_RECOVERIES = 5
        const val MAX_CORRUPTION_RECOVERIES = 2

        /** Pause before a retry: long enough for the released source to let go. */
        const val RECOVERY_DELAY_MS = 700L
        const val MAX_RECOVERY_DELAY_MS = 2_500L
    }
}
