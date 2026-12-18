package com.musx.player.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.musx.player.R
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.ShelfLayout
import com.musx.player.data.model.Song
import com.musx.player.data.model.TopPick
import com.musx.player.data.model.TopPickKind
import com.musx.player.data.model.UiState
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.ui.player.highResArtwork
import com.musx.player.ui.player.rememberArtworkTint
import java.util.Calendar
import com.musx.player.data.model.localizeCardSubtitle
import com.musx.player.data.model.localizeShelfSubtitle
import com.musx.player.data.model.localizeShelfTitle
import com.musx.player.ui.component.COMPACT_SHELF_CARD_WIDTH
import com.musx.player.ui.component.ChipsRow
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.HomeSectionHeader
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.component.ProvideHomeSkeletonPulse
import com.musx.player.ui.component.RowMoreButton
import com.musx.player.ui.component.SHELF_CARD_WIDTH
import com.musx.player.ui.component.SearchPlayingBars
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.SignInBanner
import com.musx.player.ui.component.TopBarAccountButton
import com.musx.player.ui.component.VIDEO_ASPECT
import com.musx.player.ui.component.VIDEO_CARD_WIDTH
import com.musx.player.ui.component.artistsSkeleton
import com.musx.player.ui.component.feedMoreSkeleton
import com.musx.player.ui.component.feedSkeleton
import com.musx.player.ui.component.longPressMenuClickable
import com.musx.player.ui.component.musxCardSurface
import com.musx.player.ui.component.trackArtSize
import com.musx.player.ui.theme.MusxTheme

private const val RECENTS_TITLE = "Recents"
private const val RECENT_TRACKS_PER_COLUMN = 4

