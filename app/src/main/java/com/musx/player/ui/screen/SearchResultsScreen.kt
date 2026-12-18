package com.musx.player.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.R
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.SearchFilter
import com.musx.player.data.model.SearchResult
import com.musx.player.data.model.SearchSource
import com.musx.player.data.model.Song
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.MusxMiniEqualizer
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.MusxSlidingPill
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.TopBarBackButton
import com.musx.player.ui.component.musxPageCrossfade
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.flow.distinctUntilChanged

enum class SearchScope { ONLINE, LIBRARY }

fun filterLibrarySongs(songs: List<Song>, query: String): List<Song> {
    val needle = query.trim().lowercase()
    if (needle.isBlank()) return emptyList()
    return songs.filter { song ->
        song.title.lowercase().contains(needle) ||
            song.artist.lowercase().contains(needle) ||
            song.album.lowercase().contains(needle)
    }
}

/**
 * Search results, laid out like the SonicSpace screen: a filter bar across the
 * top, a promoted top result, then the rest grouped into Songs, Albums, Artists
 * and Playlists, plus an Apple Music-inspired Online | Library scope toggle.
 */
@Composable
fun SearchResultsScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    results: List<SearchResult>,
    isSearching: Boolean,
    filter: SearchFilter,
    onFilterChange: (SearchFilter) -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onBrowseClick: ((BrowseItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 150.dp),
    listState: LazyListState = rememberLazyListState(),
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    source: SearchSource = SearchSource.YOUTUBE,
    librarySongs: List<Song> = emptyList(),
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var searchScope by remember { mutableStateOf(SearchScope.ONLINE) }
    val matchingLibrarySongs = remember(librarySongs, query) {
        filterLibrarySongs(librarySongs, query)
    }

    // Search filter chips are removed; always present the complete result set.
    val effectiveFilter = SearchFilter.ALL

    // Changing the filter used to leave the list where it was, so switching to
    // "Artists" could open halfway down a rail of albums.
    LaunchedEffect(effectiveFilter, source, searchScope) {
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }

    LaunchedEffect(listState, hasMore, isLoadingMore, onLoadMore, searchScope) {
        if (searchScope != SearchScope.ONLINE || !hasMore || onLoadMore == null) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (total > 0 && lastVisible >= total - 3 && hasMore && !isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    val tracks = results.mapNotNull { result ->
        when (result) {
            is SearchResult.Track -> result.song
            is SearchResult.TopTrack -> result.song
            is SearchResult.Browse -> null
        }
    }.distinctBy { it.videoId }

    val topTrack = results.filterIsInstance<SearchResult.TopTrack>().firstOrNull()?.song
    val browse = results.mapNotNull { (it as? SearchResult.Browse)?.item }
    val albums = browse.filter { it.type == BrowseType.ALBUM }
    val artists = browse.filter { it.type == BrowseType.ARTIST }
    val playlists = browse.filter { it.type == BrowseType.PLAYLIST }
    val otherBrowse = browse.filter { it.type == BrowseType.OTHER }

    // Everything after the promoted card, so the same track is not listed twice.
    val remainingTracks = if (effectiveFilter == SearchFilter.ALL && topTrack != null) {
        tracks.filterNot { it.videoId == topTrack.videoId }
    } else {
        tracks
    }
    val empty = if (searchScope == SearchScope.LIBRARY) matchingLibrarySongs.isEmpty() else results.isEmpty()

    MusxLiquidWashLayer(
        washColor = LocalAmbientWashTint.current,
        isDark = MusxTheme.colors.isDark,
        listState = listState,
        modifier = modifier,
    ) {
    Column(modifier = Modifier.fillMaxSize()) {
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = {
                keyboardController?.hide()
                onSearch(query)
            },
            onBack = onBack,
            placeholder = source.placeholder
        )

        val resultsPaneState = when {
            searchScope == SearchScope.LIBRARY && matchingLibrarySongs.isEmpty() -> "empty_library"
            searchScope == SearchScope.LIBRARY -> "results_library"
            isSearching -> "loading"
            errorMessage != null && empty -> "error"
            empty -> "empty"
            else -> "results"
        }

        AnimatedContent(
            targetState = resultsPaneState,
            transitionSpec = { musxPageCrossfade(enterMs = 200, exitMs = 150) },
            label = "searchResultsPane",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { pane ->
            when (pane) {
                "empty_library" -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = stringResource(R.string.search_library_empty, query),
                        style = MusxTheme.typography.titleMedium.copy(
                            color = MusxTheme.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }

                "results_library" -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item(key = "lib_songs_heading") {
                        SectionTitle(stringResource(R.string.search_scope_library))
                    }
                    itemsIndexed(matchingLibrarySongs, key = { _, song -> "lib_${song.id}_${song.videoId}" }) { index, song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.videoId == song.videoId || currentSong?.id == song.id,
                            onClick = { onSongClick(song, matchingLibrarySongs) },
                            onPlayNext = onPlayNext?.let { { it(song) } },
                            onAddToQueue = onAddToQueue?.let { { it(song) } },
                            isFavorite = isFavorite?.invoke(song) == true,
                            onToggleFavorite = onToggleFavorite?.let { { it(song) } },
                            showDivider = index < matchingLibrarySongs.lastIndex,
                        )
                    }
                }

                "loading" -> Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BufferingSpinner(color = MusxTheme.colors.accent, modifier = Modifier.size(36.dp))
                        BasicText(
                            stringResource(R.string.searching_source, source.label),
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                        )
                    }
                }

                "error" -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            text = errorMessage.orEmpty(),
                            style = MusxTheme.typography.bodyMedium.copy(
                                color = MusxTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        if (onRetry != null) {
                            MusxButton(
                                text = stringResource(R.string.action_retry),
                                onClick = onRetry,
                                variant = MusxButtonVariant.CONTAINER,
                            )
                        }
                    }
                }

                "empty" -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        stringResource(R.string.search_no_tracks, query),
                        style = MusxTheme.typography.titleMedium.copy(
                            color = MusxTheme.colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    )
                }

                else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (effectiveFilter == SearchFilter.ALL && topTrack != null) {
                    item(key = "top_result_heading") {
                        SectionTitle(stringResource(R.string.search_top_result))
                    }
                    item(key = "top_result") {
                        FeaturedSongResult(
                            song = topTrack,
                            isCurrent = currentSong?.videoId == topTrack.videoId,
                            isPlaying = isPlaying,
                            onClick = { onSongClick(topTrack, tracks) },
                            onPlayNext = onPlayNext?.let { { it(topTrack) } },
                            onAddToQueue = onAddToQueue?.let { { it(topTrack) } },
                            isFavorite = isFavorite?.invoke(topTrack) == true,
                            onToggleFavorite = onToggleFavorite?.let { { it(topTrack) } },
                        )
                    }
                }

                // Videos are widescreen cards in a two-up grid, not song rows.
                if (effectiveFilter == SearchFilter.VIDEOS && remainingTracks.isNotEmpty()) {
                    item(key = "videos_heading") {
                        SectionTitle(SearchFilter.VIDEOS.label)
                    }
                    items(
                        items = remainingTracks.chunked(2),
                        key = { row -> "video_row_${row.first().videoId}" },
                    ) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MusxScreenInset, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { song ->
                                val isVideoCurrent = currentSong?.videoId == song.videoId
                                VideoResultCard(
                                    song = song,
                                    isCurrent = isVideoCurrent,
                                    isPlaying = isPlaying && isVideoCurrent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSongClick(song, tracks) },
                                    onPlayNext = onPlayNext?.let { { it(song) } },
                                    onAddToQueue = onAddToQueue?.let { { it(song) } },
                                    isFavorite = isFavorite?.invoke(song) == true,
                                    onToggleFavorite = onToggleFavorite?.let { { it(song) } },
                                )
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                if (remainingTracks.isNotEmpty() &&
                    (effectiveFilter == SearchFilter.ALL || effectiveFilter == SearchFilter.SONGS)
                ) {
                    item(key = "songs_heading") {
                        SectionTitle(SearchFilter.SONGS.label)
                    }
                    itemsIndexed(remainingTracks, key = { _, song -> song.videoId }) { index, song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.videoId == song.videoId,
                            onClick = { onSongClick(song, tracks) },
                            onPlayNext = onPlayNext?.let { { it(song) } },
                            onAddToQueue = onAddToQueue?.let { { it(song) } },
                            isFavorite = isFavorite?.invoke(song) == true,
                            onToggleFavorite = onToggleFavorite?.let { { it(song) } },
                            showDivider = index < remainingTracks.lastIndex,
                        )
                    }
                }

                if (albums.isNotEmpty() &&
                    (effectiveFilter == SearchFilter.ALL || effectiveFilter == SearchFilter.ALBUMS)
                ) {
                    item(key = "albums_rail") {
                        BrowseRail(
                            title = SearchFilter.ALBUMS.label,
                            items = albums,
                            onBrowseClick = onBrowseClick
                        )
                    }
                }

                if (artists.isNotEmpty() &&
                    (effectiveFilter == SearchFilter.ALL || effectiveFilter == SearchFilter.ARTISTS)
                ) {
                    item(key = "artists_rail") {
                        BrowseRail(
                            title = SearchFilter.ARTISTS.label,
                            items = artists,
                            circular = true,
                            onBrowseClick = onBrowseClick
                        )
                    }
                }

                if (playlists.isNotEmpty() &&
                    (effectiveFilter == SearchFilter.ALL ||
                        effectiveFilter == SearchFilter.FEATURED_PLAYLISTS ||
                        effectiveFilter == SearchFilter.COMMUNITY_PLAYLISTS)
                ) {
                    item(key = "playlists_rail") {
                        val playlistTitle = when (effectiveFilter) {
                            SearchFilter.COMMUNITY_PLAYLISTS -> SearchFilter.COMMUNITY_PLAYLISTS.label
                            SearchFilter.FEATURED_PLAYLISTS -> SearchFilter.FEATURED_PLAYLISTS.label
                            else -> stringResource(R.string.home_playlists)
                        }
                        BrowseRail(
                            title = playlistTitle,
                            items = playlists,
                            onBrowseClick = onBrowseClick
                        )
                    }
                }

                if (otherBrowse.isNotEmpty() && effectiveFilter == SearchFilter.ALL) {
                    item(key = "other_browse_rail") {
                        BrowseRail(
                            title = stringResource(R.string.action_more),
                            items = otherBrowse,
                            onBrowseClick = onBrowseClick,
                        )
                    }
                }

                if (hasMore && onLoadMore != null) {
                    item(key = "search_more") {
                        LoadMoreRow(isLoading = isLoadingMore, onClick = onLoadMore)
                    }
                }
            }
            }
        }
    }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    placeholder: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = MusxScreenInset, end = MusxScreenInset, top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopBarBackButton(onClick = onBack)
        Spacer(Modifier.width(12.dp))
        com.musx.player.ui.component.MusxSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = placeholder,
            onSubmit = onSearch,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The end of the first page. Pages used to stop silently after roughly twenty
 * rows with no way to reach the rest of YouTube's results.
 */
