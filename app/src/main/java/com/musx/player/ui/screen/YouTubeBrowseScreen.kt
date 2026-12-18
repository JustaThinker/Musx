package com.musx.player.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.MoodGenre
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.CoverPlaceholder
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxMiniEqualizer
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.ShimmerBox
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.YouTubeBrowseViewModel

@Composable
fun YouTubeBrowseScreen(
    browseId: String,
    title: String,
    params: String? = null,
    knownGenres: List<MoodGenre> = emptyList(),
    onBack: () -> Unit,
    onItemClick: (ShelfItem) -> Unit,
    onSongPlay: (Song, List<Song>) -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
    viewModel: YouTubeBrowseViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LaunchedEffect(browseId, params, title) {
        viewModel.load(
            browseId = browseId,
            params = params,
            fallbackTitle = title,
            knownGenres = knownGenres,
        )
    }

    val state by viewModel.state.collectAsState()
    val browseResult by viewModel.result.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val gridState = rememberLazyGridState()

    val displayTitle = browseResult?.title?.takeIf { it.isNotBlank() } ?: title
    val items = browseResult?.items.orEmpty()
    val playableSongs = remember(items) {
        items.mapNotNull { entry ->
            val vid = entry.videoId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Song(
                id = vid,
                title = entry.title,
                artist = entry.subtitle,
                artworkUrl = entry.thumbnailUrl,
                videoId = vid,
                isVideo = entry.isVideo,
                isOnline = true,
            )
        }.distinctBy { it.videoId }
    }

    LaunchedEffect(gridState, items.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex != null && lastVisibleIndex >= items.size - 4) {
                    viewModel.loadMore()
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MusxOverlayHeader(
                title = displayTitle,
                onBack = onBack,
                nav = MusxHeaderNav.BACK,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 4.dp),
            )

            when {
                state is UiState.Loading && browseResult == null -> {
                    // Shimmer skeleton grid
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp },
                            top = 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(8) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ShimmerBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = ContinuousCornerShape(16.dp),
                                )
                                ShimmerBox(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(14.dp),
                                    shape = ContinuousCornerShape(4.dp),
                                )
                                ShimmerBox(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(12.dp),
                                    shape = ContinuousCornerShape(4.dp),
                                )
                            }
                        }
                    }
                }

                state is UiState.Error && browseResult == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = (state as UiState.Error).message,
                                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                            )
                            MusxButton(
                                text = stringResource(R.string.action_retry),
                                onClick = {
                                    viewModel.load(
                                        browseId = browseId,
                                        params = params,
                                        fallbackTitle = title,
                                        knownGenres = knownGenres,
                                    )
                                },
                                variant = MusxButtonVariant.CONTAINER,
                            )
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp },
                            top = 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = items,
                            key = { it.videoId ?: it.browseId ?: "${it.title}|${it.subtitle}" },
                        ) { item ->
                            val isItemActive = item.videoId != null &&
                                (currentSong?.videoId == item.videoId || currentSong?.id == item.videoId)

                            YouTubeBrowseGridCard(
                                item = item,
                                isActive = isItemActive,
                                isPlaying = isPlaying && isItemActive,
                                onClick = {
                                    if (!item.videoId.isNullOrBlank()) {
                                        val song = playableSongs.firstOrNull { it.videoId == item.videoId }
                                            ?: Song(
                                                id = item.videoId,
                                                title = item.title,
                                                artist = item.subtitle,
                                                artworkUrl = item.thumbnailUrl,
                                                videoId = item.videoId,
                                                isVideo = item.isVideo,
                                                isOnline = true
                                            )
                                        val queue = if (playableSongs.isNotEmpty()) playableSongs else listOf(song)
                                        onSongPlay(song, queue)
                                    } else {
                                        onItemClick(item)
                                    }
                                }
                            )
                        }

                        if (isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = MusxTheme.colors.accent,
                                        strokeWidth = 2.dp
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
private fun YouTubeBrowseGridCard(
    item: ShelfItem,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = remember { ContinuousCornerShape(12.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(cardShape)
                .then(
                    if (isActive) Modifier.border(1.5.dp, MusxTheme.colors.accent, cardShape) else Modifier
                )
                .background(MusxTheme.colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CoverPlaceholder(modifier = Modifier.fillMaxSize())
            }

            // Play overlay or active indicator
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MusxTheme.colors.accent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MusxTheme.colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPlaying) {
                            MusxMiniEqualizer(
                                color = MusxTheme.colors.onAccent,
                                modifier = Modifier.size(width = 16.dp, height = 14.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = MusxTheme.colors.onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = item.title,
            style = MusxTheme.typography.rowTitle.copy(
                color = if (isActive) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.subtitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.subtitle,
                style = MusxTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MusxTheme.colors.textSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
