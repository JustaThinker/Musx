package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.R
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.LibraryPage
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.model.UserPlaylist
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.data.spotify.SpotifyPlaylistInfo
import com.musx.player.viewmodels.SpotifyImportState
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LIBRARY_CARD_WIDTH
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxPageTitle
import com.musx.player.ui.component.PAGE_GUTTER
import com.musx.player.ui.component.ShelfRow
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.SignInBanner
import com.musx.player.ui.component.feedSkeleton
import com.musx.player.ui.component.glasmioPressFeedback
import com.musx.player.ui.component.longPressMenuClickable
import com.musx.player.ui.component.musxGlassCardSurface
import com.musx.player.ui.component.rememberGlasmioPressState
import com.musx.player.ui.theme.MusxTheme

const val DOWNLOADS_BROWSE_ID = "local:downloads"
const val LOCAL_MUSIC_BROWSE_ID = "local:all"
const val CACHE_FOLDER_BROWSE_ID = "local:cache"
const val WEBDAV_BROWSE_ID = "remote:webdav"
const val SMB_BROWSE_ID = "remote:smb"
const val SPOTIFY_BROWSE_ID = "app:spotify"
const val LOCAL_PLAYLIST_PREFIX = "local:playlist:"

private const val LIBRARY_ROW_MAX_ITEMS = 5
private val LINK_ICON_SIZE = 24.dp
private val LINK_ICON_GAP = 16.dp

private fun ShelfItem.isArtistBrowse(): Boolean =
    browseId?.startsWith("UC") == true ||
        browseId?.startsWith("FEmusic_library_corpus_track_artists") == true

