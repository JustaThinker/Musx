package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.ArtistPage
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages an Artist's page: profile, top songs, albums, singles, featured playlists,
 * videos, and similar artists.
 */
class ArtistViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val preferencesRepository: PreferencesRepository? = null,
) : AndroidViewModel(app) {

    private val _artistState = MutableStateFlow<UiState<ArtistPage>>(UiState.Loading)
    val artistState: StateFlow<UiState<ArtistPage>> = _artistState.asStateFlow()

    private val _isSubscribed = MutableStateFlow(false)
    val isSubscribed: StateFlow<Boolean> = _isSubscribed.asStateFlow()

    fun loadArtist(
        artistId: String,
        artistName: String = "Artist",
        thumbnailUrl: String? = null,
        subtitle: String? = null,
    ) {
        val savedSub = preferencesRepository?.isArtistSubscribed(artistId) ?: _isSubscribed.value
        _isSubscribed.value = savedSub
        viewModelScope.launch {
            _artistState.value = UiState.Loading
            runCatching {
                youTubeRepository.getArtistPage(
                    artistId = artistId,
                    artistName = artistName,
                    thumbnailUrl = thumbnailUrl,
                    subtitle = subtitle,
                ).copy(isSubscribed = preferencesRepository?.isArtistSubscribed(artistId) ?: _isSubscribed.value)
            }.onSuccess {
                _artistState.value = UiState.Success(it)
            }.onFailure {
                _artistState.value = UiState.Error(it.message ?: "Failed to load artist")
            }
        }
    }

    fun toggleSubscribe() {
        val current = (_artistState.value as? UiState.Success)?.data
        val next = if (current != null && preferencesRepository != null) {
            preferencesRepository.toggleSubscribedArtist(current.id)
        } else {
            !_isSubscribed.value
        }
        _isSubscribed.value = next
        if (current != null) {
            _artistState.value = UiState.Success(current.copy(isSubscribed = next))
        }
    }
}
