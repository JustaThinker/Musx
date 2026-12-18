package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.playback.AudioCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Manages locally cached streamed audio tracks and cache storage.
 */
class CachePlaylistViewModel(
    app: Application,
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app),
) : AndroidViewModel(app) {

    private val _cachedSongs = MutableStateFlow<List<Song>>(emptyList())
    val cachedSongs: StateFlow<List<Song>> = _cachedSongs.asStateFlow()

    val cacheSizeBytes: StateFlow<Long> = AudioCache.currentCacheBytes

    init {
        viewModelScope.launch {
            combine(
                preferencesRepository.listenHistory,
                AudioCache.contentsChanged,
            ) { history, _ ->
                history.filter { it.videoId.isNotBlank() && AudioCache.isCached(it.videoId) }
            }.collect { _cachedSongs.value = it }
        }
    }

    fun clearCache() {
        AudioCache.clear {
            _cachedSongs.value = emptyList()
        }
    }
}
