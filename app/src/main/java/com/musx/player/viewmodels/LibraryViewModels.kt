package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.model.LibraryPage
import com.musx.player.data.model.LibrarySort
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.model.UserPlaylist
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.data.spotify.SpotifyFeedRepository
import com.musx.player.data.spotify.SpotifyPlaylistInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State for the "Import from Spotify" picker in Library. */
data class SpotifyImportState(
    val isLoadingPlaylists: Boolean = false,
    val playlists: List<SpotifyPlaylistInfo> = emptyList(),
    val importingPlaylistId: String? = null,
    val error: String? = null,
    val importedPlaylistId: String? = null,
    val importedPlaylistTitle: String? = null,
    val importedCount: Int = 0,
)

/**
 * Coordinates the Library tab (BitChord style):
 * - Signed-in YouTube Music shelves (Playlists, Albums, Artists, Subscriptions, Podcasts)
 * - Local Room playlists, downloaded songs, pinned playlists, and sort order
 */
class LibraryViewModel(
    app: Application,
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app),
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app)),
) : AndroidViewModel(app) {

    val signedIn: StateFlow<Boolean> = preferencesRepository.activeAccount
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, preferencesRepository.activeAccount.value != null)

    private val _libraryState = MutableStateFlow<UiState<LibraryPage>>(UiState.Loading)
    val libraryState: StateFlow<UiState<LibraryPage>> = _libraryState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val localPlaylists: StateFlow<List<UserPlaylist>> = libraryRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val downloadedSongs: StateFlow<List<Song>> = libraryRepository.observeDownloaded()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pinnedPlaylists: StateFlow<List<String>> = preferencesRepository.pinnedPlaylists
    val librarySort: StateFlow<LibrarySort> = preferencesRepository.librarySort
    val showCacheFolder: StateFlow<Boolean> = preferencesRepository.showCacheFolder
    val spotifyConnected: StateFlow<Boolean> = preferencesRepository.spotifyConnected

    private val spotifyRepository = SpotifyFeedRepository(youTubeRepository)
    private val _spotifyImportState = MutableStateFlow(SpotifyImportState())
    val spotifyImportState: StateFlow<SpotifyImportState> = _spotifyImportState.asStateFlow()

    init {
        loadLibrary()
    }

    fun loadLibrary() {
        if (preferencesRepository.activeAccount.value == null) {
            _libraryState.value = UiState.Success(LibraryPage())
            return
        }
        viewModelScope.launch {
            if (_libraryState.value !is UiState.Success) {
                _libraryState.value = UiState.Loading
            }
            _libraryState.value = youTubeRepository.getLibraryPage()
        }
    }

    fun refresh() {
        if (preferencesRepository.activeAccount.value == null) {
            _libraryState.value = UiState.Success(LibraryPage())
            return
        }
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _libraryState.value = youTubeRepository.getLibraryPage()
            _isRefreshing.value = false
        }
    }

    fun createPlaylist(title: String) {
        viewModelScope.launch { libraryRepository.createPlaylist(title) }
    }

    fun loadSpotifyPlaylists() {
        val current = _spotifyImportState.value
        if (current.isLoadingPlaylists || current.importingPlaylistId != null) return
        _spotifyImportState.update { it.copy(isLoadingPlaylists = true, error = null) }
        viewModelScope.launch {
            val playlists = runCatching { spotifyRepository.fetchPlaylists() }
                .getOrDefault(emptyList())
            _spotifyImportState.update {
                it.copy(
                    isLoadingPlaylists = false,
                    playlists = playlists,
                    error = if (playlists.isEmpty()) {
                        "Could not load Spotify playlists. Check your Spotify connection."
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun importSpotifyPlaylist(playlist: SpotifyPlaylistInfo) {
        if (_spotifyImportState.value.importingPlaylistId != null) return
        _spotifyImportState.update { it.copy(importingPlaylistId = playlist.id, error = null) }
        viewModelScope.launch {
            val songs = runCatching { spotifyRepository.importPlaylist(playlist.id) }
                .getOrDefault(emptyList())
            if (songs.isEmpty()) {
                _spotifyImportState.update {
                    it.copy(
                        importingPlaylistId = null,
                        error = "No playable tracks matched for ${playlist.name}.",
                    )
                }
                return@launch
            }
            val title = playlist.name.trim().ifBlank { "Spotify Playlist" }
            val created = libraryRepository.createPlaylist(title)
            libraryRepository.addAllToPlaylist(created.id, songs)
            _spotifyImportState.update {
                it.copy(
                    importingPlaylistId = null,
                    importedPlaylistId = created.id,
                    importedPlaylistTitle = created.title,
                    importedCount = songs.size,
                )
            }
        }
    }

    fun consumeSpotifyImportResult() {
        _spotifyImportState.update {
            it.copy(
                importedPlaylistId = null,
                importedPlaylistTitle = null,
                importedCount = 0,
            )
        }
    }

    fun addSongToPlaylist(playlistId: String, song: Song) {
        viewModelScope.launch { libraryRepository.addToPlaylist(playlistId, song) }
    }

    fun addSongsToPlaylist(playlistId: String, songs: List<Song>) {
        if (songs.isEmpty()) return
        viewModelScope.launch { libraryRepository.addAllToPlaylist(playlistId, songs) }
    }

    fun saveCollectionAsPlaylist(title: String, songs: List<Song>) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            val playlist = libraryRepository.createPlaylist(title)
            libraryRepository.addAllToPlaylist(playlist.id, songs)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    }

    fun togglePinPlaylist(browseId: String) {
        preferencesRepository.togglePinPlaylist(browseId)
    }

    fun setSort(sort: LibrarySort) {
        preferencesRepository.setLibrarySort(sort)
    }

    suspend fun getPlaylistSongs(playlistId: String): List<Song> =
        libraryRepository.observePlaylistSongs(playlistId).first()

    fun clearFavorites() {
        preferencesRepository.clearFavorites()
        viewModelScope.launch { libraryRepository.clearFavorites() }
    }
}
