package com.musx.player.ui.screen

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.MusxIconChevronDown
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconPlay
import com.musx.player.ui.component.MusxIconShare
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxMediaCard
import com.musx.player.ui.component.MusxPageTitle
import com.musx.player.ui.component.MusxSongItem
import com.musx.player.ui.component.musxGlassCardSurface
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.viewmodels.DailyActivityItem
import com.musx.player.viewmodels.StatPeriod
import com.musx.player.viewmodels.StatsUiState
import com.musx.player.viewmodels.StatsViewModel

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song, List<Song>) -> Unit,
    onArtistClick: ((String) -> Unit)? = null,
    onAlbumClick: ((albumTitle: String, artist: String) -> Unit)? = null,
    onPlayNext: ((Song) -> Unit)? = null,
    onAddToQueue: ((Song) -> Unit)? = null,
    isFavorite: ((Song) -> Boolean)? = null,
    onToggleFavorite: ((Song) -> Unit)? = null,
    onSongMoreClick: ((Song) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showWrappedDialog by remember { mutableStateOf(false) }
    var showDetailedAnalysis by remember { mutableStateOf(false) }
    val orderedPeriods = remember {
        listOf(
            StatPeriod.ALL,
            StatPeriod.WEEK,
            StatPeriod.MONTH,
            StatPeriod.MONTH_3,
            StatPeriod.YEAR,
        )
    }

    MusxLiquidWashLayer(
        washColor = LocalAmbientWashTint.current,
        isDark = MusxTheme.colors.isDark,
        listState = listState,
        modifier = modifier,
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Header with Share Action
        item(key = "stats_header") {
            MusxPageTitle(
                title = stringResource(R.string.stats_title),
                trailing = {
                    if (!uiState.isEmpty) {
                        com.musx.player.ui.component.MusxIconButton(
                            onClick = { showWrappedDialog = true },
                            size = 40.dp,
                            backgroundColor = MusxTheme.colors.surfaceElevated,
                            useLiquidGlass = true,
                        ) {
                            MusxIconShare(
                                tint = MusxTheme.colors.accent,
                                size = 18.dp
                            )
                        }
                    }
                }
            )
        }

        // 2. Period Filter Chips
        item(key = "period_chips") {
            com.musx.player.ui.component.ChipsRow(
                chips = orderedPeriods.map { it to it.label },
                currentValue = selectedPeriod,
                onValueUpdate = { viewModel.setPeriod(it) },
                horizontalPadding = 20.dp,
                modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
            )
        }

        if (uiState.isEmpty) {
            item(key = "empty_state") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 64.dp, start = 32.dp, end = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MusxTheme.colors.surfaceVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MusxTheme.colors.accent,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.stats_empty_title),
                            style = MusxTheme.typography.titleMedium.copy(
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                        Text(
                            text = stringResource(R.string.stats_empty_desc),
                            style = MusxTheme.typography.bodySmall.copy(
                                color = MusxTheme.colors.textSecondary,
                                fontSize = 13.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // 3. Main Card (tap to expand detailed analysis: breakdown counts & 7-day activity)
            item(key = "hero_time_card") {
                val chevronRotation by animateFloatAsState(
                    targetValue = if (showDetailedAnalysis) 180f else 0f,
                    animationSpec = tween(220),
                    label = "stats_detail_chevron"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val heroShape = ContinuousCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .musxGlassCardSurface(shape = heroShape)
                            .clickable { showDetailedAnalysis = !showDetailedAnalysis }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.stats_total_listening_time).uppercase(),
                                        style = MusxTheme.typography.labelSmall.copy(
                                            color = MusxTheme.colors.textSecondary,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp,
                                            fontSize = 11.5.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = formatDuration(uiState.totalPlayTimeMs),
                                        style = MusxTheme.typography.headline.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 36.sp,
                                            letterSpacing = (-1.1).sp,
                                            fontFeatureSettings = "tnum",
                                            color = MusxTheme.colors.textPrimary
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = selectedPeriod.label,
                                            style = MusxTheme.typography.bodySmall.copy(
                                                color = MusxTheme.colors.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        )
                                        Text(
                                            text = "·",
                                            style = MusxTheme.typography.bodySmall.copy(
                                                color = MusxTheme.colors.textTertiary,
                                                fontSize = 13.sp
                                            )
                                        )
                                        Text(
                                            text = if (showDetailedAnalysis) "Hide analysis" else "Detailed analysis",
                                            style = MusxTheme.typography.bodySmall.copy(
                                                color = MusxTheme.colors.textSecondary,
                                                fontSize = 13.sp
                                            )
                                        )
                                        MusxIconChevronDown(
                                            tint = MusxTheme.colors.textSecondary,
                                            size = 14.dp,
                                            modifier = Modifier.rotate(chevronRotation)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Analysis (revealed only when tapping the main card)
                    AnimatedVisibility(
                        visible = showDetailedAnalysis,
                        enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (uiState.selectedPeriod != StatPeriod.ALL && uiState.allTimePlayTimeMs > uiState.totalPlayTimeMs) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .musxGlassCardSurface(ContinuousCornerShape(14.dp))
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "All-Time Listening Time",
                                        style = MusxTheme.typography.bodySmall.copy(
                                            color = MusxTheme.colors.textSecondary,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    )
                                    Text(
                                        text = formatDuration(uiState.allTimePlayTimeMs),
                                        style = MusxTheme.typography.bodySmall.copy(
                                            color = MusxTheme.colors.accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum",
                                        )
                                    )
                                }
                            }

                            // Unique Counts Row (Songs, Artists, Albums) with unified 16dp card radius
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val segmentShape = ContinuousCornerShape(16.dp)

                                // Songs
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .musxGlassCardSurface(segmentShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = MusxTheme.colors.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${uiState.uniqueSongsCount}",
                                            style = MusxTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 21.sp,
                                                fontFeatureSettings = "tnum",
                                                color = MusxTheme.colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.stats_songs),
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = MusxTheme.colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }

                                // Artists
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .musxGlassCardSurface(segmentShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MusxTheme.colors.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${uiState.uniqueArtistsCount}",
                                            style = MusxTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 21.sp,
                                                fontFeatureSettings = "tnum",
                                                color = MusxTheme.colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.stats_artists),
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = MusxTheme.colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }

                                // Albums
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .musxGlassCardSurface(segmentShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Album,
                                            contentDescription = null,
                                            tint = MusxTheme.colors.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${uiState.uniqueAlbumsCount}",
                                            style = MusxTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 21.sp,
                                                fontFeatureSettings = "tnum",
                                                color = MusxTheme.colors.textPrimary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.stats_albums),
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = MusxTheme.colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            }

                            // 7-Day Listening Activity Bar Chart
                            if (uiState.dailyActivity.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .musxGlassCardSurface(ContinuousCornerShape(18.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "WEEKLY ACTIVITY",
                                                style = MusxTheme.typography.labelSmall.copy(
                                                    color = MusxTheme.colors.textSecondary,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp,
                                                    fontSize = 11.5.sp
                                                )
                                            )
                                            Text(
                                                text = "Last 7 Days",
                                                style = MusxTheme.typography.labelSmall.copy(
                                                    color = MusxTheme.colors.accent,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp
                                                )
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(132.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            uiState.dailyActivity.forEach { item ->
                                                WeeklyBarColumn(
                                                    item = item,
                                                    modifier = Modifier.weight(1f)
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

            // 4. Listening Insights Cards
            if (uiState.insights.isNotEmpty()) {
                item(key = "insights_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_insights),
                            style = MusxTheme.typography.titleLarge.copy(
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.insights) { insight ->
                                Box(
                                    modifier = Modifier
                                        .width(204.dp)
                                        .musxGlassCardSurface(
                                            shape = ContinuousCornerShape(16.dp),
                                            fallbackColor = MusxTheme.colors.surfaceVariant,
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = insight.title.uppercase(),
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = MusxTheme.colors.accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                letterSpacing = 0.6.sp
                                            )
                                        )
                                        Text(
                                            text = insight.value,
                                            style = MusxTheme.typography.titleMedium.copy(
                                                color = MusxTheme.colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = insight.subtitle,
                                            style = MusxTheme.typography.bodySmall.copy(
                                                color = MusxTheme.colors.textSecondary,
                                                fontSize = 12.5.sp,
                                                lineHeight = 17.sp,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Most Played Songs (or clean per-timeframe empty state)
            if (uiState.topSongs.isEmpty() && !uiState.isEmpty) {
                item(key = "period_empty_state") {
                    Surface(
                        color = MusxTheme.colors.surfaceElevated.copy(alpha = 0.72f),
                        shape = ContinuousCornerShape(20.dp),
                        border = BorderStroke(1.dp, MusxTheme.colors.textPrimary.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "No plays in ${selectedPeriod.label.lowercase()}",
                                style = MusxTheme.typography.titleMedium.copy(
                                    color = MusxTheme.colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Play some music or switch timeframe to view your top tracks.",
                                style = MusxTheme.typography.bodySmall.copy(
                                    color = MusxTheme.colors.textSecondary,
                                ),
                                textAlign = TextAlign.Center,
                            )
                            com.musx.player.ui.component.MusxButton(
                                text = StatPeriod.ALL.label,
                                onClick = { viewModel.setPeriod(StatPeriod.ALL) },
                                variant = com.musx.player.ui.component.MusxButtonVariant.CONTAINER,
                            )
                        }
                    }
                }
            } else if (uiState.topSongs.isNotEmpty()) {
                val queueSongs = uiState.topSongs.map { it.song }
                item(key = "top_songs_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.stats_top_songs),
                                style = MusxTheme.typography.titleLarge.copy(
                                    color = MusxTheme.colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp
                                )
                            )
                            Text(
                                text = "${uiState.topSongs.size} tracks",
                                style = MusxTheme.typography.labelSmall.copy(
                                    color = MusxTheme.colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum",
                                )
                            )
                        }
                        com.musx.player.ui.component.MusxButton(
                            text = "Play Top Songs",
                            onClick = { onSongClick(queueSongs.first(), queueSongs) },
                            variant = com.musx.player.ui.component.MusxButtonVariant.FILLED,
                            icon = {
                                MusxIconPlay(
                                    tint = MusxTheme.colors.onAccent,
                                    size = 15.dp,
                                )
                            },
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.topSongs,
                    key = { _, item -> "song_${item.song.videoId.ifBlank { item.song.id }}" }
                ) { index, item ->
                    val isCurrent = currentSong?.videoId == item.song.videoId || currentSong?.id == item.song.id
                    val playsLabel = if (item.playCount == 1) "1 play" else "${item.playCount} plays"
                    MusxSongItem(
                        song = item.song,
                        isPlaying = isPlaying && isCurrent,
                        isCurrent = isCurrent,
                        onClick = { onSongClick(item.song, queueSongs) },
                        onPlayNext = onPlayNext?.let { action -> { action(item.song) } },
                        onAddToQueue = onAddToQueue?.let { action -> { action(item.song) } },
                        onToggleFavorite = onToggleFavorite?.let { action -> { action(item.song) } },
                        isFavorite = isFavorite?.invoke(item.song) == true,
                        rank = index + 1,
                        subtitleText = item.song.artist,
                        subtitleSuffix = " · $playsLabel",
                        durationText = formatDuration(item.totalTimeMs),
                        showDivider = index < uiState.topSongs.lastIndex,
                        onLongClick = onSongMoreClick?.let { action -> { action(item.song) } },
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }
            }

            // 8. Most Played Artists
            if (uiState.topArtists.isNotEmpty()) {
                item(key = "top_artists_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_top_artists),
                            style = MusxTheme.typography.titleLarge.copy(
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(
                                items = uiState.topArtists,
                                key = { _, artist -> "artist_${artist.name}" }
                            ) { index, artist ->
                                MusxMediaCard(
                                    title = artist.name,
                                    subtitle = "${artist.playCount} plays",
                                    thumbnailUrl = artist.thumbnailUrl,
                                    compact = true,
                                    circular = true,
                                    titleMaxLines = 1,
                                    onClick = { onArtistClick?.invoke(artist.name) },
                                    artworkOverlay = {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(2.dp)
                                                .size(22.dp)
                                                .background(MusxTheme.colors.accent, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MusxTheme.typography.labelSmall.copy(
                                                    color = MusxTheme.colors.onAccent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    fontFeatureSettings = "tnum",
                                                )
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 9. Most Played Albums (Clickable)
            if (uiState.topAlbums.isNotEmpty()) {
                item(key = "top_albums_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.stats_top_albums),
                            style = MusxTheme.typography.titleLarge.copy(
                                color = MusxTheme.colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp
                            ),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(
                                items = uiState.topAlbums,
                                key = { _, album -> "album_${album.title}" }
                            ) { index, album ->
                                val albumPlays = if (album.playCount == 1) "1 play" else "${album.playCount} plays"
                                MusxMediaCard(
                                    title = album.title,
                                    subtitle = album.artist,
                                    subtitleSuffix = " • $albumPlays",
                                    thumbnailUrl = album.thumbnailUrl,
                                    compact = true,
                                    titleMaxLines = 1,
                                    onClick = { onAlbumClick?.invoke(album.title, album.artist) },
                                    artworkOverlay = {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .background(MusxTheme.colors.surfaceElevated.copy(alpha = 0.9f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MusxTheme.typography.labelSmall.copy(
                                                    color = MusxTheme.colors.accent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    fontFeatureSettings = "tnum",
                                                )
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    // 10. Musx Wrapped / Replay Story Modal Dialog
    if (showWrappedDialog && !uiState.isEmpty) {
        MusxWrappedDialog(
            uiState = uiState,
            onDismiss = { showWrappedDialog = false },
            onShare = {
                val topArtist = uiState.topArtists.firstOrNull()?.name ?: "Musx"
                val topTrack = uiState.topSongs.firstOrNull()?.song?.title ?: "Favorites"
                val timeStr = formatDuration(uiState.totalPlayTimeMs)
                val shareText = """
                    🎵 My Musx Replay (${uiState.selectedPeriod.label})
                    ⏱️ Total Stream Time: $timeStr
                    🌟 Top Artist: $topArtist
                    🔥 Top Track: $topTrack
                    🎧 Discovered ${uiState.uniqueSongsCount} tracks on Musx!
                """.trimIndent()
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Musx Replay"))
            }
        )
    }
}

/** 7-Day Activity Column */
@Composable
private fun WeeklyBarColumn(
    item: DailyActivityItem,
    modifier: Modifier = Modifier
) {
    val barHeightFactor by animateFloatAsState(
        targetValue = item.fraction,
        animationSpec = tween(600),
        label = "bar_height"
    )
    val barColor = if (item.isToday) {
        MusxTheme.colors.accent
    } else {
        MusxTheme.colors.surfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .fillMaxSize(barHeightFactor)
                    .clip(ContinuousCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(
                        if (item.isToday) {
                            Brush.verticalGradient(
                                listOf(MusxTheme.colors.accent, MusxTheme.colors.accent.copy(alpha = 0.65f))
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(barColor, barColor.copy(alpha = 0.5f))
                            )
                        }
                    )
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.dayLabel,
            style = MusxTheme.typography.labelSmall.copy(
                fontWeight = if (item.isToday) FontWeight.Bold else FontWeight.Medium,
                color = if (item.isToday) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                fontSize = 11.sp
            )
        )
    }
}

/** Shareable Musx Wrapped Card Modal */
@Composable
private fun MusxWrappedDialog(
    uiState: StatsUiState,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(ContinuousCornerShape(18.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = ContinuousCornerShape(18.dp),
                color = MusxTheme.colors.surfaceElevated,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MUSX REPLAY",
                                style = MusxTheme.typography.labelSmall.copy(
                                    color = MusxTheme.colors.accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = uiState.selectedPeriod.label,
                                style = MusxTheme.typography.titleMedium.copy(
                                    color = MusxTheme.colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            MusxIconClose(
                                tint = MusxTheme.colors.textSecondary,
                                size = 18.dp
                            )
                        }
                    }

                    // Big Listening Time
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ContinuousCornerShape(14.dp))
                            .background(MusxTheme.colors.surfaceVariant)
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "STREAM TIME",
                                style = MusxTheme.typography.labelSmall.copy(
                                    color = MusxTheme.colors.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatDuration(uiState.totalPlayTimeMs),
                                style = MusxTheme.typography.headline.copy(
                                    color = MusxTheme.colors.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    fontFeatureSettings = "tnum",
                                )
                            )
                            Text(
                                text = "Across ${uiState.uniqueSongsCount} unique tracks",
                                style = MusxTheme.typography.bodySmall.copy(
                                    color = MusxTheme.colors.accent,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }

                    // Top Song & Artist Highlights
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Song
                        val topSong = uiState.topSongs.firstOrNull()?.song
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(ContinuousCornerShape(12.dp))
                                .background(MusxTheme.colors.surfaceVariant)
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "TOP SONG",
                                    style = MusxTheme.typography.labelSmall.copy(
                                        color = MusxTheme.colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                )
                                Text(
                                    text = topSong?.title ?: "—",
                                    style = MusxTheme.typography.bodyMedium.copy(
                                        color = MusxTheme.colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = topSong?.artist ?: "—",
                                    style = MusxTheme.typography.bodySmall.copy(
                                        color = MusxTheme.colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Top Artist
                        val topArtist = uiState.topArtists.firstOrNull()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(ContinuousCornerShape(12.dp))
                                .background(MusxTheme.colors.surfaceVariant)
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "TOP ARTIST",
                                    style = MusxTheme.typography.labelSmall.copy(
                                        color = MusxTheme.colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                )
                                Text(
                                    text = topArtist?.name ?: "—",
                                    style = MusxTheme.typography.bodyMedium.copy(
                                        color = MusxTheme.colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${topArtist?.playCount ?: 0} plays",
                                    style = MusxTheme.typography.bodySmall.copy(
                                        color = MusxTheme.colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Share Button
                    Surface(
                        onClick = onShare,
                        shape = ContinuousCornerShape(12.dp),
                        color = MusxTheme.colors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            MusxIconShare(
                                tint = MusxTheme.colors.onAccent,
                                size = 18.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Share Replay",
                                style = MusxTheme.typography.bodyMedium.copy(
                                    color = MusxTheme.colors.onAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Formats milliseconds into human-readable string like "3h 42m", "45m", or "<1m" */
private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    if (ms < 60_000L) return "<1m"
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}
