package com.musx.player.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.core.ProvideGlasmioDisplayCutoutFix
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.data.model.DailyDiscoverItem
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeFeedData
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.jiosaavn.JioSaavnService
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.model.SearchSource
import com.musx.player.data.model.SimilarRecommendation
import com.musx.player.data.model.Song
import com.musx.player.data.model.SpeedDialItem
import com.musx.player.data.model.TopPick
import com.musx.player.data.model.UiState
import com.musx.player.data.model.isAiGeneratedLabel
import com.musx.player.data.model.withoutAiContent
import com.musx.player.data.model.withoutNonMusicAudio
import com.musx.player.data.model.withoutRepeatsOf
import com.musx.player.data.model.withoutVideos
import com.musx.player.data.model.withoutYouTubeUploads
import com.musx.player.data.repository.HomeFeedCache
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.RecommendationEngine
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.playback.PlayerManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.graphicsLayer
import com.musx.player.ui.component.SettingDialoge
import com.musx.player.ui.screen.HistoryScreen
import com.musx.player.ui.component.AppFloatingNavBar
import com.musx.player.ui.component.BottomTab
import com.musx.player.ui.component.CoverPlaceholder
import com.musx.player.ui.component.FloatingStandaloneMiniPlayer
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.LocalMusxPlayerSheetMotion
import com.musx.player.ui.player.rememberArtworkTint
import com.musx.player.ui.component.MusxPlayerDock
import com.musx.player.ui.component.MusxPlayerSheetMotion
import com.musx.player.ui.component.MusxSheetEasing
import com.musx.player.ui.component.lerpTo
import com.musx.player.ui.component.musxPageCrossfade
import com.musx.player.ui.component.musxSearchInputTransition
import com.musx.player.ui.component.smoothScrollToTop
import com.musx.player.ui.component.floatingtabbar.FloatingTabBarInlineBehavior
import com.musx.player.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.musx.player.ui.component.topBarStatusInset
import com.musx.player.ui.component.MusxBottomInset
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.screen.AppleStyledPlayerScreen
import com.musx.player.ui.screen.HomeScreen
import com.musx.player.ui.screen.LibraryScreen
import com.musx.player.ui.screen.NowPlayingScreen
import com.musx.player.ui.screen.SearchHistoryScreen
import com.musx.player.ui.screen.SearchResultsScreen
import com.musx.player.ui.screen.SearchScreen
import com.musx.player.ui.screen.SettingsScreen
import com.musx.player.ui.screen.AppIconSettingsScreen
import com.musx.player.ui.screen.StatsScreen
import com.musx.player.ui.screen.ChartsScreen
import com.musx.player.ui.screen.NewReleasesScreen
import com.musx.player.viewmodels.ChartsViewModel
import com.musx.player.viewmodels.HomeViewModel
import com.musx.player.viewmodels.NewReleaseViewModel
import com.musx.player.viewmodels.OnlineSearchSuggestionViewModel
import com.musx.player.viewmodels.OnlineSearchViewModel
import com.musx.player.viewmodels.StatsViewModel
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.musx.player.data.model.AccountChannel
import com.musx.player.ui.navigation.AppDestination
import com.musx.player.ui.navigation.AppNavigator
import com.musx.player.ui.navigation.Overlay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musx.player.ui.component.SongActionsDialog
import com.musx.player.ui.screen.DetailScreen
import com.musx.player.ui.screen.DOWNLOADS_BROWSE_ID
import com.musx.player.ui.screen.CACHE_FOLDER_BROWSE_ID
import com.musx.player.ui.screen.LOCAL_MUSIC_BROWSE_ID
import com.musx.player.ui.screen.LOCAL_PLAYLIST_PREFIX
import com.musx.player.ui.screen.LibraryGridPage
import com.musx.player.ui.screen.SMB_BROWSE_ID
import com.musx.player.ui.screen.SPOTIFY_BROWSE_ID
import com.musx.player.ui.screen.WEBDAV_BROWSE_ID
import com.musx.player.ui.screen.YouTubeBrowseScreen
import com.musx.player.ui.screen.YouTubeLoginScreen
import com.musx.player.ui.screen.RemoteSourcesScreen
import com.musx.player.ui.screen.RemoteBrowseScreen
import com.musx.player.ui.screen.ListenTogetherScreen
import com.musx.player.ui.screen.AlbumScreen
import com.musx.player.ui.screen.ArtistScreen
import com.musx.player.ui.screen.CachePlaylistScreen
import com.musx.player.ui.screen.DownloadLibraryScreen
import com.musx.player.ui.screen.LocalPlaylistScreen
import com.musx.player.ui.screen.OnlinePlaylistScreen
import com.musx.player.ui.screen.PartyMemberUi
import com.musx.player.ui.screen.PartyQueueItemUi
import com.musx.player.viewmodels.AccountViewModel
import com.musx.player.viewmodels.AlbumViewModel
import com.musx.player.viewmodels.ArtistViewModel
import com.musx.player.viewmodels.CachePlaylistViewModel
import com.musx.player.viewmodels.DownloadLibraryViewModel
import com.musx.player.viewmodels.HistoryViewModel
import com.musx.player.viewmodels.LibraryViewModel
import com.musx.player.viewmodels.LocalPlaylistViewModel
import com.musx.player.viewmodels.LocalSongsViewModel
import com.musx.player.viewmodels.MainViewModel
import com.musx.player.viewmodels.MoodAndGenresViewModel
import com.musx.player.viewmodels.OnlinePlaylistViewModel
import com.musx.player.viewmodels.YouTubeBrowseViewModel
import com.musx.player.R

