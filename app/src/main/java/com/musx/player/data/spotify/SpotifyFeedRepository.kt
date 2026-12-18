package com.musx.player.data.spotify

import android.util.Log
import com.musx.player.data.canvas.CanvasHttp
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.ShelfLayout
import com.musx.player.data.model.Song
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Locale

/**
 * Builds Home feed shelves from the connected listener's Spotify account:
 * their playlists, their top tracks, and tracks by their top artists.
 *
 * Spotify returns metadata only. Every track is matched to a YouTube Music
 * song, so playback uses Musx's existing stream resolution and queue.
 */
/** A playlist shown in the Spotify import picker. */
data class SpotifyPlaylistInfo(
    val id: String,
    val name: String,
    val trackCount: Int = 0,
    val artworkUrl: String? = null,
)

class SpotifyFeedRepository(private val youTubeRepository: YouTubeRepository) {

    private data class RawTrack(
        val title: String,
        val artist: String,
        val artworkUrl: String?,
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val loadMutex = Mutex()
    private val matchMutex = Mutex()
    private val matchCache = HashMap<String, Song?>()

    @Volatile private var cachedShelves: List<HomeShelf>? = null
    @Volatile private var cachedAtMs = 0L

    suspend fun load(force: Boolean = false): List<HomeShelf> = loadMutex.withLock {
        val now = System.currentTimeMillis()
        val cached = cachedShelves
        if (!force && cached != null && now - cachedAtMs < CACHE_TTL_MS) return@withLock cached
        if (SpotifyToken.accessToken() == null) return@withLock emptyList()

        val shelves = runCatching { buildShelves() }.getOrElse {
            Log.w(TAG, "Spotify feed load failed: ${it.message}")
            emptyList()
        }
        cachedShelves = shelves
        cachedAtMs = now
        shelves
    }

    fun clear() {
        cachedShelves = null
        cachedAtMs = 0L
    }

    private suspend fun buildShelves(): List<HomeShelf> = coroutineScope {
        val playlists = async { fetchPlaylistShelves() }
        val topTracks = async { fetchTopTracksShelf() }
        val artistPicks = async { fetchArtistShelf() }
        val ordered = buildList {
            topTracks.await()?.let(::add)
            addAll(playlists.await())
            artistPicks.await()?.let(::add)
        }
        dedupeShelves(ordered)
    }

    private fun dedupeShelves(shelves: List<HomeShelf>): List<HomeShelf> {
        val seen = HashSet<String>()
        return shelves.mapNotNull { shelf ->
            val items = shelf.items.filter { item ->
                !item.videoId.isNullOrBlank() && seen.add(item.videoId)
            }
            if (items.isEmpty()) null else shelf.copy(items = items)
        }
    }

    /** Lists the listener's Spotify playlists for the Library import picker. */
    suspend fun fetchPlaylists(): List<SpotifyPlaylistInfo> {
        val root = getJson("/me/playlists", mapOf("limit" to "50")) as? JsonObject ?: return emptyList()
        val items = root["items"] as? JsonArray ?: return emptyList()
        return items.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = obj.str("name")?.trim().orEmpty().ifBlank { "Playlist" }
            val trackCount = ((obj["tracks"] as? JsonObject)?.get("total") as? JsonPrimitive)
                ?.contentOrNull?.toIntOrNull() ?: 0
            val artworkUrl = (obj["images"] as? JsonArray)?.firstOrNull()
                ?.let { (it as? JsonObject)?.str("url") }
            SpotifyPlaylistInfo(id, name, trackCount, artworkUrl)
        }
    }

    /** Fetches one Spotify playlist and matches its tracks to playable songs. */
    suspend fun importPlaylist(playlistId: String): List<Song> {
        val tracks = fetchAllPlaylistTracks(playlistId)
        if (tracks.isEmpty()) return emptyList()
        return matchTracks(tracks).distinctBy { it.videoId }
    }

    // ---- Spotify Web API ----------------------------------------------------

    private suspend fun getJson(path: String, query: Map<String, String> = emptyMap()): JsonElement? {
        repeat(2) { attempt ->
            val token = SpotifyToken.accessToken() ?: return null
            val (code, body) = withContext(Dispatchers.IO) { execute(path, query, token) }
            if (body != null) return runCatching { json.parseToJsonElement(body) }.getOrNull()
            if (code == 401 && attempt == 0) {
                SpotifyToken.invalidate()
            } else {
                return null
            }
        }
        return null
    }

