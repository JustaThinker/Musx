package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.R
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.PlaylistPage
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.ui.component.CollectionSortOrder
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.DetailCollectionHero
import com.musx.player.ui.component.DetailHeroTopBar
import com.musx.player.ui.component.HeroArtworkBackdropWash
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconMoreHoriz
import com.musx.player.ui.component.MusxIconQueueAdd
import com.musx.player.ui.component.MusxIconShare
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.applyCollectionSortAndFilter
import com.musx.player.ui.component.formatCollectionDuration
import com.musx.player.ui.player.CanvasArtworkPlayer
import com.musx.player.ui.player.rememberCanvasForPlaylist
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.OnlinePlaylistViewModel

@Composable
fun OnlinePlaylistScreen(
    playlistId: String,
    title: String,
    author: String?,
    thumbnailUrl: String?,
    viewModel: OnlinePlaylistViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((List<Song>) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onBrowseItemClick: (BrowseItem) -> Unit = {},
    onShare: ((String, String?, String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    LaunchedEffect(playlistId) {
        viewModel.loadPlaylist(playlistId, title, author, thumbnailUrl)
    }

    val state by viewModel.playlistState.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
    ) {
        when (val s = state) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MusxTheme.colors.accent)
                }
                DetailHeroTopBar(
                    title = title,
                    showScrolledTitle = false,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = s.message,
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textSecondary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        Button(
                            onClick = { viewModel.loadPlaylist(playlistId, title, author, thumbnailUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = MusxTheme.colors.accent),
                        ) {
                            Text(stringResource(R.string.action_retry), color = MusxTheme.colors.onAccent)
                        }
                    }
                }
                DetailHeroTopBar(
                    title = title,
                    showScrolledTitle = false,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            is UiState.Success -> {
                val page: PlaylistPage = s.data
                val listState = rememberLazyListState()
                var searchVisible by remember(playlistId) { mutableStateOf(false) }
                var searchQuery by remember(playlistId) { mutableStateOf("") }
                var sortOrder by remember(playlistId) { mutableStateOf(CollectionSortOrder.DEFAULT) }
                val displayedSongs = remember(page.songs, searchQuery, sortOrder) {
                    applyCollectionSortAndFilter(page.songs, searchQuery, sortOrder)
                }
                val showScrolledTitle by remember {
                    derivedStateOf {
                        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 420
                    }
                }
                val playlistCanvas = rememberCanvasForPlaylist(
                    title = page.title,
                    author = page.author,
                    songs = page.songs,
                )
                val rawAuthor = page.author?.trim()?.takeIf { it.isNotBlank() }
                val authorHasTrackCount = rawAuthor?.contains("song", ignoreCase = true) == true ||
                    rawAuthor?.contains("track", ignoreCase = true) == true
                val metaParts = remember(page.songs, authorHasTrackCount) {
                    listOfNotNull(
                        if (!authorHasTrackCount && page.songs.isNotEmpty()) "${page.songs.size} tracks" else null,
                        formatCollectionDuration(page.songs)?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                }

                val activeLiquidGlass = LocalLiquidGlass.current
                val washBackdrop = if (activeLiquidGlass) rememberLayerBackdrop() else null
                val topBarBackdrop = if (activeLiquidGlass) rememberLayerBackdrop() else null

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (topBarBackdrop != null) {
                                Modifier.layerBackdrop(topBarBackdrop).trackBackdropPosition(topBarBackdrop)
                            } else Modifier
                        ),
                ) {
                    HeroArtworkBackdropWash(
                        artworkUrl = page.thumbnailUrl,
                        fillFullScreen = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (washBackdrop != null) {
                                    Modifier.layerBackdrop(washBackdrop).trackBackdropPosition(washBackdrop)
                                } else Modifier
                            ),
                    )
                    GlasmioBackdropProvider(backdrop = washBackdrop ?: emptyBackdrop()) {
                    CompositionLocalProvider(LocalLiquidBackdrop provides washBackdrop) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp },
                        ),
                    ) {
                    item(key = "playlist_header") {
                        DetailCollectionHero(
                            title = page.title,
                            subtitle = page.author?.takeIf { it.isNotBlank() },
                            metadata = metaParts.takeIf { it.isNotBlank() },
                            thumbnailUrl = page.thumbnailUrl,
                            hasTracks = page.songs.isNotEmpty(),
                            onPlay = { onSongClick(page.songs, 0) },
                            onShuffle = { onShuffle(page.songs) },
                            eyebrow = "Playlist",
                            description = page.description,
                            onAddAllToQueue = onAddToQueue?.let { action ->
                                { page.songs.forEach(action) }
                            },
                            onShare = onShare?.let { action ->
                                { action(page.title, page.author, page.id) }
                            },
                            hasActiveCanvas = playlistCanvas != null,
                            isPlaylist = true,
                            showBackdropWash = false,
                            canvasBackdrop = playlistCanvas?.let { clip ->
                                {
                                    CanvasArtworkPlayer(
                                        canvas = clip,
                                        isPlaying = true,
                                        bottomFade = 0f,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            },
                        )
                    }

                    if (page.songs.isNotEmpty() && displayedSongs.isEmpty()) {
                        item(key = "playlist_empty_filter") {
                            Text(
                                text = stringResource(R.string.collection_no_matches),
                                style = MusxTheme.typography.bodyMedium,
                                color = MusxTheme.colors.textTertiary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PAGE_GUTTER, vertical = 24.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = displayedSongs,
                            key = { idx, song -> "pl_${song.id}_$idx" },
                        ) { idx, song ->
                            MusxSongItem(
                                song = song,
                                isCurrent = currentSong?.id == song.id,
                                isPlaying = isPlaying && currentSong?.id == song.id,
                                onClick = { onSongClick(displayedSongs, idx) },
                                onPlayNext = onPlayNext?.let { action -> { action(song) } },
                                onAddToQueue = onAddToQueue?.let { action -> { action(song) } },
                                onToggleFavorite = onToggleFavorite?.let { action -> { action(song) } },
                                isFavorite = isFavorite?.invoke(song) == true,
                                showDivider = idx < displayedSongs.lastIndex,
                                onLongClick = { onSongMoreClick(song) },
                            )
                        }
                    }

                    if (!page.continuation.isNullOrBlank()) {
                        item(key = "playlist_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MusxTheme.colors.accent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    MusxButton(
                                        text = stringResource(R.string.playlist_load_more),
                                        onClick = { viewModel.loadMore() },
                                        variant = MusxButtonVariant.CONTAINER,
                                    )
                                }
                            }
                        }
                    }

                    if (page.relatedPlaylists.isNotEmpty()) {
                        item(key = "playlist_related") {
                            Column(Modifier.padding(top = 16.dp)) {
                                SectionHeader(title = stringResource(R.string.playlist_you_might_like))
                                ShelfRow(
                                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(page.relatedPlaylists, key = { it.browseId }) { item ->
                                        MusxMediaCard(
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            thumbnailUrl = item.thumbnailUrl,
                                            circular = item.type == com.musx.player.data.model.BrowseType.ARTIST,
                                            onClick = { onBrowseItemClick(item) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                    }
                    }
                }

                var showMoreMenu by remember { mutableStateOf(false) }
                GlasmioBackdropProvider(backdrop = topBarBackdrop ?: emptyBackdrop()) {
                CompositionLocalProvider(LocalLiquidBackdrop provides topBarBackdrop) {
                DetailHeroTopBar(
                    title = page.title,
                    showScrolledTitle = showScrolledTitle,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopCenter),
                    trailing = {
                        MusxIconButton(
                            onClick = { viewModel.toggleBookmark() },
                            size = 36.dp,
                            contentDescription = stringResource(
                                if (page.isBookmarked) R.string.action_favorite_remove else R.string.action_favorite_add
                            ),
                        ) {
                            Icon(
                                imageVector = if (page.isBookmarked) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (page.isBookmarked) MusxTheme.colors.auroraMid else MusxTheme.colors.textPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Box {
                            MusxIconButton(
                                onClick = { showMoreMenu = true },
                                size = 36.dp,
                                contentDescription = stringResource(R.string.player_options_title),
                            ) {
                                MusxIconMoreHoriz(
                                    tint = MusxTheme.colors.textPrimary,
                                    size = 19.dp,
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                modifier = Modifier.background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(12.dp)),
                            ) {
                                if (onAddToQueue != null && page.songs.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_to_queue), color = MusxTheme.colors.textPrimary) },
                                        leadingIcon = { MusxIconQueueAdd(tint = MusxTheme.colors.textSecondary, size = 18.dp) },
                                        onClick = {
                                            showMoreMenu = false
                                            page.songs.forEach(onAddToQueue)
                                        },
                                    )
                                }
                                if (onAddToPlaylist != null && page.songs.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Save to playlist", color = MusxTheme.colors.textPrimary) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                                contentDescription = null,
                                                tint = MusxTheme.colors.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onAddToPlaylist(page.songs)
                                        },
                                    )
                                }
                                if (onShare != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_share), color = MusxTheme.colors.textPrimary) },
                                        leadingIcon = { MusxIconShare(tint = MusxTheme.colors.textSecondary, size = 18.dp) },
                                        onClick = {
                                            showMoreMenu = false
                                            onShare(page.title, page.author, page.id)
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
                }
                }
            }
        }
    }
}
