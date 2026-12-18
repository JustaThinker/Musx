package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.model.DailyDiscoverItem
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeFeedData
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.SimilarRecommendation
import com.musx.player.data.model.Song
import com.musx.player.data.model.SpeedDialItem
import com.musx.player.data.model.UiState
import com.musx.player.data.model.withoutRepeatsOf
import com.musx.player.data.repository.HomeFeedCache
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.RecommendationEngine
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.data.spotify.SpotifyFeedRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages Home screen feeds with local-first SWR caching, per-section states
 * (local resume vs remote Innertube feed), session mood-chip cache, and lazy pagination.
 */
data class LocalResumeState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
)

class HomeViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository(),
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(app),
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app)),
) : AndroidViewModel(app) {

    private val recommendationEngine = RecommendationEngine(youTubeRepository, preferencesRepository)
    private val spotifyFeedRepository = SpotifyFeedRepository(youTubeRepository)

    private val _localResumeState = MutableStateFlow(LocalResumeState())
    val localResumeState: StateFlow<LocalResumeState> = _localResumeState.asStateFlow()

    private val _spotifyShelves = MutableStateFlow<List<HomeShelf>>(emptyList())
    val spotifyShelves: StateFlow<List<HomeShelf>> = _spotifyShelves.asStateFlow()

    private val _homeFeedState = MutableStateFlow<UiState<List<HomeShelf>>>(UiState.Loading)
    val homeFeedState: StateFlow<UiState<List<HomeShelf>>> = _homeFeedState.asStateFlow()

    private val _homeFeedData = MutableStateFlow<HomeFeedData?>(null)
    val homeFeedData: StateFlow<HomeFeedData?> = _homeFeedData.asStateFlow()

    private val _selectedHomeChip = MutableStateFlow<HomeChip?>(null)
    val selectedHomeChip: StateFlow<HomeChip?> = _selectedHomeChip.asStateFlow()

    private val _isHomeRefreshing = MutableStateFlow(false)
    val isHomeRefreshing: StateFlow<Boolean> = _isHomeRefreshing.asStateFlow()

    private val _isHomeLoadingMore = MutableStateFlow(false)
    val isHomeLoadingMore: StateFlow<Boolean> = _isHomeLoadingMore.asStateFlow()

    private val _isShowingCachedFeed = MutableStateFlow(false)
    val isShowingCachedFeed: StateFlow<Boolean> = _isShowingCachedFeed.asStateFlow()

    private val _isInitialLoad = MutableStateFlow(true)
    val isInitialLoad: StateFlow<Boolean> = _isInitialLoad.asStateFlow()

    private val _speedDialData = MutableStateFlow<List<SpeedDialItem>>(emptyList())
    val speedDialData: StateFlow<List<SpeedDialItem>> = _speedDialData.asStateFlow()

    private val _dailyDiscoverData = MutableStateFlow<List<DailyDiscoverItem>>(emptyList())
    val dailyDiscoverData: StateFlow<List<DailyDiscoverItem>> = _dailyDiscoverData.asStateFlow()

    private val _similarRecommendationsData = MutableStateFlow<List<SimilarRecommendation>>(emptyList())
    val similarRecommendationsData: StateFlow<List<SimilarRecommendation>> = _similarRecommendationsData.asStateFlow()

    private val _forgottenFavoritesData = MutableStateFlow<List<Song>>(emptyList())
    val forgottenFavoritesData: StateFlow<List<Song>> = _forgottenFavoritesData.asStateFlow()

    private var defaultFeedData: HomeFeedData? = null
    private var currentContinuationToken: String? = null
    private var lastAccountKey: String? = null
    private var cachedServerPicks: List<Song> = emptyList()
    private var homeLoadJob: Job? = null
    private var chipLoadJob: Job? = null
    private var loadMoreJob: Job? = null
    private val homeSeenTitles = mutableSetOf<String>()
    private val chipSeenTitles = mutableSetOf<String>()
    private val moodChipCache = LinkedHashMap<String, HomeFeedData>()

    init {
        viewModelScope.launch {
            val initialResume = loadLocalResumeSongs()
            if (_localResumeState.value.isLoading) {
                _localResumeState.value = LocalResumeState(songs = initialResume, isLoading = false)
            }
            preferencesRepository.listenHistory.drop(1).collectLatest { history ->
                refreshLocalRecommendations(history = history)
            }
        }
        viewModelScope.launch {
            combine(
                preferencesRepository.showSpotifyInFeed,
                preferencesRepository.spotifyConnected,
            ) { show, connected -> show && connected }
                .distinctUntilChanged()
                .collectLatest { enabled ->
                    if (!enabled) {
                        spotifyFeedRepository.clear()
                        _spotifyShelves.value = emptyList()
                    } else {
                        val shelves = runCatching { spotifyFeedRepository.load(force = false) }
                            .getOrDefault(emptyList())
                        _spotifyShelves.value = shelves
                    }
                }
        }
    }

    fun refreshSpotifyFeed() {
        if (!preferencesRepository.showSpotifyInFeed.value || !preferencesRepository.spotifyConnected.value) return
        viewModelScope.launch {
            val shelves = runCatching { spotifyFeedRepository.load(force = true) }
                .getOrDefault(emptyList())
            if (preferencesRepository.showSpotifyInFeed.value && preferencesRepository.spotifyConnected.value) {
                _spotifyShelves.value = shelves
            }
        }
    }

    fun loadHomeFeed(accountKey: String, userInitiated: Boolean = false) {
        if (userInitiated) refreshSpotifyFeed()
        homeLoadJob?.cancel()
        chipLoadJob?.cancel()
        loadMoreJob?.cancel()
        _isHomeLoadingMore.value = false

        val accountChanged = lastAccountKey != null && lastAccountKey != accountKey
        if (accountChanged) {
            moodChipCache.clear()
            defaultFeedData = null
            _homeFeedData.value = null
            _similarRecommendationsData.value = emptyList()
            _dailyDiscoverData.value = emptyList()
        }
        lastAccountKey = accountKey
        _selectedHomeChip.value = null
        chipSeenTitles.clear()

        homeLoadJob = viewModelScope.launch {
            val localResumeDeferred = async(Dispatchers.IO) { loadLocalResumeSongs() }
            val cacheDeferred = async(Dispatchers.IO) {
                HomeFeedCache.load(getApplication(), accountKey)?.takeIf { it.shelves.isNotEmpty() }
            }

            // Hydrate local resume immediately without blocking on remote Innertube.
            val cached = cacheDeferred.await()
            val hasWarmFeed = !accountChanged && (cached != null || _homeFeedState.value is UiState.Success)

            if (cached != null && (accountChanged || _homeFeedState.value !is UiState.Success || _isShowingCachedFeed.value)) {
                defaultFeedData = cached
                _homeFeedData.value = cached
                _homeFeedState.value = UiState.Success(cached.shelves)
                _isShowingCachedFeed.value = true
                _isInitialLoad.value = false
            } else if (!hasWarmFeed) {
                _homeFeedState.value = UiState.Loading
                _isShowingCachedFeed.value = false
                _isInitialLoad.value = true
            }

            _isHomeRefreshing.value = userInitiated

            // Resolve local resume state before awaiting slow remote network work.
            val localResumeSongs = localResumeDeferred.await()
            _localResumeState.value = LocalResumeState(songs = localResumeSongs, isLoading = false)

            // Launch remote fetch on Dispatchers.IO. When showing a warm SWR cache,
            // keep the cached view stable and replace cleanly once fresh data finishes.
            homeSeenTitles.clear()
            currentContinuationToken = null
            youTubeRepository.lastHomeContinuationToken = null

            val isSwrRefresh = cached != null && !accountChanged && !userInitiated
            val remoteResult = youTubeRepository.getHomeFeed(
                onStage = if (isSwrRefresh) {
                    null
                } else {
                    { shelves, prepend ->
                        if (_selectedHomeChip.value == null) {
                            publishColdStartShelves(shelves, prepend)
                        }
                    }
                },
            )

            var shownFeed: HomeFeedData? = null
            var errorState: UiState.Error? = null
            when (remoteResult) {
                is UiState.Success -> {
                    shownFeed = remoteResult.data
                    _isShowingCachedFeed.value = false
                    HomeFeedCache.save(getApplication(), accountKey, remoteResult.data)
                }
                is UiState.Error -> {
                    val fallback = defaultFeedData ?: cached
                    if (fallback != null && fallback.shelves.isNotEmpty()) {
                        shownFeed = fallback
                        _isShowingCachedFeed.value = true
                    } else {
                        _isShowingCachedFeed.value = false
                        errorState = UiState.Error("Couldn't load YouTube recommendations right now.")
                    }
                }
                UiState.Loading -> Unit
            }

            val mappedPicks = withContext(Dispatchers.Default) {
                shownFeed?.shelves.orEmpty()
                    .flatMap { it.items }
                    .mapNotNull { item ->
                        item.videoId?.let { vid ->
                            Song(
                                id = vid,
                                title = item.title,
                                artist = item.subtitle,
                                artworkUrl = item.thumbnailUrl,
                                videoId = vid,
                                isVideo = item.isVideo,
                                isOnline = true,
                            )
                        }
                    }
                    .distinctBy { it.id }
            }
            cachedServerPicks = mappedPicks

            refreshLocalRecommendations(
                history = preferencesRepository.listenHistory.value,
                quickPicks = mappedPicks,
            )

            if (_selectedHomeChip.value == null) {
                if (shownFeed != null) {
                    defaultFeedData = shownFeed
                    _homeFeedData.value = shownFeed
                    currentContinuationToken = shownFeed.continuation
                    homeSeenTitles.addAll(shownFeed.shelves.map { it.title })
                    _homeFeedState.value = UiState.Success(shownFeed.shelves)
                } else if (errorState != null && _homeFeedState.value !is UiState.Success) {
                    _homeFeedState.value = errorState
                }
            }

            _isHomeRefreshing.value = false
            _isInitialLoad.value = false
        }
    }

    private suspend fun loadLocalResumeSongs(): List<Song> = withContext(Dispatchers.IO) {
        val roomRecent = runCatching { libraryRepository.recent(12) }.getOrDefault(emptyList())
        val prefsHistory = preferencesRepository.listenHistory.value
        (roomRecent + prefsHistory)
            .distinctBy { it.videoId.ifBlank { it.id } }
            .take(12)
    }

    private suspend fun refreshLocalRecommendations(
        history: List<Song>,
        quickPicks: List<Song> = cachedServerPicks,
    ) {
        val (dial, forgotten) = withContext(Dispatchers.Default) {
            val playCounts = preferencesRepository.playCounts.value
            val dialItems = recommendationEngine.getSpeedDialItems(
                history = history,
                quickPicks = quickPicks,
            )
            val forgottenItems = recommendationEngine.getForgottenFavorites(
                history = history,
                playCounts = playCounts,
            )
            dialItems to forgottenItems
        }
        _speedDialData.value = dial
        _forgottenFavoritesData.value = forgotten
        _localResumeState.value = LocalResumeState(
            songs = loadLocalResumeSongs(),
            isLoading = false,
        )
    }

    private fun publishColdStartShelves(shelves: List<HomeShelf>, prepend: Boolean) {
        if (shelves.isEmpty() || _isShowingCachedFeed.value) return
        val current = (_homeFeedState.value as? UiState.Success)?.data.orEmpty()
        val merged = if (prepend) {
            (shelves + current).distinctBy { it.title to it.items.firstOrNull()?.let { i -> i.browseId ?: i.videoId ?: i.title } }
        } else {
            val existingKeys = current.mapTo(HashSet()) { it.title to it.items.firstOrNull()?.let { i -> i.browseId ?: i.videoId ?: i.title } }
            current + shelves.filter { (it.title to it.items.firstOrNull()?.let { i -> i.browseId ?: i.videoId ?: i.title }) !in existingKeys }
        }
        if (merged.isEmpty()) return
        _homeFeedState.value = UiState.Success(merged)
    }

    fun toggleHomeChip(chip: HomeChip?) {
        val currentChip = _selectedHomeChip.value
        chipLoadJob?.cancel()
        loadMoreJob?.cancel()
        _isHomeLoadingMore.value = false

        if (chip == null || chip == currentChip) {
            defaultFeedData?.let { prev ->
                _homeFeedData.value = prev
                currentContinuationToken = prev.continuation
                youTubeRepository.lastHomeContinuationToken = prev.continuation
                _homeFeedState.value = UiState.Success(prev.shelves)
            }
            _selectedHomeChip.value = null
            chipSeenTitles.clear()
            _isHomeRefreshing.value = false
            return
        }

        if (currentChip == null) {
            defaultFeedData = (_homeFeedData.value ?: defaultFeedData)?.copy(
                continuation = currentContinuationToken,
            )
        }
        _selectedHomeChip.value = chip
        val cacheKey = "${lastAccountKey.orEmpty()}|${chip.params ?: chip.title}"
        val cachedChipFeed = moodChipCache[cacheKey]
        if (cachedChipFeed != null) {
            val preservedChips = defaultFeedData?.chips ?: _homeFeedData.value?.chips ?: cachedChipFeed.chips
            val updated = cachedChipFeed.copy(chips = preservedChips)
            _homeFeedData.value = updated
            currentContinuationToken = updated.continuation
            chipSeenTitles.clear()
            chipSeenTitles.addAll(updated.shelves.map { it.title })
            _homeFeedState.value = UiState.Success(updated.shelves)
            _isHomeRefreshing.value = false
            return
        }

        chipLoadJob = viewModelScope.launch {
            _homeFeedState.value = UiState.Loading
            chipSeenTitles.clear()
            currentContinuationToken = null
            when (val result = youTubeRepository.getHomeFeed(params = chip.params)) {
                is UiState.Success -> {
                    val preservedChips = defaultFeedData?.chips ?: _homeFeedData.value?.chips ?: result.data.chips
                    val updated = result.data.copy(chips = preservedChips)
                    moodChipCache[cacheKey] = updated
                    if (_selectedHomeChip.value == chip) {
                        _homeFeedData.value = updated
                        currentContinuationToken = updated.continuation
                        chipSeenTitles.addAll(updated.shelves.map { it.title })
                        _homeFeedState.value = UiState.Success(updated.shelves)
                    }
                }
                is UiState.Error -> {
                    if (_selectedHomeChip.value == chip) {
                        _homeFeedState.value = UiState.Error("Couldn't load ${chip.title.lowercase()} recommendations.")
                    }
                }
                UiState.Loading -> Unit
            }
            _isHomeRefreshing.value = false
        }
    }

    fun loadMoreHome() {
        val selectedChip = _selectedHomeChip.value
        val token = currentContinuationToken ?: return
        if (_isHomeLoadingMore.value) return
        loadMoreJob = viewModelScope.launch {
            _isHomeLoadingMore.value = true
            val more = youTubeRepository.getMoreHomeFeed(token)
            more.onSuccess { page ->
                currentContinuationToken = page.continuation
                val current = (_homeFeedState.value as? UiState.Success)?.data ?: emptyList()
                val existingKeys = current.mapTo(HashSet()) {
                    it.title to it.items.firstOrNull()?.let { i -> i.browseId ?: i.videoId ?: i.title }
                }
                val newShelves = page.shelves.filter {
                    val key = it.title to it.items.firstOrNull()?.let { i -> i.browseId ?: i.videoId ?: i.title }
                    existingKeys.add(key)
                }
                val merged = current + newShelves
                _homeFeedState.value = UiState.Success(merged)
                val updatedData = _homeFeedData.value?.copy(
                    shelves = merged,
                    continuation = page.continuation,
                )
                _homeFeedData.value = updatedData
                if (selectedChip != null && updatedData != null) {
                    val cacheKey = "${lastAccountKey.orEmpty()}|${selectedChip.params ?: selectedChip.title}"
                    moodChipCache[cacheKey] = updatedData
                }
            }
            _isHomeLoadingMore.value = false
        }
    }

    /**
     * Builds Daily Discover on demand. Nothing on Home draws it: it is the queue
     * a Discovery pick falls back to, so building it at every open was several
     * searches nobody had asked for.
     */
    suspend fun dailyDiscoverForPlayback(): List<DailyDiscoverItem> {
        _dailyDiscoverData.value.takeIf { it.isNotEmpty() }?.let { return it }
        val history = preferencesRepository.listenHistory.value
        val favorites = preferencesRepository.favoriteIds.value
        if (history.isEmpty() && favorites.isEmpty()) return emptyList()
        val items = runCatching {
            recommendationEngine.getDailyDiscover(
                history = history,
                favorites = favorites,
                playCounts = preferencesRepository.playCounts.value,
            )
        }.getOrDefault(emptyList())
        _dailyDiscoverData.value = items
        return items
    }

    private var recentStale = false

    /** A track started since Home was drawn, so the Recents shelf is now old. */
    fun markRecentlyPlayedStale() {
        recentStale = true
    }

    /**
     * Called when Home comes back to the front. Refreshes only the Recents
     * shelf, and only when a track has played since it was fetched: the rest of
     * the page is not what changed.
     */
    fun onHomeShown() {
        if (!recentStale) return
        if (_isHomeRefreshing.value || _homeFeedState.value !is UiState.Success) return
        val identity = lastAccountKey?.takeIf { it.isNotBlank() } ?: return
        recentStale = false
        viewModelScope.launch {
            val shelf = runCatching { youTubeRepository.getRecentlyPlayedShelf() }.getOrNull()
                ?: return@launch
            if (identity != lastAccountKey) return@launch
            val current = (_homeFeedState.value as? UiState.Success)?.data ?: return@launch
            val next = listOf(shelf) + current.filterNot {
                it.title.equals(shelf.title, ignoreCase = true) ||
                    it.title.equals("Recently played", ignoreCase = true)
            }
            _homeFeedState.value = UiState.Success(next)
        }
    }

    fun togglePinSpeedDial(itemId: String) {
        viewModelScope.launch {
            preferencesRepository.togglePinSpeedDial(itemId)
            _speedDialData.value = recommendationEngine.getSpeedDialItems(
                history = preferencesRepository.listenHistory.value,
                quickPicks = cachedServerPicks,
            )
        }
    }

    suspend fun buildSurpriseMix(): Pair<Song, List<Song>>? {
        val pick = recommendationEngine.getRandomItem(_speedDialData.value, _dailyDiscoverData.value)
        val song = pick?.song ?: _speedDialData.value.firstOrNull()?.song ?: return null
        val station = recommendationEngine.freshStation(
            song.videoId,
            history = preferencesRepository.listenHistory.value,
        )
        val fullQueue = listOf(song) + station.filter { it.videoId != song.videoId && it.id != song.id }
        return song to fullQueue
    }
}
