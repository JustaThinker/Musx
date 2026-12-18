package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.lyrics.LyricLine
import com.musx.player.data.lyrics.LyricsRepository
import com.musx.player.data.lyrics.LyricsSource
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.ui.ProviderState
import com.musx.player.ui.ProviderStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Fetches the current track's lyrics from every enabled source (see
 * [LyricsRepository]) and holds the timing offset and the per-provider status
 * the player's lyrics panel shows.
 */
class LyricsMenuViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app)
) : AndroidViewModel(app) {

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    /** Which source answered, for the label under the lyrics. */
    private val _source = MutableStateFlow<LyricsSource?>(null)
    val source: StateFlow<LyricsSource?> = _source.asStateFlow()

    private val _timingOffsetMs = MutableStateFlow(preferencesRepository.lyricsOffsetMs.value.toLong())
    val timingOffsetMs: StateFlow<Long> = _timingOffsetMs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _providers = MutableStateFlow<List<ProviderState>>(emptyList())
    val providers: StateFlow<List<ProviderState>> = _providers.asStateFlow()

    private var loadedKey: String? = null

    /**
     * Lyrics for [song], fetched once per track. [force] re-runs the lookup, which
     * is what "try again" needs after every source missed.
     */
    fun loadLyrics(song: Song, force: Boolean = false) {
        val key = "${song.videoId}|${song.title}|${song.artist}"
        if (!force && key == loadedKey && (_lyrics.value.isNotEmpty() || _isLoading.value)) return
        loadedKey = key

        viewModelScope.launch {
            _isLoading.value = true
            _lyrics.value = emptyList()
            _source.value = null

            val order = LyricsSource.ordered(emptyList())
            _providers.value = order.map { ProviderState(it) }

            val result = runCatching {
                LyricsRepository.lyrics(
                    videoId = song.videoId,
                    title = song.title,
                    artist = song.artist,
                    durationMs = song.duration,
                    album = song.album.takeIf { it.isNotBlank() },
                    sources = order.toSet(),
                    order = order,
                    prioritizeSyllableSync = preferencesRepository.syncedLyrics.value,
                    onSourceStarted = { source -> updateProvider(source, ProviderStatus.RUNNING) },
                    onSourceCompleted = { source, found ->
                        updateProvider(
                            source,
                            when {
                                found == null -> ProviderStatus.MISS
                                found.lines.any { it.isWordSynced } -> ProviderStatus.FOUND
                                else -> ProviderStatus.FOUND
                            },
                            wordSynced = found?.lines?.any { it.isWordSynced } == true,
                        )
                    },
                    onSourceCancelled = { source -> updateProvider(source, ProviderStatus.IDLE) },
                )
            }.getOrNull()

            if (result != null) {
                _lyrics.value = result.lines
                _source.value = result.source
            } else {
                // Last resort: YouTube Music's own lyrics tab, whole lines at best.
                val captionLines = song.videoId.takeIf { it.isNotBlank() }
                    ?.let { videoId -> runCatching { youTubeRepository.getLyrics(videoId) }.getOrNull() }
                if (!captionLines.isNullOrEmpty()) {
                    _lyrics.value = captionLines.mapIndexed { index, line ->
                        LyricLine(timeMs = index * 4000L, text = line)
                    }
                    _source.value = LyricsSource.YOUTUBE_MUSIC
                }
            }
            _isLoading.value = false
        }
    }

    private fun updateProvider(
        source: LyricsSource,
        status: ProviderStatus,
        wordSynced: Boolean = false,
    ) {
        _providers.value = _providers.value.map { state ->
            if (state.source == source) state.copy(status = status, wordSynced = wordSynced) else state
        }
    }

    fun adjustOffset(deltaMs: Long) {
        val updated = _timingOffsetMs.value + deltaMs
        _timingOffsetMs.value = updated
        preferencesRepository.setLyricsOffsetMs(updated.toInt())
    }

    fun resetOffset() {
        _timingOffsetMs.value = 0L
        preferencesRepository.setLyricsOffsetMs(0)
    }

    fun loadFromSource(song: Song, targetSource: LyricsSource) {
        viewModelScope.launch {
            _isLoading.value = true
            updateProvider(targetSource, ProviderStatus.RUNNING)
            val result = runCatching {
                if (targetSource == LyricsSource.YOUTUBE_MUSIC) {
                    val captionLines = song.videoId.takeIf { it.isNotBlank() }
                        ?.let { youTubeRepository.getLyrics(it) }
                    if (!captionLines.isNullOrEmpty()) {
                        LyricsRepository.Result(
                            lines = captionLines.mapIndexed { idx, text -> LyricLine(timeMs = idx * 4000L, text = text) },
                            source = LyricsSource.YOUTUBE_MUSIC,
                        )
                    } else null
                } else {
                    LyricsRepository.lyrics(
                        videoId = song.videoId,
                        title = song.title,
                        artist = song.artist,
                        durationMs = song.duration,
                        album = song.album.takeIf { it.isNotBlank() },
                        sources = setOf(targetSource),
                        order = listOf(targetSource),
                    )
                }
            }.getOrNull()

            if (result != null) {
                _lyrics.value = result.lines
                _source.value = result.source
                updateProvider(
                    targetSource,
                    ProviderStatus.FOUND,
                    wordSynced = result.lines.any { it.isWordSynced },
                )
            } else {
                updateProvider(targetSource, ProviderStatus.MISS)
            }
            _isLoading.value = false
        }
    }
}
