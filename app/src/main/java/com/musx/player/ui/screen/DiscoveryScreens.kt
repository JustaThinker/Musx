package com.musx.player.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.ChipsRow
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxIconApplePlay
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.ChartsViewModel
import com.musx.player.viewmodels.NewReleaseViewModel

@Composable
fun ChartsScreen(
    viewModel: ChartsViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (Song, List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 140.dp),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.chartSongs.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()

    SongCollectionDiscoveryLayout(
        title = "Charts",
        subtitle = "$selectedRegion Top Tracks",
        state = state,
        currentSong = currentSong,
        isPlaying = isPlaying,
        onBack = onBack,
        onRetry = { viewModel.loadCharts(selectedRegion) },
        onPlaySongs = onPlaySongs,
        showRankNumbers = true,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        headerExtra = {
            ChipsRow(
                chips = viewModel.regions.map { it to it },
                currentValue = selectedRegion,
                onValueUpdate = { viewModel.loadCharts(it) },
            )
        },
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun NewReleasesScreen(
    viewModel: NewReleaseViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (Song, List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 140.dp),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.releases.collectAsStateWithLifecycle()

    SongCollectionDiscoveryLayout(
        title = "New Releases",
        subtitle = "Fresh tracks and singles",
        state = state,
        currentSong = currentSong,
        isPlaying = isPlaying,
        onBack = onBack,
        onRetry = { viewModel.loadNewReleases() },
        onPlaySongs = onPlaySongs,
        showRankNumbers = false,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
private fun SongCollectionDiscoveryLayout(
    title: String,
    subtitle: String,
    state: UiState<List<Song>>,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlaySongs: (Song, List<Song>) -> Unit,
    showRankNumbers: Boolean,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    headerExtra: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 0.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                MusxOverlayHeader(
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    nav = MusxHeaderNav.BACK,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                )
            }

            if (headerExtra != null) {
                item(key = "header_extra") {
                    headerExtra()
                    Spacer(Modifier.height(4.dp))
                }
            }

            when (state) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BufferingSpinner(
                                color = MusxTheme.colors.accent,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MusxScreenInset, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BasicText(
                                text = state.message,
                                style = MusxTheme.typography.bodyMedium.copy(
                                    color = MusxTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                ),
                            )
                            MusxButton(
                                text = stringResource(R.string.action_retry),
                                onClick = onRetry,
                                variant = MusxButtonVariant.CONTAINER,
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val songs = state.data
                    if (songs.isNotEmpty()) {
                        item(key = "actions") {
                            val pillShape = ContinuousCornerShape(14.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MusxScreenInset, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MusxButton(
                                    text = "Play all",
                                    onClick = { onPlaySongs(songs.first(), songs) },
                                    variant = MusxButtonVariant.FILLED,
                                    shape = pillShape,
                                    icon = { MusxIconApplePlay(tint = MusxTheme.colors.onAccent, size = 18.dp) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                )
                                MusxButton(
                                    text = "Shuffle",
                                    onClick = {
                                        val shuffled = songs.shuffled()
                                        onPlaySongs(shuffled.first(), shuffled)
                                    },
                                    variant = MusxButtonVariant.GLASS,
                                    shape = pillShape,
                                    icon = { MusxIconShuffle(tint = MusxTheme.colors.textPrimary, size = 18.dp) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                )
                            }
                        }

                        itemsIndexed(
                            items = songs,
                            key = { idx, song -> "${song.id}_$idx" },
                        ) { idx, song ->
                            MusxSongItem(
                                song = song,
                                isCurrent = currentSong?.id == song.id,
                                isPlaying = isPlaying && currentSong?.id == song.id,
                                onClick = { onPlaySongs(song, songs) },
                                onPlayNext = onPlayNext?.let { action -> { action(song) } },
                                onAddToQueue = onAddToQueue?.let { action -> { action(song) } },
                                isFavorite = isFavorite?.invoke(song) == true,
                                onToggleFavorite = onToggleFavorite?.let { action -> { action(song) } },
                                rank = if (showRankNumbers) idx + 1 else null,
                                showDivider = idx < songs.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }
}
