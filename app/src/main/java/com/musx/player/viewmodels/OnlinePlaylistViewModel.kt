package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.PlaylistPage
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages remote YouTube / YouTube Music playlists (e.g. Community, Featured, Auto-generated).
 */
class OnlinePlaylistViewModel(
    app: Application,
    private val preferencesRepository: PreferencesRepository? = null,
) : AndroidViewModel(app) {

    private val _playlistState = MutableStateFlow<UiState<PlaylistPage>>(UiState.Loading)
    val playlistState: StateFlow<UiState<PlaylistPage>> = _playlistState.asStateFlow()

    private var continuationToken: String? = null
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()

    fun loadPlaylist(
        playlistId: String,
        title: String = "Playlist",
        author: String? = null,
        thumbnailUrl: String? = null,
    ) {
        val cleanId = playlistId.trim().removePrefix("VL")
        _isBookmarked.value = preferencesRepository?.isCollectionSaved(cleanId) ?: _isBookmarked.value
        viewModelScope.launch {
            _playlistState.value = UiState.Loading
            runCatching {
                withContext(Dispatchers.IO) {
                    val browseId = resolvePlaylistBrowseId(playlistId)
                    var resp = runCatching { Innertube.browse(browseId) }.getOrNull()
                    var headerMeta = resp?.let { InnertubeParser.parseBrowseHeaderMeta(it) }
                        ?: InnertubeParser.BrowseHeaderMeta()
                    var rawSongs = resp?.let { InnertubeParser.collectSongsDeep(it) }.orEmpty()

                    if (rawSongs.isEmpty() && cleanId != browseId) {
                        val altResp = runCatching { Innertube.browse(cleanId) }.getOrNull()
                        if (altResp != null) {
                            val altSongs = InnertubeParser.collectSongsDeep(altResp)
                            if (altSongs.isNotEmpty() || resp == null) {
                                resp = altResp
                                headerMeta = InnertubeParser.parseBrowseHeaderMeta(altResp)
                                rawSongs = altSongs
                            }
                        }
                    }

                    if (rawSongs.isEmpty()) {
                        val nextResp = runCatching { Innertube.nextPlaylist(cleanId) }.getOrNull()
                        if (nextResp != null) {
                            rawSongs = InnertubeParser.parseWatchQueue(nextResp)
                        }
                    }

                    if (resp == null && rawSongs.isEmpty()) {
                        error("Failed to load playlist")
                    }

                    val resolvedThumb = thumbnailUrl ?: headerMeta.thumbnailUrl ?: rawSongs.firstOrNull()?.artworkUrl
                    val songs = rawSongs
                        .distinctBy { it.videoId.ifBlank { it.id } }
                        .map { song ->
                            if (song.artworkUrl.isNullOrBlank() && !resolvedThumb.isNullOrBlank()) {
                                song.copy(artworkUrl = resolvedThumb)
                            } else {
                                song
                            }
                        }
                    continuationToken = resp?.let { InnertubeParser.continuationToken(it) }
                    val related = resp?.let { browseJson ->
                        InnertubeParser.parseHomeContinuation(browseJson)
                            .ifEmpty { InnertubeParser.parseHome(browseJson) }
                            .flatMap { it.items }
                            .mapNotNull { item ->
                                val bId = item.browseId ?: return@mapNotNull null
                                if (bId == browseId || bId == cleanId) return@mapNotNull null
                                com.musx.player.data.model.BrowseItem(
                                    browseId = bId,
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    thumbnailUrl = item.thumbnailUrl,
                                    type = when {
                                        bId.startsWith("UC") -> com.musx.player.data.model.BrowseType.ARTIST
                                        bId.startsWith("MPRE") -> com.musx.player.data.model.BrowseType.ALBUM
                                        else -> com.musx.player.data.model.BrowseType.PLAYLIST
                                    }
                                )
                            }
                            .distinctBy { it.browseId }
                    } ?: emptyList()
                    val resolvedTitle = title.takeIf { it.isNotBlank() && it != "Playlist" }
                        ?: headerMeta.title
                        ?: title
                    val resolvedAuthor = author?.takeIf { it.isNotBlank() } ?: headerMeta.strapline
                    val saved = preferencesRepository?.isCollectionSaved(cleanId) ?: _isBookmarked.value
                    _isBookmarked.value = saved

                    PlaylistPage(
                        id = cleanId,
                        title = resolvedTitle,
                        author = resolvedAuthor,
                        thumbnailUrl = resolvedThumb,
                        description = headerMeta.description,
                        songCount = songs.size,
                        songs = songs,
                        relatedPlaylists = related,
                        continuation = continuationToken,
                        isBookmarked = saved,
                    )
                }
            }.onSuccess {
                _playlistState.value = UiState.Success(it)
            }.onFailure {
                _playlistState.value = UiState.Error(it.message ?: "Failed to load playlist")
            }
        }
    }

    fun toggleBookmark() {
        val current = (_playlistState.value as? UiState.Success)?.data
        val next = if (current != null && preferencesRepository != null) {
            preferencesRepository.toggleSavedCollection(current.id)
        } else {
            !_isBookmarked.value
        }
        _isBookmarked.value = next
        if (current != null) {
            _playlistState.value = UiState.Success(current.copy(isBookmarked = next))
        }
    }

    fun loadMore() {
        val token = continuationToken ?: return
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true

        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val resp = Innertube.browseContinuation(token)
                    continuationToken = InnertubeParser.continuationToken(resp)
                    InnertubeParser.collectSongsDeep(resp)
                }
            }.onSuccess { moreSongs ->
                val current = (_playlistState.value as? UiState.Success)?.data
                if (current != null) {
                    val combined = current.songs + moreSongs
                    _playlistState.value = UiState.Success(
                        current.copy(
                            songs = combined,
                            songCount = combined.size,
                            continuation = continuationToken
                        )
                    )
                }
            }
            _isLoadingMore.value = false
        }
    }
}

internal fun resolvePlaylistBrowseId(playlistId: String): String {
    val cleanId = playlistId.trim().removePrefix("VL")
    return when {
        cleanId.startsWith("FE") -> cleanId
        cleanId == "LM" -> "VLLM"
        else -> "VL$cleanId"
    }
}
