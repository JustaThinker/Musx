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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxIconApplePlay
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconEdit
import com.musx.player.ui.component.MusxIconShuffle
import com.musx.player.ui.component.MusxIconTrash
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.CachePlaylistViewModel
import com.musx.player.viewmodels.DownloadLibraryViewModel
import com.musx.player.viewmodels.LocalPlaylistViewModel

@Composable
fun LocalPlaylistScreen(
    playlistId: String,
    initialTitle: String,
    viewModel: LocalPlaylistViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onSongMoreClick: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    LaunchedEffect(playlistId) {
        viewModel.loadPlaylist(playlistId, initialTitle)
    }

    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val songs by viewModel.songs.collectAsStateWithLifecycle()

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(playlist?.title) { mutableStateOf(playlist?.title ?: initialTitle) }

    LocalTrackCollectionLayout(
        title = playlist?.title ?: initialTitle,
        subtitle = "${songs.size} tracks",
        songs = songs,
        emptyMessage = "No songs in this playlist yet.",
        currentSong = currentSong,
        isPlaying = isPlaying,
        onBack = onBack,
        onSongClick = onSongClick,
        onShuffle = onShuffle,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onSongMoreClick = onSongMoreClick,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MusxIconButton(
                    onClick = { showRenameDialog = true },
                    size = 38.dp,
                    contentDescription = "Rename",
                ) {
                    MusxIconEdit(tint = MusxTheme.colors.textPrimary, size = 18.dp)
                }
                MusxIconButton(
                    onClick = { viewModel.deletePlaylist(onDeleted = onBack) },
                    size = 38.dp,
                    contentDescription = "Delete",
                ) {
                    MusxIconTrash(tint = MusxTheme.colors.error, size = 18.dp)
                }
            }
        },
        contentPadding = contentPadding,
    )

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.library_rename_playlist),
                    style = MusxTheme.typography.titleLarge,
                    color = MusxTheme.colors.textPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        viewModel.renamePlaylist(renameText)
                        showRenameDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save), color = MusxTheme.colors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = MusxTheme.colors.textSecondary)
                }
            },
        )
    }
}

@Composable
fun DownloadLibraryScreen(
    viewModel: DownloadLibraryViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onSongMoreClick: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    val songs by viewModel.downloadedSongs.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageUsedBytes.collectAsStateWithLifecycle()

    LaunchedEffect(songs.size) {
        viewModel.refreshStorageSize()
    }

    LocalTrackCollectionLayout(
        title = stringResource(R.string.library_downloads),
        subtitle = "${songs.size} tracks • ${formatStorageMb(storageBytes)}",
        songs = songs,
        emptyMessage = "No downloaded songs yet.",
        currentSong = currentSong,
        isPlaying = isPlaying,
        onBack = onBack,
        onSongClick = onSongClick,
        onShuffle = onShuffle,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onSongMoreClick = onSongMoreClick,
        contentPadding = contentPadding,
    )
}

@Composable
fun CachePlaylistScreen(
    viewModel: CachePlaylistViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onSongMoreClick: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
) {
    val songs by viewModel.cachedSongs.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()

    LocalTrackCollectionLayout(
        title = stringResource(R.string.library_cached_songs),
        subtitle = "${songs.size} tracks • ${formatStorageMb(cacheBytes)}",
        songs = songs,
        emptyMessage = "No cached songs right now.",
        currentSong = currentSong,
        isPlaying = isPlaying,
        onBack = onBack,
        onSongClick = onSongClick,
        onShuffle = onShuffle,
        onPlayNext = onPlayNext,
        onAddToQueue = onAddToQueue,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onSongMoreClick = onSongMoreClick,
        trailing = if (cacheBytes > 0L) {
            {
                TextButton(onClick = { viewModel.clearCache() }) {
                    Text(stringResource(R.string.action_clear), color = MusxTheme.colors.error)
                }
            }
        } else null,
        contentPadding = contentPadding,
    )
}

@Composable
private fun LocalTrackCollectionLayout(
    title: String,
    subtitle: String,
    songs: List<Song>,
    emptyMessage: String,
    currentSong: Song?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onSongMoreClick: ((Song) -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
            .statusBarsPadding()
    ) {
        MusxOverlayHeader(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            nav = MusxHeaderNav.BACK,
            trailing = trailing,
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
        )

        if (songs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = emptyMessage,
                    style = MusxTheme.typography.bodyMedium,
                    color = MusxTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp },
                ),
            ) {
                item(key = "local_actions") {
                    val pillShape = remember { ContinuousCornerShape(14.dp) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = PAGE_GUTTER, end = PAGE_GUTTER, top = 4.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MusxButton(
                            text = stringResource(R.string.action_play),
                            onClick = { onSongClick(songs, 0) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            variant = MusxButtonVariant.FILLED,
                            shape = pillShape,
                            icon = { MusxIconApplePlay(tint = MusxTheme.colors.onAccent, size = 18.dp) },
                        )
                        MusxButton(
                            text = stringResource(R.string.library_shuffle),
                            onClick = { onShuffle(songs) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            variant = MusxButtonVariant.GLASS,
                            shape = pillShape,
                            icon = { MusxIconShuffle(tint = MusxTheme.colors.textPrimary, size = 18.dp) },
                        )
                    }
                }

                itemsIndexed(
                    items = songs,
                    key = { idx, song -> "local_${song.id}_$idx" },
                ) { idx, song ->
                    MusxSongItem(
                        song = song,
                        isCurrent = currentSong?.id == song.id,
                        isPlaying = isPlaying && currentSong?.id == song.id,
                        onClick = { onSongClick(songs, idx) },
                        onPlayNext = onPlayNext?.let { action -> { action(song) } },
                        onAddToQueue = onAddToQueue?.let { action -> { action(song) } },
                        onToggleFavorite = onToggleFavorite?.let { action -> { action(song) } },
                        isFavorite = isFavorite?.invoke(song) == true,
                        showDivider = idx < songs.lastIndex,
                        onLongClick = onSongMoreClick?.let { action -> { action(song) } },
                    )
                }
            }
        }
    }
}

private fun formatStorageMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) "%.1f GB".format(mb / 1024.0) else "%.1f MB".format(mb)
}
