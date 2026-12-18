package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.jiosaavn.JioSaavnService
import com.musx.player.data.model.RemoteEntry
import com.musx.player.data.model.RemoteSource
import com.musx.player.data.model.Song
import com.musx.player.data.sources.RemoteSources
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxBottomInset
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.topBarStatusInset
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.launch

/**
 * One remote library, one folder at a time.
 *
 * SMB and WebDAV are directories, so this walks them: the listing is one level
 * deep per tap, and the current path is a local stack rather than a navigation
 * route, because stepping up and down a share should not fill the back stack
 * with forty overlays.
 *
 * JioSaavn has no folders to walk — it is a search field — and a row only
 * becomes playable once its stream URL is decrypted, because the catalogue's
 * search results carry an encrypted media URL, not something the player opens.
 */
@Composable
fun RemoteBrowseScreen(
    source: RemoteSource,
    onBack: () -> Unit,
    onPlay: (Song, List<Song>) -> Unit,
    currentSongId: String?,
    modifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp = MusxBottomInset,
) {
    val root = remember(source) { RemoteSources.rootPath(source) }
    var stack by remember(source) { mutableStateOf(listOf(root)) }
    var folders by remember(source) { mutableStateOf<List<RemoteEntry>>(emptyList()) }
    var songs by remember(source) { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember(source) { mutableStateOf(false) }
    var error by remember(source) { mutableStateOf<String?>(null) }
    var query by remember(source) { mutableStateOf("") }
    var reloadKey by remember(source) { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val currentPath = stack.last()

    LaunchedEffect(source, currentPath, reloadKey) {
        if (source == RemoteSource.JIOSAAVN) return@LaunchedEffect
        loading = true
        error = null
        val listing = RemoteSources.browse(source, currentPath)
        val opened = listing.getOrNull()
        folders = opened?.folders.orEmpty()
        songs = opened?.songs.orEmpty()
        error = when {
            opened == null -> listing.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                ?: "Could not read this folder."
            !opened.isEmpty -> null
            !RemoteSources.isConfigured(source) -> "Add the server in Settings → Storage first."
            else -> "This folder is empty."
        }
        loading = false
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background),
        contentPadding = PaddingValues(
            start = MusxScreenInset,
            end = MusxScreenInset,
            top = topBarStatusInset(),
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MusxOverlayHeader(
                title = when {
                    source == RemoteSource.JIOSAAVN -> source.title
                    stack.size > 1 -> crumbLabel(currentPath)
                    else -> source.title
                },
                subtitle = when {
                    loading -> "Loading…"
                    source == RemoteSource.JIOSAAVN -> "Search the catalogue"
                    else -> "${folders.size} folders · ${songs.size} tracks"
                },
                onBack = onBack,
                nav = MusxHeaderNav.CLOSE,
            )
        }

        if (source == RemoteSource.JIOSAAVN) {
            item {
                SearchField(query = query, onQueryChange = { query = it }) {
                    if (query.isBlank()) return@SearchField
                    scope.launch {
                        loading = true
                        error = null
                        folders = emptyList()
                        val results = JioSaavnService.searchSongs(query.trim())
                        songs = results.map { raw ->
                            Song(
                                id = "saavn:${raw.id}",
                                title = com.musx.player.data.jiosaavn.decodeSaavnText(raw.title),
                                artist = raw.moreInfo.artistMap.primaryArtists
                                    .joinToString(", ") { com.musx.player.data.jiosaavn.decodeSaavnText(it.name) },
                                album = com.musx.player.data.jiosaavn.decodeSaavnText(raw.moreInfo.album),
                                duration = (raw.moreInfo.duration.toLongOrNull() ?: 0L) * 1000L,
                                artworkUrl = raw.image.ifBlank { null },
                                videoId = "saavn:${raw.id}",
                                isOnline = true,
                            )
                        }
                        if (songs.isEmpty()) error = "No results for “$query”."
                        loading = false
                    }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (stack.size > 1) {
                        MusxButton(
                            text = "Up",
                            onClick = { stack = stack.dropLast(1) },
                            variant = MusxButtonVariant.CONTAINER,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    MusxButton(
                        text = "Reload",
                        onClick = { reloadKey++ },
                        variant = MusxButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (loading) {
            item {
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = MusxTheme.colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        error?.let { message ->
            item {
                BasicText(
                    text = message,
                    style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
                )
            }
        }

        items(folders, key = { "folder:${it.path}" }) { folder ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { stack = stack + folder.path }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(ContinuousCornerShape(10.dp))
                        .background(MusxTheme.colors.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "›",
                        style = MusxTheme.typography.headline.copy(color = MusxTheme.colors.textSecondary),
                    )
                }
                Column(Modifier.weight(1f)) {
                    BasicText(
                        text = folder.name,
                        style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = "Folder",
                        style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textTertiary),
                    )
                }
            }
        }

        items(songs, key = { it.id }) { song ->
            val isCurrent = song.id == currentSongId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (source == RemoteSource.JIOSAAVN) {
                            // The player cannot open an encrypted catalogue URL,
                            // so the resolution happens here, on the tap, and the
                            // row is played with its real CDN address attached.
                            scope.launch {
                                val saavnId = song.videoId.removePrefix("saavn:")
                                val stream = JioSaavnService.getStreamUrl(saavnId)
                                if (stream != null) {
                                    // The queue is what the player installs, so
                                    // the resolved row has to replace the tapped
                                    // one inside it — passing the untouched list
                                    // would play every Saavn row as an
                                    // unresolvable catalogue stub.
                                    val resolved = song.copy(streamUrl = stream.url)
                                    onPlay(
                                        resolved,
                                        songs.map { if (it.id == song.id) resolved else it },
                                    )
                                } else {
                                    error = "Could not resolve “${song.title}”."
                                }
                            }
                        } else {
                            onPlay(song, songs)
                        }
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(ContinuousCornerShape(10.dp))
                        .background(
                            if (isCurrent) MusxTheme.colors.accentContainer
                            else MusxTheme.colors.surfaceElevated
                        ),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    BasicText(
                        text = song.title,
                        style = MusxTheme.typography.bodyLarge.copy(
                            color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = listOf(song.artist, song.album)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { source.title },
                        style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp)
                    .height(0.5.dp)
                    .background(MusxTheme.colors.divider)
            )
        }
    }
}

/** Last path segment, for the header when you are inside a folder. */
private fun crumbLabel(path: String): String {
    val raw = path.trimEnd('/').substringAfterLast('/')
    if (raw.isBlank()) return "Library"
    return runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    com.musx.player.ui.component.MusxSearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = "Search songs",
        onSubmit = onSubmit,
        cornerRadius = 14.dp,
        bordered = true,
        modifier = Modifier.fillMaxWidth(),
        trailing = {
            MusxButton(text = "Go", onClick = onSubmit, variant = MusxButtonVariant.CONTAINER)
        },
    )
}
