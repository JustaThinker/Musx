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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconLibrary
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.theme.MusxTheme

@Composable
fun LibraryScreen(
    favorites: List<Song>,
    recentlyPlayed: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onShuffleAllClick: (List<Song>) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 28.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        BasicText(
                            text = "Library",
                            style = MusxTheme.typography.headline.copy(color = MusxTheme.colors.textPrimary)
                        )
                        BasicText(
                            text = "${favorites.size + recentlyPlayed.size} saved tracks",
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                        )
                    }

                    if (favorites.isNotEmpty() || recentlyPlayed.isNotEmpty()) {
                        MusxButton(
                            text = "Shuffle",
                            onClick = { onShuffleAllClick(if (favorites.isNotEmpty()) favorites else recentlyPlayed) },
                            variant = MusxButtonVariant.CONTAINER,
                            icon = {
                                MusxIconShuffle(tint = MusxTheme.colors.accent, size = 16.dp)
                            }
                        )
                    }
                }
            }
        }

        // Section: Favorites
        if (favorites.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        text = "Favorites",
                        style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    favorites.forEach { song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.id == song.id,
                            onClick = { onSongClick(song, favorites) }
                        )
                    }
                }
            }
        }

        // Section: Recently Played Streams
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        text = "Recently Played",
                        style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    recentlyPlayed.forEach { song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.id == song.id,
                            onClick = { onSongClick(song, recentlyPlayed) }
                        )
                    }
                }
            }
        }

        // Empty State
        if (favorites.isEmpty() && recentlyPlayed.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MusxIconLibrary(tint = MusxTheme.colors.textTertiary, size = 52.dp)
                        BasicText(
                            text = "Your Library is Empty",
                            style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary)
                        )
                        BasicText(
                            text = "Search YouTube to play and favorite tracks",
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                        )
                    }
                }
            }
        }
    }
}