data class LibraryLink(
    val item: ShelfItem,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    signedIn: Boolean,
    hideSignInBanner: Boolean = false,
    state: UiState<LibraryPage>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    localPlaylists: List<UserPlaylist>,
    downloadedSongs: List<Song>,
    pinnedPlaylists: List<String>,
    showCacheFolder: Boolean,
    webdavConfigured: Boolean,
    smbConfigured: Boolean,
    spotifyConnected: Boolean,
    onShelfItemClick: (ShelfItem) -> Unit,
    onShelfItemLongPress: (ShelfItem) -> Unit,
    onShowAll: (HomeShelf, Boolean) -> Unit,
    onCreateLocalPlaylist: (String) -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)? = null,
    activeSourceId: String? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
) {
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var isListView by rememberSaveable { mutableStateOf(true) }

    val links = rememberLibraryLinks(
        showCacheFolder = showCacheFolder,
        webdavConfigured = webdavConfigured,
        smbConfigured = smbConfigured,
        spotifyConnected = spotifyConnected,
    )

    val onDeviceTitle = stringResource(R.string.library_on_device)
    val onDeviceItems = remember(downloadedSongs) {
        downloadedSongs.map { song ->
            ShelfItem(
                title = song.title,
                subtitle = song.artist,
                thumbnailUrl = song.artworkUrl,
                videoId = song.videoId.ifBlank { song.id },
                browseId = null,
            )
        }
    }

    val localPlaylistItems = remember(localPlaylists) {
        localPlaylists.map { pl ->
            ShelfItem(
                title = pl.title,
                subtitle = "${pl.trackCount} songs",
                thumbnailUrl = pl.thumbnailUrl,
                videoId = null,
                browseId = "$LOCAL_PLAYLIST_PREFIX${pl.id}",
            )
        }
    }

    val pullState = rememberPullToRefreshState()

    MusxLiquidWashLayer(
        washColor = LocalAmbientWashTint.current,
        isDark = MusxTheme.colors.isDark,
        listState = listState,
        modifier = modifier,
    ) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item(key = "library_header") {
                MusxPageTitle(
                    title = stringResource(R.string.library_title),
                    trailing = {
                        val liquidGlass = LocalLiquidGlass.current
                        val pillPressState = rememberGlasmioPressState { 80f }
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .glasmioPressFeedback(
                                    state = pillPressState,
                                    liftDp = 3f,
                                    glowColor = if (MusxTheme.colors.isDark) Color.White else Color.Black,
                                    glowMaxAlpha = if (liquidGlass) 0.28f else 0.14f,
                                    shape = CircleShape,
                                )
                                .musxGlassCardSurface(
                                    shape = CircleShape,
                                    blurRadius = 8.dp,
                                )
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { showCreatePlaylistDialog = true },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.library_new_playlist),
                                    tint = MusxTheme.colors.textPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(MusxTheme.colors.surfaceBorder),
                            )
                            IconButton(
                                onClick = { isListView = !isListView },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (isListView) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                    contentDescription = if (isListView) "Grid view" else "List view",
                                    tint = MusxTheme.colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            if (links.isNotEmpty()) {
                item(key = "library_links") {
                    LibraryLinkList(
                        links = links,
                        onClick = onShelfItemClick,
                    )
                }
            }

            if (onDeviceItems.isNotEmpty()) {
                item(key = "shelf:on_device") {
                    val onDeviceShelf = HomeShelf(title = onDeviceTitle, items = onDeviceItems)
                    LibraryGridShelf(
                        shelf = onDeviceShelf,
                        onItemClick = onShelfItemClick,
                        onItemLongPress = onShelfItemLongPress,
                        onShowAll = { onShowAll(onDeviceShelf, false) },
                        isListView = isListView,
                        compact = true,
                        activeSourceId = activeSourceId,
                    )
                }
            }

            if (!signedIn) {
                item(key = "shelf:playlists_signed_out") {
                    val playlistsShelf = HomeShelf(
                        title = YouTubeRepository.PLAYLISTS_SHELF,
                        items = localPlaylistItems,
                    ).pinnedFirst(pinnedPlaylists)
                    LibraryPlaylistShelf(
                        shelf = playlistsShelf,
                        onItemClick = onShelfItemClick,
                        onItemLongPress = onShelfItemLongPress,
                        onNewPlaylist = { showCreatePlaylistDialog = true },
                        onImportSpotifyPlaylist = onImportSpotifyPlaylist.takeIf { spotifyConnected },
                        onShowAll = { onShowAll(playlistsShelf, true) },
                        isListView = isListView,
                        activeSourceId = activeSourceId,
                    )
                }
                if (!hideSignInBanner) {
                    item(key = "library_sign_in_prompt") {
                        SignInBanner(
                            onSignIn = onSignIn,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                }
                return@LazyColumn
            }

            when (state) {
                is UiState.Loading -> {
                    feedSkeleton(shelves = 3)
                }

                is UiState.Error -> {
                    item(key = "library_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PAGE_GUTTER, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = state.message,
                                style = MusxTheme.typography.bodyMedium,
                                color = MusxTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(containerColor = MusxTheme.colors.accent),
                            ) {
                                Text(
                                    text = stringResource(R.string.action_retry),
                                    color = MusxTheme.colors.onAccent,
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val shelves = state.data.shelves
                    val remotePlaylistsShelf = shelves.firstOrNull { it.title == YouTubeRepository.PLAYLISTS_SHELF }
                    val mergedPlaylists = HomeShelf(
                        title = YouTubeRepository.PLAYLISTS_SHELF,
                        items = (localPlaylistItems + remotePlaylistsShelf?.items.orEmpty())
                            .distinctBy { it.browseId ?: it.title },
                    ).pinnedFirst(pinnedPlaylists)

                    item(key = "shelf:${YouTubeRepository.PLAYLISTS_SHELF}") {
                        LibraryPlaylistShelf(
                            shelf = mergedPlaylists,
                            onItemClick = onShelfItemClick,
                            onItemLongPress = onShelfItemLongPress,
                            onNewPlaylist = { showCreatePlaylistDialog = true },
                            onImportSpotifyPlaylist = onImportSpotifyPlaylist.takeIf { spotifyConnected },
                            onShowAll = { onShowAll(mergedPlaylists, true) },
                            isListView = isListView,
                            activeSourceId = activeSourceId,
                        )
                    }

                    // All remaining BitChord shelves: Albums, Artists, Subscriptions, Podcasts
                    shelves.filterNot { it.title == YouTubeRepository.PLAYLISTS_SHELF }.forEach { shelf ->
                        item(key = "shelf:${shelf.title}") {
                            LibraryGridShelf(
                                shelf = shelf,
                                onItemClick = onShelfItemClick,
                                onItemLongPress = onShelfItemLongPress,
                                onShowAll = { onShowAll(shelf, false) },
                                isListView = isListView,
                                activeSourceId = activeSourceId,
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreatePlaylistDialog = false
                newPlaylistName = ""
            },
            title = {
                Text(
                    text = stringResource(R.string.library_new_playlist),
                    style = MusxTheme.typography.titleLarge,
                    color = MusxTheme.colors.textPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.library_new_playlist_hint),
                            color = MusxTheme.colors.textTertiary,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank(),
                    onClick = {
                        onCreateLocalPlaylist(newPlaylistName.trim())
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        color = MusxTheme.colors.accent,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = MusxTheme.colors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
fun SpotifyImportDialog(
    state: SpotifyImportState,
    onDismiss: () -> Unit,
    onImport: (SpotifyPlaylistInfo) -> Unit,
    onRetry: () -> Unit,
) {
    val busy = state.importingPlaylistId != null
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.library_import_spotify),
                style = MusxTheme.typography.titleLarge,
                color = MusxTheme.colors.textPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    state.isLoadingPlaylists -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MusxTheme.colors.accent,
                            )
                            Text(
                                text = stringResource(R.string.spotify_import_loading),
                                style = MusxTheme.typography.bodyMedium,
                                color = MusxTheme.colors.textSecondary,
                            )
                        }
                    }
                    state.error != null && !busy -> {
                        Text(
                            text = state.error,
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textSecondary,
                        )
                        TextButton(onClick = onRetry) {
                            Text(
                                text = stringResource(R.string.action_retry),
                                color = MusxTheme.colors.accent,
                            )
                        }
                    }
                    state.playlists.isEmpty() && !busy -> {
                        Text(
                            text = stringResource(R.string.spotify_import_empty),
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textSecondary,
                        )
                    }
                    else -> {
                        if (state.error != null) {
                            Text(
                                text = state.error,
                                style = MusxTheme.typography.bodySmall,
                                color = MusxTheme.colors.error,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                        ) {
                            items(state.playlists, key = { it.id }) { playlist ->
                                val importing = state.importingPlaylistId == playlist.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !busy) { onImport(playlist) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    MusxArtworkImage(
                                        artworkUrl = playlist.artworkUrl,
                                        modifier = Modifier.size(44.dp),
                                        shape = ContinuousCornerShape(8.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MusxTheme.typography.rowTitle,
                                            color = MusxTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = when {
                                                importing -> stringResource(R.string.spotify_import_importing)
                                                playlist.trackCount > 0 -> stringResource(
                                                    R.string.spotify_import_tracks_count,
                                                    playlist.trackCount,
                                                )
                                                else -> stringResource(R.string.spotify_import_tap)
                                            },
                                            style = MusxTheme.typography.bodyMedium,
                                            color = MusxTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (importing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MusxTheme.colors.accent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = onDismiss,
            ) {
                Text(
                    text = stringResource(R.string.action_close),
                    color = MusxTheme.colors.accent,
                )
            }
        },
    )
}

@Composable
private fun rememberLibraryLinks(
    showCacheFolder: Boolean,
    webdavConfigured: Boolean,
    smbConfigured: Boolean,
    spotifyConnected: Boolean,
): List<LibraryLink> {
    val downloadsTitle = stringResource(R.string.library_downloads)
    val downloadsSub = stringResource(R.string.library_downloads_subtitle)
    val localTitle = stringResource(R.string.library_local_music)
    val localSub = stringResource(R.string.library_local_music_subtitle)
    val cacheTitle = stringResource(R.string.library_cached_songs)
    val cacheSub = stringResource(R.string.library_cached_songs_subtitle)
    val webdavTitle = stringResource(R.string.library_webdav)
    val webdavSub = stringResource(R.string.library_webdav_subtitle)
    val smbTitle = stringResource(R.string.library_smb)
    val smbSub = stringResource(R.string.library_smb_subtitle)
    val spotifyTitle = stringResource(R.string.library_spotify)
    val spotifySub = stringResource(R.string.library_spotify_subtitle)

    return remember(
        showCacheFolder,
        webdavConfigured,
        smbConfigured,
        spotifyConnected,
        downloadsTitle,
        localTitle,
        cacheTitle,
    ) {
        fun link(title: String, subtitle: String, browseId: String, icon: ImageVector) = LibraryLink(
            item = ShelfItem(
                title = title,
                subtitle = subtitle,
                thumbnailUrl = null,
                videoId = null,
                browseId = browseId,
            ),
            icon = icon,
        )
        listOfNotNull(
            link(downloadsTitle, downloadsSub, DOWNLOADS_BROWSE_ID, Icons.Rounded.Download),
            link(localTitle, localSub, LOCAL_MUSIC_BROWSE_ID, Icons.Rounded.Folder),
            link(cacheTitle, cacheSub, CACHE_FOLDER_BROWSE_ID, Icons.Rounded.Storage).takeIf { showCacheFolder },
            link(webdavTitle, webdavSub, WEBDAV_BROWSE_ID, Icons.Rounded.Cloud).takeIf { webdavConfigured },
            link(smbTitle, smbSub, SMB_BROWSE_ID, Icons.Rounded.Lan).takeIf { smbConfigured },
            link(spotifyTitle, spotifySub, SPOTIFY_BROWSE_ID, Icons.Rounded.LibraryMusic).takeIf { spotifyConnected },
        )
    }
}

@Composable
private fun LibraryLinkList(
    links: List<LibraryLink>,
    onClick: (ShelfItem) -> Unit,
) {
    Column(Modifier.padding(top = 4.dp, bottom = 22.dp)) {
        links.forEachIndexed { index, link ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clickable { onClick(link.item) }
                    .padding(horizontal = PAGE_GUTTER),
            ) {
                Icon(
                    imageVector = link.icon,
                    contentDescription = null,
                    tint = MusxTheme.colors.accent,
                    modifier = Modifier.size(LINK_ICON_SIZE),
                )
                Spacer(Modifier.width(LINK_ICON_GAP))
                Text(
                    text = link.item.title,
                    style = MusxTheme.typography.rowTitle,
                    color = MusxTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MusxTheme.colors.textTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (index < links.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = PAGE_GUTTER + LINK_ICON_SIZE + LINK_ICON_GAP),
                    thickness = 0.5.dp,
                    color = MusxTheme.colors.divider,
                )
            }
        }
    }
}

@Composable
private fun LibraryQuickGrid(
    title: String,
    items: List<ShelfItem>,
    activeSourceId: String?,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = 4.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeader(title = title)
        Column(
            modifier = Modifier.padding(horizontal = PAGE_GUTTER),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { item ->
                        val isActive = activeSourceId != null && item.browseId == activeSourceId
                        val isArtist = item.isArtistBrowse()
                        val artShape = if (isArtist) CircleShape else ContinuousCornerShape(14.dp)
                        val borderColor = if (isActive) {
                            MusxTheme.colors.auroraMid
                        } else {
                            MusxTheme.colors.surfaceBorder.copy(alpha = 0.45f)
                        }
                        val borderWidth = if (isActive) 1.5.dp else 0.5.dp

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .longPressMenuClickable(
                                    onClick = { onItemClick(item) },
                                    onLongClick = { onItemLongPress(item) },
                                ),
                            horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                            ) {
                                MusxArtworkImage(
                                    artworkUrl = item.thumbnailUrl,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(borderWidth, borderColor, artShape),
                                    shape = artShape,
                                )
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(7.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MusxTheme.colors.auroraMid)
                                            .border(1.dp, MusxTheme.colors.background.copy(alpha = 0.75f), CircleShape),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                style = MusxTheme.typography.rowTitle.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (isActive) MusxTheme.colors.auroraMid else MusxTheme.colors.textPrimary,
                                textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MusxTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                    ),
                                    color = MusxTheme.colors.textTertiary,
                                    textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryPlaylistShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: (() -> Unit)?,
    onShowAll: () -> Unit,
    isListView: Boolean = false,
    activeSourceId: String? = null,
) {
    val importListRow: (@Composable () -> Unit)? = onImportSpotifyPlaylist?.let { import ->
        {
            LibraryActionListRow(
                title = stringResource(R.string.library_import_spotify),
                subtitle = stringResource(R.string.library_import_spotify_subtitle),
                onClick = import,
            )
        }
    }
    val importCard: (@Composable () -> Unit)? = onImportSpotifyPlaylist?.let { import ->
        {
            LibraryNewTileCard(
                label = stringResource(R.string.library_import_spotify),
                subtitle = stringResource(R.string.library_import_spotify_subtitle),
                onClick = import,
                modifier = Modifier.width(LIBRARY_CARD_WIDTH),
            )
        }
    }

    LibraryGridShelf(
        shelf = shelf,
        onItemClick = onItemClick,
        onItemLongPress = onItemLongPress,
        onShowAll = onShowAll,
        isListView = isListView,
        compact = false,
        activeSourceId = activeSourceId,
        // Keep playlist creation on the header + icon so Playlists stays focused.
        leadingListRows = importListRow,
        leadingCard = importCard,
    )
}

@Composable
internal fun LibraryGridShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onShowAll: () -> Unit,
    leadingCard: (@Composable () -> Unit)? = null,
    leadingListRows: (@Composable () -> Unit)? = null,
    isListView: Boolean = false,
    compact: Boolean = false,
    activeSourceId: String? = null,
) {
    val leadingCount = if (leadingCard != null) 1 else 0
    val visibleItems = shelf.items.take((LIBRARY_ROW_MAX_ITEMS - leadingCount).coerceAtLeast(0))
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(
            title = shelf.title,
            subtitle = shelf.subtitle,
            onShowAll = onShowAll.takeIf { shelf.items.size + leadingCount > LIBRARY_ROW_MAX_ITEMS },
        )
        if (isListView) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                leadingListRows?.invoke()
                visibleItems.forEach { item ->
                    val isArtist = item.isArtistBrowse()
                    val isActive = activeSourceId != null && item.browseId == activeSourceId
                    LibraryCompactListRow(
                        item = item,
                        circular = isArtist,
                        isActive = isActive,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                    )
                }
            }
        } else {
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 14.dp),
            ) {
                leadingCard?.let { card -> item(key = "leading") { card() } }
                items(
                    items = visibleItems,
                    key = { it.browseId ?: it.videoId ?: "${it.title}_${it.subtitle}" },
                ) { item ->
                    val isActive = activeSourceId != null && item.browseId == activeSourceId
                    ShelfCard(
                        item = item,
                        compact = compact,
                        cardWidth = LIBRARY_CARD_WIDTH,
                        isCurrent = isActive,
                        onClick = { onItemClick(item) },
                        onLongPress = { onItemLongPress(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryActionListRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = PAGE_GUTTER, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(ContinuousCornerShape(10.dp))
                .background(MusxTheme.colors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = title,
                tint = MusxTheme.colors.accent,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MusxTheme.typography.rowTitle,
                color = MusxTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MusxTheme.typography.bodyMedium,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryCompactListRow(
    item: ShelfItem,
    circular: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val artShape = if (circular) CircleShape else ContinuousCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = PAGE_GUTTER, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MusxArtworkImage(
            artworkUrl = item.thumbnailUrl,
            modifier = Modifier
                .size(56.dp)
                .then(
                    if (isActive) Modifier.border(1.5.dp, MusxTheme.colors.accent, artShape) else Modifier
                ),
            shape = artShape,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MusxTheme.typography.rowTitle,
                color = if (isActive) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MusxTheme.typography.bodyMedium,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MusxTheme.colors.accent),
            )
        }
    }
}
