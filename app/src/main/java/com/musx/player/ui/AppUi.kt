package com.musx.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.padding
import com.musx.player.data.model.Song
import com.musx.player.data.model.FontOption
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.playback.PlayerManager
import com.musx.player.ui.component.AppFloatingNavBar
import com.musx.player.ui.component.BottomTab
import com.musx.player.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.musx.player.ui.screen.ExploreScreen
import com.musx.player.ui.screen.LibraryScreen
import com.musx.player.ui.screen.NowPlayingScreen
import com.musx.player.ui.screen.AppleStyledPlayerScreen
import com.musx.player.ui.screen.SearchScreen
import com.musx.player.ui.screen.SearchResultsScreen
import com.musx.player.ui.screen.SettingsScreen
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

@Composable
fun AppUi(
    youTubeRepository: YouTubeRepository,
    preferencesRepository: PreferencesRepository,
    playerManager: PlayerManager,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val scrollConnection = rememberFloatingTabBarScrollConnection()

    val themeMode by preferencesRepository.themeMode.collectAsStateWithLifecycle()
    val accentColor by preferencesRepository.accentColor.collectAsStateWithLifecycle()
    val fontOption by preferencesRepository.fontOption.collectAsStateWithLifecycle()
    val playerStyle by preferencesRepository.playerStyle.collectAsStateWithLifecycle()
    val pauseOnHeadset by preferencesRepository.pauseOnHeadsetDisconnect.collectAsStateWithLifecycle()
    val handleAudioFocus by preferencesRepository.handleAudioFocus.collectAsStateWithLifecycle()
    val reduceBlur by preferencesRepository.reduceBlur.collectAsStateWithLifecycle()
    val recentSearches by preferencesRepository.recentSearches.collectAsStateWithLifecycle()
    val favoriteIds by preferencesRepository.favoriteIds.collectAsStateWithLifecycle()

    val playbackState by playerManager.playbackState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(BottomTab.EXPLORE) }
    var isNowPlayingExpanded by remember { mutableStateOf(false) }

    // Explore Data
    var topPicks by remember { mutableStateOf<List<Song>>(emptyList()) }
    var trending by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isExploreLoading by remember { mutableStateOf(true) }

    // Search Data
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchQuery by remember { mutableStateOf("") }
    var isSearchResultsVisible by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    // Load initial explore tracks
    LaunchedEffect(Unit) {
        isExploreLoading = true
        coroutineScope.launch {
            topPicks = youTubeRepository.getTopPicks()
            trending = youTubeRepository.getTrendingTracks()
            isExploreLoading = false
        }
    }

    // Search only when a submitted query is active on the dedicated results screen.
    LaunchedEffect(activeSearchQuery, isSearchResultsVisible) {
        if (!isSearchResultsVisible || activeSearchQuery.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        searchResults = youTubeRepository.searchSongs(activeSearchQuery)
        isSearching = false
    }

    // Intercept back button when Now Playing is open
    BackHandler(enabled = isNowPlayingExpanded) {
        isNowPlayingExpanded = false
    }

    BackHandler(enabled = isSearchResultsVisible && !isNowPlayingExpanded) {
        isSearchResultsVisible = false
    }

    val activeHaze = if (reduceBlur) null else hazeState

    MusxTheme(
        themeMode = themeMode,
        accentColor = accentColor,
        fontOption = fontOption
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MusxTheme.colors.background)
                .statusBarsPadding()
        ) {
            // Main Content Area with Haze blur provider & nested scroll connection
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollConnection)
                    .then(if (activeHaze != null) Modifier.haze(state = activeHaze) else Modifier)
            ) {
                when (selectedTab) {
                    BottomTab.EXPLORE -> {
                        ExploreScreen(
                            topPicks = topPicks,
                            trending = trending,
                            currentSong = playbackState.currentSong,
                            isPlaying = playbackState.isPlaying,
                            isLoading = isExploreLoading,
                            onSongClick = { song, queue ->
                                playerManager.playSong(song, queue)
                            },
                            onShuffleAllClick = {
                                val pool = if (trending.isNotEmpty()) trending else topPicks
                                if (pool.isNotEmpty()) {
                                    playerManager.playSong(pool.random(), pool.shuffled())
                                }
                            }
                        )
                    }

                    BottomTab.SEARCH -> {
                        if (isSearchResultsVisible) {
                            SearchResultsScreen(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearch = { q ->
                                    val cleanQuery = q.trim()
                                    if (cleanQuery.isNotEmpty()) {
                                        searchQuery = cleanQuery
                                        activeSearchQuery = cleanQuery
                                        preferencesRepository.addRecentSearch(cleanQuery)
                                    }
                                },
                                onBack = { isSearchResultsVisible = false },
                                results = searchResults,
                                isSearching = isSearching,
                                currentSong = playbackState.currentSong,
                                isPlaying = playbackState.isPlaying,
                                onSongClick = { song, queue -> playerManager.playSong(song, queue) }
                            )
                        } else {
                            SearchScreen(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearchSubmit = { q ->
                                    val cleanQuery = q.trim()
                                    if (cleanQuery.isNotEmpty()) {
                                        searchQuery = cleanQuery
                                        activeSearchQuery = cleanQuery
                                        isSearchResultsVisible = true
                                        preferencesRepository.addRecentSearch(cleanQuery)
                                    }
                                },
                                recentSearches = recentSearches,
                                onRecentSearchClick = { q ->
                                    searchQuery = q
                                    activeSearchQuery = q
                                    isSearchResultsVisible = true
                                    preferencesRepository.addRecentSearch(q)
                                },
                                onClearRecents = { preferencesRepository.clearRecentSearches() }
                            )
                        }
                    }

                    BottomTab.LIBRARY -> {
                        val allKnown = (topPicks + trending + searchResults + playbackState.queue).distinctBy { it.id }
                        val favSongs = allKnown.filter { favoriteIds.contains(it.id) }
                        val historySongs = playbackState.queue

                        LibraryScreen(
                            favorites = favSongs,
                            recentlyPlayed = historySongs,
                            currentSong = playbackState.currentSong,
                            isPlaying = playbackState.isPlaying,
                            onSongClick = { song, queue ->
                                playerManager.playSong(song, queue)
                            },
                            onShuffleAllClick = { pool ->
                                if (pool.isNotEmpty()) {
                                    playerManager.playSong(pool.random(), pool.shuffled())
                                }
                            }
                        )
                    }

                    BottomTab.SETTINGS -> {
                        SettingsScreen(
                            currentThemeMode = themeMode,
                            onThemeModeChange = { preferencesRepository.setThemeMode(it) },
                            currentAccentColor = accentColor,
                            onAccentColorChange = { preferencesRepository.setAccentColor(it) },
                            currentFontOption = fontOption,
                            onFontOptionChange = { preferencesRepository.setFontOption(it) },
                            currentPlayerStyle = playerStyle,
                            onPlayerStyleChange = { preferencesRepository.setPlayerStyle(it) },
                            pauseOnHeadset = pauseOnHeadset,
                            onPauseOnHeadsetChange = { preferencesRepository.setPauseOnHeadsetDisconnect(it) },
                            handleAudioFocus = handleAudioFocus,
                            onHandleAudioFocusChange = { preferencesRepository.setHandleAudioFocus(it) },
                            reduceBlur = reduceBlur,
                            onReduceBlurChange = { preferencesRepository.setReduceBlur(it) },
                            onClearSearchHistory = { preferencesRepository.clearRecentSearches() }
                        )
                    }
                }
            }

            // SonicSpace iOS 26 Floating Navigation Bar & Docked Mini Player
            AppFloatingNavBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                scrollConnection = scrollConnection,
                showPlayerAccessory = !isNowPlayingExpanded && playbackState.currentSong != null,
                currentSong = playbackState.currentSong,
                isPlaying = playbackState.isPlaying,
                isBuffering = playbackState.isBuffering,
                progress = playbackState.progress,
                onPlayPauseClick = { playerManager.playPause() },
                onSkipNextClick = { playerManager.skipNext() },
                onSkipPreviousClick = { playerManager.skipPrevious() },
                onAccessoryClick = { isNowPlayingExpanded = true },
                hazeState = activeHaze,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 6.dp)
            )

            // BitChord Apple Music Now Playing Screen (Smooth Slide-Up Overlay)
            AnimatedVisibility(
                visible = isNowPlayingExpanded && playbackState.currentSong != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                if (playerStyle == PlayerStyle.APPLE) {
                    AppleStyledPlayerScreen(
                        state = playbackState,
                        onCollapse = { isNowPlayingExpanded = false },
                        onPlayPause = { playerManager.playPause() },
                        onSkipNext = { playerManager.skipNext() },
                        onSkipPrevious = { playerManager.skipPrevious() },
                        onSeekTo = { playerManager.seekTo(it) },
                        onToggleShuffle = { playerManager.toggleShuffle() },
                        onCycleRepeat = { playerManager.cycleRepeatMode() },
                        onSelectQueueSong = { song, queue -> playerManager.playSong(song, queue) }
                    )
                } else {
                    NowPlayingScreen(
                        state = playbackState,
                        onCollapse = { isNowPlayingExpanded = false },
                        onPlayPause = { playerManager.playPause() },
                        onSkipNext = { playerManager.skipNext() },
                        onSkipPrevious = { playerManager.skipPrevious() },
                        onSeekTo = { playerManager.seekTo(it) },
                        onToggleShuffle = { playerManager.toggleShuffle() },
                        onCycleRepeat = { playerManager.cycleRepeatMode() },
                        onSelectQueueSong = { song, queue -> playerManager.playSong(song, queue) }
                    )
                }
            }
        }
    }
}
