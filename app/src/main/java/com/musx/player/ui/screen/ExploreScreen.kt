package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.Song
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.theme.MusxTheme

@Composable
fun ExploreScreen(
    topPicks: List<Song>,
    trending: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onShuffleAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isLoading && topPicks.isEmpty() && trending.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BufferingSpinner(color = MusxTheme.colors.accent, modifier = Modifier.size(48.dp))
                BasicText(
                    text = "Exploring Music...",
                    style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textSecondary)
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // Hero Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        BasicText(
                            text = "Listen Now",
                            style = MusxTheme.typography.headline.copy(color = MusxTheme.colors.textPrimary)
                        )
                        BasicText(
                            text = "Stream Top Releases & Charts",
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                        )
                    }

                    MusxButton(
                        text = "Shuffle",
                        onClick = onShuffleAllClick,
                        variant = MusxButtonVariant.CONTAINER,
                        icon = {
                            MusxIconShuffle(tint = MusxTheme.colors.accent, size = 16.dp)
                        }
                    )
                }
            }
        }

        // Shelf 1: Top Picks Horizontal Carousel
        if (topPicks.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BasicText(
                        text = "Top Picks",
                        style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(topPicks, key = { it.id }) { song ->
                            ExploreTileCard(
                                song = song,
                                isPlaying = isPlaying && currentSong?.id == song.id,
                                onClick = { onSongClick(song, topPicks) }
                            )
                        }
                    }
                }
            }
        }

        // Shelf 2: Trending Chart Tracks
        if (trending.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BasicText(
                        text = "Trending Now",
                        style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                    )

                    trending.forEach { song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.id == song.id,
                            onClick = { onSongClick(song, trending) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreTileCard(
    song: Song,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(150.dp)
            .clip(ContinuousCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(150.dp)
        ) {
            MusxArtworkImage(
                artworkUrl = song.artworkUrl,
                modifier = Modifier.fillMaxSize(),
                shape = ContinuousCornerShape(14.dp)
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    MusxIconPlay(tint = MusxTheme.colors.accent, size = 36.dp)
                }
            }
        }

        BasicText(
            text = song.title,
            style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BasicText(
            text = song.artist,
            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