@Composable
fun AppUi(
    youTubeRepository: YouTubeRepository,
    preferencesRepository: PreferencesRepository,
    playerManager: PlayerManager,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val updateState = remember(context) {
        com.musx.player.data.update.UpdateState(
            appContext = context.applicationContext,
            scope = coroutineScope,
        )
    }
    LaunchedEffect(Unit) {
        if (!preferencesRepository.autoUpdateCheck.value) return@LaunchedEffect
        delay(1_500)
        updateState.check(manual = false)
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(preferencesRepository.exportBackup().toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open backup destination")
            }.isSuccess
            Toast.makeText(context, context.getString(if (saved) R.string.backup_exported else R.string.backup_export_failed), Toast.LENGTH_SHORT).show()
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val restored = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?.let(preferencesRepository::importBackup) ?: false
            }.getOrDefault(false)
            Toast.makeText(context, context.getString(if (restored) R.string.backup_restored else R.string.backup_restore_failed), Toast.LENGTH_SHORT).show()
        }
    }
    val hazeState = remember { HazeState() }
    remember(context) {
        com.musx.player.data.spotify.SpotifyToken.init(context) {
            com.musx.player.data.repository.AuthStore(context).spotifyCookie()
        }
        true
    }
    val liquidBackdrop = rememberLayerBackdrop()
    val homeListState = rememberLazyListState()
    val mainViewModel: MainViewModel = viewModel(factory = LocalViewModelFactory.current)

    // A `musx://track/<id>` link parks its video id here before the UI exists.
    val pendingShareVideoId by com.musx.player.data.model.PendingShare.videoId
        .collectAsStateWithLifecycle()
    LaunchedEffect(pendingShareVideoId) {
        val videoId = com.musx.player.data.model.PendingShare.consume() ?: return@LaunchedEffect
        // Resolving the id first gives us real title and artwork; if the search
        // misses, a bare song still streams because playback resolves by id.
        val match = runCatching { youTubeRepository.searchSongs(videoId) }
            .getOrNull()
            ?.firstOrNull { it.videoId == videoId }
        val song = match ?: com.musx.player.data.model.Song(
            id = videoId,
            title = videoId,
            artist = "",
            videoId = videoId
        )
        playerManager.playSong(song, listOf(song))
    }
    val detailPages by mainViewModel.detailPages.collectAsStateWithLifecycle()
    val detailPage by mainViewModel.detailPage.collectAsStateWithLifecycle()
    val isDetailLoading by mainViewModel.isDetailLoading.collectAsStateWithLifecycle()
    val topPicks by mainViewModel.topPicks.collectAsStateWithLifecycle()
    val moodAndGenresViewModel: MoodAndGenresViewModel = viewModel(factory = LocalViewModelFactory.current)
    val moodGenreArtworks by moodAndGenresViewModel.moodGenreArtworks.collectAsStateWithLifecycle()
    val moodAndGenresSections by moodAndGenresViewModel.sections.collectAsStateWithLifecycle()
    val detailListState = rememberLazyListState()

    val themeMode by preferencesRepository.themeMode.collectAsStateWithLifecycle()
    val playerStyle by preferencesRepository.playerStyle.collectAsStateWithLifecycle()
    val reduceBlur by preferencesRepository.reduceBlur.collectAsStateWithLifecycle()
    val liquidGlass by preferencesRepository.liquidGlass.collectAsStateWithLifecycle()
    val homeAmbientGradient by preferencesRepository.homeAmbientGradient.collectAsStateWithLifecycle()
    val disableNavbarShrink by preferencesRepository.disableNavbarShrink.collectAsStateWithLifecycle()
    val hideVolumeBar by preferencesRepository.hideVolumeBar.collectAsStateWithLifecycle()
    val showQualityOnPlayer by preferencesRepository.showQualityOnPlayer.collectAsStateWithLifecycle()
    val animatedCanvas by preferencesRepository.animatedCanvas.collectAsStateWithLifecycle()

    val scrollConnection = rememberFloatingTabBarScrollConnection(
        inlineBehavior = if (disableNavbarShrink) FloatingTabBarInlineBehavior.Never else FloatingTabBarInlineBehavior.OnScrollDown
    )
    val playbackSpeed by preferencesRepository.playbackSpeed.collectAsStateWithLifecycle()
    val crossfadeSeconds by preferencesRepository.crossfadeSeconds.collectAsStateWithLifecycle()
    val recentSearches by preferencesRepository.recentSearches.collectAsStateWithLifecycle()
    val favoriteIds by preferencesRepository.favoriteIds.collectAsStateWithLifecycle()
    val youtubeAccount by preferencesRepository.youtubeAccount.collectAsStateWithLifecycle()
    val youtubeAccounts by preferencesRepository.youtubeAccounts.collectAsStateWithLifecycle()
    val listenHistory by preferencesRepository.listenHistory.collectAsStateWithLifecycle()
    val lastPlayedTimestamps by preferencesRepository.lastPlayedTimestamps.collectAsStateWithLifecycle()
    val spotifyConnected by preferencesRepository.spotifyConnected.collectAsStateWithLifecycle()
    // FIX #4: Collect playCounts so DailyDiscoverCard can show real "N plays" badge
    val playCounts by preferencesRepository.playCounts.collectAsStateWithLifecycle()

    // Feature ViewModels (shared singletons via LocalViewModelFactory)
    val libraryViewModel: LibraryViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
    val spotifyImportState by libraryViewModel.spotifyImportState.collectAsStateWithLifecycle()
    val historyViewModel: HistoryViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
    val accountViewModel: AccountViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)

    val localSongsViewModel: LocalSongsViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
    val localSongs by localSongsViewModel.localSongs.collectAsStateWithLifecycle()
    val localPlaylists by libraryViewModel.localPlaylists.collectAsStateWithLifecycle()
    val downloadedSongs by libraryViewModel.downloadedSongs.collectAsStateWithLifecycle()
    val pinnedPlaylists by libraryViewModel.pinnedPlaylists.collectAsStateWithLifecycle()
    val librarySort by libraryViewModel.librarySort.collectAsStateWithLifecycle()
    val showCacheFolder by libraryViewModel.showCacheFolder.collectAsStateWithLifecycle()
    val remoteWebdav by com.musx.player.data.sources.RemoteSources.webdav.collectAsStateWithLifecycle()
    val remoteSmb by com.musx.player.data.sources.RemoteSources.smb.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.libraryState.collectAsStateWithLifecycle()
    val isLibraryRefreshing by libraryViewModel.isRefreshing.collectAsStateWithLifecycle()
    val remoteHistoryState by historyViewModel.historySongs.collectAsStateWithLifecycle()

    // Home feed filter preferences
    val hideSpeedDial by preferencesRepository.hideSpeedDial.collectAsStateWithLifecycle()
    val hideDailyDiscover by preferencesRepository.hideDailyDiscover.collectAsStateWithLifecycle()
    val hideForgottenFavorites by preferencesRepository.hideForgottenFavorites.collectAsStateWithLifecycle()
    val hideHomeVideos by preferencesRepository.hideHomeVideos.collectAsStateWithLifecycle()
    val hideRecentsShelf by preferencesRepository.hideRecentsShelf.collectAsStateWithLifecycle()
    val hideLiveShelves by preferencesRepository.hideLiveShelves.collectAsStateWithLifecycle()
    val hideGuestQuickPicks by preferencesRepository.hideGuestQuickPicks.collectAsStateWithLifecycle()
    val hideDuplicateShelves by preferencesRepository.hideDuplicateShelves.collectAsStateWithLifecycle()
    val hideSignInBanner by preferencesRepository.hideSignInBanner.collectAsStateWithLifecycle()
    val showSpotifyInFeed by preferencesRepository.showSpotifyInFeed.collectAsStateWithLifecycle()

    // Content filters used across home & search
    val filterNonMusicAudio by preferencesRepository.filterNonMusicAudio.collectAsStateWithLifecycle()
    val filterAiContent by preferencesRepository.filterAiContent.collectAsStateWithLifecycle()
    val hideYouTubeUploads by preferencesRepository.hideYouTubeUploads.collectAsStateWithLifecycle()

    val playbackState by playerManager.playbackState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(BottomTab.EXPLORE) }
    var previousNonSearchTab by remember { mutableStateOf(BottomTab.EXPLORE) }
    var previousTab by remember { mutableStateOf(selectedTab) }
    val playerSheetMotion = remember { MusxPlayerSheetMotion(coroutineScope) }
    val density = LocalDensity.current
    playerSheetMotion.density = density.density
    LaunchedEffect(playbackState.currentSong == null) {
        if (playbackState.currentSong == null && playerSheetMotion.isVisible) {
            playerSheetMotion.snapClosed()
        }
    }
    // One back stack for pages that used to be independent flags. History and
    // Search Results could previously both be "open" at once, which made back
    // ambiguous; navigation now holds all of them in a single stack.
    val navigator = remember { AppNavigator() }
    val isHistoryVisible = navigator.currentOverlay == Overlay.History
    var showSettingDialog by remember { mutableStateOf(false) }
    var showSpotifyImportDialog by remember { mutableStateOf(false) }
    val historyListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val settingsSectionListState = rememberLazyListState()
    val searchLandingListState = rememberLazyListState()
    val searchResultsListState = rememberLazyListState()
    val statsListState = rememberLazyListState()
    val statsViewModel: StatsViewModel = viewModel(factory = LocalViewModelFactory.current)
    var settingsSection by remember { mutableStateOf<com.musx.player.ui.screen.SettingsSection?>(null) }

    // Home Feed & Recommendations via HomeViewModel
    val homeViewModel: HomeViewModel = viewModel(factory = LocalViewModelFactory.current)
    val localResumeState by homeViewModel.localResumeState.collectAsStateWithLifecycle()
    val homeFeedState by homeViewModel.homeFeedState.collectAsStateWithLifecycle()
    val homeFeedData by homeViewModel.homeFeedData.collectAsStateWithLifecycle()
    val spotifyShelves by homeViewModel.spotifyShelves.collectAsStateWithLifecycle()
    val selectedHomeChip by homeViewModel.selectedHomeChip.collectAsStateWithLifecycle()
    val isHomeRefreshing by homeViewModel.isHomeRefreshing.collectAsStateWithLifecycle()
    val isHomeInitialLoad by homeViewModel.isInitialLoad.collectAsStateWithLifecycle()
    val isHomeLoadingMore by homeViewModel.isHomeLoadingMore.collectAsStateWithLifecycle()
    val isShowingCachedFeed by homeViewModel.isShowingCachedFeed.collectAsStateWithLifecycle()
    val recommendationEngine = remember { RecommendationEngine(youTubeRepository, preferencesRepository) }

    // Search Data via OnlineSearchViewModel & OnlineSearchSuggestionViewModel
    val onlineSearchViewModel: OnlineSearchViewModel = viewModel(factory = LocalViewModelFactory.current)
    val searchSuggestionViewModel: OnlineSearchSuggestionViewModel = viewModel(factory = LocalViewModelFactory.current)
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchQuery by remember { mutableStateOf("") }
    val isSearchResultsVisible = navigator.currentOverlay == Overlay.SearchResults
    val isSearchHistoryVisible = navigator.currentOverlay is Overlay.SearchHistory
    val searchResults by onlineSearchViewModel.results.collectAsStateWithLifecycle()
    var searchFilter by remember {
        mutableStateOf(com.musx.player.data.model.SearchFilter.ALL)
    }
    var searchSource by remember { mutableStateOf(SearchSource.YOUTUBE) }
    val isSearching by onlineSearchViewModel.isSearching.collectAsStateWithLifecycle()
    val searchErrorMessage by onlineSearchViewModel.errorMessage.collectAsStateWithLifecycle()
    val hasMoreSearchResults by onlineSearchViewModel.hasMore.collectAsStateWithLifecycle()
    val isLoadingMoreSearch by onlineSearchViewModel.isLoadingMore.collectAsStateWithLifecycle()
    val searchSuggestions by searchSuggestionViewModel.suggestions.collectAsStateWithLifecycle()
    LaunchedEffect(selectedTab) {
        if (previousTab == BottomTab.SEARCH && selectedTab != BottomTab.SEARCH) {
            searchQuery = ""
            activeSearchQuery = ""
            onlineSearchViewModel.clear()
        }
        previousTab = selectedTab
        if (selectedTab != BottomTab.SEARCH) {
            previousNonSearchTab = selectedTab
        }
    }
    var accountChannels by remember { mutableStateOf<List<AccountChannel>>(emptyList()) }
    var isChannelsLoading by remember { mutableStateOf(false) }
    var showYouTubeLoginFromAppUi by remember { mutableStateOf(false) }
    var youTubeLoginFresh by remember { mutableStateOf(false) }
    var selectedSongForMenu by remember { mutableStateOf<Song?>(null) }
    var selectedSpeedDialItemForMenu by remember { mutableStateOf<SpeedDialItem?>(null) }

    val popTopOverlay: () -> Unit = {
        val top = navigator.currentOverlay
        if (navigator.pop()) {
            if (top is Overlay.Detail) mainViewModel.closeDetail()
            if (top is Overlay.Settings) settingsSection = null
        }
    }

    val clearAllOverlays: () -> Unit = {
        navigator.popToRoot()
        mainViewModel.clearDetails()
        settingsSection = null
    }

    val openSearchResults: (String) -> Unit = { query ->
        searchQuery = query
        activeSearchQuery = query
        searchFilter = com.musx.player.data.model.SearchFilter.ALL
        selectedTab = BottomTab.SEARCH
        clearAllOverlays()
        navigator.push(Overlay.SearchResults)
    }

    val openBrowseTarget: (String, String, String?, String?) -> Unit = { browseId, title, subtitle, thumbnailUrl ->
        when {
            browseId.startsWith("UC") || browseId.startsWith("FEmusic_library_corpus_track_artists") -> {
                navigator.push(Overlay.Artist(browseId, title, thumbnailUrl, subtitle))
            }
            browseId.startsWith("MPREb_") || browseId.startsWith("FEmusic_library_album") -> {
                navigator.push(Overlay.Album(browseId, title, subtitle.orEmpty(), thumbnailUrl))
            }
            com.musx.player.data.model.isPlaylistBrowseId(browseId) -> {
                navigator.push(Overlay.OnlinePlaylist(browseId, title, subtitle, thumbnailUrl))
            }
            else -> {
                navigator.push(
                    Overlay.Detail(
                        browseId = browseId,
                        title = title,
                        kind = com.musx.player.ui.navigation.DetailKind.OTHER,
                        thumbnailUrl = thumbnailUrl,
                        subtitle = subtitle,
                    )
                )
                mainViewModel.openDetail(
                    browseId = browseId,
                    title = title,
                    subtitle = subtitle,
                    thumbnailUrl = thumbnailUrl,
                )
            }
        }
    }

    val openAlbumForSong: (Song) -> Unit = { song ->
        val sourceId = song.playbackSourceId
        if (song.playbackSourceType == com.musx.player.data.model.PlaybackSourceType.ALBUM && !sourceId.isNullOrBlank()) {
            openBrowseTarget(
                sourceId,
                song.album.ifBlank { song.playbackSource ?: song.title },
                song.artist,
                song.artworkUrl,
            )
        } else if (song.album.isNotBlank()) {
            openSearchResults("${song.album} ${song.artist}".trim())
        }
    }

    val openArtistForSong: (Song) -> Unit = { song ->
        val sourceId = song.playbackSourceId
        if (song.playbackSourceType == com.musx.player.data.model.PlaybackSourceType.ARTIST && !sourceId.isNullOrBlank()) {
            navigator.push(Overlay.Artist(sourceId, song.artist))
        } else if (song.artist.isNotBlank()) {
            openSearchResults(song.artist)
        }
    }

    val openPlayingSourceForSong: (Song) -> Unit = { song ->
        val sourceId = song.playbackSourceId
        if (!sourceId.isNullOrBlank() && song.playbackSourceType != com.musx.player.data.model.PlaybackSourceType.RADIO) {
            openBrowseTarget(
                sourceId,
                song.playbackSource?.takeIf { it.isNotBlank() } ?: song.album.ifBlank { song.title },
                song.artist,
                song.artworkUrl,
            )
        } else {
            openAlbumForSong(song)
        }
    }

    val handleLibraryItemClick: (com.musx.player.data.model.ShelfItem) -> Unit = { item ->
        val browseId = item.browseId
        val vid = item.videoId
        when {
            browseId == DOWNLOADS_BROWSE_ID -> {
                navigator.push(Overlay.Downloads)
            }
            browseId == LOCAL_MUSIC_BROWSE_ID -> {
                localSongsViewModel.scanLocalSongs()
                navigator.push(
                    Overlay.Detail(
                        browseId = LOCAL_MUSIC_BROWSE_ID,
                        title = item.title,
                        kind = com.musx.player.ui.navigation.DetailKind.PLAYLIST,
                        subtitle = item.subtitle,
                    )
                )
                mainViewModel.openLocalDetail(
                    browseId = LOCAL_MUSIC_BROWSE_ID,
                    title = item.title,
                    subtitle = item.subtitle,
                    songs = localSongs,
                )
            }
            browseId == CACHE_FOLDER_BROWSE_ID -> {
                navigator.push(Overlay.CacheFolder)
            }
            browseId == WEBDAV_BROWSE_ID -> {
                navigator.push(Overlay.RemoteBrowse(com.musx.player.data.model.RemoteSource.WEBDAV))
            }
            browseId == SMB_BROWSE_ID -> {
                navigator.push(Overlay.RemoteBrowse(com.musx.player.data.model.RemoteSource.SMB))
            }
            browseId == SPOTIFY_BROWSE_ID -> {
                showSpotifyImportDialog = true
            }
            browseId != null && browseId.startsWith(LOCAL_PLAYLIST_PREFIX) -> {
                val playlistId = browseId.removePrefix(LOCAL_PLAYLIST_PREFIX)
                navigator.push(Overlay.LocalPlaylist(playlistId, item.title))
            }
            !browseId.isNullOrBlank() -> {
                openBrowseTarget(browseId, item.title, item.subtitle, item.thumbnailUrl)
            }
            !vid.isNullOrBlank() -> {
                val song = Song(
                    id = vid,
                    title = item.title,
                    artist = item.subtitle,
                    artworkUrl = item.thumbnailUrl,
                    videoId = vid,
                    isOnline = true,
                )
                playerManager.playSong(song, listOf(song))
            }
        }
    }

    LaunchedEffect(showSpotifyImportDialog) {
        if (showSpotifyImportDialog) libraryViewModel.loadSpotifyPlaylists()
    }

    LaunchedEffect(spotifyImportState.importedPlaylistId) {
        val playlistId = spotifyImportState.importedPlaylistId ?: return@LaunchedEffect
        val title = spotifyImportState.importedPlaylistTitle.orEmpty()
        Toast.makeText(
            context,
            context.getString(R.string.spotify_import_success, spotifyImportState.importedCount, title),
            Toast.LENGTH_SHORT,
        ).show()
        libraryViewModel.consumeSpotifyImportResult()
        showSpotifyImportDialog = false
        navigator.push(Overlay.LocalPlaylist(playlistId, title))
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == BottomTab.SEARCH) {
            moodAndGenresViewModel.ensureLoaded()
        }
        if (selectedTab == BottomTab.EXPLORE) homeViewModel.onHomeShown()
    }

    LaunchedEffect(searchQuery, searchSource, isSearchHistoryVisible) {
        searchSuggestionViewModel.onQueryChanged(
            query = searchQuery,
            source = searchSource,
            isHistoryOpen = isSearchHistoryVisible,
        )
    }

    val loadHomeFeed: (Boolean) -> Unit = { userInitiated ->
        homeViewModel.loadHomeFeed(youtubeAccount?.email.orEmpty(), userInitiated = userInitiated)
    }

    val toggleHomeChip: (HomeChip?) -> Unit = { chip ->
        homeViewModel.toggleHomeChip(chip)
    }

    val loadMoreHome = {
        homeViewModel.loadMoreHome()
    }

    val filteredHomeChips = remember(homeFeedData?.chips, filterNonMusicAudio, hideYouTubeUploads) {
        homeFeedData?.chips.orEmpty().filter { chip ->
            val title = chip.title.trim()
            val hidePodcast = filterNonMusicAudio && title.equals("Podcasts", ignoreCase = true)
            val hideUploaded = hideYouTubeUploads && title.equals("Uploaded", ignoreCase = true)
            !hidePodcast && !hideUploaded
        }
    }

    LaunchedEffect(filteredHomeChips, selectedHomeChip) {
        if (selectedHomeChip != null && selectedHomeChip !in filteredHomeChips) {
            homeViewModel.toggleHomeChip(null)
        }
    }

    // Filtered home feed: apply section, video & non-music visibility rules from preferences
    val filteredHomeFeedState: UiState<List<HomeShelf>> = remember(
        homeFeedState,
        hideHomeVideos,
        hideRecentsShelf,
        hideLiveShelves,
        hideGuestQuickPicks,
        hideDuplicateShelves,
        filterNonMusicAudio,
        filterAiContent,
        hideYouTubeUploads,
        youtubeAccount,
        showSpotifyInFeed,
        spotifyConnected,
        spotifyShelves,
        selectedHomeChip,
    ) {
        when (val s = homeFeedState) {
            is UiState.Success -> {
                val isGuest = youtubeAccount == null
                val spotifyShelvesForFeed =
                    if (showSpotifyInFeed && spotifyConnected && selectedHomeChip == null) spotifyShelves
                    else emptyList()
                val baseShelves = (spotifyShelvesForFeed + s.data)
                    .distinctBy { shelf ->
                        Triple(
                            shelf.title.lowercase(),
                            shelf.moreBrowseId.orEmpty(),
                            shelf.items.firstOrNull()?.let { it.browseId ?: it.videoId ?: it.title }.orEmpty(),
                        )
                    }
                    .let { if (filterNonMusicAudio) it.withoutNonMusicAudio() else it }
                    .let { if (hideHomeVideos) it.withoutVideos() else it }
                    .let { if (filterAiContent) it.withoutAiContent() else it }
                    .let { if (hideYouTubeUploads) it.withoutYouTubeUploads() else it }
                    .let { if (hideDuplicateShelves) it.withoutRepeatsOf(emptyList()) else it }
                val shelves = baseShelves.filter { shelf ->
                    val id = (shelf.moreBrowseId ?: shelf.title).lowercase()
                    val isListenTogetherShelf = shelf.title.contains("listen together", ignoreCase = true)
                    val isQuickPicks = id.contains("quick_picks") || shelf.title.contains("Quick picks", ignoreCase = true)
                    val isRecents = shelf.title.equals("Recents", ignoreCase = true) ||
                        shelf.title.equals("Recently played", ignoreCase = true)
                    val isLiveShelf = shelf.title.contains("live", ignoreCase = true)
                    val isMusicVideoTitle = shelf.title.contains("music video", ignoreCase = true)
                    !isListenTogetherShelf &&
                        !(hideGuestQuickPicks && isGuest && isQuickPicks) &&
                        !(hideRecentsShelf && isRecents) &&
                        !(hideLiveShelves && isLiveShelf) &&
                        !(hideHomeVideos && isMusicVideoTitle)
                }
                UiState.Success(shelves)
            }
            else -> s
        }
    }

    // Load home feed once on startup and reload whenever the active YouTube account/channel changes.
    LaunchedEffect(youtubeAccount?.cookie, youtubeAccount?.pageId, youtubeAccount?.dataSyncId) {
        youTubeRepository.onAccountChanged()
        // The row belongs to the listener; the next feed builds it for this one.
        mainViewModel.clearTopPicks()
        loadHomeFeed(false)
        libraryViewModel.loadLibrary()
        historyViewModel.loadHistory()
        accountViewModel.refreshProfile()
    }

    // Top Picks is built from the feed already on screen, once per account. The
    // old path browsed FEmusic_home a second time at every open for it.
    LaunchedEffect(homeFeedState, youtubeAccount?.email) {
        val shelves = (homeFeedState as? UiState.Success)?.data
        if (!shelves.isNullOrEmpty()) mainViewModel.ensureTopPicksLoaded(shelves)
    }

    // A track started since the page was drawn makes the Recents shelf old.
    LaunchedEffect(playbackState.currentSong?.videoId) {
        if (playbackState.currentSong != null) homeViewModel.markRecentlyPlayedStale()
    }

    // Coming back from another app is the other way Home is shown again.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        homeViewModel.onHomeShown()
        onPauseOrDispose { }
    }

    LaunchedEffect(localSongs, detailPage?.browseId) {
        if (detailPage?.browseId == LOCAL_MUSIC_BROWSE_ID) {
            mainViewModel.updateLocalDetail(LOCAL_MUSIC_BROWSE_ID, localSongs)
        }
    }

    LaunchedEffect(navigator.currentOverlay) {
        if (navigator.currentOverlay is Overlay.SearchResults && localSongs.isEmpty()) {
            localSongsViewModel.scanLocalSongs()
        }
    }

    LaunchedEffect(selectedTab, navigator.currentOverlay) {
        if (selectedTab == BottomTab.SEARCH && navigator.currentOverlay == null) {
            if (searchQuery.isNotEmpty() || activeSearchQuery.isNotEmpty()) {
                searchQuery = ""
                activeSearchQuery = ""
                onlineSearchViewModel.clear()
            }
        }
    }

    LaunchedEffect(activeSearchQuery, isSearchResultsVisible, searchFilter, searchSource, filterNonMusicAudio) {
        if (!isSearchResultsVisible || activeSearchQuery.isBlank()) {
            onlineSearchViewModel.clear()
        } else {
            onlineSearchViewModel.search(
                q = activeSearchQuery,
                searchFilter = searchFilter,
                searchSource = searchSource,
                filterNonMusicAudio = filterNonMusicAudio,
            )
        }
    }

    val loadMoreSearchResults: () -> Unit = {
        onlineSearchViewModel.loadMore()
    }

    /**
     * Plays a search result from whichever catalogue answered.
     *
     * A JioSaavn row is a catalogue stub: the player cannot open its encrypted
     * URL, so the CDN address is resolved on the tap. The resolved copy replaces
     * the tapped row inside the queue too — otherwise the next track would be
     * an unresolvable stub.
     */
    val playSearchResult: (Song, List<Song>) -> Unit = { song, _ ->
        if (song.videoId.startsWith("saavn:")) {
            coroutineScope.launch {
                val stream = JioSaavnService.getStreamUrl(song.videoId.removePrefix("saavn:"))
                if (stream != null) {
                    val resolved = song.copy(streamUrl = stream.url)
                    playerManager.playSong(
                        resolved,
                        listOf(resolved),
                        com.musx.player.playback.QueueSource(
                            SearchSource.JIOSAAVN.label,
                            com.musx.player.data.model.PlaybackSourceType.SEARCH
                        )
                    )
                } else {
                    Toast.makeText(
                        context,
                        "Could not resolve “${song.title}”.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            playerManager.playSong(
                song,
                listOf(song),
                com.musx.player.playback.QueueSource(
                    SearchSource.YOUTUBE.label,
                    com.musx.player.data.model.PlaybackSourceType.SEARCH,
                ),
            )
        }
    }

    var libraryMenuTarget by remember { mutableStateOf<com.musx.player.data.model.ShelfItem?>(null) }
    var songsForPlaylistPicker by remember { mutableStateOf<List<Song>?>(null) }

    val isAnyTopDialogActive = selectedSongForMenu != null ||
            libraryMenuTarget != null ||
            songsForPlaylistPicker != null ||
            showYouTubeLoginFromAppUi ||
            showSettingDialog ||
            showSpotifyImportDialog ||
            updateState.visible

    // Navigation-layer BackHandlers: sit BEFORE AppNowPlayingOverlay and top dialogs
    // so Back always dispatches to the screen/sheet the user is actually seeing.
    BackHandler(enabled = navigator.currentOverlay is Overlay.Settings && settingsSection != null && !playerSheetMotion.isExpanded && !isAnyTopDialogActive) {
        settingsSection = null
    }

    BackHandler(enabled = navigator.canGoBack && !(navigator.currentOverlay is Overlay.Settings && settingsSection != null) && !playerSheetMotion.isExpanded && !isAnyTopDialogActive) {
        popTopOverlay()
    }

    BackHandler(
        enabled = selectedTab != BottomTab.EXPLORE &&
            !navigator.canGoBack &&
            !playerSheetMotion.isExpanded &&
            !isAnyTopDialogActive
    ) {
        if (selectedTab == BottomTab.SEARCH && previousNonSearchTab != BottomTab.EXPLORE) {
            val backTab = previousNonSearchTab
            previousNonSearchTab = BottomTab.EXPLORE
            selectedTab = backTab
        } else {
            selectedTab = BottomTab.EXPLORE
        }
    }

    val detailListStates = remember { mutableMapOf<String, LazyListState>() }
    val activeDetailOverlay = navigator.currentOverlay as? Overlay.Detail
    val activeDetailListState = activeDetailOverlay?.browseId?.let { id ->
        detailListStates.getOrPut(id) { LazyListState() }
    } ?: detailListState
    val pageStates = rememberSaveableStateHolder()
    val currentDestination = when (val overlay = navigator.currentOverlay) {
        is Overlay.Detail -> AppDestination.Detail(overlay.browseId)
        null -> AppDestination.Tab(selectedTab)
        else -> AppDestination.Route(overlay)
    }
    LaunchedEffect(navigator.overlays.size) {
        val activeIds = navigator.overlays.filterIsInstance<Overlay.Detail>().mapTo(mutableSetOf()) { it.browseId }
        delay(320)
        detailListStates.keys.retainAll(activeIds)
    }

    val currentScrollList = when (val overlay = navigator.currentOverlay) {
        is Overlay.Detail -> activeDetailListState
        Overlay.History -> historyListState
        Overlay.Settings -> if (settingsSection != null) settingsSectionListState else settingsListState
        Overlay.SearchResults -> searchResultsListState
        null -> when (selectedTab) {
            BottomTab.EXPLORE -> homeListState
            BottomTab.LIBRARY -> libraryListState
            BottomTab.STATS -> statsListState
            BottomTab.SEARCH -> searchLandingListState
        }
        else -> null
    }

    val isCurrentScrolled by remember(currentScrollList) {
        derivedStateOf {
            val list = currentScrollList ?: return@derivedStateOf false
            list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 16
        }
    }

    val topFadeAlpha by remember(currentScrollList) {
        derivedStateOf {
            val list = currentScrollList ?: return@derivedStateOf 0f
            if (list.firstVisibleItemIndex > 0) 1f
            else (list.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
        }
    }

    val activeHaze = if (reduceBlur) null else hazeState
    val hasActiveSong = playbackState.currentSong != null
    val navTabBottomPadding = com.musx.player.ui.component.rememberBottomDockContentPadding(
        showNavBar = true,
        hasSong = hasActiveSong,
    )
    val standaloneBottomPadding = com.musx.player.ui.component.rememberBottomDockContentPadding(
        showNavBar = false,
        hasSong = hasActiveSong,
    )
    val standaloneOverlayBottomPadding = standaloneBottomPadding
    val hiddenDockBottomPadding = com.musx.player.ui.component.rememberBottomDockContentPadding(
        showNavBar = false,
        hasSong = false,
    )

    // Returning to the top of any feed unconditionally unfolds the bottom bar so
    // it never gets stranded in inline mode or waits for extra overscroll.
    LaunchedEffect(currentScrollList, disableNavbarShrink) {
        if (disableNavbarShrink) {
            scrollConnection.expand()
            return@LaunchedEffect
        }
        val list = currentScrollList ?: return@LaunchedEffect
        snapshotFlow { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset <= 12 }
            .distinctUntilChanged()
            .collect { atTop ->
                if (atTop && scrollConnection.isInline) {
                    scrollConnection.expand()
                }
            }
    }

    MusxTheme(
        themeMode = themeMode,
    ) {
        val activeLiquidGlass = liquidGlass && !reduceBlur && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
        val fallbackWashArt = topPicks?.firstOrNull()?.images?.firstOrNull()
        val ambientWashTarget = rememberArtworkTint(
            artworkUrl = if (homeAmbientGradient) (playbackState.currentSong?.artworkUrl ?: fallbackWashArt) else null,
            fallback = if (homeAmbientGradient) MusxTheme.identity.AuroraStart.copy(alpha = 0.36f) else Color.Transparent,
            minSaturation = 0.22f,
            maxSaturation = 0.44f,
            minValue = 0.24f,
            maxValue = 0.38f,
        )
        val animatedAmbientWash by animateColorAsState(
            targetValue = if (homeAmbientGradient) ambientWashTarget else Color.Transparent,
            animationSpec = tween(durationMillis = 550),
            label = "globalAmbientWash",
        )
        ProvideGlasmioDisplayCutoutFix()
        GlasmioBackdropProvider(
            backdrop = if (activeLiquidGlass) liquidBackdrop else emptyBackdrop(),
        ) {
        CompositionLocalProvider(
            LocalMusxPlayerSheetMotion provides playerSheetMotion,
            LocalLiquidGlass provides activeLiquidGlass,
            LocalAmbientWashTint provides if (homeAmbientGradient) animatedAmbientWash else Color.Transparent,
            LocalGlassColors provides defaultGlassColors(MusxTheme.colors.isDark, MusxTheme.colors.accent).copy(
                groupedBackground = MusxTheme.colors.background,
            ),
            LocalGlassAppearance provides GlassAppearance(
                liquidGlassEnabled = activeLiquidGlass,
                reduceTransparency = reduceBlur,
            ),
        ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MusxTheme.colors.background)
                .onGloballyPositioned { coords -> playerSheetMotion.dock.rootCoords = coords }
                .onSizeChanged { size ->
                    if (size.height > 0) playerSheetMotion.dragTravelPx = size.height * 0.85f
                }

        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollConnection)
                    .then(
                        if (activeLiquidGlass) {
                            Modifier
                                .layerBackdrop(liquidBackdrop)
                                .trackBackdropPosition(liquidBackdrop)
                        } else Modifier
                    )
                    .then(if (activeHaze != null) Modifier.hazeSource(state = activeHaze) else Modifier)
            ) {
                AnimatedContent(
                    targetState = currentDestination,
                    contentKey = { it.key },
                    transitionSpec = { appDestinationTransition(initialState, targetState) },
                    label = "appDestinationContent",
                    modifier = Modifier.fillMaxSize(),
                ) { destination ->
                    when (destination) {
                        is AppDestination.Detail -> {
                            val live = detailPages.lastOrNull { it.browseId == destination.browseId }
                                ?: detailPage?.takeIf { it.browseId == destination.browseId }
                            val held = remember(destination.key) { mutableStateOf(live) }
                            if (live != null) held.value = live
                            val page = held.value ?: return@AnimatedContent
                            val slotListState = remember(destination.key) {
                                detailListStates.getOrPut(destination.browseId) { LazyListState() }
                            }
                            pageStates.SaveableStateProvider(destination.key) {
                                DetailScreen(
                                    page = page,
                                    isLoading = isDetailLoading,
                                    currentSong = playbackState.currentSong,
                                    isPlaying = playbackState.isPlaying,
                                    onBack = popTopOverlay,
                                    onSongClick = { songs, index ->
                                        val song = songs[index]
                                        playerManager.playSong(
                                            song,
                                            songs,
                                            com.musx.player.playback.QueueSource(page.title, com.musx.player.data.model.PlaybackSourceType.BROWSE)
                                        )
                                    },
                                    onShuffle = { songs ->
                                        if (songs.isNotEmpty()) {
                                            val shuffled = songs.shuffled()
                                            playerManager.playSong(
                                                shuffled.first(),
                                                shuffled,
                                                com.musx.player.playback.QueueSource(page.title, com.musx.player.data.model.PlaybackSourceType.BROWSE)
                                            )
                                        }
                                    },
                                    onPlayNext = { playerManager.playNext(it) },
                                    onAddToQueue = { playerManager.addToQueue(it) },
                                    onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                    isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                    onItemClick = { item, title ->
                                        val nextBrowseId = item.browseId
                                        val vid = item.videoId
                                        if (!nextBrowseId.isNullOrBlank()) {
                                            openBrowseTarget(
                                                nextBrowseId,
                                                item.title,
                                                item.subtitle,
                                                item.thumbnailUrl
                                            )
                                        } else if (!vid.isNullOrBlank()) {
                                            val song = Song(
                                                id = vid,
                                                title = item.title,
                                                artist = item.subtitle,
                                                artworkUrl = item.thumbnailUrl ?: page.thumbnailUrl,
                                                videoId = vid,
                                                isOnline = true
                                            )
                                            playerManager.playSong(
                                                song,
                                                listOf(song),
                                                com.musx.player.playback.QueueSource(title, com.musx.player.data.model.PlaybackSourceType.BROWSE)
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                    listState = slotListState
                                )
                            }
                        }

                        is AppDestination.Route -> {
                            pageStates.SaveableStateProvider(destination.key) {
                                when (val overlay = destination.overlay) {
                                    Overlay.History -> {
                                        val mergedHistory = (remoteHistoryState as? com.musx.player.data.model.UiState.Success)
                                            ?.data?.takeIf { it.isNotEmpty() } ?: listenHistory
                                        Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
                                            HistoryScreen(
                                                historySongs = mergedHistory,
                                                currentSong = playbackState.currentSong,
                                                isPlaying = playbackState.isPlaying,
                                                lastPlayedTimestamps = lastPlayedTimestamps,
                                                onSongClick = { song, _ -> playerManager.playSong(song, listOf(song)) },
                                                onShuffleAll = { songs ->
                                                    if (songs.isNotEmpty()) {
                                                        val shuffled = songs.shuffled()
                                                        playerManager.playSong(shuffled[0], shuffled)
                                                    }
                                                },
                                                onClearHistory = { historyViewModel.clearHistory() },
                                                onRemoveSong = { historyViewModel.removeSong(it) },
                                                onBack = { navigator.pop() },
                                                onPlayNext = { playerManager.playNext(it) },
                                                onAddToQueue = { playerManager.addToQueue(it) },
                                                contentPadding = PaddingValues(top = topBarStatusInset(), bottom = standaloneBottomPadding),
                                                listState = historyListState
                                            )
                                        }
                                    }

                                    Overlay.SearchHistory -> {
                        SearchHistoryScreen(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            suggestions = searchSuggestions,
                            recentSearches = recentSearches,
                            source = searchSource,
                            onSourceChange = { picked ->
                                if (picked != searchSource) {
                                    // The category filter is a YouTube concept; it
                                    // would hide every song-only result.
                                    searchFilter = com.musx.player.data.model.SearchFilter.ALL
                                    searchSource = picked
                                }
                            },
                            onSubmit = { q ->
                                val cleanQuery = q.trim()
                                if (cleanQuery.isNotEmpty()) {
                                    searchQuery = cleanQuery
                                    activeSearchQuery = cleanQuery
                                    preferencesRepository.addRecentSearch(cleanQuery)
                                    navigator.pop()
                                    navigator.push(Overlay.SearchResults)
                                }
                            },
                            onRemoveRecent = { preferencesRepository.removeRecentSearch(it) },
                            onClearRecents = { preferencesRepository.clearRecentSearches() },
                            onBack = { navigator.pop() },
                            contentPadding = PaddingValues(bottom = hiddenDockBottomPadding),
                        )
                                    }

                                    is Overlay.Artist -> {
                                        val artistVm: ArtistViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
                                        ArtistScreen(
                                            artistId = overlay.artistId,
                                            artistName = overlay.name,
                                            thumbnailUrl = overlay.thumbnailUrl,
                                            subtitle = overlay.subtitle,
                                            viewModel = artistVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx ->
                                                playerManager.playSong(songs[idx], songs)
                                            },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onBrowseItemClick = { item ->
                                                openBrowseTarget(item.browseId, item.title, item.subtitle, item.thumbnailUrl)
                                            },
                                            onShare = { title, sub, id -> shareCollection(context, title, sub, id) },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    is Overlay.Album -> {
                                        val albumVm: AlbumViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
                                        AlbumScreen(
                                            albumId = overlay.albumId,
                                            title = overlay.title,
                                            artistName = overlay.artist,
                                            thumbnailUrl = overlay.thumbnailUrl,
                                            viewModel = albumVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx ->
                                                playerManager.playSong(songs[idx], songs)
                                            },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            onAddToPlaylist = { songs -> songsForPlaylistPicker = songs },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onOtherVersionClick = { item ->
                                                openBrowseTarget(item.browseId, item.title, item.subtitle, item.thumbnailUrl)
                                            },
                                            onArtistClick = { artistId, name ->
                                                navigator.push(Overlay.Artist(artistId, name))
                                            },
                                            onShare = { title, sub, id -> shareCollection(context, title, sub, id) },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    is Overlay.OnlinePlaylist -> {
                                        val plVm: OnlinePlaylistViewModel = viewModel(
                                            key = "online_playlist_${overlay.playlistId}",
                                            factory = com.musx.player.ui.LocalViewModelFactory.current,
                                        )
                                        OnlinePlaylistScreen(
                                            playlistId = overlay.playlistId,
                                            title = overlay.title,
                                            author = overlay.author,
                                            thumbnailUrl = overlay.thumbnailUrl,
                                            viewModel = plVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx ->
                                                playerManager.playSong(songs[idx], songs)
                                            },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            onAddToPlaylist = { songs -> songsForPlaylistPicker = songs },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onBrowseItemClick = { item ->
                                                openBrowseTarget(item.browseId, item.title, item.subtitle, item.thumbnailUrl)
                                            },
                                            onShare = { title, sub, id -> shareCollection(context, title, sub, id) },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    is Overlay.LocalPlaylist -> {
                                        val lpVm: LocalPlaylistViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
                                        LocalPlaylistScreen(
                                            playlistId = overlay.playlistId,
                                            initialTitle = overlay.title,
                                            viewModel = lpVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx -> playerManager.playSong(songs[idx], songs) },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    Overlay.Downloads -> {
                                        val dlVm: DownloadLibraryViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
                                        DownloadLibraryScreen(
                                            viewModel = dlVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx -> playerManager.playSong(songs[idx], songs) },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    Overlay.CacheFolder -> {
                                        val cacheVm: CachePlaylistViewModel = viewModel(factory = com.musx.player.ui.LocalViewModelFactory.current)
                                        CachePlaylistScreen(
                                            viewModel = cacheVm,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onSongClick = { songs, idx -> playerManager.playSong(songs[idx], songs) },
                                            onShuffle = { songs ->
                                                if (songs.isNotEmpty()) {
                                                    val shuffled = songs.shuffled()
                                                    playerManager.playSong(shuffled[0], shuffled)
                                                }
                                            },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            onSongMoreClick = { selectedSongForMenu = it },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    is Overlay.LibraryShowAll -> {
                                        LibraryGridPage(
                                            shelf = overlay.shelf,
                                            pinnedPlaylists = pinnedPlaylists,
                                            librarySort = librarySort,
                                            onSortChange = { libraryViewModel.setSort(it) },
                                            onItemClick = handleLibraryItemClick,
                                            onItemLongPress = { libraryMenuTarget = it },
                                            onBack = { navigator.pop() },
                                            contentPadding = PaddingValues(
                                                top = topBarStatusInset(),
                                                bottom = standaloneBottomPadding,
                                            ),
                                            isPlaylists = overlay.isPlaylists,
                                        )
                                    }

                                    Overlay.Charts -> {
                                        val chartsViewModel: ChartsViewModel = viewModel(factory = LocalViewModelFactory.current)
                                        ChartsScreen(
                                            viewModel = chartsViewModel,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onPlaySongs = { song, _ ->
                                                playerManager.playSong(
                                                    song,
                                                    listOf(song),
                                                    com.musx.player.playback.QueueSource("Charts", com.musx.player.data.model.PlaybackSourceType.BROWSE),
                                                )
                                            },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    Overlay.NewReleases -> {
                                        val newReleaseViewModel: NewReleaseViewModel = viewModel(factory = LocalViewModelFactory.current)
                                        NewReleasesScreen(
                                            viewModel = newReleaseViewModel,
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            onBack = { navigator.pop() },
                                            onPlaySongs = { song, _ ->
                                                playerManager.playSong(
                                                    song,
                                                    listOf(song),
                                                    com.musx.player.playback.QueueSource("New Releases", com.musx.player.data.model.PlaybackSourceType.BROWSE),
                                                )
                                            },
                                            onPlayNext = { playerManager.playNext(it) },
                                            onAddToQueue = { playerManager.addToQueue(it) },
                                            isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                            onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    is Overlay.YouTubeBrowse -> {
                                        val youtubeBrowseViewModel: YouTubeBrowseViewModel = viewModel(factory = LocalViewModelFactory.current)
                                        val knownGenres = (moodAndGenresSections as? UiState.Success)?.data?.flatMap { it.items }.orEmpty()
                                        YouTubeBrowseScreen(
                                            browseId = overlay.browseId,
                                            title = overlay.title,
                                            params = overlay.params,
                                            knownGenres = knownGenres,
                                            onBack = { navigator.pop() },
                                            onItemClick = { item ->
                                                val bId = item.browseId
                                                if (!bId.isNullOrBlank()) {
                                                    openBrowseTarget(bId, item.title, item.subtitle, item.thumbnailUrl)
                                                }
                                            },
                                            onSongPlay = { song, _ ->
                                                playerManager.playSong(
                                                    song,
                                                    listOf(song),
                                                    com.musx.player.playback.QueueSource(overlay.title, com.musx.player.data.model.PlaybackSourceType.BROWSE)
                                                )
                                            },
                                            currentSong = playbackState.currentSong,
                                            isPlaying = playbackState.isPlaying,
                                            viewModel = youtubeBrowseViewModel,
                                            contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                        )
                                    }

                                    Overlay.RemoteSources -> {
                                        RemoteSourcesScreen(
                                            onBack = { navigator.pop() },
                                            onBrowse = { navigator.push(Overlay.RemoteBrowse(it)) },
                                            bottomPadding = standaloneOverlayBottomPadding,
                                        )
                                    }

                                    Overlay.AppIcon -> {
                                        val currentAppIcon by preferencesRepository.appIconType.collectAsStateWithLifecycle()
                                        AppIconSettingsScreen(
                                            currentIcon = currentAppIcon,
                                            onSelectIcon = { preferencesRepository.setAppIconType(it) },
                                            onBack = { navigator.pop() },
                                            bottomPadding = standaloneOverlayBottomPadding,
                                        )
                                    }

                                    is Overlay.RemoteBrowse -> {
                                        RemoteBrowseScreen(
                                            source = overlay.source,
                                            onBack = { navigator.pop() },
                                            onPlay = { song, queue ->
                                                playerManager.playSong(
                                                    song,
                                                    queue,
                                                    com.musx.player.playback.QueueSource(
                                                        overlay.source.title,
                                                        com.musx.player.data.model.PlaybackSourceType.BROWSE
                                                    )
                                                )
                                            },
                                            currentSongId = playbackState.currentSong?.id,
                                            bottomPadding = standaloneOverlayBottomPadding,
                                        )
                                    }

                                    Overlay.ListenTogether -> {
                                        ListenTogetherScreen(
                                            onClose = { navigator.pop() },
                                            members = listOf(
                                                PartyMemberUi(name = youtubeAccount?.name ?: "You", isYou = true)
                                            ),
                                            queue = playbackState.queue.take(5).map {
                                                PartyQueueItemUi(title = it.title, addedBy = "You")
                                            },
                                            nowPlayingTitle = playbackState.currentSong?.title.orEmpty(),
                                            nowPlayingArtist = playbackState.currentSong?.artist.orEmpty(),
                                            bottomPadding = standaloneOverlayBottomPadding,
                                        )
                                    }

                                    Overlay.Settings, is Overlay.SettingsSection -> {
                                        AppSettingsRoute(
                                            preferencesRepository = preferencesRepository,
                                            playerManager = playerManager,
                                            updateState = updateState,
                                            settingsSection = settingsSection,
                                            onSectionChange = { settingsSection = it },
                                            handleBack = navigator.currentOverlay is Overlay.Settings &&
                                                !playerSheetMotion.isExpanded &&
                                                !isAnyTopDialogActive,
                                            onBack = {
                                                if (settingsSection != null) {
                                                    settingsSection = null
                                                } else {
                                                    popTopOverlay()
                                                }
                                            },
                                            listState = settingsListState,
                                            sectionListState = settingsSectionListState,
                                            bottomPadding = standaloneOverlayBottomPadding,
                                            onOpenRemoteSources = { navigator.push(Overlay.RemoteSources) },
                                            onOpenAppIcon = { navigator.push(Overlay.AppIcon) },
                                            onClearFavorites = { libraryViewModel.clearFavorites() },
                                            onClearListeningHistory = { historyViewModel.clearHistory() },
                                            onExportBackup = { exportBackupLauncher.launch("musx-settings-backup.json") },
                                            onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/json")) },
                                        )
                                    }

                                    Overlay.SearchResults -> {
                                        Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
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
                                                onBack = { navigator.pop() },
                                                results = remember(searchResults, filterAiContent) {
                                                    if (!filterAiContent) {
                                                        searchResults
                                                    } else {
                                                        searchResults.filterNot { res ->
                                                            when (res) {
                                                                is com.musx.player.data.model.SearchResult.Track ->
                                                                    isAiGeneratedLabel(res.song.title, res.song.artist)
                                                                is com.musx.player.data.model.SearchResult.TopTrack ->
                                                                    isAiGeneratedLabel(res.song.title, res.song.artist)
                                                                is com.musx.player.data.model.SearchResult.Browse ->
                                                                    isAiGeneratedLabel(res.item.title, res.item.subtitle)
                                                            }
                                                        }
                                                    }
                                                },
                                                isSearching = isSearching,
                                                filter = searchFilter,
                                                onFilterChange = { nextFilter ->
                                                    val typed = searchQuery.trim()
                                                    if (typed.isNotEmpty()) activeSearchQuery = typed
                                                    searchFilter = nextFilter
                                                },
                                                onBrowseClick = { item ->
                                                    openBrowseTarget(
                                                        item.browseId,
                                                        item.title,
                                                        item.subtitle,
                                                        item.thumbnailUrl,
                                                    )
                                                },
                                                currentSong = playbackState.currentSong,
                                                isPlaying = playbackState.isPlaying,
                                                onSongClick = { song, queue -> playSearchResult(song, queue) },
                                                onPlayNext = { playerManager.playNext(it) },
                                                onAddToQueue = { playerManager.addToQueue(it) },
                                                onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                                isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                                contentPadding = PaddingValues(bottom = standaloneBottomPadding),
                                                listState = searchResultsListState,
                                                hasMore = hasMoreSearchResults,
                                                isLoadingMore = isLoadingMoreSearch,
                                                onLoadMore = loadMoreSearchResults,
                                                errorMessage = searchErrorMessage,
                                                onRetry = {
                                                    if (activeSearchQuery.isNotBlank()) {
                                                        onlineSearchViewModel.search(
                                                            q = activeSearchQuery,
                                                            searchFilter = searchFilter,
                                                            searchSource = searchSource,
                                                            filterNonMusicAudio = filterNonMusicAudio,
                                                        )
                                                    }
                                                },
                                                source = searchSource,
                                                librarySongs = remember(downloadedSongs, localSongs, listenHistory) {
                                                    (downloadedSongs + localSongs + listenHistory)
                                                        .distinctBy { it.videoId.ifBlank { it.id } }
                                                },
                                            )
                                        }
                                    }

                                    is Overlay.Detail -> Unit
                                }
                            }
                        }

                        is AppDestination.Tab -> when (destination.tab) {
                            BottomTab.EXPLORE -> {
                                Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
                                    HomeScreen(
                                state = filteredHomeFeedState,
                                listState = homeListState,
                                contentPadding = PaddingValues(top = topBarStatusInset(), bottom = navTabBottomPadding),
                                account = youtubeAccount,
                                onAccountClick = { showSettingDialog = true },
                                onAccountSwipeProfile = { forward ->
                                    if (youtubeAccounts.size > 1) {
                                        val idx = youtubeAccounts.indexOfFirst { it.email == youtubeAccount?.email }.coerceAtLeast(0)
                                        val nextIdx = if (forward) (idx + 1) % youtubeAccounts.size else (idx - 1 + youtubeAccounts.size) % youtubeAccounts.size
                                        preferencesRepository.switchYouTubeAccount(youtubeAccounts[nextIdx])
                                        true
                                    } else false
                                },
                                onOpenHistory = { navigator.push(Overlay.History) },
                                onOpenListenTogether = { navigator.push(Overlay.ListenTogether) },
                                chips = filteredHomeChips,
                                selectedChip = selectedHomeChip,
                                onChipToggle = toggleHomeChip,
                                onItemClick = { item, shelfTitle, shelfItems ->
                                    val itemBrowseId = item.browseId
                                    val vid = item.videoId
                                    if (!itemBrowseId.isNullOrBlank()) {
                                        openBrowseTarget(
                                            itemBrowseId,
                                            item.title,
                                            item.subtitle,
                                            item.thumbnailUrl,
                                        )
                                    } else if (!vid.isNullOrBlank()) {
                                        val song = Song(
                                            id = vid,
                                            title = item.title,
                                            artist = item.subtitle,
                                            artworkUrl = item.thumbnailUrl,
                                            videoId = vid,
                                            isVideo = item.isVideo,
                                            isOnline = true
                                        )
                                        val shelfSongs = shelfItems.mapNotNull { shelfEntry ->
                                            val entryVid = shelfEntry.videoId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                                            Song(
                                                id = entryVid,
                                                title = shelfEntry.title,
                                                artist = shelfEntry.subtitle,
                                                artworkUrl = shelfEntry.thumbnailUrl,
                                                videoId = entryVid,
                                                isVideo = shelfEntry.isVideo,
                                                isOnline = true
                                            )
                                        }.distinctBy { it.videoId }
                                        playerManager.playSong(
                                            song,
                                            shelfSongs.ifEmpty { listOf(song) },
                                            com.musx.player.playback.QueueSource(shelfTitle, com.musx.player.data.model.PlaybackSourceType.HOME)
                                        )
                                    } else if (shelfTitle == "Artists" || item.subtitle == "Artist") {
                                        coroutineScope.launch {
                                            val page = youTubeRepository.searchPage(
                                                item.title,
                                                com.musx.player.data.model.SearchFilter.ARTISTS,
                                            )
                                            val artistRow = page?.rows
                                                ?.filterIsInstance<com.musx.player.data.model.SearchResult.Browse>()
                                                ?.firstOrNull { it.item.browseId.startsWith("UC") }
                                                ?.item
                                                ?: page?.rows
                                                    ?.filterIsInstance<com.musx.player.data.model.SearchResult.Browse>()
                                                    ?.firstOrNull()
                                                    ?.item
                                            if (artistRow != null) {
                                                navigator.push(
                                                    Overlay.Artist(
                                                        artistId = artistRow.browseId,
                                                        name = artistRow.title,
                                                        thumbnailUrl = artistRow.thumbnailUrl ?: item.thumbnailUrl,
                                                        subtitle = artistRow.subtitle,
                                                    )
                                                )
                                            } else {
                                                searchQuery = item.title
                                                activeSearchQuery = item.title
                                                selectedTab = BottomTab.SEARCH
                                                clearAllOverlays()
                                                navigator.push(Overlay.SearchResults)
                                            }
                                        }
                                    } else {
                                        searchQuery = item.title
                                        activeSearchQuery = item.title
                                        selectedTab = BottomTab.SEARCH
                                        clearAllOverlays()
                                        navigator.push(Overlay.SearchResults)
                                    }
                                },
                                onShelfShowAll = { shelf ->
                                    val browseId = shelf.moreBrowseId ?: return@HomeScreen
                                    when {
                                        browseId.startsWith("UC") ||
                                            browseId.startsWith("MPREb_") ||
                                            com.musx.player.data.model.isPlaylistBrowseId(browseId) ||
                                            browseId.startsWith("FEmusic_library_") -> {
                                            openBrowseTarget(browseId, shelf.title, shelf.subtitle, null)
                                        }
                                        else -> {
                                            navigator.push(
                                                Overlay.YouTubeBrowse(
                                                    browseId = browseId,
                                                    title = com.musx.player.data.model.localizeShelfTitle(shelf.title),
                                                    params = shelf.moreParams,
                                                )
                                            )
                                        }
                                    }
                                },
                                onRetry = { loadHomeFeed(true) },
                                // The first load shows skeletons; the pull indicator
                                // is for a refresh the user asked for.
                                refreshing = isHomeRefreshing && !isHomeInitialLoad,
                                onRefresh = { loadHomeFeed(true) },
                                onLoadMore = loadMoreHome,
                                loadingMore = isHomeLoadingMore,
                                localResumeLoading = localResumeState.isLoading,
                                signedIn = youtubeAccount != null,
                                onSignIn = { youTubeLoginFresh = true; showYouTubeLoginFromAppUi = true },
                                hideSignInBanner = hideSignInBanner,
                                onDismissSignIn = { preferencesRepository.setHideSignInBanner(true) },
                                onItemLongPress = { item ->
                                    val vid = item.videoId
                                    if (!vid.isNullOrBlank()) {
                                        selectedSpeedDialItemForMenu = null
                                        selectedSongForMenu = Song(
                                            id = vid,
                                            title = item.title,
                                            artist = item.subtitle,
                                            artworkUrl = item.thumbnailUrl,
                                            videoId = vid,
                                            isVideo = item.isVideo,
                                            isOnline = true
                                        )
                                    }
                                },
                                currentSong = playbackState.currentSong,
                                isPlaying = playbackState.isPlaying,
                                continueQueue = remember(
                                    playbackState.queue,
                                    playbackState.currentQueueIndex,
                                    localResumeState.songs,
                                    filterAiContent,
                                ) {
                                    val q = playbackState.queue
                                    val idx = playbackState.currentQueueIndex
                                    val upcoming = if (q.isNotEmpty() && idx in q.indices) q.drop(idx) else q
                                    val combined = (upcoming + localResumeState.songs)
                                        .distinctBy { it.videoId.ifBlank { it.id } }
                                        .take(12)
                                    if (filterAiContent) {
                                        combined.filterNot { isAiGeneratedLabel(it.title, it.artist) }
                                    } else {
                                        combined
                                    }
                                },
                                onContinueSongClick = { song ->
                                    val activeQ = playbackState.queue
                                    val targetQueue = if (activeQ.any { it.videoId == song.videoId || it.id == song.id }) {
                                        activeQ
                                    } else {
                                        localResumeState.songs.ifEmpty { listOf(song) }
                                    }
                                    playerManager.playSong(
                                        song,
                                        targetQueue,
                                        com.musx.player.playback.QueueSource(
                                            "Pick up where you left off",
                                            com.musx.player.data.model.PlaybackSourceType.HOME,
                                        ),
                                    )
                                },
                                hideHomeVideos = hideHomeVideos,
                                isShowingCachedFeed = isShowingCachedFeed,
                                topPicks = topPicks,
                                onTopPickClick = { pick ->
                                    val vid = pick.watch?.videoId ?: pick.browseId?.takeIf { pick.watch != null }
                                    when {
                                        !vid.isNullOrBlank() -> {
                                            val song = Song(
                                                id = vid,
                                                title = pick.title,
                                                artist = pick.subtitle,
                                                artworkUrl = pick.images.firstOrNull(),
                                                videoId = vid,
                                                isOnline = true,
                                            )
                                            coroutineScope.launch {
                                                val station = recommendationEngine.freshStation(vid, history = listenHistory)
                                                val queue = listOf(song) + station.filter { it.videoId != vid && it.id != vid }
                                                playerManager.playSong(
                                                    song,
                                                    queue,
                                                    com.musx.player.playback.QueueSource(
                                                        pick.title,
                                                        com.musx.player.data.model.PlaybackSourceType.RADIO,
                                                    ),
                                                )
                                            }
                                        }
                                        pick.kind == com.musx.player.data.model.TopPickKind.DISCOVERY_STATION -> {
                                            coroutineScope.launch {
                                                val mix = homeViewModel.buildSurpriseMix()
                                                if (mix != null) {
                                                    playerManager.playSong(
                                                        mix.first,
                                                        mix.second,
                                                        com.musx.player.playback.QueueSource(
                                                            pick.title,
                                                            com.musx.player.data.model.PlaybackSourceType.RADIO,
                                                        ),
                                                    )
                                                } else {
                                                    // Built here, on the one path that
                                                    // needs it, instead of at every open.
                                                    val songs = homeViewModel
                                                        .dailyDiscoverForPlayback()
                                                        .map { it.song }
                                                    if (songs.isNotEmpty()) {
                                                        playerManager.playSong(
                                                            songs.first(),
                                                            songs,
                                                            com.musx.player.playback.QueueSource(
                                                                pick.title,
                                                                com.musx.player.data.model.PlaybackSourceType.RADIO,
                                                            ),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        !pick.browseId.isNullOrBlank() -> {
                                            openBrowseTarget(
                                                pick.browseId,
                                                pick.title,
                                                pick.subtitle,
                                                pick.images.firstOrNull(),
                                            )
                                        }
                                    }
                                },
                                ambientGradientEnabled = homeAmbientGradient,
                            )
                                }
                        }

                        BottomTab.SEARCH -> {
                            Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
                                SearchScreen(
                                    query = searchQuery,
                                    source = searchSource,
                                    onBack = {
                                        if (previousNonSearchTab != BottomTab.EXPLORE) {
                                            val backTab = previousNonSearchTab
                                            previousNonSearchTab = BottomTab.EXPLORE
                                            selectedTab = backTab
                                        } else {
                                            selectedTab = BottomTab.EXPLORE
                                        }
                                    },
                                    onOpenSearchHistory = { navigator.push(Overlay.SearchHistory) },
                                    exploreSections = (moodAndGenresSections as? UiState.Success)?.data ?: emptyList(),
                                    moodGenreArtworks = moodGenreArtworks,
                                    onClearQuery = {
                                        searchQuery = ""
                                        activeSearchQuery = ""
                                        onlineSearchViewModel.clear()
                                    },
                                    sectionsLoading = moodAndGenresSections is UiState.Loading,
                                    sectionsError = (moodAndGenresSections as? UiState.Error)?.message,
                                    onRetrySections = { moodAndGenresViewModel.loadMoodAndGenres() },
                                    onOpenCharts = { navigator.push(Overlay.Charts) },
                                    onOpenNewReleases = { navigator.push(Overlay.NewReleases) },
                                    onCategoryClick = { title, browseId, params ->
                                        val finalBrowseId = browseId ?: "FEmusic_moods_and_genres_category"
                                        navigator.push(
                                            Overlay.YouTubeBrowse(
                                                browseId = finalBrowseId,
                                                title = title,
                                                params = params
                                            )
                                        )
                                    },
                                    contentPadding = PaddingValues(top = topBarStatusInset(), bottom = standaloneBottomPadding),
                                    listState = searchLandingListState
                                )
                            }
                        }

                        BottomTab.LIBRARY -> {
                            Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
                                LibraryScreen(
                                    signedIn = youtubeAccount != null,
                                    hideSignInBanner = hideSignInBanner,
                                    state = libraryState,
                                    refreshing = isLibraryRefreshing,
                                    onRefresh = { libraryViewModel.refresh() },
                                    onRetry = { libraryViewModel.loadLibrary() },
                                    onSignIn = { showYouTubeLoginFromAppUi = true },
                                    localPlaylists = localPlaylists,
                                    downloadedSongs = downloadedSongs,
                                    pinnedPlaylists = pinnedPlaylists,
                                    showCacheFolder = showCacheFolder,
                                    webdavConfigured = remoteWebdav.isConfigured,
                                    smbConfigured = remoteSmb.isConfigured,
                                    spotifyConnected = spotifyConnected,
                                    activeSourceId = playbackState.currentSong?.playbackSourceId,
                                    onShelfItemClick = handleLibraryItemClick,
                                    onShelfItemLongPress = { libraryMenuTarget = it },
                                    onShowAll = { shelf, isPlaylists ->
                                        navigator.push(Overlay.LibraryShowAll(shelf, isPlaylists))
                                    },
                                    onCreateLocalPlaylist = { name ->
                                        libraryViewModel.createPlaylist(name)
                                    },
                                    onImportSpotifyPlaylist = { showSpotifyImportDialog = true },
                                    contentPadding = PaddingValues(
                                        top = topBarStatusInset(),
                                        bottom = navTabBottomPadding,
                                    ),
                                    listState = libraryListState,
                                )
                            }
                        }

                        BottomTab.STATS -> {
                            Box(Modifier.fillMaxSize().background(MusxTheme.colors.background)) {
                                StatsScreen(
                                    viewModel = statsViewModel,
                                    currentSong = playbackState.currentSong,
                                    isPlaying = playbackState.isPlaying,
                                    onSongClick = { song, _ ->
                                        playerManager.playSong(song, listOf(song))
                                    },
                                    onPlayNext = { playerManager.playNext(it) },
                                    onAddToQueue = { playerManager.addToQueue(it) },
                                    isFavorite = { song -> song.id in favoriteIds || song.videoId in favoriteIds },
                                    onToggleFavorite = { song -> preferencesRepository.toggleFavorite(song.id) },
                                    onSongMoreClick = { selectedSongForMenu = it },
                                    onArtistClick = { artistName -> openSearchResults(artistName) },
                                    onAlbumClick = { albumTitle, artist ->
                                        openSearchResults("$albumTitle $artist".trim())
                                    },
                                    contentPadding = PaddingValues(top = topBarStatusInset(), bottom = navTabBottomPadding),
                                    listState = statsListState
                                )
                            }
                        }
                    }
                    }
                }
            }

            val isOverlayOpen = navigator.currentOverlay != null
            val showNavBar = !isOverlayOpen && selectedTab != BottomTab.SEARCH
            val showStandaloneMiniPlayer = playbackState.currentSong != null &&
                !showNavBar &&
                navigator.currentOverlay !is Overlay.SearchHistory

            CompositionLocalProvider(
                LocalLiquidBackdrop provides (if (activeLiquidGlass) liquidBackdrop else null),
            ) {
                AppBottomDock(
                    showNavBar = showNavBar,
                    showDockSearchButton = !(selectedTab == BottomTab.SEARCH && !isOverlayOpen) &&
                        navigator.currentOverlay !is Overlay.SearchResults,
                    showStandaloneMiniPlayer = showStandaloneMiniPlayer,
                    isCoveredByPlayer = playerSheetMotion.isDockCovered,
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        // Re-tapping the tab that is already showing returns to top smoothly.
                        val wasSelected = tab == selectedTab
                        if (!wasSelected) clearAllOverlays()
                        selectedTab = tab
                        scrollConnection.expand()
                        if (wasSelected && tab == BottomTab.EXPLORE) {
                            val canScrollToTop = homeListState.firstVisibleItemIndex > 0 ||
                                homeListState.firstVisibleItemScrollOffset > 0
                            when {
                                navigator.canGoBack -> popTopOverlay()
                                canScrollToTop -> coroutineScope.launch {
                                    homeListState.smoothScrollToTop()
                                }
                                !isHomeRefreshing -> loadHomeFeed(true)
                            }
                        } else if (wasSelected && tab == BottomTab.LIBRARY) {
                            val canScrollToTop = libraryListState.firstVisibleItemIndex > 0 ||
                                libraryListState.firstVisibleItemScrollOffset > 0
                            when {
                                navigator.canGoBack -> popTopOverlay()
                                canScrollToTop -> coroutineScope.launch {
                                    libraryListState.smoothScrollToTop()
                                }
                            }
                        } else if (wasSelected && tab == BottomTab.STATS) {
                            val canScrollToTop = statsListState.firstVisibleItemIndex > 0 ||
                                statsListState.firstVisibleItemScrollOffset > 0
                            when {
                                navigator.canGoBack -> popTopOverlay()
                                canScrollToTop -> coroutineScope.launch {
                                    statsListState.smoothScrollToTop()
                                }
                            }
                        } else if (wasSelected && tab == BottomTab.SEARCH) {
                            val canScrollToTop = searchLandingListState.firstVisibleItemIndex > 0 ||
                                searchLandingListState.firstVisibleItemScrollOffset > 0
                            when {
                                navigator.canGoBack -> popTopOverlay()
                                canScrollToTop -> coroutineScope.launch {
                                    searchLandingListState.smoothScrollToTop()
                                }
                                else -> navigator.push(Overlay.SearchHistory)
                            }
                        }
                    },
                    onDockHomeClick = {
                        clearAllOverlays()
                        selectedTab = BottomTab.EXPLORE
                        scrollConnection.expand()
                    },
                    onDockSearchClick = {
                        if (selectedTab == BottomTab.SEARCH && navigator.currentOverlay == null) {
                            navigator.push(Overlay.SearchHistory)
                        } else {
                            clearAllOverlays()
                            selectedTab = BottomTab.SEARCH
                            scrollConnection.expand()
                        }
                    },
                    scrollConnection = scrollConnection,
                    playbackState = playbackState,
                    playerManager = playerManager,
                    onOpenNowPlaying = { playerSheetMotion.open() },
                    hazeState = activeHaze,
                    liquidBackdrop = liquidBackdrop,
                    liquidGlass = activeLiquidGlass,
                )
            }

            AppNowPlayingOverlay(
                sheetMotion = playerSheetMotion,
                isObscuredByDialog = isAnyTopDialogActive,
                playerStyle = playerStyle,
                playbackState = playbackState,
                playerManager = playerManager,
                favoriteIds = favoriteIds,
                playbackSpeed = playbackSpeed,
                crossfadeSeconds = crossfadeSeconds,
                hideVolumeBar = hideVolumeBar,
                showQualityOnPlayer = showQualityOnPlayer,
                animatedCanvas = animatedCanvas,
                onCollapse = { playerSheetMotion.close() },
                onToggleFavorite = {
                    playbackState.currentSong?.id?.let { preferencesRepository.toggleFavorite(it) }
                },
                onCrossfadeChange = { preferencesRepository.setCrossfadeSeconds(it) },
                onOpenEqualizer = {
                    playerSheetMotion.close()
                    settingsSection = com.musx.player.ui.screen.SettingsSection.PLAYBACK
                    navigator.push(Overlay.Settings)
                },
                onOpenArtist = { song ->
                    playerSheetMotion.close()
                    openArtistForSong(song)
                },
                onOpenAlbum = { song ->
                    playerSheetMotion.close()
                    openAlbumForSong(song)
                },
                localPlaylists = localPlaylists,
                onAddSongToPlaylist = { plId, s -> libraryViewModel.addSongToPlaylist(plId, s) },
                onCreatePlaylistAndAddSong = { title, s -> libraryViewModel.saveCollectionAsPlaylist(title, listOf(s)) },
            )

            AppLibraryMenuDialog(
                menuItem = libraryMenuTarget,
                pinnedPlaylists = pinnedPlaylists,
                onTogglePin = { browseId -> libraryViewModel.togglePinPlaylist(browseId) },
                onDeletePlaylist = { playlistId -> libraryViewModel.deletePlaylist(playlistId) },
                onDismiss = { libraryMenuTarget = null },
            )

            CompositionLocalProvider(
                LocalLiquidBackdrop provides (if (activeLiquidGlass) liquidBackdrop else null),
            ) {
                AppModalDialogs(
                    showSettingDialog = showSettingDialog,
                    onDismissSettingDialog = { showSettingDialog = false },
                    onOpenHistory = { navigator.push(Overlay.History) },
                    onOpenListenTogether = { navigator.push(Overlay.ListenTogether) },
                    showYouTubeLogin = showYouTubeLoginFromAppUi,
                    youTubeLoginFresh = youTubeLoginFresh,
                    onSetYouTubeLogin = { show, fresh ->
                        showYouTubeLoginFromAppUi = show
                        youTubeLoginFresh = fresh
                    },
                    selectedSongForMenu = selectedSongForMenu,
                    selectedSpeedDialItemForMenu = selectedSpeedDialItemForMenu,
                    onDismissSongMenu = {
                        selectedSongForMenu = null
                        selectedSpeedDialItemForMenu = null
                    },
                    youtubeAccount = youtubeAccount,
                    youtubeAccounts = youtubeAccounts,
                    accountChannels = accountChannels,
                    isChannelsLoading = isChannelsLoading,
                    onAccountChannelsChange = { accountChannels = it },
                    onChannelsLoadingChange = { isChannelsLoading = it },
                    favoriteIds = favoriteIds,
                    listenHistory = listenHistory,
                    youTubeRepository = youTubeRepository,
                    preferencesRepository = preferencesRepository,
                    playerManager = playerManager,
                    recommendationEngine = recommendationEngine,
                    homeViewModel = homeViewModel,
                    onOpenSettings = { section ->
                        settingsSection = section
                        navigator.push(Overlay.Settings)
                    },
                    onGoToAlbum = openAlbumForSong,
                    onGoToArtist = openArtistForSong,
                    onAddToPlaylist = { song -> songsForPlaylistPicker = listOf(song) },
                    hasUpdate = updateState.info != null,
                    hazeState = activeHaze,
                    reduceBlur = reduceBlur,
                )

                songsForPlaylistPicker?.let { pickedSongs ->
                    Box(Modifier.fillMaxSize().zIndex(4f)) {
                        com.musx.player.ui.player.AddToPlaylistSheet(
                            songs = pickedSongs,
                            playlists = localPlaylists,
                            onSelectPlaylist = { pl -> libraryViewModel.addSongsToPlaylist(pl.id, pickedSongs) },
                            onCreatePlaylist = { title -> libraryViewModel.saveCollectionAsPlaylist(title, pickedSongs) },
                            onDismiss = { songsForPlaylistPicker = null },
                            hazeState = activeHaze,
                        )
                    }
                }

                if (showSpotifyImportDialog) {
                    com.musx.player.ui.screen.SpotifyImportDialog(
                        state = spotifyImportState,
                        onDismiss = { showSpotifyImportDialog = false },
                        onImport = { playlist -> libraryViewModel.importSpotifyPlaylist(playlist) },
                        onRetry = { libraryViewModel.loadSpotifyPlaylists() },
                    )
                }
            }

            BackHandler(enabled = songsForPlaylistPicker != null) {
                songsForPlaylistPicker = null
            }

            // Top-dialog BackHandlers sit last in composition order so active
            // dialogs always intercept Back before the player or underlying screens.
            BackHandler(enabled = libraryMenuTarget != null) {
                libraryMenuTarget = null
            }
            BackHandler(enabled = selectedSongForMenu != null && libraryMenuTarget == null) {
                selectedSongForMenu = null
            }
            BackHandler(enabled = showYouTubeLoginFromAppUi && selectedSongForMenu == null && libraryMenuTarget == null) {
                showYouTubeLoginFromAppUi = false
            }
            BackHandler(enabled = showSettingDialog && selectedSongForMenu == null && libraryMenuTarget == null && !showYouTubeLoginFromAppUi) {
                showSettingDialog = false
            }

            CompositionLocalProvider(
                LocalLiquidBackdrop provides (if (activeLiquidGlass) liquidBackdrop else null),
            ) {
                com.musx.player.ui.component.UpdateOverlay(
                    state = updateState,
                    backdrop = liquidBackdrop,
                    hazeState = activeHaze,
                    liquidGlass = activeLiquidGlass,
                    reduceBlur = reduceBlur,
                )
            }

            BackHandler(enabled = updateState.visible) {
                if (!updateState.downloading) updateState.dismiss()
            }
        }
        }
        }
    }
}

private enum class BottomDockMode {
    NAV_BAR,
    STANDALONE_PLAYER,
    HIDDEN,
}

private fun appDestinationTransition(
    initial: AppDestination,
    target: AppDestination,
): ContentTransform {
    val flatTabs = initial is AppDestination.Tab &&
        target is AppDestination.Tab &&
        initial.tab != BottomTab.SEARCH &&
        target.tab != BottomTab.SEARCH
    val libraryShowAllSwap =
        (initial is AppDestination.Tab && initial.tab == BottomTab.LIBRARY &&
            target is AppDestination.Route && target.overlay is Overlay.LibraryShowAll) ||
            (target is AppDestination.Tab && target.tab == BottomTab.LIBRARY &&
                initial is AppDestination.Route && initial.overlay is Overlay.LibraryShowAll)
    val searchHistoryEnter = target is AppDestination.Route && target.overlay is Overlay.SearchHistory
    val searchHistoryExit = initial is AppDestination.Route && initial.overlay is Overlay.SearchHistory
    return when {
        flatTabs || libraryShowAllSwap -> EnterTransition.None togetherWith ExitTransition.None
        searchHistoryEnter -> musxSearchInputTransition(entering = true)
        searchHistoryExit -> musxSearchInputTransition(entering = false)
        else -> musxPageCrossfade()
    }
}

@Composable
private fun BoxScope.AppBottomDock(
    showNavBar: Boolean,
    showDockSearchButton: Boolean,
    showStandaloneMiniPlayer: Boolean,
    isCoveredByPlayer: Boolean,
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    onDockHomeClick: () -> Unit,
    onDockSearchClick: () -> Unit,
    scrollConnection: com.musx.player.ui.component.floatingtabbar.FloatingTabBarScrollConnection,
    playbackState: com.musx.player.data.model.MusxPlaybackState,
    playerManager: PlayerManager,
    onOpenNowPlaying: () -> Unit,
    hazeState: HazeState?,
    liquidBackdrop: Backdrop?,
    liquidGlass: Boolean,
) {
    val dockMode = when {
        showNavBar -> BottomDockMode.NAV_BAR
        showStandaloneMiniPlayer && playbackState.currentSong != null -> BottomDockMode.STANDALONE_PLAYER
        else -> BottomDockMode.HIDDEN
    }
    val scrimHeight = com.musx.player.ui.component.rememberBottomDockScrimHeight(
        showNavBar = dockMode == BottomDockMode.NAV_BAR,
        hasSong = playbackState.currentSong != null && dockMode != BottomDockMode.HIDDEN,
    )
    val scrimBaseColor = MusxTheme.colors.background
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .graphicsLayer { alpha = if (isCoveredByPlayer) 0f else 1f },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (dockMode != BottomDockMode.HIDDEN && scrimHeight > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(scrimHeight)
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.38f to scrimBaseColor.copy(alpha = 0.52f),
                            0.78f to scrimBaseColor.copy(alpha = 0.84f),
                            1.00f to scrimBaseColor.copy(alpha = 0.94f),
                        )
                    )
            )
        }
        AnimatedContent(
            targetState = dockMode,
            transitionSpec = {
                when {
                    targetState == BottomDockMode.HIDDEN ->
                        EnterTransition.None togetherWith
                            fadeOut(tween(150, easing = MusxSheetEasing))
                    initialState == BottomDockMode.HIDDEN ->
                        fadeIn(tween(180, easing = MusxSheetEasing)) togetherWith
                            ExitTransition.None
                    else -> musxPageCrossfade(enterMs = 200, exitMs = 160)
                }
            },
            contentAlignment = Alignment.BottomCenter,
            label = "appBottomDock",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) { mode ->
            when (mode) {
                BottomDockMode.NAV_BAR -> {
                    AppFloatingNavBar(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        scrollConnection = scrollConnection,
                        showPlayerAccessory = playbackState.currentSong != null,
                        currentSong = playbackState.currentSong,
                        isPlaying = playbackState.isPlaying,
                        isBuffering = playbackState.isBuffering,
                        progress = playbackState.progress,
                        onPlayPauseClick = { playerManager.playPause() },
                        onSkipNextClick = { playerManager.skipNext() },
                        onSkipPreviousClick = { playerManager.skipPrevious() },
                        onAccessoryClick = onOpenNowPlaying,
                        hazeState = hazeState,
                        liquidBackdrop = liquidBackdrop,
                        liquidGlass = liquidGlass,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BottomDockMode.STANDALONE_PLAYER -> {
                    val currentSong = playbackState.currentSong
                    if (currentSong != null) {
                        FloatingStandaloneMiniPlayer(
                            currentSong = currentSong,
                            isPlaying = playbackState.isPlaying,
                            isBuffering = playbackState.isBuffering,
                            progress = playbackState.progress,
                            onPlayPauseClick = { playerManager.playPause() },
                            onSkipNextClick = { playerManager.skipNext() },
                            onSkipPreviousClick = { playerManager.skipPrevious() },
                            onClick = onOpenNowPlaying,
                            hazeState = hazeState,
                            liquidBackdrop = liquidBackdrop,
                            liquidGlass = liquidGlass,
                            onHomeClick = if (!showNavBar) onDockHomeClick else null,
                            onSearchClick = if (showDockSearchButton) onDockSearchClick else null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                BottomDockMode.HIDDEN -> Unit
            }
        }
    }
}

private class OverlayRectCache {
    var miniPill: Rect? = null
    var miniArt: Rect? = null
    var playerArt: Rect? = null

    fun resolveMiniPill(dock: MusxPlayerDock, containerSize: Size, density: Density): Rect {
        dock.miniPillRect()?.let { miniPill = it }
        return miniPill ?: with(density) {
            val gutter = 20.dp.toPx()
            val height = 56.dp.toPx()
            val bottom = containerSize.height - 84.dp.toPx()
            Rect(gutter, (bottom - height).coerceAtLeast(0f), (containerSize.width - gutter).coerceAtLeast(gutter + 1f), bottom)
        }
    }

    fun resolveMiniArt(dock: MusxPlayerDock): Rect? {
        dock.miniArtRect()?.let { miniArt = it }
        return miniArt
    }

    fun resolvePlayerArt(dock: MusxPlayerDock): Rect? {
        dock.playerArtRect()?.let { playerArt = it }
        return playerArt
    }
}

@Composable
private fun AppNowPlayingOverlay(
    sheetMotion: MusxPlayerSheetMotion,
    isObscuredByDialog: Boolean,
    playerStyle: PlayerStyle,
    playbackState: com.musx.player.data.model.MusxPlaybackState,
    playerManager: PlayerManager,
    favoriteIds: Set<String>,
    playbackSpeed: Float,
    crossfadeSeconds: Int,
    hideVolumeBar: Boolean,
    showQualityOnPlayer: Boolean,
    animatedCanvas: Boolean,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenArtist: ((Song) -> Unit)? = null,
    onOpenAlbum: ((Song) -> Unit)? = null,
    localPlaylists: List<com.musx.player.data.model.UserPlaylist> = emptyList(),
    onAddSongToPlaylist: ((String, Song) -> Unit)? = null,
    onCreatePlaylistAndAddSong: ((String, Song) -> Unit)? = null,
) {
    val song = playbackState.currentSong ?: return
    if (!sheetMotion.isVisible) return

    // Registered inside the overlay (after AnimatedContent and main navigation) so
    // an expanded player always intercepts Back before any screen underneath.
    // Sub-views and drawers inside the player compose deeper and run ahead of this.
    BackHandler(enabled = sheetMotion.isExpanded && !isObscuredByDialog) {
        onCollapse()
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val dock = sheetMotion.dock
    val rectCache = remember { OverlayRectCache() }
    val appleBgColor = Color(0xFF121216)
    val classicBgColor = MusxTheme.colors.background

    val onShare: () -> Unit = { shareSong(context, song) }
    val isFavorite = favoriteIds.contains(song.id)

    val dynamicSheetShape = remember(sheetMotion, rectCache, density) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, d: Density): Outline {
                val p = sheetMotion.progress.coerceIn(0f, 1f)
                val full = Rect(0f, 0f, size.width, size.height)
                if (p >= 0.999f) return Outline.Rectangle(full)
                val pill = rectCache.resolveMiniPill(dock, size, d)
                val currentRect = pill.lerpTo(full, p)
                val cornerPx = with(d) { dock.miniPillCorner().toPx() } * (1f - p)
                return Outline.Rounded(
                    RoundRect(
                        left = currentRect.left,
                        top = currentRect.top,
                        right = currentRect.right,
                        bottom = currentRect.bottom,
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(2f)
            .drawBehind {
                val p = sheetMotion.progress.coerceIn(0f, 1f)
                if (p in 0.001f..0.999f) {
                    drawRect(Color.Black.copy(alpha = 0.45f * p))
                }
            }
            .then(
                if (sheetMotion.isExpanded || sheetMotion.dragging) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                } else {
                    Modifier
                }
            )
    ) {
        // 1. Morphing sheet container expanding out of mini-player bounds to full screen.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = sheetMotion.progress.coerceIn(0f, 1f)
                    if (p < 0.999f) {
                        shape = dynamicSheetShape
                        clip = true
                        alpha = (p / 0.16f).coerceIn(0f, 1f)
                    } else {
                        clip = false
                        alpha = 1f
                    }
                }
                .drawBehind {
                    drawRect(if (playerStyle == PlayerStyle.APPLE) appleBgColor else classicBgColor)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = sheetMotion.progress.coerceIn(0f, 1f)
                        if (p < 0.999f) {
                            alpha = ((p - 0.10f) / 0.50f).coerceIn(0f, 1f)
                            val s = 0.90f + 0.10f * p
                            scaleX = s
                            scaleY = s
                            val full = Rect(0f, 0f, size.width, size.height)
                            val pill = rectCache.resolveMiniPill(dock, size, density)
                            val currentRect = pill.lerpTo(full, p)
                            translationY = (currentRect.center.y - size.height / 2f) * 0.28f
                        } else {
                            alpha = 1f
                            scaleX = 1f
                            scaleY = 1f
                            translationY = 0f
                        }
                    }
                    .onGloballyPositioned { dock.reportPlayerRoot(it) }
            ) {
                if (playerStyle == PlayerStyle.APPLE) {
                    AppleStyledPlayerScreen(
                        state = playbackState,
                        onCollapse = onCollapse,
                        onPlayPause = { playerManager.playPause() },
                        onSkipNext = { playerManager.skipNext() },
                        onSkipPrevious = { playerManager.skipPrevious() },
                        onSeekTo = { playerManager.seekTo(it) },
                        onToggleShuffle = { playerManager.toggleShuffle() },
                        onCycleRepeat = { playerManager.cycleRepeatMode() },
                        onSelectQueueSong = { s, q -> playerManager.playSong(s, q) },
                        onJumpTo = { playerManager.jumpToQueueItem(it) },
                        onRemoveFromQueue = { playerManager.removeFromQueue(it) },
                        onMoveInQueue = { from, to -> playerManager.moveInQueue(from, to) },
                        onClearQueue = { playerManager.clearUserQueue() },
                        isFavorite = isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        playbackSpeed = playbackSpeed,
                        onPlaybackSpeedChange = { playerManager.setPlaybackSpeed(it) },
                        crossfadeSeconds = crossfadeSeconds,
                        onCrossfadeChange = onCrossfadeChange,
                        onToggleAutoplay = { playerManager.toggleAutoplay() },
                        onShare = onShare,
                        onOpenEqualizer = onOpenEqualizer,
                        hideVolumeBar = hideVolumeBar,
                        showQualityOnPlayer = showQualityOnPlayer,
                        animatedCanvas = animatedCanvas,
                        localPlaylists = localPlaylists,
                        onAddToPlaylist = onAddSongToPlaylist,
                        onCreatePlaylistAndAdd = onCreatePlaylistAndAddSong,
                    )
                } else {
                    NowPlayingScreen(
                        state = playbackState,
                        onCollapse = onCollapse,
                        onPlayPause = { playerManager.playPause() },
                        onSkipNext = { playerManager.skipNext() },
                        onSkipPrevious = { playerManager.skipPrevious() },
                        onSeekTo = { playerManager.seekTo(it) },
                        onToggleShuffle = { playerManager.toggleShuffle() },
                        onCycleRepeat = { playerManager.cycleRepeatMode() },
                        onSelectQueueSong = { s, q -> playerManager.playSong(s, q) },
                        onJumpTo = { playerManager.jumpToQueueItem(it) },
                        onRemoveFromQueue = { playerManager.removeFromQueue(it) },
                        onMoveInQueue = { from, to -> playerManager.moveInQueue(from, to) },
                        onClearQueue = { playerManager.clearUserQueue() },
                        isFavorite = isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        playbackSpeed = playbackSpeed,
                        onPlaybackSpeedChange = { playerManager.setPlaybackSpeed(it) },
                        crossfadeSeconds = crossfadeSeconds,
                        onCrossfadeChange = onCrossfadeChange,
                        onToggleAutoplay = { playerManager.toggleAutoplay() },
                        onShare = onShare,
                        onOpenEqualizer = onOpenEqualizer,
                        showQualityOnPlayer = showQualityOnPlayer,
                        animatedCanvas = animatedCanvas,
                        localPlaylists = localPlaylists,
                        onAddToPlaylist = onAddSongToPlaylist,
                        onCreatePlaylistAndAdd = onCreatePlaylistAndAddSong,
                        onArtistClick = onOpenArtist?.let { action -> { action(song) } },
                        onAlbumClick = onOpenAlbum?.let { action -> { action(song) } },
                    )
                }
            }
        }

        // 2. Flying artwork bridge outside the sheet fade so the cover travels cleanly
        // between the mini-player's square cover and the full-screen player artwork.
        val flyP = sheetMotion.progress
        if (flyP in 0.002f..0.992f && sheetMotion.canFlyArtwork) {
            val edgeFade = dock.playerArtEdgeFade
            val flyingCornerShape = remember(dock, sheetMotion, density) {
                object : Shape {
                    override fun createOutline(size: Size, layoutDirection: LayoutDirection, d: Density): Outline {
                        val p = sheetMotion.progress.coerceIn(0f, 1f)
                        val startCorner = with(d) { dock.miniArtCorner().toPx() }
                        val endCorner = with(d) { dock.playerArtCorner().toPx() }
                        val radius = startCorner + (endCorner - startCorner) * p
                        return Outline.Rounded(
                            RoundRect(0f, 0f, size.width, size.height, radius, radius)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .layout { measurable, _ ->
                        val p = sheetMotion.progress.coerceIn(0f, 1f)
                        val start = rectCache.resolveMiniArt(dock)
                        val end = rectCache.resolvePlayerArt(dock)
                        if (start == null || end == null) {
                            val zero = measurable.measure(Constraints.fixed(0, 0))
                            return@layout layout(0, 0) { zero.place(0, 0) }
                        }
                        val rect = start.lerpTo(end, p)
                        val w = rect.width.toInt().coerceAtLeast(1)
                        val h = rect.height.toInt().coerceAtLeast(1)
                        val placeable = measurable.measure(Constraints.fixed(w, h))
                        layout(0, 0) {
                            placeable.place(rect.left.toInt(), rect.top.toInt())
                        }
                    }
                    .graphicsLayer {
                        shape = flyingCornerShape
                        clip = true
                        compositingStrategy = if (edgeFade) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        if (edgeFade) {
                            val p = sheetMotion.progress.coerceIn(0f, 1f)
                            if (p > 0.05f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Black,
                                            0.70f to Color.Black,
                                            0.88f to Color.Black.copy(alpha = 1f - 0.6f * p),
                                            1.00f to Color.Black.copy(alpha = 1f - p),
                                        ),
                                        startY = 0f,
                                        endY = size.height,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                    }
            ) {
                if (!song.artworkUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = song.artworkUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CoverPlaceholder(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun AppLibraryMenuDialog(
    menuItem: com.musx.player.data.model.ShelfItem?,
    pinnedPlaylists: List<String>,
    onTogglePin: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (menuItem == null) return
    val browseId = menuItem.browseId
    val isLocalPlaylist = browseId?.startsWith(LOCAL_PLAYLIST_PREFIX) == true
    val isPinned = browseId != null && browseId in pinnedPlaylists
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            androidx.compose.material3.Text(
                text = menuItem.title,
                style = MusxTheme.typography.titleMedium,
                color = MusxTheme.colors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                if (browseId != null) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            onTogglePin(browseId)
                            onDismiss()
                        }
                    ) {
                        androidx.compose.material3.Text(
                            text = stringResource(if (isPinned) R.string.library_unpin else R.string.library_pin),
                            color = MusxTheme.colors.textPrimary,
                        )
                    }
                }
                if (isLocalPlaylist) {
                    val playlistId = browseId.removePrefix(LOCAL_PLAYLIST_PREFIX)
                    androidx.compose.material3.TextButton(
                        onClick = {
                            onDeletePlaylist(playlistId)
                            onDismiss()
                        }
                    ) {
                        androidx.compose.material3.Text(
                            text = stringResource(R.string.library_delete_playlist),
                            color = MusxTheme.colors.error,
                        )
                    }
                }
            }
        },
                confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                androidx.compose.material3.Text(
                    text = stringResource(R.string.action_close),
                    color = MusxTheme.colors.accent,
                )
            }
        },
    )
}

@Composable
private fun AppSettingsRoute(
    preferencesRepository: PreferencesRepository,
    playerManager: PlayerManager,
    updateState: com.musx.player.data.update.UpdateState,
    settingsSection: com.musx.player.ui.screen.SettingsSection?,
    onSectionChange: (com.musx.player.ui.screen.SettingsSection?) -> Unit,
    handleBack: Boolean,
    onBack: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    sectionListState: androidx.compose.foundation.lazy.LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenRemoteSources: () -> Unit,
    onOpenAppIcon: () -> Unit,
    onClearFavorites: () -> Unit,
    onClearListeningHistory: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    val themeMode by preferencesRepository.themeMode.collectAsStateWithLifecycle()
    val appIconType by preferencesRepository.appIconType.collectAsStateWithLifecycle()
    val playerStyle by preferencesRepository.playerStyle.collectAsStateWithLifecycle()
    val pauseOnHeadset by preferencesRepository.pauseOnHeadsetDisconnect.collectAsStateWithLifecycle()
    val handleAudioFocus by preferencesRepository.handleAudioFocus.collectAsStateWithLifecycle()
    val reduceBlur by preferencesRepository.reduceBlur.collectAsStateWithLifecycle()
    val liquidGlass by preferencesRepository.liquidGlass.collectAsStateWithLifecycle()
    val homeAmbientGradient by preferencesRepository.homeAmbientGradient.collectAsStateWithLifecycle()
    val disableNavbarShrink by preferencesRepository.disableNavbarShrink.collectAsStateWithLifecycle()
    val hideVolumeBar by preferencesRepository.hideVolumeBar.collectAsStateWithLifecycle()
    val showQualityOnPlayer by preferencesRepository.showQualityOnPlayer.collectAsStateWithLifecycle()
    val animatedCanvas by preferencesRepository.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by preferencesRepository.canvasOverCellular.collectAsStateWithLifecycle()
    val playbackSpeed by preferencesRepository.playbackSpeed.collectAsStateWithLifecycle()
    val crossfadeSeconds by preferencesRepository.crossfadeSeconds.collectAsStateWithLifecycle()
    val skipSilence by preferencesRepository.skipSilence.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by preferencesRepository.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val audioQuality by preferencesRepository.audioQuality.collectAsStateWithLifecycle()
    val dataSaver by preferencesRepository.dataSaver.collectAsStateWithLifecycle()
    val wifiOnlyStreaming by preferencesRepository.wifiOnlyStreaming.collectAsStateWithLifecycle()
    val showCacheFolder by preferencesRepository.showCacheFolder.collectAsStateWithLifecycle()
    val youtubeAccount by preferencesRepository.youtubeAccount.collectAsStateWithLifecycle()
    val youtubeAccounts by preferencesRepository.youtubeAccounts.collectAsStateWithLifecycle()
    val spotifyConnected by preferencesRepository.spotifyConnected.collectAsStateWithLifecycle()
    val showSpotifyInFeed by preferencesRepository.showSpotifyInFeed.collectAsStateWithLifecycle()
    val hideSpeedDial by preferencesRepository.hideSpeedDial.collectAsStateWithLifecycle()
    val hideDailyDiscover by preferencesRepository.hideDailyDiscover.collectAsStateWithLifecycle()
    val hideForgottenFavorites by preferencesRepository.hideForgottenFavorites.collectAsStateWithLifecycle()
    val hideHomeVideos by preferencesRepository.hideHomeVideos.collectAsStateWithLifecycle()
    val hideRecentsShelf by preferencesRepository.hideRecentsShelf.collectAsStateWithLifecycle()
    val hideLiveShelves by preferencesRepository.hideLiveShelves.collectAsStateWithLifecycle()
    val hideGuestQuickPicks by preferencesRepository.hideGuestQuickPicks.collectAsStateWithLifecycle()
    val hideDuplicateShelves by preferencesRepository.hideDuplicateShelves.collectAsStateWithLifecycle()
    val hideSignInBanner by preferencesRepository.hideSignInBanner.collectAsStateWithLifecycle()
    val filterNonMusicAudio by preferencesRepository.filterNonMusicAudio.collectAsStateWithLifecycle()
    val filterAiContent by preferencesRepository.filterAiContent.collectAsStateWithLifecycle()
    val hideYouTubeUploads by preferencesRepository.hideYouTubeUploads.collectAsStateWithLifecycle()
    val incognitoMode by preferencesRepository.incognitoMode.collectAsStateWithLifecycle()
    val autoplay by preferencesRepository.autoplay.collectAsStateWithLifecycle()
    val autoUpdateCheck by preferencesRepository.autoUpdateCheck.collectAsStateWithLifecycle()
    val equalizerEnabled by preferencesRepository.equalizerEnabled.collectAsStateWithLifecycle()
    val equalizerPreset by preferencesRepository.equalizerPreset.collectAsStateWithLifecycle()
    val spatialAudio by preferencesRepository.spatialAudio.collectAsStateWithLifecycle()
    val loudnessNormalization by preferencesRepository.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by preferencesRepository.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val authStore = remember(context) {
        (context.applicationContext as com.musx.player.App).graph.authStore
    }
    val listenBrainzEnabled by preferencesRepository.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by preferencesRepository.listenBrainzToken.collectAsStateWithLifecycle()
    val lastFmEnabled by preferencesRepository.lastFmEnabled.collectAsStateWithLifecycle()
    val lastFmPrimaryArtistOnly by preferencesRepository.lastFmPrimaryArtistOnly.collectAsStateWithLifecycle()
    val lastFmSession by authStore.lastFmSession.collectAsStateWithLifecycle()
    val audioCacheLimitBytes by preferencesRepository.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val audioCacheUsedBytes by com.musx.player.playback.AudioCache.currentCacheBytes.collectAsStateWithLifecycle()

    SettingsScreen(
        selectedSection = settingsSection,
        onSectionChange = onSectionChange,
        handleBack = handleBack,
        onBack = onBack,
        listState = listState,
        sectionListState = sectionListState,
        contentPadding = PaddingValues(
            start = MusxScreenInset,
            end = MusxScreenInset,
            top = topBarStatusInset() + 14.dp,
            bottom = bottomPadding
        ),
        currentThemeMode = themeMode,
        onThemeModeChange = { preferencesRepository.setThemeMode(it) },
        currentAppIcon = appIconType,
        onOpenAppIcon = onOpenAppIcon,
        currentPlayerStyle = playerStyle,
        onPlayerStyleChange = { preferencesRepository.setPlayerStyle(it) },
        pauseOnHeadset = pauseOnHeadset,
        onPauseOnHeadsetChange = { preferencesRepository.setPauseOnHeadsetDisconnect(it) },
        handleAudioFocus = handleAudioFocus,
        onHandleAudioFocusChange = { preferencesRepository.setHandleAudioFocus(it) },
        playbackSpeed = playbackSpeed,
        onPlaybackSpeedChange = { preferencesRepository.setPlaybackSpeed(it) },
        skipSilence = skipSilence,
        onSkipSilenceChange = { preferencesRepository.setSkipSilence(it) },
        stopOnTaskRemoved = stopOnTaskRemoved,
        onStopOnTaskRemovedChange = { preferencesRepository.setStopOnTaskRemoved(it) },
        onStopPlayback = { playerManager.stop() },
        reduceBlur = reduceBlur,
        onReduceBlurChange = { preferencesRepository.setReduceBlur(it) },
        liquidGlass = liquidGlass,
        onLiquidGlassChange = { preferencesRepository.setLiquidGlass(it) },
        homeAmbientGradient = homeAmbientGradient,
        onHomeAmbientGradientChange = { preferencesRepository.setHomeAmbientGradient(it) },
        disableNavbarShrink = disableNavbarShrink,
        onDisableNavbarShrinkChange = { preferencesRepository.setDisableNavbarShrink(it) },
        hideVolumeBar = hideVolumeBar,
        onHideVolumeBarChange = { preferencesRepository.setHideVolumeBar(it) },
        showQualityOnPlayer = showQualityOnPlayer,
        onShowQualityOnPlayerChange = { preferencesRepository.setShowQualityOnPlayer(it) },
        animatedCanvas = animatedCanvas,
        onAnimatedCanvasChange = { preferencesRepository.setAnimatedCanvas(it) },
        canvasOverCellular = canvasOverCellular,
        onCanvasOverCellularChange = { preferencesRepository.setCanvasOverCellular(it) },
        onClearSearchHistory = { preferencesRepository.clearRecentSearches() },
        onClearListeningHistory = onClearListeningHistory,
        onOpenRemoteSources = onOpenRemoteSources,
        audioQuality = audioQuality,
        onAudioQualityChange = { preferencesRepository.setAudioQuality(it) },
        dataSaver = dataSaver,
        onDataSaverChange = { preferencesRepository.setDataSaver(it) },
        wifiOnlyStreaming = wifiOnlyStreaming,
        onWifiOnlyStreamingChange = { preferencesRepository.setWifiOnlyStreaming(it) },
        showCacheFolder = showCacheFolder,
        onShowCacheFolderChange = { preferencesRepository.setShowCacheFolder(it) },
        onClearFavorites = onClearFavorites,
        onExportBackup = onExportBackup,
        onImportBackup = onImportBackup,
        youtubeAccount = youtubeAccount,
        youtubeAccounts = youtubeAccounts,
        onYouTubeLogin = { preferencesRepository.saveYouTubeAccount(it) },
        onYouTubeSignOut = { preferencesRepository.signOutYouTube() },
        onYouTubeSwitchAccount = { preferencesRepository.switchYouTubeAccount(it) },
        onYouTubeRemoveAccount = { preferencesRepository.removeYouTubeAccount(it) },
        spotifyConnected = spotifyConnected,
        onSpotifyConnect = { preferencesRepository.saveSpotifyCookie(it) },
        onSpotifyDisconnect = { preferencesRepository.signOutSpotify() },
        showSpotifyInFeed = showSpotifyInFeed,
        onShowSpotifyInFeedChange = { preferencesRepository.setShowSpotifyInFeed(it) },
        hideHomeVideos = hideHomeVideos,
        onHideHomeVideosChange = { preferencesRepository.setHideHomeVideos(it) },
        hideRecentsShelf = hideRecentsShelf,
        onHideRecentsShelfChange = { preferencesRepository.setHideRecentsShelf(it) },
        hideLiveShelves = hideLiveShelves,
        onHideLiveShelvesChange = { preferencesRepository.setHideLiveShelves(it) },
        hideGuestQuickPicks = hideGuestQuickPicks,
        onHideGuestQuickPicksChange = { preferencesRepository.setHideGuestQuickPicks(it) },
        hideDuplicateShelves = hideDuplicateShelves,
        onHideDuplicateShelvesChange = { preferencesRepository.setHideDuplicateShelves(it) },
        hideSignInBanner = hideSignInBanner,
        onHideSignInBannerChange = { preferencesRepository.setHideSignInBanner(it) },
        equalizerEnabled = equalizerEnabled,
        onEqualizerEnabledChange = { preferencesRepository.setEqualizerEnabled(it) },
        equalizerPreset = equalizerPreset,
        onEqualizerPresetChange = { preferencesRepository.setEqualizerPreset(it) },
        spatialAudio = spatialAudio,
        onSpatialAudioChange = { preferencesRepository.setSpatialAudio(it) },
        loudnessNormalization = loudnessNormalization,
        onLoudnessNormalizationChange = { preferencesRepository.setLoudnessNormalization(it) },
        loudnessOffOnSpeaker = loudnessOffOnSpeaker,
        onLoudnessOffOnSpeakerChange = { preferencesRepository.setLoudnessOffOnSpeaker(it) },
        listenBrainzEnabled = listenBrainzEnabled,
        onListenBrainzEnabledChange = { preferencesRepository.setListenBrainzEnabled(it) },
        listenBrainzToken = listenBrainzToken,
        onListenBrainzTokenChange = { preferencesRepository.setListenBrainzToken(it) },
        lastFmEnabled = lastFmEnabled,
        onLastFmEnabledChange = { preferencesRepository.setLastFmEnabled(it) },
        lastFmPrimaryArtistOnly = lastFmPrimaryArtistOnly,
        onLastFmPrimaryArtistOnlyChange = { preferencesRepository.setLastFmPrimaryArtistOnly(it) },
        lastFmSession = lastFmSession,
        onSaveLastFmSession = { session -> authStore.saveLastFmSession(session) },
        onSignOutLastFm = { authStore.signOutLastFm() },
        audioCacheLimitBytes = audioCacheLimitBytes,
        onAudioCacheLimitBytesChange = { preferencesRepository.setAudioCacheLimitBytes(it) },
        audioCacheUsedBytes = audioCacheUsedBytes,
        onClearAudioCache = {
            com.musx.player.playback.AudioCache.clear()
        },
        filterNonMusicAudio = filterNonMusicAudio,
        onFilterNonMusicAudioChange = { preferencesRepository.setFilterNonMusicAudio(it) },
        filterAiContent = filterAiContent,
        onFilterAiContentChange = { preferencesRepository.setFilterAiContent(it) },
        hideYouTubeUploads = hideYouTubeUploads,
        onHideYouTubeUploadsChange = { preferencesRepository.setHideYouTubeUploads(it) },
        incognitoMode = incognitoMode,
        onIncognitoModeChange = { preferencesRepository.setIncognitoMode(it) },
        autoplay = autoplay,
        onAutoplayChange = { preferencesRepository.setAutoplay(it) },
        crossfadeSeconds = crossfadeSeconds,
        onCrossfadeSecondsChange = { preferencesRepository.setCrossfadeSeconds(it) },
        isCheckingUpdate = updateState.checking,
        updateStatusMessage = updateState.statusMessage,
        updateStatusIsError = updateState.statusIsError,
        hasAvailableUpdate = updateState.info != null,
        autoUpdateCheck = autoUpdateCheck,
        onAutoUpdateCheckChange = { preferencesRepository.setAutoUpdateCheck(it) },
        onCheckUpdate = { updateState.check(manual = true) },
        onOpenAvailableUpdate = { updateState.show() },
    )
}

@Composable
private fun AppModalDialogs(
    showSettingDialog: Boolean,
    onDismissSettingDialog: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenListenTogether: () -> Unit,
    showYouTubeLogin: Boolean,
    youTubeLoginFresh: Boolean,
    onSetYouTubeLogin: (Boolean, Boolean) -> Unit,
    selectedSongForMenu: Song?,
    selectedSpeedDialItemForMenu: SpeedDialItem?,
    onDismissSongMenu: () -> Unit,
    youtubeAccount: com.musx.player.data.model.YouTubeAccount?,
    youtubeAccounts: List<com.musx.player.data.model.YouTubeAccount>,
    accountChannels: List<AccountChannel>,
    isChannelsLoading: Boolean,
    onAccountChannelsChange: (List<AccountChannel>) -> Unit,
    onChannelsLoadingChange: (Boolean) -> Unit,
    favoriteIds: Set<String>,
    listenHistory: List<Song>,
    youTubeRepository: YouTubeRepository,
    preferencesRepository: PreferencesRepository,
    playerManager: PlayerManager,
    recommendationEngine: RecommendationEngine,
    homeViewModel: HomeViewModel,
    onOpenSettings: (com.musx.player.ui.screen.SettingsSection?) -> Unit,
    onGoToAlbum: ((Song) -> Unit)? = null,
    onGoToArtist: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((Song) -> Unit)? = null,
    hasUpdate: Boolean = false,
    hazeState: HazeState?,
    reduceBlur: Boolean,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(showSettingDialog, youtubeAccount) {
        if (showSettingDialog && youtubeAccount != null && accountChannels.isEmpty()) {
            onChannelsLoadingChange(true)
            onAccountChannelsChange(youTubeRepository.accountChannels())
            onChannelsLoadingChange(false)
        }
    }
    SettingDialoge(
        visible = showSettingDialog,
        onDismissRequest = onDismissSettingDialog,
        account = youtubeAccount,
        accounts = youtubeAccounts,
        channels = accountChannels,
        isChannelsLoading = isChannelsLoading,
        onSelectAccount = { acc ->
            preferencesRepository.switchYouTubeAccount(acc)
            onAccountChannelsChange(emptyList())
            coroutineScope.launch {
                onChannelsLoadingChange(true)
                onAccountChannelsChange(youTubeRepository.accountChannels())
                onChannelsLoadingChange(false)
            }
        },
        onSelectChannel = { channel -> preferencesRepository.selectChannel(channel) },
        onRequestLoadChannels = {
            coroutineScope.launch {
                onChannelsLoadingChange(true)
                onAccountChannelsChange(youTubeRepository.accountChannels())
                onChannelsLoadingChange(false)
            }
        },
        onAddAccountClick = {
            onDismissSettingDialog()
            onSetYouTubeLogin(true, true)
        },
        onHistoryClick = {
            onDismissSettingDialog()
            onOpenHistory()
        },
        onListenTogetherClick = {
            onDismissSettingDialog()
            onOpenListenTogether()
        },
        onSettingsClick = {
            onDismissSettingDialog()
            onOpenSettings(null)
        },
        onAboutClick = {
            onDismissSettingDialog()
            onOpenSettings(com.musx.player.ui.screen.SettingsSection.ABOUT)
        },
        onSignOutClick = {
            preferencesRepository.signOutYouTube()
            onAccountChannelsChange(emptyList())
        },
        hasUpdate = hasUpdate,
        hazeState = hazeState,
        reduceBlur = reduceBlur
    )

    if (showYouTubeLogin) {
        Dialog(
            onDismissRequest = { onSetYouTubeLogin(false, false) },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            YouTubeLoginScreen(
                onClose = { onSetYouTubeLogin(false, false) },
                initialCookie = if (youTubeLoginFresh) null else youtubeAccount?.cookie,
                onSignedIn = { name, email, handle, avatar, cookie, visitor, sync, pageId, authUser ->
                    preferencesRepository.saveYouTubeAccount(
                        com.musx.player.data.model.YouTubeAccount(name, email, handle, cookie, visitor, sync, avatar, pageId, authUser)
                    )
                    onSetYouTubeLogin(false, false)
                }
            )
        }
    }

    selectedSongForMenu?.let { song ->
        val speedDialTarget = selectedSpeedDialItemForMenu
        val canGoToAlbum = song.album.isNotBlank() ||
            (song.playbackSourceType == com.musx.player.data.model.PlaybackSourceType.ALBUM && !song.playbackSourceId.isNullOrBlank())
        val canGoToArtist = song.artist.isNotBlank()
        SongActionsDialog(
            song = song,
            onDismiss = onDismissSongMenu,
            onPlayNow = { playerManager.playSong(song, listOf(song)) },
            onPlayNext = { playerManager.playNext(song) },
            onAddToQueue = { playerManager.addToQueue(song) },
            isFavorite = favoriteIds.contains(song.id),
            onToggleFavorite = { preferencesRepository.toggleFavorite(song.id) },
            onStartRadio = {
                coroutineScope.launch {
                    val station = recommendationEngine.freshStation(song.videoId, history = listenHistory)
                    val queue = listOf(song) + station.filter { it.videoId != song.videoId && it.id != song.id }
                    playerManager.playSong(
                        song,
                        queue,
                        com.musx.player.playback.QueueSource(song.title, com.musx.player.data.model.PlaybackSourceType.RADIO)
                    )
                }
            },
            onGoToAlbum = if (onGoToAlbum != null && canGoToAlbum) ({ onGoToAlbum(song) }) else null,
            onGoToArtist = if (onGoToArtist != null && canGoToArtist) ({ onGoToArtist(song) }) else null,
            onAddToPlaylist = onAddToPlaylist?.let { cb -> { cb(song) } },
            pinActionLabel = speedDialTarget?.let { target ->
                stringResource(if (target.isPinned) R.string.speed_dial_unpin else R.string.speed_dial_pin)
            },
            onTogglePin = speedDialTarget?.let { target ->
                { homeViewModel.togglePinSpeedDial(target.id) }
            },
            onShare = { shareSong(context, song) },
        )
    }
}

private fun shareSong(context: android.content.Context, song: Song) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            android.content.Intent.EXTRA_TEXT,
            com.musx.player.data.model.ShareLinks.shareText(song),
        )
    }
    context.startActivity(android.content.Intent.createChooser(send, null))
}

private fun shareCollection(
    context: android.content.Context,
    title: String,
    subtitle: String?,
    browseId: String,
) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            android.content.Intent.EXTRA_TEXT,
            com.musx.player.data.model.ShareLinks.shareCollectionText(title, subtitle, browseId),
        )
    }
    context.startActivity(android.content.Intent.createChooser(send, null))
}
