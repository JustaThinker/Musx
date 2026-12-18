package com.musx.player.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.jiosaavn.JioSaavnService
import com.musx.player.data.jiosaavn.RawSongItem
import com.musx.player.data.jiosaavn.decodeSaavnText
import com.musx.player.data.model.SearchFilter
import com.musx.player.data.model.SearchResult
import com.musx.player.data.model.SearchSource
import com.musx.player.data.model.Song
import com.musx.player.data.repository.YouTubeRepository
import io.ktor.client.plugins.ResponseException
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages remote YouTube Music and JioSaavn searches, filter categories, errors, and continuations.
 */
class OnlineSearchViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : AndroidViewModel(app) {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(SearchFilter.ALL)
    val filter: StateFlow<SearchFilter> = _filter.asStateFlow()

    private val _results = MutableStateFlow<List<SearchResult>>(emptyList())
    val results: StateFlow<List<SearchResult>> = _results.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _hasMore = MutableStateFlow(false)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private var continuationToken: String? = null
    private var saavnPage: Int = 1
    private var activeSource: SearchSource = SearchSource.YOUTUBE
    private var activeFilterNonMusic: Boolean = true
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    private fun RawSongItem.toSaavnTrack(): SearchResult.Track = SearchResult.Track(
        Song(
            id = "saavn:$id",
            title = decodeSaavnText(title),
            artist = moreInfo.artistMap.primaryArtists.joinToString(", ") { decodeSaavnText(it.name) },
            album = decodeSaavnText(moreInfo.album),
            duration = (moreInfo.duration.toLongOrNull() ?: 0L) * 1000L,
            artworkUrl = image.ifBlank { null },
            videoId = "saavn:$id",
            isOnline = true,
        )
    )

    fun search(
        q: String,
        searchFilter: SearchFilter = _filter.value,
        searchSource: SearchSource = SearchSource.YOUTUBE,
        filterNonMusicAudio: Boolean = true,
    ) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        val queryStr = q.trim()
        if (queryStr.isBlank()) {
            clear()
            return
        }
        _query.value = queryStr
        _filter.value = searchFilter
        activeSource = searchSource
        activeFilterNonMusic = filterNonMusicAudio
        _results.value = emptyList()
        _errorMessage.value = null
        _isSearching.value = true
        _isLoadingMore.value = false
        _hasMore.value = false
        continuationToken = null
        saavnPage = 1

        searchJob = viewModelScope.launch {
            if (searchSource == SearchSource.JIOSAAVN) {
                val raw = JioSaavnService.searchSongs(queryStr, page = 1, limit = SAAVN_PAGE_SIZE)
                _results.value = raw.map { it.toSaavnTrack() }
                _hasMore.value = raw.size >= SAAVN_PAGE_SIZE
            } else {
                val result = youTubeRepository.searchPageStrict(
                    query = queryStr,
                    filter = searchFilter,
                    filterNonMusicAudio = filterNonMusicAudio,
                )
                result.onSuccess { page ->
                    continuationToken = page.continuation
                    _hasMore.value = page.continuation != null
                    _results.value = page.rows
                }.onFailure { err ->
                    Log.w("Musx:OnlineSearchVM", "Search failed for '$queryStr': ${err.message}", err)
                    _errorMessage.value = when (err) {
                        is ResponseException -> "Search is temporarily unavailable (${err.response.status.value}). Try again."
                        is IOException -> "Couldn't reach YouTube Music. Check your internet connection and try again."
                        else -> "Couldn't load search results. Try again."
                    }
                }
            }
            _isSearching.value = false
        }
    }

    fun loadMore() {
        if (_isLoadingMore.value || _isSearching.value) return
        if (activeSource == SearchSource.JIOSAAVN) {
            if (!_hasMore.value) return
            val queryStr = _query.value
            if (queryStr.isBlank()) return
            _isLoadingMore.value = true
            loadMoreJob = viewModelScope.launch {
                val nextPage = saavnPage + 1
                val raw = JioSaavnService.searchSongs(queryStr, page = nextPage, limit = SAAVN_PAGE_SIZE)
                if (raw.isNotEmpty()) {
                    saavnPage = nextPage
                    val seen = _results.value.mapTo(mutableSetOf()) { it.identityKey() }
                    _results.value = _results.value + raw.map { it.toSaavnTrack() }.filter { seen.add(it.identityKey()) }
                    _hasMore.value = raw.size >= SAAVN_PAGE_SIZE
                } else {
                    _hasMore.value = false
                }
                _isLoadingMore.value = false
            }
            return
        }

        val token = continuationToken ?: return
        val includeVideos = _filter.value == SearchFilter.VIDEOS
        val nonMusic = activeFilterNonMusic
        _isLoadingMore.value = true

        loadMoreJob = viewModelScope.launch {
            val page = youTubeRepository.searchContinuation(
                token = token,
                includeVideos = includeVideos,
                filterNonMusicAudio = nonMusic,
            )
            if (page != null) {
                val seen = _results.value.mapTo(mutableSetOf()) { it.identityKey() }
                _results.value = _results.value + page.rows.filter { seen.add(it.identityKey()) }
                continuationToken = page.continuation
                _hasMore.value = page.continuation != null
            } else {
                _hasMore.value = false
            }
            _isLoadingMore.value = false
        }
    }

    fun clear() {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        _query.value = ""
        _results.value = emptyList()
        _errorMessage.value = null
        _isSearching.value = false
        _isLoadingMore.value = false
        _hasMore.value = false
        continuationToken = null
        saavnPage = 1
    }

    companion object {
        private const val SAAVN_PAGE_SIZE = 20
    }
}