@Composable
private fun LoadMoreRow(isLoading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MusxScreenInset, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            BufferingSpinner(color = MusxTheme.colors.accent, modifier = Modifier.size(24.dp))
        } else {
            BasicText(
                text = stringResource(R.string.search_load_more),
                style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent),
                modifier = Modifier
                    .clip(ContinuousCornerShape(12.dp))
                    .background(MusxTheme.colors.surfaceElevated)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    BasicText(
        text,
        style = MusxTheme.typography.titleMedium.copy(
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = MusxTheme.colors.textPrimary,
        ),
        modifier = Modifier.padding(start = MusxScreenInset, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun BrowseRail(
    title: String,
    items: List<BrowseItem>,
    circular: Boolean = false,
    onBrowseClick: ((BrowseItem) -> Unit)?,
) {
    val distinctItems = remember(items) { items.distinctBy { it.browseId } }
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        SectionTitle(title)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = MusxScreenInset),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(distinctItems.size, key = { distinctItems[it].browseId }) { idx ->
                val item = distinctItems[idx]
                MusxMediaCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    circular = circular,
                    onClick = { onBrowseClick?.invoke(item) },
                )
            }
        }
    }
}

@Composable
private fun VideoResultCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val shape = ContinuousCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .then(
                    if (isCurrent) Modifier.border(1.5.dp, MusxTheme.colors.accent, shape) else Modifier
                )
        ) {
            MusxArtworkImage(
                song.artworkUrl,
                modifier = Modifier.fillMaxSize(),
                shape = shape
            )
            if (isCurrent && isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(ContinuousCornerShape(6.dp))
                        .background(MusxTheme.colors.accent)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    MusxMiniEqualizer(
                        color = MusxTheme.colors.onAccent,
                        modifier = Modifier.size(width = 14.dp, height = 12.dp),
                    )
                }
            }
            if (song.duration > 0) {
                BasicText(
                    song.formattedDuration,
                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textPrimary),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(shape)
                        .background(MusxTheme.colors.background.copy(alpha = 0.82f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    song.title,
                    style = MusxTheme.typography.rowTitle.copy(
                        color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    song.artist,
                    style = MusxTheme.typography.bodyMedium.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = MusxTheme.colors.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onPlayNext != null || onAddToQueue != null || onToggleFavorite != null) {
                SongOverflowMenuButton(
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                )
            }
        }
    }
}

