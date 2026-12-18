package com.musx.player.data.scrobbling

import android.util.Log
import com.musx.player.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToLong

class ScrobbleManager(
    private val scope: CoroutineScope,
    var minSongDuration: Int = LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
    var scrobbleDelayPercent: Float = LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
    var scrobbleDelaySeconds: Int = LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
) {
    private var scrobbleJob: Job? = null
    private var scrobbleRemainingMillis: Long = 0L
    private var scrobbleTimerStartedMonoMs: Long = 0L
    private var songStartedAtEpochSec: Long = 0L
    private var songStarted = false
    private var activeSong: Song? = null
    private var activeDurationSeconds: Int = 0
    private var hasScrobbledCurrent = false
    var useNowPlaying = true
    var usePrimaryArtistOnly = false

    fun destroy() {
        onSongStop()
    }

    fun onSongStart(
        song: Song?,
        durationMs: Long? = null,
    ) {
        if (song == null) return
        stopScrobbleTimer()
        activeSong = song
        activeDurationSeconds = resolveDurationSeconds(song, durationMs)
        hasScrobbledCurrent = false
        songStartedAtEpochSec = System.currentTimeMillis() / 1000L
        songStarted = true
        if (activeDurationSeconds > 0) {
            startScrobbleTimer(song, activeDurationSeconds)
        }
        if (useNowPlaying && canScrobble()) {
            updateNowPlaying(song, activeDurationSeconds.takeIf { it > 0 })
        }
    }

    fun onDurationResolved(
        song: Song?,
        durationMs: Long,
    ) {
        if (!songStarted || hasScrobbledCurrent || scrobbleJob != null || song == null) return
        if (activeSong?.id != song.id) return
        val resolved = resolveDurationSeconds(song, durationMs)
        if (resolved <= 0) return
        activeDurationSeconds = resolved
        startScrobbleTimer(song, resolved)
    }

    fun onSongResume(song: Song) {
        if (!songStarted) {
            onSongStart(song, song.duration)
            return
        }
        resumeScrobbleTimer(song)
    }

    fun onSongPause() {
        pauseScrobbleTimer()
    }

    fun onSongStop() {
        stopScrobbleTimer()
        songStarted = false
        activeSong = null
        activeDurationSeconds = 0
        songStartedAtEpochSec = 0L
        hasScrobbledCurrent = false
    }

    private fun resolveDurationSeconds(song: Song, durationMs: Long?): Int {
        val ms = durationMs?.takeIf { it > 0L } ?: song.duration.takeIf { it > 0L } ?: return 0
        return (ms / 1000L).toInt().coerceAtLeast(0)
    }

    private fun canScrobble(): Boolean =
        LastFM.isInitialized() && !LastFM.sessionKey.isNullOrBlank()

    private fun startScrobbleTimer(
        song: Song,
        durationSeconds: Int,
    ) {
        scrobbleJob?.cancel()
        if (durationSeconds <= minSongDuration) return

        val thresholdMs = (durationSeconds * 1000L * scrobbleDelayPercent).roundToLong()
        scrobbleRemainingMillis = min(thresholdMs, scrobbleDelaySeconds * 1000L)

        if (scrobbleRemainingMillis <= 0L) {
            scrobbleSong(song, durationSeconds)
            return
        }
        scrobbleTimerStartedMonoMs = monotonicMs()
        scrobbleJob =
            scope.launch {
                delay(scrobbleRemainingMillis)
                scrobbleSong(song, durationSeconds)
                scrobbleJob = null
            }
    }

    private fun pauseScrobbleTimer() {
        scrobbleJob?.cancel()
        scrobbleJob = null
        if (scrobbleTimerStartedMonoMs != 0L) {
            val elapsed = (monotonicMs() - scrobbleTimerStartedMonoMs).coerceAtLeast(0L)
            scrobbleRemainingMillis = (scrobbleRemainingMillis - elapsed).coerceAtLeast(0L)
            scrobbleTimerStartedMonoMs = 0L
        }
    }

    private fun resumeScrobbleTimer(song: Song) {
        if (hasScrobbledCurrent) return
        if (scrobbleRemainingMillis <= 0L) {
            val durationSeconds = activeDurationSeconds.takeIf { it > 0 } ?: resolveDurationSeconds(song, null)
            if (durationSeconds > minSongDuration && activeSong?.id == song.id && scrobbleTimerStartedMonoMs == 0L) {
                scrobbleSong(song, durationSeconds)
            }
            return
        }
        scrobbleJob?.cancel()
        scrobbleTimerStartedMonoMs = monotonicMs()
        scrobbleJob =
            scope.launch {
                delay(scrobbleRemainingMillis)
                val durationSeconds = activeDurationSeconds.takeIf { it > 0 } ?: resolveDurationSeconds(song, null)
                scrobbleSong(song, durationSeconds)
                scrobbleJob = null
            }
    }

    private fun stopScrobbleTimer() {
        scrobbleJob?.cancel()
        scrobbleJob = null
        scrobbleRemainingMillis = 0L
        scrobbleTimerStartedMonoMs = 0L
    }

    private fun scrobbleSong(song: Song, durationSeconds: Int) {
        if (hasScrobbledCurrent || !canScrobble()) return
        hasScrobbledCurrent = true
        scrobbleRemainingMillis = 0L
        scrobbleTimerStartedMonoMs = 0L
        val scrobbleArtist = song.artist.forScrobble()
        val timestamp = songStartedAtEpochSec.takeIf { it > 0L } ?: (System.currentTimeMillis() / 1000L)
        scope.launch {
            LastFM
                .scrobble(
                    artist = scrobbleArtist,
                    track = song.title,
                    duration = durationSeconds.takeIf { it > 0 },
                    timestamp = timestamp,
                    album = song.album.takeIf { it.isNotBlank() },
                ).onSuccess {
                    Log.d(TAG, "Scrobbled: ${song.title} by ${song.artist}")
                }.onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    Log.e(TAG, "Failed to scrobble: ${song.title}", throwable)
                }
        }
    }

    private fun updateNowPlaying(song: Song, durationSeconds: Int?) {
        val scrobbleArtist = song.artist.forScrobble()
        scope.launch {
            LastFM
                .updateNowPlaying(
                    artist = scrobbleArtist,
                    track = song.title,
                    album = song.album.takeIf { it.isNotBlank() },
                    duration = durationSeconds,
                ).onSuccess {
                    Log.d(TAG, "Updated now playing: ${song.title}")
                }.onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    Log.e(TAG, "Failed to update now playing: ${song.title}", throwable)
                }
        }
    }

    fun onPlayerStateChanged(
        isPlaying: Boolean,
        song: Song?,
        durationMs: Long? = null,
    ) {
        if (song == null) return
        if (isPlaying) {
            if (!songStarted || activeSong?.id != song.id) {
                onSongStart(song, durationMs)
            } else {
                onSongResume(song)
            }
        } else {
            onSongPause()
        }
    }

    private fun monotonicMs(): Long = System.nanoTime() / 1_000_000L

    private fun String.forScrobble(): String = if (usePrimaryArtistOnly) primaryArtist() else this

    companion object {
        private const val TAG = "Musx:Scrobble"
    }
}