private fun List<ShelfItem>.playingItemMatcher(song: Song?): (ShelfItem) -> Boolean {
    song ?: return { false }
    if (song.videoId.isNotBlank() && any { it.videoId == song.videoId }) {
        return { it.videoId == song.videoId }
    }
    val byName = firstOrNull { it.videoId != null && it.title == song.title && it.subtitle == song.artist }
        ?: return { false }
    return { it == byName }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState = rememberLazyListState(),
    onItemClick: (ShelfItem, String, List<ShelfItem>) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    title: String? = "Listen Now",
    account: YouTubeAccount? = null,
    onAccountClick: (() -> Unit)? = null,
    onAccountSwipeProfile: ((Boolean) -> Boolean)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onOpenListenTogether: (() -> Unit)? = null,
    signedIn: Boolean = true,
    onSignIn: (() -> Unit)? = null,
    hideSignInBanner: Boolean = false,
    onDismissSignIn: (() -> Unit)? = null,
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    onShelfShowAll: ((HomeShelf) -> Unit)? = null,
    onLoadMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
    localResumeLoading: Boolean = false,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    chips: List<HomeChip> = emptyList(),
    selectedChip: HomeChip? = null,
    onChipToggle: ((HomeChip?) -> Unit)? = null,
    hideHomeVideos: Boolean = false,
    isShowingCachedFeed: Boolean = false,
    continueQueue: List<Song> = emptyList(),
    onContinueSongClick: ((Song) -> Unit)? = null,
    topPicks: List<TopPick>? = null,
    onTopPickClick: ((TopPick) -> Unit)? = null,
    ambientGradientEnabled: Boolean = true,
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var bannerDismissed by remember { mutableStateOf(false) }
    val layoutDirection = LocalLayoutDirection.current

    // Server chips replace the local category row. Returning to "All" when they
    // arrive stops the two filter paths from disagreeing about the same list.
    LaunchedEffect(chips.isNotEmpty()) {
        if (chips.isNotEmpty()) selectedCategory = "All"
    }
    LaunchedEffect(hideHomeVideos) {
        if (hideHomeVideos && selectedCategory == "Videos") selectedCategory = "All"
    }

    // Isolate mood-filtered YouTube feeds from unrelated local rails.
    val showLocalSections = selectedCategory == "All" && selectedChip == null
    val successShelves = (state as? UiState.Success)?.data
    val displayShelves = remember(successShelves, selectedCategory) {
        val raw = successShelves.orEmpty()
        when (selectedCategory) {
            "Songs" -> raw.mapNotNull { shelf ->
                val filtered = shelf.items.filter { it.videoId != null && !it.isVideo }
                if (filtered.isNotEmpty()) shelf.copy(items = filtered) else null
            }
            "Videos" -> raw.mapNotNull { shelf ->
                val filtered = shelf.items.filter { it.isVideo }
                if (filtered.isNotEmpty()) shelf.copy(items = filtered) else null
            }
            "Albums" -> raw.filter { shelf ->
                val hasAlbumBrowse = shelf.items.any {
                    it.browseId?.startsWith("MPREb_") == true ||
                        it.browseId?.startsWith("FEmusic_library_album") == true
                }
                val byTitle = shelf.title.contains("album", ignoreCase = true) ||
                    shelf.title.contains("release", ignoreCase = true)
                hasAlbumBrowse || byTitle
            }
            "Artists" -> raw.filter { shelf ->
                val hasArtistBrowse = shelf.items.any {
                    it.browseId?.startsWith("UC") == true ||
                        it.browseId?.startsWith("FEmusic_library_corpus_track_artists") == true
                }
                val byTitle = shelf.title.contains("artist", ignoreCase = true) ||
                    shelf.title.contains("similar", ignoreCase = true) ||
                    shelf.title.contains("fan", ignoreCase = true)
                hasArtistBrowse || byTitle
            }
            "Playlists" -> raw.filter { shelf ->
                shelf.title.contains("playlist", ignoreCase = true) ||
                    shelf.title.contains("mix", ignoreCase = true) ||
                    shelf.title.contains("radio", ignoreCase = true) ||
                    shelf.title.contains("station", ignoreCase = true)
            }
            else -> raw
        }
    }
    // homeArtists comes only from the YouTube feed shelves — not from similarRecommendations,
    // which are rendered separately to avoid duplicate artist rails.
    val homeArtists = remember(successShelves) {
        if (successShelves == null) return@remember emptyList()
        successShelves
            .flatMap { it.items }
            .filter { it.browseId?.startsWith("UC") == true && it.title.isNotBlank() }
            .distinctBy { it.browseId }
            .take(12)
    }

    val fallbackPickArt = remember(successShelves) {
        successShelves?.asSequence()
            ?.flatMap { it.items.asSequence() }
            ?.mapNotNull { it.thumbnailUrl }
            ?.firstOrNull()
    }
    val displayTopPicks = remember(topPicks, fallbackPickArt) {
        topPicks?.map { pick ->
            if (pick.images.isNotEmpty() || fallbackPickArt == null) pick
            else pick.copy(images = listOf(fallbackPickArt))
        }
    }

    val isDarkTheme = MusxTheme.colors.isDark
    val washTargetTint = rememberArtworkTint(
        artworkUrl = if (ambientGradientEnabled) (currentSong?.artworkUrl ?: fallbackPickArt) else null,
        fallback = Color.Transparent,
        minSaturation = 0.22f,
        maxSaturation = 0.44f,
        minValue = 0.24f,
        maxValue = 0.38f,
    )
    val animatedWashTint by animateColorAsState(
        targetValue = if (ambientGradientEnabled) washTargetTint else Color.Transparent,
        animationSpec = tween(durationMillis = 550),
        label = "homeAmbientWash",
    )

    MusxLiquidWashLayer(
        washColor = if (ambientGradientEnabled) animatedWashTint else Color.Transparent,
        isDark = isDarkTheme,
        listState = listState,
        heightDp = 480.dp,
        modifier = modifier,
    ) {
    ProvideHomeSkeletonPulse(
        active = state is UiState.Loading || (showLocalSections && localResumeLoading && continueQueue.isEmpty()) || loadingMore,
    ) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = if (title != null) {
                PaddingValues(
                    start = contentPadding.calculateLeftPadding(layoutDirection),
                    end = contentPadding.calculateRightPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                )
            } else {
                contentPadding
            },
        ) {
            val leadingAvatar: (@Composable () -> Unit)? = if (onAccountClick != null) {
                {
                    TopBarAccountButton(
                        account = account,
                        onClick = onAccountClick,
                        onSwipeProfile = onAccountSwipeProfile,
                        avatarSize = 36.dp,
                        modifier = Modifier.size(40.dp),
                    )
                }
            } else null

            // 1. Frame-1 instant Top Bar (Avatar + Mood/Category Chips)
            item(key = "category-chips", contentType = "chips") {
                if (chips.isNotEmpty()) {
                    val serverChipItems = remember(chips) {
                        listOf<HomeChip?>(null) + chips
                    }
                    val allLabel = stringResource(R.string.home_all)
                    ChipsRow(
                        chips = serverChipItems.map { it to (it?.title ?: allLabel) },
                        currentValue = selectedChip,
                        onValueUpdate = { onChipToggle?.invoke(it) },
                        showSelectedIcon = false,
                        leadingContent = leadingAvatar,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                } else {
                    val allLabel = stringResource(R.string.home_all)
                    val songsLabel = stringResource(R.string.home_songs)
                    val videosLabel = stringResource(R.string.home_videos)
                    val albumsLabel = stringResource(R.string.home_albums)
                    val artistsLabel = stringResource(R.string.home_artists)
                    val playlistsLabel = stringResource(R.string.home_playlists)
                    val localChips = remember(hideHomeVideos, allLabel, songsLabel, videosLabel, albumsLabel, artistsLabel, playlistsLabel) {
                        buildList {
                            add("All" to allLabel)
                            add("Songs" to songsLabel)
                            if (!hideHomeVideos) add("Videos" to videosLabel)
                            add("Albums" to albumsLabel)
                            add("Artists" to artistsLabel)
                            add("Playlists" to playlistsLabel)
                        }
                    }
                    ChipsRow(
                        chips = localChips,
                        currentValue = selectedCategory,
                        onValueUpdate = { selectedCategory = it },
                        showSelectedIcon = false,
                        leadingContent = leadingAvatar,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }

            if (!signedIn && !hideSignInBanner && !bannerDismissed && onSignIn != null && selectedChip == null) {
                item(key = "sign-in-banner", contentType = "sign_in_banner") {
                    SignInBanner(
                        onSignIn = onSignIn,
                        onDismiss = {
                            bannerDismissed = true
                            onDismissSignIn?.invoke()
                        },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            // 2. Frame-1 Greeting Block
            if (title != null) {
                item(key = "home-greeting", contentType = "greeting") {
                    HomeGreetingBlock(
                        fallbackTitle = title,
                        signedIn = false,
                    )
                }
            }

            // 3. Independent Remote Innertube Feed Area
            when (state) {
                is UiState.Loading -> {
                    feedSkeleton()
                    if (selectedChip == null && selectedCategory == "Artists") {
                        artistsSkeleton()
                    }
                }
                is UiState.Error -> item(key = "home-error", contentType = "home_error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_GUTTER, vertical = 12.dp)
                            .musxCardSurface(ContinuousCornerShape(16.dp))
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MusxTheme.colors.surfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MusxTheme.colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = "Recommendations unavailable",
                            style = MusxTheme.typography.titleMedium.copy(
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = state.message,
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        MusxButton(
                            text = stringResource(R.string.home_retry),
                            onClick = onRetry,
                            variant = MusxButtonVariant.CONTAINER,
                        )
                    }
                }
                is UiState.Success -> {
                    val showArtistsSection = selectedChip == null && selectedCategory == "Artists"

                    if (displayShelves.isNotEmpty()) {
                        itemsIndexedShelves(
                            shelves = displayShelves,
                            onItemClick = onItemClick,
                            onItemLongPress = onItemLongPress,
                            onShelfShowAll = onShelfShowAll,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                        )
                    }

                    if (homeArtists.isNotEmpty() && showArtistsSection) {
                        item(key = "home_artists_shelf", contentType = "artists_shelf") {
                            Column(
                                modifier = Modifier
                                    .animateItem(fadeInSpec = tween(200), fadeOutSpec = tween(160))
                                    .padding(bottom = 24.dp),
                            ) {
                                HomeSectionHeader(
                                    title = stringResource(R.string.home_artists),
                                )
                                ShelfRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(
                                        items = homeArtists,
                                        key = { "home_artist_${it.browseId ?: it.title}" },
                                        contentType = { "artist_card" },
                                    ) { artistItem ->
                                        ArtistShelfCard(
                                            item = artistItem,
                                            onClick = { onItemClick(artistItem, "Artists", homeArtists) },
                                            onLongPress = onItemLongPress?.let { lp -> { lp(artistItem) } },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val hasVisibleSections = !displayTopPicks.isNullOrEmpty() && showLocalSections ||
                        displayShelves.isNotEmpty() ||
                        (showArtistsSection && homeArtists.isNotEmpty())
                    if (!hasVisibleSections) {
                        item(key = "home-empty", contentType = "home_empty") {
                            HomeEmptyState(modifier = Modifier.padding(top = 36.dp))
                        }
                    }

                    if (loadingMore) feedMoreSkeleton()
                }
            }
        }
    }

    if (onLoadMore != null && state is UiState.Success && selectedCategory == "All" && !refreshing) {
        val loadMore by rememberUpdatedState(onLoadMore)
        LaunchedEffect(listState, loadingMore) {
            snapshotFlow {
                val layout = listState.layoutInfo
                (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
            }.collect { (lastVisible, total) ->
                if (!loadingMore && total > 0 && lastVisible >= total - 3) loadMore()
            }
        }
    }
    }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedShelves(
    shelves: List<HomeShelf>,
    onItemClick: (ShelfItem, String, List<ShelfItem>) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShelfShowAll: ((HomeShelf) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    val titleCounts = HashMap<String, Int>()
    shelves.forEach { shelf ->
        val occurrence = (titleCounts[shelf.title] ?: 0).also { titleCounts[shelf.title] = it + 1 }
        val key = "shelf_${shelf.moreBrowseId.orEmpty()}_${shelf.title}_$occurrence"
        val isListShelf = shelf.layout == ShelfLayout.LIST ||
            (shelf.title.equals(RECENTS_TITLE, ignoreCase = true) && shelf.items.all { it.videoId != null })
        val contentType = when {
            isListShelf -> "shelf_list"
            shelf.layout == ShelfLayout.VIDEO -> "shelf_video"
            else -> "shelf_cards"
        }
        item(key = key, contentType = contentType) {
            val openItem: (ShelfItem) -> Unit = { item -> onItemClick(item, shelf.title, shelf.items) }
            val showAllAction: (() -> Unit)? = if (shelf.moreBrowseId != null && onShelfShowAll != null) {
                { onShelfShowAll(shelf) }
            } else {
                null
            }
            val itemModifier = Modifier.animateItem(fadeInSpec = tween(200), fadeOutSpec = tween(160))
            if (isListShelf) {
                RecentShelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    onShowAll = showAllAction,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    modifier = itemModifier,
                )
            } else {
                Shelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    onShowAll = showAllAction,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    modifier = itemModifier,
                )
            }
        }
    }
}

@Composable
private fun RecentShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onShowAll: (() -> Unit)? = null,
    currentSong: Song?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(bottom = 22.dp)) {
        HomeSectionHeader(
            title = localizeShelfTitle(shelf.title),
            onShowAllClick = onShowAll,
        )
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        BoxWithConstraints {
            val columnWidth = minOf(this.maxWidth * 0.84f, 380.dp)
            val chunkedColumns = remember(shelf.items) {
                shelf.items.chunked(RECENT_TRACKS_PER_COLUMN)
            }
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = chunkedColumns,
                    key = { col -> col.firstOrNull()?.let { it.videoId ?: it.browseId ?: it.title } ?: col.hashCode() },
                    contentType = { "recent_track_col" },
                ) { column ->
                    Column(Modifier.width(columnWidth)) {
                        column.forEachIndexed { rowIdx, item ->
                            val isCurrent = isCurrentItem(item)
                            CompactTrackRow(
                                title = item.title,
                                subtitle = item.subtitle,
                                thumbnailUrl = item.thumbnailUrl,
                                onClick = { onItemClick(item) },
                                onLongPress = onItemLongPress?.let { { it(item) } },
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                isVideo = item.isVideo,
                                artSize = 48.dp,
                                showDivider = rowIdx < column.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactTrackRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    isVideo: Boolean = false,
    artSize: Dp = 48.dp,
    showDivider: Boolean = false,
) {
    val thumbShape = remember { ContinuousCornerShape(9.dp) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val (artWpx, artHpx) = remember(artSize, isVideo, density) {
        with(density) {
            val h = artSize.roundToPx().coerceAtLeast(1)
            val w = if (isVideo) (artSize * (16f / 9f)).roundToPx().coerceAtLeast(1) else h
            w to h
        }
    }
    val imageRequest = remember(thumbnailUrl, artWpx, artHpx, context) {
        ImageRequest.Builder(context)
            .data(thumbnailUrl)
            .crossfade(160)
            .size(artWpx, artHpx)
            .precision(Precision.INEXACT)
            .build()
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .trackArtSize(artSize, isVideo)
                    .clip(thumbShape)
                    .background(MusxTheme.colors.surfaceElevated),
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                if (isCurrent && isPlaying) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(thumbShape)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SearchPlayingBars(Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MusxTheme.typography.rowTitle,
                    color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MusxTheme.typography.bodyMedium,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onLongPress != null) {
                RowMoreButton(onClick = onLongPress)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = artSize + 12.dp),
                thickness = 0.5.dp,
                color = MusxTheme.colors.divider,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ArtistShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    MusxMediaCard(
        title = item.title,
        subtitle = localizeCardSubtitle(item.subtitle),
        thumbnailUrl = item.thumbnailUrl,
        circular = true,
        onClick = onClick,
        onLongPress = onLongPress,
        modifier = modifier,
    )
}

@Composable
private fun HomeEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MusxTheme.typography.titleMedium,
            color = MusxTheme.colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_empty_message),
            style = MusxTheme.typography.bodyMedium,
            color = MusxTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String = "", onShowAll: (() -> Unit)? = null) {
    HomeSectionHeader(
        title = localizeShelfTitle(title),
        titleMaxLines = 2,
        onShowAllClick = onShowAll,
    )
}

@Composable
internal fun Shelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    onShowAll: (() -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(bottom = 24.dp)) {
        SectionHeader(shelf.title, shelf.subtitle, onShowAll = onShowAll)
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = shelf.items.distinctBy { it.videoId ?: it.browseId ?: it.title },
                key = { it.videoId ?: it.browseId ?: it.title },
                contentType = { if (shelf.layout == ShelfLayout.VIDEO) "video_card" else "shelf_card" },
            ) { item ->
                if (shelf.layout == ShelfLayout.VIDEO) {
                    VideoShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                } else {
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeGreetingBlock(
    fallbackTitle: String,
    signedIn: Boolean,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val subLine = if (signedIn) "Pick up where you left off" else fallbackTitle
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .padding(bottom = 12.dp),
    ) {
        Text(
            text = greeting,
            style = MusxTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MusxTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subLine,
            style = MusxTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MusxTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VideoShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = VIDEO_CARD_WIDTH,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    MusxMediaCard(
        title = item.title,
        subtitle = localizeCardSubtitle(item.subtitle),
        thumbnailUrl = item.thumbnailUrl,
        aspectRatio = VIDEO_ASPECT,
        cardWidth = cardWidth,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        onClick = onClick,
        onLongPress = onLongPress,
        modifier = modifier,
    )
}

@Composable
internal fun ShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    cardWidth: Dp? = if (compact) COMPACT_SHELF_CARD_WIDTH else SHELF_CARD_WIDTH,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    MusxMediaCard(
        title = item.title,
        subtitle = localizeCardSubtitle(item.subtitle),
        thumbnailUrl = item.thumbnailUrl,
        compact = compact,
        cardWidth = cardWidth,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        onClick = onClick,
        onLongPress = onLongPress,
        modifier = modifier,
    )
}
