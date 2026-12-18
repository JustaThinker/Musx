package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages newest release albums, singles, and tracks.
 */
class NewReleaseViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : AndroidViewModel(app) {

    private val _releases = MutableStateFlow<UiState<List<Song>>>(UiState.Loading)
    val releases: StateFlow<UiState<List<Song>>> = _releases.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadNewReleases()
    }

    fun loadNewReleases() {
        viewModelScope.launch {
            if (_releases.value !is UiState.Success) {
                _releases.value = UiState.Loading
            }
            _isRefreshing.value = true
            runCatching {
                youTubeRepository.getNewReleases()
            }.onSuccess { songs ->
                _releases.value = if (songs.isNotEmpty()) {
                    UiState.Success(songs)
                } else {
                    UiState.Error("No new releases available")
                }
            }.onFailure {
                _releases.value = UiState.Error(it.message ?: "Failed to load new releases")
            }
            _isRefreshing.value = false
        }
    }
}
