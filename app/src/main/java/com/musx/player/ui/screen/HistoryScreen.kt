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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.TopBarBackButton
import com.musx.player.ui.component.musxTopAmbientWash
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.R
import java.util.Calendar

/** Date groupings inspired by Echo-Music. */
private enum class HistoryPeriod(val title: String) {
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_WEEK("This Week"),
    EARLIER("Earlier")
}

/**
 * Listening History Screen inspired by Echo-Music and SonicSpace.
 * Features time-period groupings (Today, Yesterday, This Week, Earlier),
 * instant shuffle play, search filtering, clear history, and per-track actions.
 */
@Composable
fun HistoryScreen(
    historySongs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    lastPlayedTimestamps: Map<String, Long> = emptyMap(),
    onSongClick: (Song, List<Song>) -> Unit,
    onShuffleAll: ((List<Song>) -> Unit)? = null,
    onClearHistory: () -> Unit,
    onRemoveSong: ((String) -> Unit)? = null,
    onBack: () -> Unit = {},
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val filteredSongs = remember(historySongs, searchQuery) {
        if (searchQuery.isBlank()) {
            historySongs
        } else {
            val query = searchQuery.trim().lowercase()
            historySongs.filter {
                it.title.lowercase().contains(query) || it.artist.lowercase().contains(query)
            }
        }
    }

    // Calculate time periods for Echo-Music style date grouping
    val groupedSongs = remember(filteredSongs, lastPlayedTimestamps) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfToday = cal.timeInMillis
        val startOfYesterday = startOfToday - 86_400_000L
        val startOfThisWeek = startOfToday - (6 * 86_400_000L)

        val groups = linkedMapOf<HistoryPeriod, MutableList<Song>>()
        for (song in filteredSongs) {
            val ts = lastPlayedTimestamps[song.id] ?: 0L
            val period = when {
                ts >= startOfToday -> HistoryPeriod.TODAY
                ts >= startOfYesterday -> HistoryPeriod.YESTERDAY
                ts >= startOfThisWeek -> HistoryPeriod.THIS_WEEK
                else -> HistoryPeriod.EARLIER
            }
            groups.getOrPut(period) { mutableListOf() }.add(song)
        }
        groups
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text(stringResource(R.string.history_clear_title)) },
            text = { Text(stringResource(R.string.history_clear_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MusxTheme.colors.error)
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier
            .fillMaxSize()
            .musxTopAmbientWash(LocalAmbientWashTint.current, listState, MusxTheme.colors.isDark)
    ) {
        // Echo-Music inspired Header with Back icon, Title, Track count, and Actions
        item(key = "history_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        TopBarBackButton(
                            onClick = onBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.history_title),
                                style = MusxTheme.typography.headline.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    lineHeight = 34.sp
                                ),
                                color = MusxTheme.colors.textPrimary
                            )
                            Text(
                                text = if (historySongs.isNotEmpty()) {
                                    stringResource(R.string.history_track_count, historySongs.size)
                                } else {
                                    stringResource(R.string.history_no_recent_tracks)
                                },
                                style = MusxTheme.typography.bodyMedium,
                                color = MusxTheme.colors.textSecondary
                            )
                        }
                    }

                    // Action buttons: Shuffle + top-bar overflow menu for Clear History
                    if (historySongs.isNotEmpty()) {
                        var showOverflowMenu by remember { mutableStateOf(false) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Shuffle all button
                            if (onShuffleAll != null) {
                                Surface(
                                    onClick = { onShuffleAll(filteredSongs) },
                                    shape = MusxTheme.shapes.lg,
                                    color = MusxTheme.colors.surfaceElevated,
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = stringResource(R.string.library_shuffle),
                                            tint = MusxTheme.colors.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.library_shuffle),
                                            style = MusxTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MusxTheme.colors.textPrimary
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MusxTheme.colors.surfaceElevated)
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.history_clear_title),
                                        tint = MusxTheme.colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    modifier = Modifier.background(
                                        MusxTheme.colors.surfaceElevated,
                                        ContinuousCornerShape(12.dp),
                                    ),
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.history_clear_title),
                                                style = MusxTheme.typography.bodyMedium,
                                                color = MusxTheme.colors.error,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MusxTheme.colors.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showClearConfirmDialog = true
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // In-history search bar
                if (historySongs.size > 2) {
                    Spacer(modifier = Modifier.height(14.dp))
                    com.musx.player.ui.component.MusxSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.history_search),
                        onSubmit = { keyboardController?.hide() },
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Empty state
        if (filteredSongs.isEmpty()) {
            item(key = "history_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp, bottom = 40.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MusxTheme.colors.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = MusxTheme.colors.textTertiary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) stringResource(R.string.history_no_matching_tracks, searchQuery) else stringResource(R.string.history_empty_title),
                        style = MusxTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MusxTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) stringResource(R.string.history_search_prompt) else stringResource(R.string.history_empty_detail),
                        style = MusxTheme.typography.bodyMedium,
                        color = MusxTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Echo-Music inspired grouped track items by date periods
            groupedSongs.forEach { (period, songs) ->
                item(key = "section_${period.name}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = period.title,
                            style = MusxTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = MusxTheme.colors.accent
                        )
                        Surface(
                            shape = ContinuousCornerShape(8.dp),
                            color = MusxTheme.colors.surfaceElevated
                        ) {
                            Text(
                                text = "${songs.size}",
                                style = MusxTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MusxTheme.colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = songs,
                    key = { index, song -> "${period.name}_${song.id}_$index" }
                ) { index, song ->
                    val isCurrent = currentSong?.id == song.id
                    MusxSongItem(
                        song = song,
                        isPlaying = isPlaying,
                        isCurrent = isCurrent,
                        onClick = {
                            val songIndexInFull = filteredSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                            val remainingQueue = filteredSongs.drop(songIndexIndexSafe(songIndexInFull, filteredSongs.size))
                            onSongClick(song, remainingQueue)
                        },
                        onPlayNext = onPlayNext?.let { { it(song) } },
                        onAddToQueue = onAddToQueue?.let { { it(song) } },
                        durationText = song.duration.takeIf { it > 0L }?.let { song.formattedDuration },
                        showDivider = index < songs.lastIndex,
                    )
                }
            }
        }
    }
}

private fun songIndexIndexSafe(index: Int, size: Int): Int =
    if (index in 0 until size) index else 0
