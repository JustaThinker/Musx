package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.neoruaa.glasmio.glass.CrossWindowBackdrop
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.R
import com.musx.player.data.model.ArtistPage
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.CoverPlaceholder
import com.musx.player.ui.component.DetailHeroTopBar
import com.musx.player.ui.component.HeroArtworkBackdropWash
import com.musx.player.ui.component.HomeSectionHeader
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MusxIconApplePlay
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconChevronRight
import com.musx.player.ui.component.MusxIconInfo
import com.musx.player.ui.component.MusxIconMoreHoriz
import com.musx.player.ui.component.MusxIconShare
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxIconStar
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.detailHeroGlassBackground
import com.musx.player.ui.component.musxLiquidGlassSurface
import com.musx.player.ui.player.CanvasArtworkPlayer
import com.musx.player.ui.player.GlasmioBottomSheet
import com.musx.player.ui.player.highResArtwork
import com.musx.player.ui.player.rememberCanvasForArtist
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.ArtistViewModel

private const val ARTIST_SONGS_PER_COLUMN = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtistScreen(
    artistId: String,
    artistName: String,
    thumbnailUrl: String?,
    subtitle: String?,
    viewModel: ArtistViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onBrowseItemClick: (BrowseItem) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onShare: ((String, String?, String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    LaunchedEffect(artistId) {
        viewModel.loadArtist(artistId, artistName, thumbnailUrl, subtitle)
    }

    val state by viewModel.artistState.collectAsStateWithLifecycle()
    var showBioDialog by remember(artistId) { mutableStateOf(false) }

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
                    title = artistName,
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
                            onClick = { viewModel.loadArtist(artistId, artistName, thumbnailUrl, subtitle) },
                            colors = ButtonDefaults.buttonColors(containerColor = MusxTheme.colors.accent),
                        ) {
                            Text(stringResource(R.string.action_retry), color = MusxTheme.colors.onAccent)
                        }
                    }
                }
                DetailHeroTopBar(
                    title = artistName,
                    showScrolledTitle = false,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            is UiState.Success -> {
                val page: ArtistPage = s.data
                val listState = rememberLazyListState()
                val showScrolledTitle by remember {
                    derivedStateOf {
                        listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380
                    }
                }
                var showAllTopSongs by remember(artistId) { mutableStateOf(false) }
                var showAllReleases by remember(artistId) { mutableStateOf(false) }
                var showAllVideos by remember(artistId) { mutableStateOf(false) }
                val latestRelease = remember(page.singles, page.albums) {
                    page.singles.firstOrNull() ?: page.albums.firstOrNull()
                }
                val hasBio = !page.bio.isNullOrBlank()
                val artistCanvas = rememberCanvasForArtist(
                    artistName = page.name,
                    topSongs = page.topSongs,
                )

                val heroImage = page.bannerUrl ?: page.avatarUrl
                val isDark = MusxTheme.colors.isDark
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
                        artworkUrl = heroImage?.highResArtwork(),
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
                            bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp }
                        ),
                    ) {
                        item(key = "artist_banner") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (artistCanvas != null) 410.dp else 395.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                            .drawWithContent {
                                                drawContent()
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colorStops = arrayOf(
                                                            0.00f to Color.Black,
                                                            0.56f to Color.Black,
                                                            0.82f to Color.Black.copy(alpha = 0.42f),
                                                            1.00f to Color.Transparent,
                                                        )
                                                    ),
                                                    blendMode = BlendMode.DstIn,
                                                )
                                            },
                                    ) {
                                        if (!heroImage.isNullOrBlank()) {
                                            AsyncImage(
                                                model = heroImage.highResArtwork(),
                                                contentDescription = page.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            CoverPlaceholder(Modifier.fillMaxSize())
                                        }
                                        if (artistCanvas != null) {
                                            CanvasArtworkPlayer(
                                                canvas = artistCanvas,
                                                isPlaying = true,
                                                bottomFade = 0f,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colorStops = if (isDark) {
                                                            arrayOf(
                                                                0.00f to Color.Black.copy(alpha = 0.22f),
                                                                0.25f to Color.Transparent,
                                                                0.58f to Color.Transparent,
                                                                1.00f to Color.Black.copy(alpha = 0.34f),
                                                            )
                                                        } else {
                                                            arrayOf(
                                                                0.00f to Color.Transparent,
                                                                0.55f to Color.Transparent,
                                                                1.00f to MusxTheme.colors.background.copy(alpha = 0.42f),
                                                            )
                                                        }
                                                    )
                                                )
                                        )
                                    }

                                    // Centered artist name & Figma 3-circle action row anchored near bottom of portrait
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = PAGE_GUTTER, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (!page.subscribers.isNullOrBlank()) {
                                            Text(
                                                text = page.subscribers,
                                                style = MusxTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = if (isDark) {
                                                    Color.White.copy(alpha = 0.78f)
                                                } else {
                                                    MusxTheme.colors.textSecondary
                                                },
                                                maxLines = 1,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                        Text(
                                            text = page.name,
                                            style = MusxTheme.typography.headline.copy(
                                                fontSize = 34.sp,
                                                lineHeight = 38.sp,
                                                letterSpacing = (-0.8).sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color.White else MusxTheme.colors.textPrimary,
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Spacer(Modifier.height(4.dp))

                                        val playCircleBg = Color.White
                                        val playCircleContent = Color.Black
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            MusxIconButton(
                                                onClick = {
                                                    if (!page.bio.isNullOrBlank() || !page.subscribers.isNullOrBlank()) {
                                                        showBioDialog = true
                                                    } else {
                                                        onShare?.invoke(page.name, page.subscribers, page.id)
                                                    }
                                                },
                                                size = 50.dp,
                                                backgroundColor = detailHeroGlassBackground(),
                                                useLiquidGlass = true,
                                                contentDescription = stringResource(R.string.artist_about),
                                            ) {
                                                MusxIconInfo(
                                                    tint = if (isDark) Color.White else MusxTheme.colors.textPrimary,
                                                    size = 20.dp,
                                                )
                                            }

                                            MusxIconButton(
                                                onClick = {
                                                    if (page.topSongs.isNotEmpty()) onSongClick(page.topSongs, 0)
                                                },
                                                size = 72.dp,
                                                backgroundColor = playCircleBg,
                                                contentDescription = stringResource(R.string.action_play),
                                            ) {
                                                MusxIconApplePlay(
                                                    tint = playCircleContent,
                                                    size = 36.dp,
                                                )
                                            }

                                            MusxIconButton(
                                                onClick = { viewModel.toggleSubscribe() },
                                                size = 50.dp,
                                                backgroundColor = if (page.isSubscribed) {
                                                    MusxTheme.colors.auroraMid.copy(alpha = 0.24f)
                                                } else {
                                                    detailHeroGlassBackground()
                                                },
                                                useLiquidGlass = !page.isSubscribed,
                                                contentDescription = stringResource(
                                                    if (page.isSubscribed) R.string.artist_following else R.string.artist_follow
                                                ),
                                            ) {
                                                MusxIconStar(
                                                    filled = page.isSubscribed,
                                                    tint = if (page.isSubscribed) MusxTheme.colors.auroraMid
                                                    else if (isDark) Color.White else MusxTheme.colors.textPrimary,
                                                    size = 20.dp,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (latestRelease != null) {
                                    Spacer(Modifier.height(14.dp))
                                    ArtistLatestReleaseCard(
                                        item = latestRelease,
                                        onClick = { onBrowseItemClick(latestRelease) },
                                        modifier = Modifier.padding(horizontal = PAGE_GUTTER),
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                            }
                        }

                    if (page.topSongs.isNotEmpty()) {
                        item(key = "artist_top_songs_header") {
                            Spacer(Modifier.height(12.dp))
                            HomeSectionHeader(
                                title = stringResource(R.string.detail_top_songs),
                                onHeaderClick = if (page.topSongs.size > ARTIST_SONGS_PER_COLUMN) {
                                    { showAllTopSongs = !showAllTopSongs }
                                } else {
                                    null
                                },
                            )
                        }
                        if (showAllTopSongs) {
                            itemsIndexed(
                                items = page.topSongs,
                                key = { idx, song -> "top_${song.id}_$idx" },
                            ) { idx, song ->
                                MusxSongItem(
                                    song = song,
                                    isCurrent = currentSong?.id == song.id,
                                    isPlaying = isPlaying && currentSong?.id == song.id,
                                    onClick = { onSongClick(page.topSongs, idx) },
                                    onPlayNext = onPlayNext?.let { action -> { action(song) } },
                                    onAddToQueue = onAddToQueue?.let { action -> { action(song) } },
                                    onToggleFavorite = onToggleFavorite?.let { action -> { action(song) } },
                                    isFavorite = isFavorite?.invoke(song) == true,
                                    showDivider = idx < page.topSongs.lastIndex,
                                    onLongClick = { onSongMoreClick(song) },
                                )
                            }
                        } else {
                            item(key = "artist_top_songs_columns") {
                                BoxWithConstraints {
                                    val columnWidth = minOf(this.maxWidth * 0.84f, 380.dp)
                                    val columns = remember(page.topSongs) {
                                        page.topSongs.chunked(ARTIST_SONGS_PER_COLUMN)
                                    }
                                    ShelfRow(
                                        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        itemsIndexed(
                                            items = columns,
                                            key = { colIdx, col -> "top_col_${colIdx}_${col.firstOrNull()?.id}" },
                                        ) { _, column ->
                                            Column(Modifier.width(columnWidth)) {
                                                column.forEachIndexed { rowIdx, song ->
                                                    val isCurrent = currentSong?.id == song.id
                                                    CompactTrackRow(
                                                        title = song.title,
                                                        subtitle = song.album.ifBlank { song.artist },
                                                        thumbnailUrl = song.artworkUrl,
                                                        onClick = {
                                                            val index = page.topSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                                            onSongClick(page.topSongs, index)
                                                        },
                                                        onLongPress = { onSongMoreClick(song) },
                                                        isCurrent = isCurrent,
                                                        isPlaying = isCurrent && isPlaying,
                                                        isVideo = song.isVideo,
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
                    }

                    if (page.albums.isNotEmpty()) {
                        item(key = "artist_albums") {
                            Spacer(Modifier.height(16.dp))
                            HomeSectionHeader(
                                title = stringResource(R.string.artist_popular_releases),
                                onShowAllClick = if (page.albums.size > 3) {
                                    { showAllReleases = !showAllReleases }
                                } else {
                                    null
                                },
                                showAllExpanded = showAllReleases,
                            )
                            val spotlightAlbums = if (showAllReleases) page.albums else page.albums.take(3)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PAGE_GUTTER),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                spotlightAlbums.forEach { album ->
                                    ArtistReleaseSpotlightRow(
                                        item = album,
                                        onClick = { onBrowseItemClick(album) },
                                    )
                                }
                            }
                        }
                    }

                    if (page.singles.isNotEmpty()) {
                        item(key = "artist_singles") {
                            Spacer(Modifier.height(16.dp))
                            ArtistBrowseShelf(
                                title = "Singles & EPs",
                                items = page.singles,
                                circular = false,
                                onItemClick = onBrowseItemClick,
                            )
                        }
                    }

                    if (page.featuredPlaylists.isNotEmpty()) {
                        item(key = "artist_playlists") {
                            Spacer(Modifier.height(16.dp))
                            ArtistBrowseShelf(
                                title = "Featured on",
                                items = page.featuredPlaylists,
                                circular = false,
                                onItemClick = onBrowseItemClick,
                            )
                        }
                    }

                    if (page.videos.isNotEmpty()) {
                        val visibleVideos = if (showAllVideos) page.videos else page.videos.take(5)
                        item(key = "artist_videos_header") {
                            Spacer(Modifier.height(16.dp))
                            HomeSectionHeader(
                                title = "Videos",
                                onShowAllClick = if (page.videos.size > 5) {
                                    { showAllVideos = !showAllVideos }
                                } else {
                                    null
                                },
                                showAllExpanded = showAllVideos,
                            )
                        }
                        itemsIndexed(
                            items = visibleVideos,
                            key = { idx, video -> "vid_${video.id}_$idx" },
                        ) { idx, video ->
                            MusxSongItem(
                                song = video,
                                isCurrent = currentSong?.id == video.id,
                                isPlaying = isPlaying && currentSong?.id == video.id,
                                onClick = { onSongClick(page.videos, idx) },
                                onPlayNext = onPlayNext?.let { action -> { action(video) } },
                                onAddToQueue = onAddToQueue?.let { action -> { action(video) } },
                                onToggleFavorite = onToggleFavorite?.let { action -> { action(video) } },
                                isFavorite = isFavorite?.invoke(video) == true,
                                showDivider = idx < visibleVideos.lastIndex,
                                onLongClick = { onSongMoreClick(video) },
                            )
                        }
                    }

                    if (page.similarArtists.isNotEmpty()) {
                        item(key = "artist_similar") {
                            Spacer(Modifier.height(16.dp))
                            ArtistBrowseShelf(
                                title = "Fans might also like",
                                items = page.similarArtists,
                                circular = true,
                                onItemClick = onBrowseItemClick,
                            )
                        }
                    }

                    if (!page.bio.isNullOrBlank()) {
                        item(key = "artist_about") {
                            Spacer(Modifier.height(20.dp))
                            ArtistAboutCard(
                                name = page.name,
                                imageUrl = page.bannerUrl ?: page.avatarUrl,
                                subscribers = page.subscribers,
                                bio = page.bio,
                                onClick = { showBioDialog = true },
                                modifier = Modifier.padding(horizontal = PAGE_GUTTER),
                            )
                        }
                    }
                }
                    }
                    }
                }

                var showArtistMenu by remember { mutableStateOf(false) }
                val hasTopBarActions = hasBio || page.topSongs.isNotEmpty() || onShare != null
                GlasmioBackdropProvider(backdrop = topBarBackdrop ?: emptyBackdrop()) {
                CompositionLocalProvider(LocalLiquidBackdrop provides topBarBackdrop) {
                DetailHeroTopBar(
                    title = page.name,
                    showScrolledTitle = showScrolledTitle,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopCenter),
                    trailing = if (hasTopBarActions) {
                        {
                            if (onShare != null) {
                                MusxIconButton(
                                    onClick = { onShare(page.name, page.subscribers, page.id) },
                                    size = 36.dp,
                                    contentDescription = stringResource(R.string.action_share),
                                ) {
                                    MusxIconShare(
                                        tint = MusxTheme.colors.textPrimary,
                                        size = 18.dp,
                                    )
                                }
                            }
                            if (hasBio || page.topSongs.isNotEmpty()) {
                                Box {
                                    MusxIconButton(
                                        onClick = { showArtistMenu = true },
                                        size = 36.dp,
                                        contentDescription = stringResource(R.string.player_options_title),
                                    ) {
                                        MusxIconMoreHoriz(
                                            tint = MusxTheme.colors.textPrimary,
                                            size = 19.dp,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showArtistMenu,
                                        onDismissRequest = { showArtistMenu = false },
                                        modifier = Modifier.background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(12.dp)),
                                    ) {
                                        if (page.topSongs.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.library_shuffle), color = MusxTheme.colors.textPrimary) },
                                                leadingIcon = { MusxIconShuffle(tint = MusxTheme.colors.textSecondary, size = 18.dp) },
                                                onClick = {
                                                    showArtistMenu = false
                                                    onShuffle(page.topSongs)
                                                },
                                            )
                                        }
                                        if (hasBio) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.artist_about), color = MusxTheme.colors.textPrimary) },
                                                leadingIcon = { MusxIconInfo(tint = MusxTheme.colors.textSecondary, size = 18.dp) },
                                                onClick = {
                                                    showArtistMenu = false
                                                    showBioDialog = true
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        null
                    },
                )
                }
                }

                if (showBioDialog) {
                    Dialog(
                        onDismissRequest = { showBioDialog = false },
                        properties = DialogProperties(
                            usePlatformDefaultWidth = false,
                            decorFitsSystemWindows = false,
                        ),
                    ) {
                        val crossBackdrop = remember(topBarBackdrop) {
                            topBarBackdrop?.let(::CrossWindowBackdrop)
                        }
                        GlasmioBackdropProvider(backdrop = crossBackdrop ?: emptyBackdrop()) {
                        CompositionLocalProvider(LocalLiquidBackdrop provides crossBackdrop) {
                            GlasmioBottomSheet(
                                onDismiss = { showBioDialog = false },
                                scrollable = true,
                                headerContent = { dismiss ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        val sheetAvatar = remember(heroImage) { heroImage?.highResArtwork() }
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(MusxTheme.colors.surface),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (!sheetAvatar.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = sheetAvatar,
                                                    contentDescription = page.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                CoverPlaceholder(Modifier.fillMaxSize())
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = page.name,
                                                style = MusxTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MusxTheme.colors.textPrimary,
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!page.subscribers.isNullOrBlank()) {
                                                Text(
                                                    text = page.subscribers,
                                                    style = MusxTheme.typography.bodySmall,
                                                    color = MusxTheme.colors.textSecondary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Done",
                                            style = MusxTheme.typography.labelLarge.copy(
                                                color = MusxTheme.colors.accent,
                                            ),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { dismiss() }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                },
                            ) { _ ->
                                Text(
                                    text = page.bio?.takeIf { it.isNotBlank() } ?: page.name,
                                    style = MusxTheme.typography.bodyMedium.copy(
                                        lineHeight = 22.sp,
                                        color = MusxTheme.colors.textSecondary,
                                    ),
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

@Composable
private fun ArtistLatestReleaseCard(
    item: BrowseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = remember { RoundedCornerShape(22.dp) }
    val thumbShape = remember { RoundedCornerShape(10.dp) }
    val isDark = MusxTheme.colors.isDark
    val glassBg = detailHeroGlassBackground()
    val liquidBackdrop = if (LocalLiquidGlass.current) LocalLiquidBackdrop.current else null
    val cardSurface = if (liquidBackdrop != null) {
        Modifier.musxLiquidGlassSurface(
            backdrop = liquidBackdrop,
            shape = { cardShape },
            containerColor = glassBg,
            isDark = isDark,
            blurRadius = 6.dp,
            refractionHeight = 10.dp,
            refractionAmount = 18.dp,
            surfaceAlpha = if (isDark) 0.22f else 0.42f,
            highlightAlpha = 0f,
            innerShadowAlpha = 0f,
        )
    } else {
        Modifier.clip(cardShape).background(glassBg)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(cardSurface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(thumbShape)
                .background(MusxTheme.colors.surface),
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl.highResArtwork(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CoverPlaceholder(Modifier.fillMaxSize())
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.artist_latest_release).uppercase(),
                style = MusxTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color.White.copy(alpha = 0.72f) else MusxTheme.colors.accent,
                ),
                maxLines = 1,
            )
            Text(
                text = item.title,
                style = MusxTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MusxTheme.typography.bodySmall,
                    color = if (isDark) Color.White.copy(alpha = 0.70f) else MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ArtistReleaseSpotlightRow(
    item: BrowseItem,
    onClick: () -> Unit,
) {
    val thumbShape = remember { ContinuousCornerShape(14.dp) }
    val rowShape = remember { ContinuousCornerShape(16.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(thumbShape)
                .background(MusxTheme.colors.surfaceElevated),
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl.highResArtwork(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CoverPlaceholder(Modifier.fillMaxSize())
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = item.title,
                style = MusxTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MusxTheme.typography.bodySmall,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MusxIconChevronRight(
            tint = MusxTheme.colors.textTertiary,
            size = 18.dp,
        )
    }
}

@Composable
private fun ArtistAboutCard(
    name: String,
    imageUrl: String?,
    subscribers: String?,
    bio: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember { ContinuousCornerShape(20.dp) }
    val resolved = remember(imageUrl) { imageUrl?.highResArtwork() }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.artist_about),
            style = MusxTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MusxTheme.colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(shape)
                .background(MusxTheme.colors.surfaceElevated)
                .clickable(onClick = onClick),
        ) {
            if (!resolved.isNullOrBlank()) {
                AsyncImage(
                    model = resolved,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Black.copy(alpha = 0.55f),
                                0.35f to Color.Black.copy(alpha = 0.25f),
                                1.00f to Color.Black.copy(alpha = 0.86f),
                            )
                        )
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MusxIconInfo(
                    tint = MusxTheme.colors.auroraMid,
                    size = 16.dp,
                )
                Text(
                    text = name.uppercase(),
                    style = MusxTheme.typography.labelSmall.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!subscribers.isNullOrBlank()) {
                        Text(
                            text = subscribers,
                            style = MusxTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = bio,
                        style = MusxTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MusxIconChevronRight(
                    tint = Color.White.copy(alpha = 0.85f),
                    size = 20.dp,
                )
            }
        }
    }
}

@Composable
private fun ArtistBrowseShelf(
    title: String,
    items: List<BrowseItem>,
    circular: Boolean,
    onItemClick: (BrowseItem) -> Unit,
) {
    Column {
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
                    circular = circular,
                    onClick = { onItemClick(item) },
                )
            }
        }
    }
}
