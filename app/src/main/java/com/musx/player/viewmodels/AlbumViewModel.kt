package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.AlbumPage
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Manages an Album's tracks, artist credits, release details, alternative versions,
 * and related albums.
 */
class AlbumViewModel(
    app: Application,
    private val preferencesRepository: PreferencesRepository? = null,
) : AndroidViewModel(app) {

    private val _albumState = MutableStateFlow<UiState<AlbumPage>>(UiState.Loading)
    val albumState: StateFlow<UiState<AlbumPage>> = _albumState.asStateFlow()

    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()

    fun loadAlbum(
        albumId: String,
        title: String = "Album",
        artistName: String = "",
        thumbnailUrl: String? = null,
    ) {
        val initialSaved = preferencesRepository?.isCollectionSaved(albumId) ?: _isBookmarked.value
        _isBookmarked.value = initialSaved
        viewModelScope.launch {
            _albumState.value = UiState.Loading
            runCatching {
                withContext(Dispatchers.IO) {
                    val resp = Innertube.browse(albumId)
                    val headerMeta = InnertubeParser.parseBrowseHeaderMeta(resp)
                    val rawSongs = InnertubeParser.collectSongsDeep(resp)
                    val resolvedThumb = thumbnailUrl ?: headerMeta.thumbnailUrl ?: rawSongs.firstOrNull()?.artworkUrl
                    val songs = rawSongs.map { song ->
                        if (song.artworkUrl.isNullOrBlank() && !resolvedThumb.isNullOrBlank()) {
                            song.copy(artworkUrl = resolvedThumb)
                        } else {
                            song
                        }
                    }
                    val otherVersions = mutableListOf<BrowseItem>()
                    val relatedAlbums = mutableListOf<BrowseItem>()
                    val shelves = InnertubeParser.parseHomeContinuation(resp)
                        .ifEmpty { InnertubeParser.parseHome(resp) }

                    shelves.forEach { shelf ->
                        val lower = shelf.title.lowercase()
                        when {
                            lower.contains("version") -> {
                                shelf.items.forEach { item ->
                                    item.browseId?.let { id ->
                                        otherVersions.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ALBUM))
                                    }
                                }
                            }
                            lower.contains("might also like") || lower.contains("similar") || lower.contains("more from") || lower.contains("release") -> {
                                shelf.items.forEach { item ->
                                    item.browseId?.let { id ->
                                        val bType = if (id.startsWith("UC")) BrowseType.ARTIST else BrowseType.ALBUM
                                        relatedAlbums.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, bType))
                                    }
                                }
                            }
                            else -> {
                                shelf.items.forEach { item ->
                                    val id = item.browseId ?: return@forEach
                                    if (id != albumId && id.startsWith("MPRE")) {
                                        relatedAlbums.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ALBUM))
                                    }
                                }
                            }
                        }
                    }

                    val headerArtistId = findFirstArtistBrowseId(resp)
                    val resolvedTitle = title.takeIf { it.isNotBlank() && it != "Album" }
                        ?: headerMeta.title
                        ?: title
                    val resolvedArtist = artistName.ifBlank {
                        headerMeta.strapline ?: songs.firstOrNull()?.artist.orEmpty()
                    }
                    val saved = preferencesRepository?.isCollectionSaved(albumId) ?: _isBookmarked.value
                    _isBookmarked.value = saved

                    AlbumPage(
                        id = albumId,
                        title = resolvedTitle,
                        artist = resolvedArtist,
                        artistId = headerArtistId,
                        artistAvatarUrl = headerMeta.straplineThumbUrl,
                        year = headerMeta.year,
                        thumbnailUrl = resolvedThumb,
                        description = headerMeta.description,
                        songs = songs,
                        otherVersions = otherVersions.distinctBy { it.browseId },
                        relatedAlbums = relatedAlbums.distinctBy { it.browseId },
                        isBookmarked = saved,
                    )
                }
            }.onSuccess {
                _albumState.value = UiState.Success(it)
            }.onFailure {
                _albumState.value = UiState.Error(it.message ?: "Failed to load album")
            }
        }
    }

    fun toggleBookmark() {
        val current = (_albumState.value as? UiState.Success)?.data
        val next = if (current != null && preferencesRepository != null) {
            preferencesRepository.toggleSavedCollection(current.id)
        } else {
            !_isBookmarked.value
        }
        _isBookmarked.value = next
        if (current != null) {
            _albumState.value = UiState.Success(current.copy(isBookmarked = next))
        }
    }

    private fun findFirstArtistBrowseId(root: JsonElement): String? {
        fun walk(node: JsonElement): String? {
            when (node) {
                is JsonObject -> {
                    val browse = (node["browseEndpoint"] as? JsonObject)
                        ?.get("browseId")?.jsonPrimitive?.content
                    if (browse != null && browse.startsWith("UC")) return browse
                    for (value in node.values) {
                        walk(value)?.let { return it }
                    }
                }
                is JsonArray -> {
                    for (item in node) {
                        walk(item)?.let { return it }
                    }
                }
                else -> Unit
            }
            return null
        }
        return walk(root)
    }
}