@Composable
private fun FeaturedSongResult(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val shape = ContinuousCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MusxScreenInset, vertical = 4.dp)
            .clip(shape)
            .background(MusxTheme.colors.surfaceElevated)
            .then(
                if (isCurrent) Modifier.border(1.5.dp, MusxTheme.colors.accent, shape) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusxArtworkImage(
            song.artworkUrl,
            modifier = Modifier.size(58.dp),
            shape = ContinuousCornerShape(12.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                stringResource(R.string.search_top_song),
                style = MusxTheme.typography.labelSmall.copy(
                    color = MusxTheme.colors.accent,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                song.title,
                style = MusxTheme.typography.rowTitle.copy(
                    color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                listOf(song.artist, song.formattedDuration.takeUnless { song.duration <= 0 })
                    .filterNotNull()
                    .joinToString(" • "),
                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onPlayNext != null || onAddToQueue != null || onToggleFavorite != null) {
            SongOverflowMenuButton(
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
            )
            Spacer(Modifier.width(4.dp))
        }
        MusxIconButton(
            onClick = onClick,
            size = 40.dp,
            backgroundColor = MusxTheme.colors.accent
        ) {
            if (isCurrent && isPlaying) {
                MusxMiniEqualizer(
                    color = MusxTheme.colors.onAccent,
                    modifier = Modifier.size(width = 16.dp, height = 14.dp),
                )
            } else {
                MusxIconPlay(tint = MusxTheme.colors.onAccent, size = 20.dp)
            }
        }
    }
}

@Composable
private fun SongOverflowMenuButton(
    onPlayNext: (() -> Unit)?,
    onAddToQueue: (() -> Unit)?,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.accessibility_song_options),
                tint = MusxTheme.colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(12.dp)),
        ) {
            onPlayNext?.let { action ->
                DropdownMenuItem(
                    text = {
                        BasicText(
                            stringResource(R.string.action_play_next),
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.QueuePlayNext,
                            contentDescription = null,
                            tint = MusxTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showMenu = false
                        action()
                    },
                )
            }
            onAddToQueue?.let { action ->
                DropdownMenuItem(
                    text = {
                        BasicText(
                            stringResource(R.string.action_add_to_queue),
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = MusxTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showMenu = false
                        action()
                    },
                )
            }
            onToggleFavorite?.let { action ->
                DropdownMenuItem(
                    text = {
                        BasicText(
                            stringResource(if (isFavorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites),
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showMenu = false
                        action()
                    },
                )
            }
        }
    }
}
