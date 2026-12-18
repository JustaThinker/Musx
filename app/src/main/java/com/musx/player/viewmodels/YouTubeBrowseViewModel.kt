package com.musx.player.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.BrowseResult
import com.musx.player.data.model.MoodGenre
import com.musx.player.data.model.SearchResult
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Dedicated YouTube Music browse endpoint handler for categories, channels, or topic feeds.
 * Mirrors SonicSpace's YouTubeBrowseViewModel with automatic parameter resolution and fallback.
 */
class YouTubeBrowseViewModel(
    app: Application
) : AndroidViewModel(app) {

    private val _result = MutableStateFlow<BrowseResult?>(null)
    val result: StateFlow<BrowseResult?> = _result.asStateFlow()

    private val _state = MutableStateFlow<UiState<BrowseResult>>(UiState.Loading)
    val state: StateFlow<UiState<BrowseResult>> = _state.asStateFlow()

    private var continuationToken: String? = null
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private var currentBrowseId: String? = null
    private var currentParams: String? = null
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    fun load(
        browseId: String,
        params: String? = null,
        fallbackTitle: String? = null,
        knownGenres: List<MoodGenre> = emptyList(),
    ) {
        if (currentBrowseId == browseId && currentParams == params && _result.value != null) {
            return
        }
        currentBrowseId = browseId
        currentParams = params
        loadJob?.cancel()
        loadMoreJob?.cancel()
        _isLoadingMore.value = false
        continuationToken = null

        loadJob = viewModelScope.launch {
            _state.value = UiState.Loading

            var targetBrowseId = browseId
            var targetParams = params

            // If params are missing for a mood/genre category, resolve them from cached genres first, then network.
            if (targetParams.isNullOrBlank() && (targetBrowseId.contains("moods_and_genres") || targetBrowseId.startsWith("FEmusic_"))) {
                val cleanQuery = fallbackTitle?.lowercase()?.filter { it.isLetterOrDigit() }.orEmpty()
                val cachedMatch = if (cleanQuery.isNotBlank() && knownGenres.isNotEmpty()) {
                    knownGenres.firstOrNull { !it.params.isNullOrBlank() && it.title.lowercase().filter { c -> c.isLetterOrDigit() } == cleanQuery }
                        ?: knownGenres.firstOrNull { !it.params.isNullOrBlank() && run {
                            val gt = it.title.lowercase().filter { c -> c.isLetterOrDigit() }
                            gt.isNotEmpty() && (gt.contains(cleanQuery) || cleanQuery.contains(gt))
                        } }
                } else null

                val resolved = cachedMatch ?: runCatching {
                    val resp = runCatching { Innertube.moodAndGenres() }.getOrElse { Innertube.explore() }
                    val genres = InnertubeParser.parseMoodAndGenres(resp).flatMap { it.items }
                    genres.firstOrNull { it.title.lowercase().filter { c -> c.isLetterOrDigit() } == cleanQuery }
                        ?: genres.firstOrNull {
                            val gt = it.title.lowercase().filter { c -> c.isLetterOrDigit() }
                            gt.isNotEmpty() && cleanQuery.isNotEmpty() && (gt.contains(cleanQuery) || cleanQuery.contains(gt))
                        }
                }.getOrNull()

                if (resolved != null && !resolved.params.isNullOrBlank()) {
                    targetBrowseId = resolved.browseId
                    targetParams = resolved.params
                }
            }

            // Attempt to browse with resolved endpoint
            val browseAttempt = runCatching {
                if (targetBrowseId == "FEmusic_moods_and_genres_category" && targetParams.isNullOrBlank()) {
                    throw IllegalArgumentException("Missing category params")
                }
                val response = Innertube.browse(targetBrowseId, targetParams)
                continuationToken = InnertubeParser.continuationToken(response)
                val browseResult = InnertubeParser.parseBrowseResult(response)
                val finalTitle = browseResult.title ?: fallbackTitle
                browseResult.copy(title = finalTitle)
            }

            if (browseAttempt.isSuccess) {
                val browseResult = browseAttempt.getOrThrow()
                if (browseResult.items.isNotEmpty()) {
                    _result.value = browseResult
                    _state.value = UiState.Success(browseResult)
                    return@launch
                }
            }

            // Fallback: If browse fails, is empty, or gives 404, load curated search results for this title
            continuationToken = null
            val fallbackQuery = fallbackTitle?.takeIf { it.isNotBlank() } ?: "Music"
            runCatching {
                val searchResp = Innertube.search(fallbackQuery, anonymous = false)
                val searchResults = InnertubeParser.parseSearch(searchResp)
                val items = searchResults.mapNotNull { res ->
                    when (res) {
                        is SearchResult.Track -> ShelfItem(
                            title = res.song.title,
                            subtitle = res.song.artist,
                            thumbnailUrl = res.song.artworkUrl,
                            videoId = res.song.videoId,
                            browseId = null,
                            isVideo = res.song.isVideo,
                        )
                        is SearchResult.TopTrack -> ShelfItem(
                            title = res.song.title,
                            subtitle = res.song.artist,
                            thumbnailUrl = res.song.artworkUrl,
                            videoId = res.song.videoId,
                            browseId = null,
                            isVideo = res.song.isVideo,
                        )
                        is SearchResult.Browse -> ShelfItem(
                            title = res.item.title,
                            subtitle = res.item.subtitle,
                            thumbnailUrl = res.item.thumbnailUrl,
                            videoId = null,
                            browseId = res.item.browseId,
                        )
                    }
                }
                BrowseResult(title = fallbackTitle ?: fallbackQuery, items = items)
            }.onSuccess { browseResult ->
                _result.value = browseResult
                _state.value = UiState.Success(browseResult)
            }.onFailure { err ->
                Log.w("Musx:YouTubeBrowseVM", "Browse failed for '$browseId': ${err.message}", err)
                _state.value = UiState.Error("Couldn't load browse content")
            }
        }
    }

    fun loadMore() {
        val token = continuationToken ?: return
        if (_isLoadingMore.value) return
        _isLoadingMore.value = true

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            runCatching {
                val resp = Innertube.browseContinuation(token)
                continuationToken = InnertubeParser.continuationToken(resp)
                InnertubeParser.parseBrowseResultContinuation(resp)
            }.onSuccess { moreItems ->
                val current = _result.value
                if (current != null && moreItems.isNotEmpty()) {
                    val updated = current.copy(
                        items = (current.items + moreItems).distinctBy {
                            it.videoId ?: it.browseId ?: "${it.title}|${it.subtitle}"
                        }
                    )
                    _result.value = updated
                    _state.value = UiState.Success(updated)
                }
            }
            _isLoadingMore.value = false
        }
    }
}
