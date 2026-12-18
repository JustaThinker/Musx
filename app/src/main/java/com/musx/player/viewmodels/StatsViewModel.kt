package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.local.entity.HistoryEntity
import com.musx.player.data.model.ListeningStatsData
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Filter time periods for listening stats.
 */
enum class StatPeriod(val label: String, val durationMs: Long) {
    WEEK("This Week", 7L * 24 * 60 * 60 * 1000L),
    MONTH("This Month", 30L * 24 * 60 * 60 * 1000L),
    MONTH_3("3 Months", 90L * 24 * 60 * 60 * 1000L),
    YEAR("This Year", 365L * 24 * 60 * 60 * 1000L),
    ALL("All Time", Long.MAX_VALUE)
}

data class SongStatItem(
    val song: Song,
    val playCount: Int,
    val totalTimeMs: Long
)

data class ArtistStatItem(
    val name: String,
    val playCount: Int,
    val songCount: Int,
    val timeMs: Long,
    val thumbnailUrl: String? = null
)

data class AlbumStatItem(
    val title: String,
    val artist: String,
    val playCount: Int,
    val timeMs: Long,
    val thumbnailUrl: String? = null
)

data class DailyActivityItem(
    val dayLabel: String,
    val durationMs: Long,
    val playsCount: Int,
    val isToday: Boolean,
    val fraction: Float = 0f
)

data class StatsInsight(
    val title: String,
    val value: String,
    val subtitle: String
)

data class StatsUiState(
    val selectedPeriod: StatPeriod = StatPeriod.ALL,
    val totalPlayTimeMs: Long = 0L,
    val allTimePlayTimeMs: Long = 0L,
    val uniqueSongsCount: Int = 0,
    val uniqueArtistsCount: Int = 0,
    val uniqueAlbumsCount: Int = 0,
    val topSongs: List<SongStatItem> = emptyList(),
    val topArtists: List<ArtistStatItem> = emptyList(),
    val topAlbums: List<AlbumStatItem> = emptyList(),
    val dailyActivity: List<DailyActivityItem> = emptyList(),
    val insights: List<StatsInsight> = emptyList(),
    val isEmpty: Boolean = true
)

/**
 * Calculates user listening statistics: total listening time, top artists, top tracks, play counts,
 * 7-day activity graphs, and insights.
 */
