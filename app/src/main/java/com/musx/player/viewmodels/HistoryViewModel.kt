package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages playback history feed, remote account sync, and history clear/remove actions.
 */
class HistoryViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app)
) : AndroidViewModel(app) {

    private val _historySongs = MutableStateFlow<UiState<List<Song>>>(UiState.Loading)
    val historySongs: StateFlow<UiState<List<Song>>> = _historySongs.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _historySongs.value = UiState.Loading
            val local = preferencesRepository.listenHistory.value
            val dbSongs = runCatching {
                com.musx.player.data.local.LibraryRepository(
                    com.musx.player.data.local.MusxDatabase.get(getApplication())
                ).recent(200)
            }.getOrDefault(emptyList())
            val knownDurations = buildMap<String, Long> {
                dbSongs.forEach { if (it.duration > 0L) { put(it.id, it.duration); if (it.videoId.isNotBlank()) put(it.videoId, it.duration) } }
                local.forEach { if (it.duration > 0L) { put(it.id, it.duration); if (it.videoId.isNotBlank()) put(it.videoId, it.duration) } }
            }
            val enrich: (List<Song>) -> List<Song> = { list ->
                list.map { song ->
                    if (song.duration > 0L) song else {
                        val resolved = knownDurations[song.id] ?: knownDurations[song.videoId] ?: 0L
                        if (resolved > 0L) song.copy(duration = resolved) else song
                    }
                }
            }
            val remoteResult = youTubeRepository.getHistory()
            remoteResult.onSuccess { remoteList ->
                if (remoteList.isNotEmpty()) {
                    _historySongs.value = UiState.Success(enrich(remoteList))
                } else {
                    _historySongs.value = UiState.Success(enrich(local))
                }
            }.onFailure {
                _historySongs.value = UiState.Success(enrich(local))
            }
        }
    }

    fun removeSong(songId: String) {
        preferencesRepository.removeHistorySong(songId)
        val current = (_historySongs.value as? UiState.Success)?.data
        if (current != null) {
            _historySongs.value = UiState.Success(current.filterNot { it.id == songId || it.videoId == songId })
        }
    }

    fun clearHistory() {
        preferencesRepository.clearHistory()
        viewModelScope.launch {
            com.musx.player.data.local.LibraryRepository(
                com.musx.player.data.local.MusxDatabase.get(getApplication())
            ).clearHistory()
        }
        _historySongs.value = UiState.Success(emptyList())
    }
}
