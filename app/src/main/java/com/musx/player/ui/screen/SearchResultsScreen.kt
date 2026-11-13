package com.musx.player.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.Song
import com.musx.player.ui.component.BufferingSpinner
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxArtworkImage
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.theme.MusxTheme

private enum class ResultsFilter(val label: String) {
    ALL("All"),
    SONGS("Songs")
}

@Composable
fun SearchResultsScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    results: List<Song>,
    isSearching: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember(query) { mutableStateOf(ResultsFilter.ALL) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val visibleResults = when (selectedFilter) {
        ResultsFilter.ALL, ResultsFilter.SONGS -> results
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                val arrowColor = MusxTheme.colors.textPrimary
                Canvas(Modifier.size(20.dp)) {
                    val stroke = 2.dp.toPx()
                    drawLine(
                        arrowColor,
                        Offset(size.width * 0.78f, size.height * 0.5f),
                        Offset(size.width * 0.24f, size.height * 0.5f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        arrowColor,
                        Offset(size.width * 0.24f, size.height * 0.5f),
                        Offset(size.width * 0.52f, size.height * 0.22f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        arrowColor,
                        Offset(size.width * 0.24f, size.height * 0.5f),
                        Offset(size.width * 0.52f, size.height * 0.78f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(ContinuousCornerShape(16.dp))
                    .border(0.75.dp, MusxTheme.colors.surfaceBorder, ContinuousCornerShape(16.dp))
                    .background(MusxTheme.colors.surfaceElevated)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 18.dp)
                Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    if (query.isEmpty()) {
                        BasicText(
                            "Search YouTube Music",
                            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboardController?.hide()
                            onSearch(query)
                        }),
                        cursorBrush = SolidColor(MusxTheme.colors.accent),
                        textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    MusxIconButton(onClick = { onQueryChange("") }, size = 30.dp) {
                        MusxIconClose(tint = MusxTheme.colors.textSecondary, size = 16.dp)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResultsFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                val shape = CircleShape
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (selected) MusxTheme.colors.accent else MusxTheme.colors.surfaceElevated)
                        .border(
                            1.dp,
                            if (selected) MusxTheme.colors.accent else MusxTheme.colors.surfaceBorder,
                            shape
                        )
                        .clickable { selectedFilter = filter }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        filter.label,
                        style = MusxTheme.typography.labelLarge.copy(
                            color = if (selected) MusxTheme.colors.onAccent else MusxTheme.colors.textSecondary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    )
                }
            }
        }

        when {
            isSearching -> Box(
                modifier = Modifier.fillMaxSize().padding(bottom = 100.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BufferingSpinner(color = MusxTheme.colors.accent, modifier = Modifier.size(36.dp))
                    BasicText(
                        "Searching YouTube...",
                        style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                    )
                }
            }
            visibleResults.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "No tracks found for ‘$query’",
                    style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textSecondary)
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 150.dp)
            ) {
                if (selectedFilter == ResultsFilter.ALL) {
                    item(key = "top_result_heading") {
                        BasicText(
                            "Top result",
                            style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary),
                            modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 8.dp)
                        )
                    }
                    item(key = "top_result") {
                        FeaturedSongResult(
                            song = visibleResults.first(),
                            isCurrent = currentSong?.id == visibleResults.first().id,
                            isPlaying = isPlaying,
                            onClick = { onSongClick(visibleResults.first(), results) }
                        )
                    }
                    if (visibleResults.size > 1) {
                        item(key = "songs_heading") {
                            BasicText(
                                "Songs",
                                style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary),
                                modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 6.dp)
                            )
                        }
                    }
                    items(visibleResults.drop(1), key = { it.id }) { song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.id == song.id,
                            onClick = { onSongClick(song, results) }
                        )
                    }
                } else {
                    items(visibleResults, key = { it.id }) { song ->
                        MusxSongItem(
                            song = song,
                            isPlaying = isPlaying,
                            isCurrent = currentSong?.id == song.id,
                            onClick = { onSongClick(song, results) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedSongResult(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val shape = ContinuousCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(shape)
            .background(MusxTheme.colors.surfaceElevated)
            .border(1.dp, if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.surfaceBorder, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusxArtworkImage(song.artworkUrl, modifier = Modifier.size(58.dp), shape = ContinuousCornerShape(12.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                "TOP SONG",
                style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.accent, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                song.title,
                style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BasicText(
                listOf(song.artist, song.formattedDuration.takeUnless { song.duration <= 0 }).filterNotNull().joinToString(" • "),
                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MusxIconButton(onClick = onClick, size = 40.dp, backgroundColor = MusxTheme.colors.accent) {
            MusxIconPlay(tint = MusxTheme.colors.onAccent, size = 20.dp)
        }
    }
}
