package com.musx.player.data.repository

import com.musx.player.data.model.DailyDiscoverItem
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.ShelfLayout
import com.musx.player.data.model.SimilarRecommendation
import com.musx.player.data.model.Song
import com.musx.player.data.model.SpeedDialItem
import com.musx.player.data.model.TopPickMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.LocalDateTime
import java.util.Locale
import kotlin.random.Random

/**
 * Intelligent recommendation, discovery, station blending, and artist ranking engine.
 * Synthesizes mathematical models from SonicSpace and BitChord for personalised discovery.
 */
class RecommendationEngine(
    private val youtubeRepository: YouTubeRepository,
    private val preferencesRepository: PreferencesRepository,
) {

    companion object {
        private const val DISCOVER_SEEDS = 6
        private const val MAX_DISCOVER_ITEMS = 18
        private const val FORGOTTEN_MIN_DAYS_MS = 14L * 24 * 60 * 60 * 1000
        private const val FORGOTTEN_MAX_DAYS_MS = 180L * 24 * 60 * 60 * 1000
        private const val STATION_SEED_RADIOS = 3
        private const val MIN_STATION_SIZE = 12
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 1. Artist Ranking & Weighted Sampling
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Ranks artists by listener affinity using recency-decay scoring + local play counts.
     * Score = sum[ 1.0 + (1.0 - index/size) * 0.5 ] + local_weight
     */
    fun rankArtists(
        history: List<Song>,
        localTasteArtists: List<String> = emptyList(),
        playCounts: Map<String, Int> = emptyMap(),
    ): List<Pair<String, Double>> {
        val scores = LinkedHashMap<String, Double>()

        fun credit(name: String, weight: Double) {
            val trimmed = name.trim()
            if (trimmed.isBlank() || trimmed.equals("Unknown", ignoreCase = true) ||
                trimmed.equals("Various Artists", ignoreCase = true)
            ) return
            scores[trimmed] = (scores[trimmed] ?: 0.0) + weight
        }

        val historySize = history.size.coerceAtLeast(1)
        history.forEachIndexed { index, song ->
            val recency = 1.0 - index.toDouble() / historySize
            val playsBoost = ((playCounts[song.id] ?: playCounts[song.videoId] ?: 1) - 1)
                .coerceAtLeast(0)
                .coerceAtMost(10) * 0.25
            val scoreWeight = 1.0 + recency * 0.5 + playsBoost
            credit(song.artist, scoreWeight)
        }

        val localSize = localTasteArtists.size.coerceAtLeast(1)
        localTasteArtists.forEachIndexed { index, artist ->
            val weight = (localSize - index).toDouble() * 0.5
            credit(artist, weight)
        }

        return scores.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    /**
     * Draws [count] elements from [ranked] via inverse-rank probability weighting:
     * weight_i = N - i.
     * Higher-ranked elements have greater chance to appear while lower-ranked elements
     * rotate in periodically to keep recommendations fresh.
     */
    fun <T> weightedSample(ranked: List<T>, count: Int): List<T> {
        val pool = ranked.withIndex().toMutableList()
        val picked = mutableListOf<T>()
        while (picked.size < count && pool.isNotEmpty()) {
            val weights = pool.map { (ranked.size - it.index).toDouble() }
            val totalWeight = weights.sum()
            if (totalWeight <= 0.0) break
            var roll = Random.nextDouble() * totalWeight
            val selectedIdx = weights.indexOfFirst {
                roll -= it
                roll <= 0.0
            }.coerceAtLeast(0)
            picked += pool.removeAt(selectedIdx).value
        }
        return picked
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Daily Discover
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Builds the Daily Discover feed with artist diversity enforcement,
     * radio extraction, undiscovered-song filtering, and contextual badges.
     */
    suspend fun getDailyDiscover(
        history: List<Song> = preferencesRepository.listenHistory.value,
        favorites: Set<String> = preferencesRepository.favoriteIds.value,
        playCounts: Map<String, Int> = preferencesRepository.playCounts.value,
    ): List<DailyDiscoverItem> = coroutineScope {
        if (history.isEmpty() && favorites.isEmpty()) {
            return@coroutineScope emptyList()
        }

        val candidateSeeds = mutableListOf<Song>()
        // Top played or favorited tracks first
        val topByPlays = history.sortedByDescending { playCounts[it.id] ?: 0 }.take(10)
        candidateSeeds.addAll(topByPlays)
        val favSongs = history.filter { it.id in favorites }
        candidateSeeds.addAll(favSongs)
        candidateSeeds.addAll(history.take(15))

        val uniqueSeeds = candidateSeeds.distinctBy { it.id }
        if (uniqueSeeds.isEmpty()) return@coroutineScope emptyList()

        // Artist diversity: group by artist and pick 1 per artist to avoid over-indexing
        val seedsByArtist = uniqueSeeds.groupBy { it.artist.lowercase(Locale.ROOT) }
        val diverseSeeds = seedsByArtist.values
            .mapNotNull { it.shuffled().firstOrNull() }
            .shuffled()
            .take(DISCOVER_SEEDS)

        val knownSongIds = (history.map { it.videoId } + favorites).toSet()
        val discoveredItems = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

        diverseSeeds.map { seed ->
            async(Dispatchers.IO) {
                val radioSongs = youtubeRepository.radio(seed.videoId).getOrDefault(emptyList())
                if (radioSongs.isNotEmpty()) {
                    val candidateSongs = radioSongs.filter { it.videoId != seed.videoId }
                    // Prioritize true discovery: tracks never heard before
                    val undiscovered = candidateSongs.filter { it.videoId !in knownSongIds }
                    val selected = (undiscovered.take(3) + candidateSongs.take(3))
                        .distinctBy { it.videoId }
                        .take(3)

                    selected.forEach { song ->
                        discoveredItems.add(
                            DailyDiscoverItem(
                                seed = seed,
                                song = song,
                            )
                        )
                    }
                }
            }
        }.awaitAll()

        discoveredItems.toList().distinctBy { it.song.videoId }.shuffled().take(MAX_DISCOVER_ITEMS)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Similar Recommendations
    // ─────────────────────────────────────────────────────────────────────────

    private fun primaryArtist(artist: String): String = artist
        .substringBefore(",")
        .substringBefore(" feat.")
        .substringBefore(" ft.")
        .trim()
        .ifBlank { artist.trim() }

    /**
     * Builds up to two complementary discovery rails from weighted listening history:
     * 1. One `"Similar to [Artist]"` circular artists rail (up to 10 similar artists).
     * 2. One `"More like [Artist]"` tracks rail (up to 10 tracks from a distinct seed when
     *    available, excluding the seed artist's own tracks and previously heard songs).
     */
    suspend fun getSimilarRecommendations(
        history: List<Song> = preferencesRepository.listenHistory.value,
        playCounts: Map<String, Int> = preferencesRepository.playCounts.value,
    ): List<SimilarRecommendation> = coroutineScope {
        if (history.isEmpty()) return@coroutineScope emptyList()

        val normalizedHistory = history.map { song ->
            val primary = primaryArtist(song.artist)
            if (primary == song.artist) song else song.copy(artist = primary)
        }
        val rankedArtists = rankArtists(normalizedHistory, playCounts = playCounts).take(10)
        val sampledArtists = weightedSample(rankedArtists, 3)
        val heardIds = history.mapTo(HashSet()) { it.videoId }

        val artistPages = sampledArtists.map { (artistName, _) ->
            async(Dispatchers.IO) {
                val searchPage = youtubeRepository.searchPage(
                    artistName,
                    com.musx.player.data.model.SearchFilter.ARTISTS,
                )
                val artistBrowse = searchPage?.rows
                    ?.filterIsInstance<com.musx.player.data.model.SearchResult.Browse>()
                    ?.firstOrNull {
                        it.item.browseId.startsWith("UC") &&
                            it.item.title.equals(artistName, ignoreCase = true)
                    }?.item
                    ?: searchPage?.rows
                        ?.filterIsInstance<com.musx.player.data.model.SearchResult.Browse>()
                        ?.firstOrNull { it.item.browseId.startsWith("UC") }
                        ?.item
                val artistPage = artistBrowse?.let { browse ->
                    runCatching {
                        youtubeRepository.getArtistPage(
                            artistId = browse.browseId,
                            artistName = browse.title,
                            thumbnailUrl = browse.thumbnailUrl,
                            subtitle = browse.subtitle,
                        )
                    }.getOrNull()
                }
                val artistSong = normalizedHistory.firstOrNull {
                    it.artist.equals(artistName, ignoreCase = true)
                }
                Triple(artistName, artistPage, artistSong)
            }
        }.awaitAll()

        val usedSongIds = heardIds.toMutableSet()
        val results = mutableListOf<SimilarRecommendation>()

        artistPages.forEachIndexed { index, (artistName, artistPage, artistSong) ->
            val similarArtists = artistPage?.similarArtists.orEmpty()
                .distinctBy { it.browseId }
                .take(12)
            if (similarArtists.isNotEmpty() && index < 2) {
                val artistItems = similarArtists.map { similar ->
                    ShelfItem(
                        title = similar.title,
                        subtitle = similar.subtitle.ifBlank { "Artist" },
                        thumbnailUrl = similar.thumbnailUrl,
                        videoId = null,
                        browseId = similar.browseId,
                    )
                }
                results.add(
                    SimilarRecommendation(
                        title = artistPage?.name ?: artistName,
                        eyebrow = "Similar to",
                        subtitle = "",
                        thumbnailUrl = artistPage?.avatarUrl,
                        browseId = artistPage?.id,
                        isArtistsShelf = true,
                        items = artistItems,
                    )
                )
            } else if (artistSong != null) {
                val radio = youtubeRepository.radio(artistSong.videoId).getOrDefault(emptyList())
                val filteredSongs = radio
                    .filter { s ->
                        s.videoId.isNotBlank() &&
                            usedSongIds.add(s.videoId) &&
                            !primaryArtist(s.artist).equals(artistName, ignoreCase = true)
                    }
                    .take(12)
                if (filteredSongs.isNotEmpty()) {
                    val items = filteredSongs.map { s ->
                        ShelfItem(
                            title = s.title,
                            subtitle = s.artist,
                            thumbnailUrl = s.artworkUrl,
                            videoId = s.videoId,
                            browseId = null,
                            isVideo = s.isVideo,
                        )
                    }
                    results.add(
                        SimilarRecommendation(
                            title = artistPage?.name ?: artistName,
                            eyebrow = "More like",
                            subtitle = "",
                            thumbnailUrl = artistPage?.avatarUrl ?: artistSong.artworkUrl,
                            browseId = artistPage?.id,
                            isArtistsShelf = false,
                            items = items,
                        )
                    )
                }
            }
        }

        // If every sampled artist had Similar Artists, also include one related-songs rail from
        // the top seed's similar artist / filtered radio when available so users get both.
        if (results.none { !it.isArtistsShelf }) {
            val lead = artistPages.firstOrNull()
            val leadSong = lead?.third
            if (lead != null && leadSong != null) {
                val leadArtistName = lead.first
                val leadPage = lead.second
                val radio = youtubeRepository.radio(leadSong.videoId).getOrDefault(emptyList())
                val filteredSongs = radio
                    .filter { s ->
                        s.videoId.isNotBlank() &&
                            usedSongIds.add(s.videoId) &&
                            !primaryArtist(s.artist).equals(leadArtistName, ignoreCase = true)
                    }
                    .take(12)
                if (filteredSongs.isNotEmpty()) {
                    results.add(
                        SimilarRecommendation(
                            title = leadPage?.name ?: leadArtistName,
                            eyebrow = "More like",
                            subtitle = "",
                            thumbnailUrl = leadPage?.avatarUrl ?: leadSong.artworkUrl,
                            browseId = leadPage?.id,
                            isArtistsShelf = false,
                            items = filteredSongs.map { s ->
                                ShelfItem(
                                    title = s.title,
                                    subtitle = s.artist,
                                    thumbnailUrl = s.artworkUrl,
                                    videoId = s.videoId,
                                    browseId = null,
                                    isVideo = s.isVideo,
                                )
                            },
                        )
                    )
                }
            }
        }

        results
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Forgotten Favorites
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Identifies tracks that the user used to play frequently (play count >= 2 or
     * played in history) but hasn't listened to in >= 14 days, excluding the last 15 tracks.
     */
    fun getForgottenFavorites(
        history: List<Song> = preferencesRepository.listenHistory.value,
        playCounts: Map<String, Int> = preferencesRepository.playCounts.value,
        lastPlayed: Map<String, Long> = preferencesRepository.lastPlayedTimestamps.value,
    ): List<Song> {
        if (history.size < 5) return emptyList()

        val now = System.currentTimeMillis()
        val recentIds = history.take(15).map { it.id }.toSet()

        // Candidates: songs played >= 2 times whose last played time is between 14 and 180 days ago
        val candidatesWithTimestamp = history.filter { song ->
            val timestamp = lastPlayed[song.id] ?: 0L
            val elapsed = now - timestamp
            val plays = playCounts[song.id] ?: 1
            song.id !in recentIds && (elapsed in FORGOTTEN_MIN_DAYS_MS..FORGOTTEN_MAX_DAYS_MS || (plays >= 2 && elapsed >= FORGOTTEN_MIN_DAYS_MS))
        }

        if (candidatesWithTimestamp.isNotEmpty()) {
            return candidatesWithTimestamp.distinctBy { it.id }.shuffled().take(20)
        }

        // Fallback: older half of history excluding the most recent 15, only when meaningful
        val olderHistory = history.drop(15).distinctBy { it.id }
        if (olderHistory.size < 3) return emptyList()
        return olderHistory.shuffled().take(20)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 5. Fresh Station (Dynamic Blended Radio)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Blends the core radio of [seedVideoId] with radio queues of 3 random recent
     * history tracks, filtering out recent repeats and shuffling.
     */
    suspend fun freshStation(
        seedVideoId: String,
        history: List<Song> = preferencesRepository.listenHistory.value,
    ): List<Song> = coroutineScope {
        val coreRadioAsync = async(Dispatchers.IO) {
            youtubeRepository.radio(seedVideoId).getOrDefault(emptyList())
        }

        val seedPool = history.take(40).filter { it.videoId != seedVideoId }.shuffled().take(STATION_SEED_RADIOS)
        val surroundingRadiosAsync = seedPool.map { seed ->
            async(Dispatchers.IO) {
                youtubeRepository.radio(seed.videoId).getOrDefault(emptyList())
            }
        }

        val coreRadio = coreRadioAsync.await()
        val surroundingTracks = surroundingRadiosAsync.awaitAll().flatten()

        val recentHeard = history.take(100).mapTo(HashSet()) { it.videoId }

        // Take half of core radio, blend with surrounding tracks that haven't been recently heard
        val coreKept = coreRadio.filter { it.videoId !in recentHeard }.shuffled().take(15)
        val coreIds = coreKept.mapTo(HashSet()) { it.videoId }

        val extraKept = surroundingTracks.filter {
            it.videoId !in recentHeard && it.videoId !in coreIds
        }.distinctBy { it.videoId }.shuffled().take(25)

        val blended = (coreKept + extraKept).shuffled()
        if (blended.size >= MIN_STATION_SIZE) {
            blended
        } else if (coreRadio.isNotEmpty()) {
            coreRadio.shuffled()
        } else {
            surroundingTracks.distinctBy { it.videoId }.shuffled()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 6. Time-of-Day Adaptive Moods
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Returns an appropriate mood based on time of day (with 70% probability suited,
     * 30% exploration).
     */
    fun moodFor(now: LocalDateTime = LocalDateTime.now()): TopPickMood {
        val suited = when (now.hour) {
            in 5..8 -> listOf(TopPickMood.ENERGY, TopPickMood.FEEL_GOOD, TopPickMood.FOCUS)
            in 9..11 -> listOf(TopPickMood.FOCUS, TopPickMood.FEEL_GOOD, TopPickMood.ENERGY)
            in 12..16 -> listOf(TopPickMood.FEEL_GOOD, TopPickMood.FOCUS, TopPickMood.ENERGY, TopPickMood.RELAX)
            in 17..19 -> listOf(TopPickMood.ENERGY, TopPickMood.FEEL_GOOD, TopPickMood.RELAX)
            in 20..22 -> listOf(TopPickMood.LOVE, TopPickMood.RELAX, TopPickMood.HEARTBREAK, TopPickMood.FEEL_GOOD)
            else -> listOf(TopPickMood.RELAX, TopPickMood.FEELING_BLUE, TopPickMood.HEARTBREAK, TopPickMood.LOVE)
        }
        return if (Random.nextFloat() < 0.7f) {
            suited.random()
        } else {
            TopPickMood.entries.random()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 7. Speed Dial (3x3 Grid)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Builds Speed Dial items: pinned items first, backfilled from recent listening
     * and quick picks up to [targetSize] (default 27 for three 3x3 pages).
     */
    fun getSpeedDialItems(
        history: List<Song> = preferencesRepository.listenHistory.value,
        quickPicks: List<Song> = emptyList(),
        pinnedIds: Set<String> = preferencesRepository.pinnedSpeedDial.value,
        targetSize: Int = 27,
    ): List<SpeedDialItem> {
        val result = mutableListOf<SpeedDialItem>()
        val addedIds = mutableSetOf<String>()

        // 1. Pinned items first (searching both local history and server quick-picks)
        (history + quickPicks)
            .distinctBy { it.id }
            .filter { it.id in pinnedIds }
            .take(targetSize)
            .forEach { song ->
                if (addedIds.add(song.id)) {
                    result.add(
                        SpeedDialItem(
                            id = song.id,
                            title = song.title,
                            subtitle = song.artist,
                            thumbnailUrl = song.artworkUrl,
                            isPinned = true,
                            isVideo = song.isVideo,
                            song = song,
                        )
                    )
                }
            }

        // 2. Backfill from recent listening
        for (song in history) {
            if (result.size >= targetSize) break
            if (addedIds.add(song.id)) {
                result.add(
                    SpeedDialItem(
                        id = song.id,
                        title = song.title,
                        subtitle = song.artist,
                        thumbnailUrl = song.artworkUrl,
                        isPinned = false,
                        isVideo = song.isVideo,
                        song = song,
                    )
                )
            }
        }

        // 3. Backfill from quick picks if needed
        for (song in quickPicks) {
            if (result.size >= targetSize) break
            if (addedIds.add(song.id)) {
                result.add(
                    SpeedDialItem(
                        id = song.id,
                        title = song.title,
                        subtitle = song.artist,
                        thumbnailUrl = song.artworkUrl,
                        isPinned = false,
                        isVideo = song.isVideo,
                        song = song,
                    )
                )
            }
        }

        return result
    }

    /**
     * 80/20 weighted randomizer: 80% chance to draw from user history / speed dial,
     * 20% from discovery recommendations.
     */
    fun getRandomItem(
        speedDialItems: List<SpeedDialItem>,
        discoveryItems: List<DailyDiscoverItem> = emptyList(),
    ): SpeedDialItem? {
        val userItems = speedDialItems.filter { it.song != null }
        val discoverAsItems = discoveryItems.map {
            SpeedDialItem(
                id = it.song.id,
                title = it.song.title,
                subtitle = it.song.artist,
                thumbnailUrl = it.song.artworkUrl,
                isPinned = false,
                isVideo = it.song.isVideo,
                song = it.song,
            )
        }

        return if (userItems.isNotEmpty() && (discoverAsItems.isEmpty() || Random.nextFloat() < 0.8f)) {
            userItems.randomOrNull()
        } else {
            discoverAsItems.randomOrNull() ?: userItems.randomOrNull()
        }
    }
}