class StatsViewModel(
    app: Application,
    private val preferencesRepository: PreferencesRepository,
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app))
) : AndroidViewModel(app) {

    constructor(app: Application) : this(app, PreferencesRepository(app), LibraryRepository(MusxDatabase.get(app)))
    constructor(app: Application, preferencesRepository: PreferencesRepository) : this(app, preferencesRepository, LibraryRepository(MusxDatabase.get(app)))

    private val _selectedPeriod = MutableStateFlow(StatPeriod.ALL)
    val selectedPeriod: StateFlow<StatPeriod> = _selectedPeriod.asStateFlow()

    private val _stats = MutableStateFlow(ListeningStatsData())
    val stats: StateFlow<ListeningStatsData> = _stats.asStateFlow()

    init {
        // One-time legacy migration to ensure Room has historical data
        viewModelScope.launch(Dispatchers.IO) {
            val legacyHistory = preferencesRepository.listenHistory.value
            val legacyFavorites = preferencesRepository.favoriteSongIds.value
            if (legacyHistory.isNotEmpty()) {
                libraryRepository.importLegacy(legacyHistory, legacyFavorites)
            }
        }
    }

    val uiState: StateFlow<StatsUiState> = combine(
        libraryRepository.observeAllHistory(),
        preferencesRepository.listenHistory,
        _selectedPeriod
    ) { roomHistory, prefHistory, period ->
        computeStats(roomHistory, prefHistory, period)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    fun setPeriod(period: StatPeriod) {
        _selectedPeriod.value = period
    }

    private suspend fun computeStats(
        roomHistory: List<HistoryEntity>,
        prefHistory: List<Song>,
        period: StatPeriod
    ): StatsUiState {
        // If Room has entries, use Room. Otherwise fallback to prefHistory.
        val hasRoomData = roomHistory.isNotEmpty()
        if (!hasRoomData && prefHistory.isEmpty()) {
            return StatsUiState(selectedPeriod = period, isEmpty = true)
        }

        val songMap = mutableMapOf<String, Song>()
        prefHistory.forEach { songMap[it.id] = it }

        val now = System.currentTimeMillis()
        val cutoff = if (period.durationMs == Long.MAX_VALUE) 0L else (now - period.durationMs)

        // All entries with timestamps & durations
        data class PlayRecord(val song: Song, val playedAt: Long, val playedMs: Long)

        val allRecords: List<PlayRecord> = if (hasRoomData) {
            val neededIds = roomHistory.map { it.songId }.distinct()
            val missingIds = neededIds.filter { !songMap.containsKey(it) }
            if (missingIds.isNotEmpty()) {
                val dbSongs = libraryRepository.findSongs(missingIds)
                dbSongs.forEach { songMap[it.id] = it }
            }

            roomHistory.mapNotNull { entry ->
                val song = songMap[entry.songId] ?: return@mapNotNull null
                PlayRecord(song = song, playedAt = entry.playedAt, playedMs = resolveEntryPlayedMs(entry.playedMs))
            }
        } else {
            val timestamps = preferencesRepository.lastPlayedTimestamps.value
            val playCounts = preferencesRepository.playCounts.value
            prefHistory.flatMap { song ->
                val count = playCounts[song.id] ?: playCounts[song.videoId] ?: 1
                val ts = timestamps[song.id] ?: (now - 3600_000L)
                val dur = if (song.duration > 0) song.duration else 210_000L
                (0 until count.coerceAtLeast(1)).map { i ->
                    PlayRecord(song = song, playedAt = ts - (i * 86_400_000L), playedMs = dur)
                }
            }
        }

        if (allRecords.isEmpty()) {
            return StatsUiState(selectedPeriod = period, isEmpty = true)
        }

        // Filter strictly by the selected period (never bleed another period's plays).
        val periodRecords = allRecords.filter { it.playedAt >= cutoff }
        val effectiveRecords = periodRecords

        // Totals
        val totalPlayTimeMs = effectiveRecords.sumOf { it.playedMs }
        val allTimePlayTimeMs = allRecords.sumOf { it.playedMs }

        // Unique counts
        val uniqueSongsCount = effectiveRecords.distinctBy { it.song.videoId.ifBlank { it.song.id } }.size
        val uniqueArtistsCount = effectiveRecords.map { it.song.artist.trim() }.filter { it.isNotBlank() }.distinct().size
        val uniqueAlbumsCount = effectiveRecords.map { it.song.album.trim() }.filter { it.isNotBlank() }.distinct().size

        // Top songs
        val songGroup = effectiveRecords.groupBy { it.song.videoId.ifBlank { it.song.id } }
        val topSongs = songGroup.entries
            .map { entry ->
                val representativeSong = entry.value.first().song
                val playCount = entry.value.size
                val songDuration = entry.value.sumOf { it.playedMs }
                SongStatItem(song = representativeSong, playCount = playCount, totalTimeMs = songDuration)
            }
            .sortedByDescending { it.playCount }
            .take(20)

        // Top artists
        val artistGroup = effectiveRecords
            .filter { it.song.artist.isNotBlank() }
            .groupBy { it.song.artist.trim() }
        val topArtists = artistGroup.entries
            .map { entry ->
                val artistName = entry.key
                val playCount = entry.value.size
                val songCount = entry.value.distinctBy { it.song.videoId.ifBlank { it.song.id } }.size
                val timeMs = entry.value.sumOf { it.playedMs }
                val thumb = entry.value.firstOrNull { !it.song.artworkUrl.isNullOrBlank() }?.song?.artworkUrl
                ArtistStatItem(
                    name = artistName,
                    playCount = playCount,
                    songCount = songCount,
                    timeMs = timeMs,
                    thumbnailUrl = thumb
                )
            }
            .sortedByDescending { it.playCount }
            .take(15)

        // Top albums
        val albumGroup = effectiveRecords
            .filter { it.song.album.isNotBlank() }
            .groupBy { it.song.album.trim() }
        val topAlbums = albumGroup.entries
            .map { entry ->
                val albumTitle = entry.key
                val artist = entry.value.first().song.artist
                val playCount = entry.value.size
                val timeMs = entry.value.sumOf { it.playedMs }
                val thumb = entry.value.firstOrNull { !it.song.artworkUrl.isNullOrBlank() }?.song?.artworkUrl
                AlbumStatItem(
                    title = albumTitle,
                    artist = artist,
                    playCount = playCount,
                    timeMs = timeMs,
                    thumbnailUrl = thumb
                )
            }
            .sortedByDescending { it.playCount }
            .take(15)

        // 7-Day Activity Chart
        val cal = Calendar.getInstance()
        val dailySlots = (6 downTo 0).map { daysAgo ->
            val slotCal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val year = slotCal.get(Calendar.YEAR)
            val dayOfYear = slotCal.get(Calendar.DAY_OF_YEAR)
            val dayLabel = when (slotCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                Calendar.SUNDAY -> "Sun"
                else -> ""
            }
            val isToday = (daysAgo == 0)
            Triple(year to dayOfYear, dayLabel, isToday)
        }

        val playsByDay = mutableMapOf<Pair<Int, Int>, MutableList<PlayRecord>>()
        allRecords.forEach { record ->
            cal.timeInMillis = record.playedAt
            val key = cal.get(Calendar.YEAR) to cal.get(Calendar.DAY_OF_YEAR)
            playsByDay.getOrPut(key) { mutableListOf() }.add(record)
        }

        val maxDailyDuration = dailySlots.maxOfOrNull { slot ->
            playsByDay[slot.first]?.sumOf { it.playedMs } ?: 0L
        }?.coerceAtLeast(1L) ?: 1L

        val dailyActivity = dailySlots.map { slot ->
            val recordsOnDay = playsByDay[slot.first] ?: emptyList()
            val duration = recordsOnDay.sumOf { it.playedMs }
            val fraction = (duration.toFloat() / maxDailyDuration.toFloat()).coerceIn(0.08f, 1f)
            DailyActivityItem(
                dayLabel = slot.second,
                durationMs = duration,
                playsCount = recordsOnDay.size,
                isToday = slot.third,
                fraction = if (duration > 0) fraction else 0.05f
            )
        }

        // Insights: derived listening metrics that do not duplicate Hero time, unique counts, or top lists
        val insights = buildListeningInsights(
            playTimestamps = effectiveRecords.map { it.playedAt },
            uniqueSongsCount = uniqueSongsCount,
            totalPlays = effectiveRecords.size,
            totalPlayTimeMs = totalPlayTimeMs,
        )

        // Legacy struct
        _stats.value = ListeningStatsData(
            totalPlayTimeMs = totalPlayTimeMs,
            totalSongsPlayed = effectiveRecords.size,
            topArtists = topArtists.map { it.name to it.playCount },
            topTracks = topSongs.map { it.song to it.playCount }
        )

        return StatsUiState(
            selectedPeriod = period,
            totalPlayTimeMs = totalPlayTimeMs,
            allTimePlayTimeMs = allTimePlayTimeMs,
            uniqueSongsCount = uniqueSongsCount,
            uniqueArtistsCount = uniqueArtistsCount,
            uniqueAlbumsCount = uniqueAlbumsCount,
            topSongs = topSongs,
            topArtists = topArtists,
            topAlbums = topAlbums,
            dailyActivity = dailyActivity,
            insights = insights,
            isEmpty = false
        )
    }
}

/**
 * Derives non-redundant listening insight cards (stream volume, daily average, peak time window,
 * and replay vs. exploration style) without duplicating top-ranked entities or period totals.
 */
internal fun buildListeningInsights(
    playTimestamps: List<Long>,
    uniqueSongsCount: Int,
    totalPlays: Int,
    totalPlayTimeMs: Long,
    timeZone: java.util.TimeZone = java.util.TimeZone.getDefault(),
): List<StatsInsight> {
    if (totalPlays <= 0) return emptyList()

    val avgPlaysPerSong = totalPlays.toFloat() / uniqueSongsCount.coerceAtLeast(1).toFloat()

    val cal = Calendar.getInstance(timeZone)
    val timestamped = playTimestamps.filter { it > 0L }
    val activeDaysCount = timestamped
        .map { ts ->
            cal.timeInMillis = ts
            cal.get(Calendar.YEAR) to cal.get(Calendar.DAY_OF_YEAR)
        }
        .distinct()
        .size
        .coerceAtLeast(1)
    val avgDailyMs = totalPlayTimeMs / activeDaysCount

    val peakWindow = if (timestamped.isNotEmpty()) {
        timestamped
            .groupingBy { ts ->
                cal.timeInMillis = ts
                when (cal.get(Calendar.HOUR_OF_DAY)) {
                    in 5..11 -> "Morning" to "5 AM–12 PM"
                    in 12..16 -> "Afternoon" to "12–5 PM"
                    in 17..20 -> "Evening" to "5–9 PM"
                    else -> "Night Owl" to "9 PM–5 AM"
                }
            }
            .eachCount()
            .maxByOrNull { it.value }
    } else {
        null
    }

    val varietyPct = kotlin.math.round(
        (uniqueSongsCount.toFloat() / totalPlays.coerceAtLeast(1).toFloat()) * 100f
    ).toInt().coerceIn(0, 100)
    val rotationLabel = when {
        varietyPct >= 75 -> "Explorer"
        varietyPct >= 45 -> "Balanced"
        else -> "Heavy Repeat"
    }

    return buildList {
        add(
            StatsInsight(
                title = "Total Streams",
                value = "$totalPlays Plays",
                subtitle = "Avg ${String.format(java.util.Locale.US, "%.1f", avgPlaysPerSong)}× per unique song"
            )
        )
        add(
            StatsInsight(
                title = "Daily Average",
                value = formatCompactInsightDuration(avgDailyMs),
                subtitle = "Across $activeDaysCount active ${if (activeDaysCount == 1) "day" else "days"}"
            )
        )
        if (peakWindow != null) {
            val pct = kotlin.math.round((peakWindow.value * 100f) / timestamped.size.coerceAtLeast(1))
                .toInt()
                .coerceIn(1, 100)
            add(
                StatsInsight(
                    title = "Peak Window",
                    value = peakWindow.key.first,
                    subtitle = "$pct% of plays (${peakWindow.key.second})"
                )
            )
        }
        add(
            StatsInsight(
                title = "Rotation Style",
                value = rotationLabel,
                subtitle = "$varietyPct% unique vs replayed"
            )
        )
    }
}

internal fun resolveEntryPlayedMs(playedMs: Long): Long = playedMs.coerceAtLeast(0L)

private fun formatCompactInsightDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    if (ms < 60_000L) return "<1m"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}