    private fun execute(path: String, query: Map<String, String>, token: String): Pair<Int, String?> {
        val url = (API_BASE + path).toHttpUrl().newBuilder().apply {
            query.forEach { (name, value) -> addQueryParameter(name, value) }
        }.build()
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("App-platform", "WebPlayer")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
        SpotifyToken.clientToken()?.let { builder.header("Client-Token", it) }
        return runCatching {
            CanvasHttp.client.newCall(builder.build()).execute().use { response ->
                response.code to if (response.isSuccessful) response.body.string() else null
            }
        }.getOrElse {
            Log.w(TAG, "Spotify GET $path failed: ${it.message}")
            -1 to null
        }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun parseTrack(element: JsonElement?): RawTrack? {
        val wrapper = element as? JsonObject ?: return null
        val track = (wrapper["item"] as? JsonObject)
            ?: (wrapper["track"] as? JsonObject)
            ?: wrapper
        val type = track.str("type")
        if (type == "episode" || type == "audiobook") return null
        if (track.str("is_local") == "true") return null
        val title = track.str("name")?.trim().orEmpty()
        if (title.isBlank()) return null
        val artist = (track["artists"] as? JsonArray)
            ?.mapNotNull { entry -> (entry as? JsonObject)?.str("name") }
            ?.filter { it.isNotBlank() }
            ?.joinToString(", ")
            .orEmpty()
        val album = track["album"] as? JsonObject
        val artwork = (album?.get("images") as? JsonArray)?.firstOrNull()
            ?.let { (it as? JsonObject)?.str("url") }
            ?: (track["images"] as? JsonArray)?.firstOrNull()
                ?.let { (it as? JsonObject)?.str("url") }
        return RawTrack(title = title, artist = artist, artworkUrl = artwork)
    }

    private fun parseTrackArray(root: JsonElement?): List<RawTrack> {
        val items = (root as? JsonObject)?.get("items") as? JsonArray ?: return emptyList()
        return items.mapNotNull { parseTrack(it) }
    }

    private suspend fun fetchPlaylistShelves(): List<HomeShelf> {
        val playlists = fetchPlaylists().take(MAX_PLAYLISTS)
        if (playlists.isEmpty()) return emptyList()

        return coroutineScope {
            playlists.map { playlist -> async { fetchPlaylistShelf(playlist) } }
                .awaitAll()
                .filterNotNull()
        }
    }

    private suspend fun fetchPlaylistShelf(playlist: SpotifyPlaylistInfo): HomeShelf? {
        val tracks = fetchPlaylistTracks(playlist.id)
            .distinctBy { trackKey(it) }
            .take(PLAYLIST_TRACK_LIMIT)
        if (tracks.isEmpty()) return null
        val songs = matchTracks(tracks)
        if (songs.isEmpty()) return null
        return HomeShelf(
            title = "Spotify playlist · ${playlist.name}",
            items = songs.map { it.toShelfItem() },
            subtitle = playlist.name,
            layout = ShelfLayout.LIST,
        )
    }

    private suspend fun fetchPlaylistTracks(playlistId: String): List<RawTrack> {
        // February 2026 renamed /tracks to /items. Try the new path first.
        val itemsRoot = getJson(
            "/playlists/$playlistId/items",
            mapOf("limit" to "$PLAYLIST_TRACK_LIMIT"),
        )
        val fromItems = parseTrackArray(itemsRoot)
        if (fromItems.isNotEmpty()) return fromItems
        val tracksRoot = getJson(
            "/playlists/$playlistId/tracks",
            mapOf("limit" to "$PLAYLIST_TRACK_LIMIT"),
        )
        return parseTrackArray(tracksRoot)
    }

    private suspend fun fetchAllPlaylistTracks(playlistId: String): List<RawTrack> {
        val result = mutableListOf<RawTrack>()
        var offset = 0
        while (offset < IMPORT_TRACK_LIMIT) {
            val limit = minOf(50, IMPORT_TRACK_LIMIT - offset)
            val pageQuery = mapOf("limit" to "$limit", "offset" to "$offset")
            // February 2026 renamed /tracks to /items. Try the new path first.
            var root: JsonElement? = getJson("/playlists/$playlistId/items", pageQuery)
            if (root == null) {
                root = getJson("/playlists/$playlistId/tracks", pageQuery)
            }
            if (root == null) break
            val items = (root as? JsonObject)?.get("items") as? JsonArray ?: break
            if (items.isEmpty()) break
            result += items.mapNotNull { parseTrack(it) }
            if (items.size < limit) break
            offset += items.size
        }
        return result.distinctBy { trackKey(it) }
    }

    private suspend fun fetchTopTracksShelf(): HomeShelf? {
        val topRoot = getJson(
            "/me/top/tracks",
            mapOf("limit" to "$SUGGESTION_LIMIT", "time_range" to "short_term"),
        )
        val topTracks = parseTrackArray(topRoot)
        if (topTracks.isNotEmpty()) {
            return buildSuggestionShelf("Suggested from your Spotify", topTracks)
        }
        val savedRoot = getJson("/me/tracks", mapOf("limit" to "$SUGGESTION_LIMIT"))
        return buildSuggestionShelf("Suggested from your Spotify", parseTrackArray(savedRoot))
    }

    private suspend fun fetchArtistShelf(): HomeShelf? {
        val root = getJson(
            "/me/top/artists",
            mapOf("limit" to "$ARTIST_LIMIT", "time_range" to "medium_term"),
        ) as? JsonObject ?: return null
        val artists = (root["items"] as? JsonArray).orEmpty().mapNotNull { element ->
            (element as? JsonObject)?.str("name")?.trim()?.takeIf { it.isNotBlank() }
        }.take(ARTIST_LIMIT)
        if (artists.isEmpty()) return null

        val searched = coroutineScope {
            artists.map { artist ->
                async {
                    val searchRoot = getJson(
                        "/search",
                        mapOf("q" to "artist:\"$artist\"", "type" to "track", "limit" to "5"),
                    ) as? JsonObject
                    val tracks = searchRoot?.get("tracks") as? JsonObject
                    val items = tracks?.get("items") as? JsonArray
                    items.orEmpty().mapNotNull { parseTrack(it) }
                }
            }.awaitAll().flatten()
        }
        return buildSuggestionShelf("More from your Spotify", searched)
    }

    private suspend fun buildSuggestionShelf(title: String, tracks: List<RawTrack>): HomeShelf? {
        val picked = tracks.distinctBy { trackKey(it) }.take(SUGGESTION_LIMIT)
        if (picked.isEmpty()) return null
        val songs = matchTracks(picked)
        if (songs.isEmpty()) return null
        return HomeShelf(
            title = title,
            items = songs.map { it.toShelfItem() },
            layout = ShelfLayout.LIST,
        )
    }

    // ---- YouTube Music matching --------------------------------------------

    private suspend fun matchTracks(tracks: List<RawTrack>): List<Song> = coroutineScope {
        val permits = Semaphore(MATCH_CONCURRENCY)
        tracks.map { track ->
            async(Dispatchers.IO) { permits.withPermit { matchTrack(track) } }
        }.awaitAll().filterNotNull()
    }

    private suspend fun matchTrack(track: RawTrack): Song? {
        val key = trackKey(track)
        val cachedHit = matchMutex.withLock {
            if (matchCache.containsKey(key)) true to matchCache[key] else false to null
        }
        if (cachedHit.first) return cachedHit.second

        val query = listOf(track.title, primaryArtist(track.artist))
            .joinToString(" ")
            .trim()
        val results = runCatching { youTubeRepository.searchSongs(query) }
            .getOrDefault(emptyList())
        val wantedTitle = normalize(track.title)
        val wantedArtist = normalize(primaryArtist(track.artist))
        val best = results.maxByOrNull { song ->
            val candidateTitle = normalize(song.title)
            val candidateArtist = normalize(song.artist)
            var score = 0
            if (candidateTitle.isNotBlank() && wantedTitle.isNotBlank()) {
                score += when {
                    candidateTitle == wantedTitle -> 6
                    candidateTitle.contains(wantedTitle) || wantedTitle.contains(candidateTitle) -> 3
                    else -> 0
                }
            }
            if (candidateArtist.isNotBlank() && wantedArtist.isNotBlank() &&
                (candidateArtist.contains(wantedArtist) || wantedArtist.contains(candidateArtist))
            ) {
                score += 3
            }
            score
        }
        val matched = best?.takeIf { song ->
            val candidateTitle = normalize(song.title)
            val titleMatches = wantedTitle.isNotBlank() && candidateTitle.isNotBlank() && (
                candidateTitle == wantedTitle ||
                    candidateTitle.contains(wantedTitle) ||
                    wantedTitle.contains(candidateTitle)
                )
            titleMatches && song.videoId.isNotBlank()
        }
        matchMutex.withLock { matchCache[key] = matched }
        return matched
    }

    private fun Song.toShelfItem(): ShelfItem = ShelfItem(
        title = title,
        subtitle = artist,
        thumbnailUrl = artworkUrl,
        videoId = videoId,
        browseId = null,
        isVideo = false,
    )

    private fun trackKey(track: RawTrack): String =
        "${track.title.lowercase(Locale.ROOT)}|${track.artist.lowercase(Locale.ROOT)}"

    private fun primaryArtist(artist: String): String = artist
        .substringBefore(",")
        .substringBefore(" feat.")
        .substringBefore(" ft.")
        .trim()
        .ifBlank { artist.trim() }

    private fun normalize(text: String): String {
        val stripped = text
            .substringBefore(" - ")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^\\]]*\\]"), " ")
            .lowercase(Locale.ROOT)
        return stripped.replace(Regex("[^\\p{Alnum}]+"), " ").trim()
    }

    private companion object {
        const val TAG = "SpotifyFeed"
        const val API_BASE = "https://api.spotify.com/v1"
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
        const val CACHE_TTL_MS = 15 * 60 * 1000L
        const val MAX_PLAYLISTS = 3
        const val PLAYLIST_TRACK_LIMIT = 8
        const val IMPORT_TRACK_LIMIT = 100
        const val SUGGESTION_LIMIT = 12
        const val ARTIST_LIMIT = 4
        const val MATCH_CONCURRENCY = 4
    }
}
