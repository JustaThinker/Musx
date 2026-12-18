package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import com.musx.player.data.model.AlbumPage
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.ui.component.CollectionSortOrder
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.DetailCollectionHero
import com.musx.player.ui.component.DetailHeroTopBar
import com.musx.player.ui.component.HeroArtworkBackdropWash
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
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
import com.musx.player.ui.player.rememberCanvasForAlbum
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.AlbumViewModel

@Composable
fun AlbumScreen(
    albumId: String,
    title: String,
    artistName: String,
    thumbnailUrl: String?,
    viewModel: AlbumViewModel,
    currentSong: Song?,
    isPlaying: Boolean = false,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onOtherVersionClick: (BrowseItem) -> Unit,
    onArtistClick: (String, String) -> Unit = { _, _ -> },
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    onAddToPlaylist: ((List<Song>) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onShare: ((String, String, String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    LaunchedEffect(albumId) {
        viewModel.loadAlbum(albumId, title, artistName, thumbnailUrl)
    }

    val state by viewModel.albumState.collectAsStateWithLifecycle()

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
                            onClick = { viewModel.loadAlbum(albumId, title, artistName, thumbnailUrl) },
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
                val page: AlbumPage = s.data
                val listState = rememberLazyListState()
                var searchVisible by remember(albumId) { mutableStateOf(false) }
                var searchQuery by remember(albumId) { mutableStateOf("") }
                var sortOrder by remember(albumId) { mutableStateOf(CollectionSortOrder.DEFAULT) }
                val displayedSongs = remember(page.songs, searchQuery, sortOrder) {
                    applyCollectionSortAndFilter(page.songs, searchQuery, sortOrder)
                }
                val showScrolledTitle by remember {
                    derivedStateOf {
                        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 420
                    }
                }
                val (releaseType, cleanArtist) = remember(page.artist, artistName) {
                    val raw = page.artist.ifBlank { artistName }.trim()
                    val split = raw.split(" • ", " · ", limit = 2)
                    val prefix = split.firstOrNull()?.trim()
                    if (split.size == 2 && prefix in setOf("Single", "EP", "Album", "Compilation")) {
                        prefix to split[1].trim()
                    } else {
                        null to raw
                    }
                }
                val playingInAlbum = currentSong?.takeIf { cur -> page.songs.any { it.id == cur.id } }
                val albumCanvas = rememberCanvasForAlbum(
                    album = page.title,
                    artist = cleanArtist,
                    songs = page.songs,
                    preferredSong = playingInAlbum,
                )
                val metaParts = remember(releaseType, page.year, page.songs) {
                    val trackCount = if (page.songs.isNotEmpty()) {
                        if (page.songs.size == 1) "1 track" else "${page.songs.size} tracks"
                    } else null
                    listOfNotNull(
                        releaseType,
                        page.year?.takeIf { it.isNotBlank() },
                        trackCount,
                        formatCollectionDuration(page.songs),
                    ).joinToString(" · ")
                }
                val eyebrow = remember(releaseType, page.year) {
                    listOfNotNull(releaseType ?: "Album", page.year?.takeIf { it.isNotBlank() }).joinToString(" · ")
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
                    item(key = "album_header") {
                        DetailCollectionHero(
                            title = page.title,
                            subtitle = cleanArtist.takeIf { it.isNotBlank() },
                            metadata = metaParts.takeIf { it.isNotBlank() },
                            thumbnailUrl = page.thumbnailUrl,
                            hasTracks = page.songs.isNotEmpty(),
                            onPlay = { onSongClick(page.songs, 0) },
                            onShuffle = { onShuffle(page.songs) },
                            eyebrow = eyebrow,
                            subtitleAvatarUrl = page.artistAvatarUrl,
                            onSubtitleClick = page.artistId?.let { id ->
                                { onArtistClick(id, cleanArtist) }
                            },
                            description = page.description,
                            onAddAllToQueue = onAddToQueue?.let { action ->
                                { page.songs.forEach(action) }
                            },
                            onShare = onShare?.let { action ->
                                { action(page.title, cleanArtist, page.id) }
                            },
                            hasActiveCanvas = albumCanvas != null,
                            showBackdropWash = false,
                            canvasBackdrop = albumCanvas?.let { clip ->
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
                        item(key = "album_empty_filter") {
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
                        val showTrackNumbers = sortOrder == CollectionSortOrder.DEFAULT && searchQuery.isBlank()
                        itemsIndexed(
                            items = displayedSongs,
                            key = { idx, song -> "album_${song.id}_$idx" },
                        ) { idx, song ->
                            val isCurrent = currentSong?.id == song.id
                            MusxSongItem(
                                song = song,
                                isCurrent = isCurrent,
                                isPlaying = isPlaying && isCurrent,
                                onClick = { onSongClick(displayedSongs, idx) },
                                onPlayNext = onPlayNext?.let { action -> { action(song) } },
                                onAddToQueue = onAddToQueue?.let { action -> { action(song) } },
                                onToggleFavorite = onToggleFavorite?.let { action -> { action(song) } },
                                isFavorite = isFavorite?.invoke(song) == true,
                                rank = if (showTrackNumbers) idx + 1 else null,
                                highlightTopRanks = false,
                                compactAlbumRow = showTrackNumbers,
                                showDivider = idx < displayedSongs.lastIndex || showTrackNumbers,
                                onLongClick = { onSongMoreClick(song) },
                            )
                        }
                    }

                    if (page.otherVersions.isNotEmpty()) {
                        item(key = "album_other_versions") {
                            AlbumBrowseShelf(
                                title = "Other versions",
                                items = page.otherVersions,
                                onItemClick = onOtherVersionClick,
                            )
                        }
                    }

                    if (page.relatedAlbums.isNotEmpty()) {
                        item(key = "album_related") {
                            AlbumBrowseShelf(
                                title = "You might also like",
                                items = page.relatedAlbums,
                                onItemClick = onOtherVersionClick,
                            )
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
                                        text = { Text("Add album to playlist", color = MusxTheme.colors.textPrimary) },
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
                                            onShare(page.title, page.artist, page.id)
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

@Composable
private fun AlbumBrowseShelf(
    title: String,
    items: List<BrowseItem>,
    onItemClick: (BrowseItem) -> Unit,
) {
    Column(Modifier.padding(top = 16.dp)) {
        SectionHeader(title = title)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items, key = { it.browseId }) { item ->
                MusxMediaCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    onClick = { onItemClick(item) },
                )
            }
        }
    }
}
