package com.musx.player.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.DetailPage
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.CoverPlaceholder
import com.musx.player.ui.component.HeroArtworkBackdropWash
import com.musx.player.ui.component.HomeSectionHeader
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconApplePlay
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.ShimmerBox
import com.musx.player.ui.component.TopBarBackButton
import com.musx.player.ui.component.detailHeroTopBarPillBackground
import com.musx.player.ui.player.highResArtwork
import com.musx.player.ui.theme.MusxTheme

/**
 * Screen displaying full details of an Album, Playlist, Artist, or Topic.
 * Shows artwork header, play/shuffle controls, full song listing with interactive playback,
 * and related release shelves.
 */
@Composable
fun DetailScreen(
    page: DetailPage,
    isLoading: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    isFavorite: (Song) -> Boolean,
    onItemClick: (ShelfItem, String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
) {
    val isScrolled = remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60
        }
    }

    MusxLiquidWashLayer(
        washColor = LocalAmbientWashTint.current,
        isDark = MusxTheme.colors.isDark,
        listState = listState,
        modifier = modifier,
    ) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp }
            )
        ) {
            // Header: Cover Artwork, Title, Subtitle & Action buttons
            item(key = "detail_header") {
                DetailHeaderSection(
                    page = page,
                    isLoading = isLoading,
                    onPlay = { if (page.songs.isNotEmpty()) onSongClick(page.songs, 0) },
                    onShuffle = { if (page.songs.isNotEmpty()) onShuffle(page.songs) }
                )
            }

            // Songs List
            if (isLoading && page.songs.isEmpty()) {
                items(6, key = { "detail_shimmer_$it" }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShimmerBox(
                            modifier = Modifier.size(48.dp),
                            shape = ContinuousCornerShape(8.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(16.dp),
                                shape = ContinuousCornerShape(4.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            ShimmerBox(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(12.dp),
                                shape = ContinuousCornerShape(4.dp)
                            )
                        }
                    }
                }
            } else if (page.songs.isNotEmpty()) {
                item(key = "tracks_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = stringResource(if (page.type == BrowseType.ARTIST) R.string.detail_top_songs else R.string.detail_tracks),
                            style = MusxTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        )
                        Spacer(Modifier.weight(1f))
                        BasicText(
                            text = stringResource(R.string.detail_song_count, page.songs.size),
                            style = MusxTheme.typography.bodySmall.copy(
                                color = MusxTheme.colors.textSecondary
                            )
                        )
                    }
                }

                itemsIndexed(
                    items = page.songs,
                    key = { index, song -> "song_${song.videoId}_$index" }
                ) { index, song ->
                    val isCurrent = currentSong?.videoId == song.videoId
                    MusxSongItem(
                        song = song,
                        isPlaying = isPlaying,
                        isCurrent = isCurrent,
                        onClick = { onSongClick(page.songs, index) },
                        onPlayNext = { onPlayNext(song) },
                        onAddToQueue = { onAddToQueue(song) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        isFavorite = isFavorite(song),
                        showDivider = index < page.songs.lastIndex,
                    )
                }
            } else if (!isLoading) {
                item(key = "empty_tracks") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = stringResource(R.string.detail_no_tracks),
                            style = MusxTheme.typography.bodyMedium.copy(
                                color = MusxTheme.colors.textSecondary
                            )
                        )
                    }
                }
            }

            // Related Shelves (Albums, Singles, Related Artists)
            if (page.shelves.isNotEmpty()) {
                page.shelves.forEachIndexed { shelfIndex, shelf ->
                    item(key = "shelf_header_${shelf.title}_$shelfIndex") {
                        Spacer(Modifier.height(16.dp))
                        HomeSectionHeader(
                            title = shelf.title,
                            subtitle = shelf.subtitle
                        )
                    }
                    item(key = "shelf_row_${shelf.title}_$shelfIndex") {
                        ShelfRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                count = shelf.items.size,
                                key = { itemIdx -> "shelf_item_${shelf.title}_$itemIdx" }
                            ) { itemIdx ->
                                val item = shelf.items[itemIdx]
                                MusxMediaCard(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    thumbnailUrl = item.thumbnailUrl,
                                    onClick = { onItemClick(item, shelf.title) },
                                )
                            }
                        }
                    }
                }
            }
        }

        TopBarBackButton(
            onClick = onBack,
            size = 40.dp,
            backgroundColor = detailHeroTopBarPillBackground(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
        )
    }
    }
}

@Composable
private fun DetailHeaderSection(
    page: DetailPage,
    isLoading: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedArt = remember(page.thumbnailUrl) { page.thumbnailUrl?.highResArtwork() }
    val heroPillShape = remember { ContinuousCornerShape(14.dp) }
    val isArtist = page.type == BrowseType.ARTIST
    val artworkShape = if (isArtist) CircleShape else ContinuousCornerShape(22.dp)
    val artworkSize = if (isArtist) 196.dp else 224.dp

    Box(modifier = modifier.fillMaxWidth()) {
        HeroArtworkBackdropWash(
            artworkUrl = resolvedArt,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 60.dp, start = PAGE_GUTTER, end = PAGE_GUTTER, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Artwork
            Box(
                modifier = Modifier
                    .size(artworkSize)
                    .shadow(
                        elevation = 20.dp,
                        shape = artworkShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f),
                        clip = false
                    )
                    .clip(artworkShape)
                    .background(MusxTheme.colors.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!resolvedArt.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedArt,
                        contentDescription = page.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CoverPlaceholder(modifier = Modifier.fillMaxSize())
                }
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = Color.White,
                            strokeWidth = 3.dp
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Title
            BasicText(
                text = page.title,
                style = MusxTheme.typography.headline.copy(
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    color = MusxTheme.colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Subtitle
            if (!page.subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = page.subtitle,
                    style = MusxTheme.typography.bodyMedium.copy(
                        color = MusxTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Apple-style twin borderless action pills (Play & Shuffle)
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusxButton(
                    text = stringResource(R.string.action_play),
                    onClick = onPlay,
                    variant = MusxButtonVariant.FILLED,
                    shape = heroPillShape,
                    icon = {
                        MusxIconApplePlay(
                            tint = MusxTheme.colors.onAccent,
                            size = 18.dp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = page.songs.isNotEmpty()
                )

                MusxButton(
                    text = stringResource(R.string.library_shuffle),
                    onClick = onShuffle,
                    variant = MusxButtonVariant.GLASS,
                    shape = heroPillShape,
                    icon = {
                        MusxIconShuffle(
                            tint = MusxTheme.colors.textPrimary,
                            size = 18.dp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = page.songs.isNotEmpty()
                )
            }
        }
    }
}
