package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.DetailPage
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.Song
import com.musx.player.data.model.TopPick
import com.musx.player.data.repository.AuthStore
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.playback.PlayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Coordinates Top Picks and pushed Detail pages (artist, album, playlist, local collection).
 */
@Suppress("UNUSED_PARAMETER")
class MainViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app),
    private val playerManager: PlayerManager,
    private val authStore: AuthStore = AuthStore(app),
) : AndroidViewModel(app) {

    private val _topPicks = MutableStateFlow<List<TopPick>?>(null)
    val topPicks: StateFlow<List<TopPick>?> = _topPicks.asStateFlow()
    private val _topPicksLoading = MutableStateFlow(false)

    private val _detailStack = MutableStateFlow<List<DetailPage>>(emptyList())
    val detailPages: StateFlow<List<DetailPage>> = _detailStack.asStateFlow()
    val detailPage: StateFlow<DetailPage?> = _detailStack
        .map { it.lastOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    /**
     * Builds the row once, from the Home feed already on screen. The shelves are
     * handed in so this never browses FEmusic_home a second time for a response
     * the repository has just parsed.
     */
    fun ensureTopPicksLoaded(shelves: List<HomeShelf>? = null) {
        if (_topPicks.value != null || _topPicksLoading.value) return
        loadTopPicks(shelves)
    }

    /** Drops the row so the next feed load builds it for the listener now signed in. */
    fun clearTopPicks() {
        _topPicks.value = null
    }

    private fun loadTopPicks(shelves: List<HomeShelf>? = null) {
        if (_topPicksLoading.value) return
        _topPicksLoading.value = true
        viewModelScope.launch {
            try {
                _topPicks.value = youTubeRepository.getTopPicksData(shelves)
            } finally {
                _topPicksLoading.value = false
            }
        }
    }

    fun openLocalDetail(
        browseId: String,
        title: String,
        subtitle: String? = null,
        songs: List<Song>,
    ) {
        val page = DetailPage(
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            type = BrowseType.PLAYLIST,
            songs = songs,
        )
        _detailStack.value = _detailStack.value + page
        _isDetailLoading.value = false
    }

    fun updateLocalDetail(browseId: String, songs: List<Song>) {
        if (_detailStack.value.none { it.browseId == browseId }) return
        _detailStack.value = _detailStack.value.map { page ->
            if (page.browseId == browseId) page.copy(songs = songs) else page
        }
    }

    fun openDetail(
        browseId: String,
        title: String,
        subtitle: String? = null,
        thumbnailUrl: String? = null,
        type: BrowseType = BrowseType.OTHER,
        params: String? = null,
    ) {
        if (_detailStack.value.lastOrNull()?.browseId == browseId && _isDetailLoading.value) {
            return
        }

        val resolvedType = when {
            type != BrowseType.OTHER -> type
            browseId.startsWith("MPREb_") || browseId.startsWith("FEmusic_library_album") -> BrowseType.ALBUM
            browseId.startsWith("UC") || browseId.startsWith("FEmusic_library_corpus_track_artists") -> BrowseType.ARTIST
            com.musx.player.data.model.isPlaylistBrowseId(browseId) -> BrowseType.PLAYLIST
            else -> BrowseType.OTHER
        }

        val initialPage = DetailPage(
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumbnailUrl,
            type = resolvedType
        )
        _detailStack.value = _detailStack.value + initialPage
        _isDetailLoading.value = true

        viewModelScope.launch {
            runCatching {
                val response = Innertube.browse(browseId, params)
                val rawSongs = InnertubeParser.collectSongsDeep(response)
                val songs = rawSongs.map { song ->
                    if (song.artworkUrl.isNullOrBlank() && !thumbnailUrl.isNullOrBlank()) {
                        song.copy(artworkUrl = thumbnailUrl)
                    } else {
                        song
                    }
                }
                val shelves = InnertubeParser.parseHome(response).ifEmpty {
                    InnertubeParser.parseTwoRowItemsDeep(response)
                        .takeIf { it.isNotEmpty() }
                        ?.let { items -> listOf(HomeShelf(title = title, items = items)) }
                        .orEmpty()
                }
                val desc = response.toString().takeIf { it.contains("description") }
                DetailPage(
                    browseId = browseId,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumbnailUrl,
                    description = desc,
                    songs = songs,
                    shelves = shelves,
                    type = resolvedType
                )
            }.onSuccess { loadedPage ->
                _detailStack.value = _detailStack.value.map {
                    if (it.browseId == browseId) loadedPage else it
                }
                _isDetailLoading.value = false
            }.onFailure {
                _isDetailLoading.value = false
            }
        }
    }

    fun closeDetail() {
        if (_detailStack.value.isNotEmpty()) {
            _detailStack.value = _detailStack.value.dropLast(1)
        }
        if (_detailStack.value.isEmpty()) {
            _isDetailLoading.value = false
        }
    }

    fun clearDetails() {
        _detailStack.value = emptyList()
        _isDetailLoading.value = false
    }
}
