package com.musx.player.data.repository

import android.util.Log
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.innertube.PlayerClient
import com.musx.player.data.model.AccountChannel
import com.musx.player.data.model.ArtistPage
import com.musx.player.data.model.AudioQuality
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeFeedData
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.LibraryPage
import com.musx.player.data.model.MoodGenre
import com.musx.player.data.model.SearchResult
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.TopPick
import com.musx.player.data.model.TopPickKind
import com.musx.player.data.model.TopPickMood
import com.musx.player.data.model.UiState
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.data.model.withoutVideos
import com.musx.player.data.model.withoutRepeatsOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.YoutubeJavaScriptPlayerManager
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

private const val TAG = "Musx:YouTubeRepo"

/** IDs of supplemental home-feed browse pages to load alongside the main feed. */
private val HOME_SUPPLEMENT_BROWSE_IDS = listOf(
    "FEmusic_new_releases",
)

private const val HISTORY_BROWSE_ID = "FEmusic_history"
private const val RECENT_LIMIT = 20
private const val RECENT_TITLE = "Recents"

class YouTubeRepository(
    private val preferencesRepository: PreferencesRepository? = null
) {

    private val streamUrlCache = ConcurrentHashMap<String, String>()
    private val lastResolvedStreamUrl = ConcurrentHashMap<String, String>()
    private val failedClientsByVideo = ConcurrentHashMap<String, MutableSet<String>>()
    private var historyMemo: HistoryMemo? = null
    private val historyLock = Mutex()

    private data class HistoryMemo(
        val cookie: String?,
        val at: Long,
        val songs: List<Song>,
    )

    init {
        try {
            NewPipe.init(NewPipeDownloader(activeAccount = { preferencesRepository?.activeYouTubeAccount() }))
        } catch (e: Exception) {
            Log.w(TAG, "NewPipe init failed: ${e.message}")
        }

        // Wire cookie and channel identity from active account into Innertube
        preferencesRepository?.let { prefs ->
            syncAccountSession(prefs.activeYouTubeAccount())
        }
    }

    private fun syncAccountSession(account: YouTubeAccount?) {
        Innertube.cookie = account?.cookie
        if (account != null) {
            Innertube.adoptSessionScope(
                pageId = account.pageId,
                dataSyncId = account.dataSyncId.takeIf { it.isNotBlank() },
                authUser = account.authUser,
                visitorData = account.visitorData.takeIf { it.isNotBlank() },
                clientVersion = null,
                loggedIn = true,
            )
            Innertube.selectChannel(account.pageId, account.dataSyncId.takeIf { it.isNotBlank() }, account.authUser)
        } else {
            Innertube.clearChannel()
        }
        invalidateHistoryCache()
    }

    /**
     * Notify the repository that the active YouTube account has changed so the
     * InnerTube client uses the correct session.
     */
    fun onAccountChanged() {
        syncAccountSession(preferencesRepository?.activeYouTubeAccount())
    }

    suspend fun accountChannels(): List<AccountChannel> = withContext(Dispatchers.IO) {
        val viaInnertube = runCatching {
            InnertubeParser.parseAccountChannels(Innertube.accountsList())
        }.onFailure { Log.w(TAG, "accounts_list unavailable: ${it.message}") }
            .getOrNull()
            .orEmpty()
        if (viaInnertube.isNotEmpty()) return@withContext viaInnertube
        runCatching {
            InnertubeParser.parseAccountChannels(Innertube.accountSwitcher())
        }.onFailure { Log.w(TAG, "accountSwitcher unavailable: ${it.message}") }
            .getOrNull()
            .orEmpty()
    }

    suspend fun fetchAccountProfile(): YouTubeAccount? = withContext(Dispatchers.IO) {
        val current = preferencesRepository?.activeYouTubeAccount() ?: return@withContext null
        runCatching {
            val menu = Innertube.accountMenu()
            val parsed = InnertubeParser.parseAccount(menu)
            if (parsed != null && parsed.name.isNotBlank()) {
                return@withContext current.copy(
                    name = parsed.name,
                    email = parsed.email.ifBlank { current.email },
                    channelHandle = parsed.handle.ifBlank { current.channelHandle },
                    avatarUrl = parsed.avatarUrl.ifBlank { current.avatarUrl }
                )
            }
        }.onFailure { Log.w(TAG, "fetchAccountProfile accountMenu error: ${it.message}") }

        runCatching {
            val channels = accountChannels()
            val active = channels.firstOrNull { it.activeOnWeb } ?: channels.firstOrNull()
            if (active != null && active.name.isNotBlank()) {
                return@withContext current.copy(
                    name = active.name,
                    email = active.subtitle.ifBlank { current.email },
                    avatarUrl = active.thumbnailUrl?.ifBlank { current.avatarUrl } ?: current.avatarUrl
                )
            }
        }.onFailure { Log.w(TAG, "fetchAccountProfile accountChannels error: ${it.message}") }
        null
    }

    // ---- Home Feed ----------------------------------------------------------

    /**
     * Fetches the main home feed from YouTube Music (FEmusic_home) plus the
     * recently-played shelf from history. Supplemental shelves (new releases,
     * explore) are fetched in parallel and merged.
     * When [params] is provided, fetches the filtered feed for a specific mood/activity chip.
     *
     * Falls back to empty list on failure rather than crashing.
     */
    suspend fun getHomeFeed(
        params: String? = null,
        /**
         * Called with each batch of shelves as it arrives, so a caller can paint
         * the feed before the slower requests finish. [prepend] marks Recents,
         * which belongs above the feed. The value this function returns is
         * still the whole feed, in the order it has always had, so a caller that
         * uses both ends up with the same list either way.
         */
        onStage: ((shelves: List<HomeShelf>, prepend: Boolean) -> Unit)? = null,
    ): UiState<HomeFeedData> = withContext(Dispatchers.IO) {
        try {
            coroutineScope {
                // Main feed + recent played in parallel
                val mainFeedDeferred = async { fetchMainHome(params) }
                val recentDeferred = if (params == null) async { fetchRecentlyPlayed() } else null

                // Supplemental shelves in parallel only for full default home
                val supplementDeferred = if (params == null) {
                    HOME_SUPPLEMENT_BROWSE_IDS.map { browseId ->
                        async {
                            runCatching {
                                InnertubeParser.parseHome(Innertube.browse(browseId))
                            }.getOrDefault(emptyList())
                        }
                    }
                } else emptyList()

                val (mainChips, mainShelves, continuation) = mainFeedDeferred.await()
                // The page is mostly this feed, and it is usually the first one
                // back: hand it over before Recents and the supplements, whose
                // awaits below may still be waiting.
                onStage?.invoke(mainShelves, false)
                val recentShelf = recentDeferred?.await()
                recentShelf?.let { onStage?.invoke(listOf(it), true) }
                val supplementShelves = supplementDeferred.flatMap { it.await() }
                onStage?.invoke(supplementShelves.withoutRepeatsOf(mainShelves), false)

                val allShelves = buildList {
                    // Recently played comes first (most recent activity)
                    recentShelf?.let { add(it) }
                    // Keep every shelf from FEmusic_home so UI toggles control visibility
                    addAll(mainShelves)
                    // Supplemental shelves, deduplicated against everything above
                    addAll(supplementShelves.withoutRepeatsOf(this.toList()))
                }

                UiState.Success(
                    HomeFeedData(
                        chips = mainChips,
                        shelves = allShelves,
                        continuation = continuation,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getHomeFeed failed: ${e.message}", e)
            UiState.Error(e.localizedMessage ?: "Failed to load feed")
        }
    }

    private data class HomeFeedResult(
        val chips: List<HomeChip>,
        val shelves: List<HomeShelf>,
        val continuation: String?,
    )

    /** Last continuation token captured from getHomeFeed() or getMoreHome(). Used by AppUi for load-more. */
    var lastHomeContinuationToken: String? = null

    private suspend fun fetchMainHome(params: String? = null): HomeFeedResult {
        val response = Innertube.browse("FEmusic_home", params = params)
        val token = InnertubeParser.continuationToken(response)
        lastHomeContinuationToken = token
        return HomeFeedResult(
            chips = InnertubeParser.parseHomeChips(response),
            shelves = InnertubeParser.parseHome(response),
            continuation = token,
        )
    }

    /**
     * Loads more home feed shelves along with the next continuation token so callers
     * can manage pagination state per feed instead of mutating shared globals.
     */
    suspend fun getMoreHomeFeed(token: String): Result<HomeFeedData> = withContext(Dispatchers.IO) {
        runCatching {
            val response = Innertube.browseContinuation(token)
            val shelves = InnertubeParser.parseHomeContinuation(response)
            val nextToken = InnertubeParser.continuationToken(response)
            lastHomeContinuationToken = nextToken
            HomeFeedData(shelves = shelves, continuation = nextToken)
        }
    }

    /**
     * Loads more home feed shelves using a continuation token (pagination as
     * the user scrolls down).
     */
    suspend fun getMoreHome(token: String): Result<List<HomeShelf>> =
        getMoreHomeFeed(token).map { it.shelves }

    // ---- Recently Played / History ------------------------------------------

    /**
     * Fetches the recently-played shelf from YouTube Music history.
     * Requires a signed-in session; returns null for guests.
     */
    suspend fun getRecentlyPlayedShelf(): HomeShelf? = withContext(Dispatchers.IO) {
        fetchRecentlyPlayed()
    }

    private suspend fun fetchRecentlyPlayed(): HomeShelf? {
        val ytSongs = if (Innertube.cookie != null) {
            runCatching { fetchHistory() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val songs = ytSongs.distinctBy { it.videoId }.take(RECENT_LIMIT)
        if (songs.isEmpty()) return null
        return HomeShelf(
            title = RECENT_TITLE,
            items = songs.map { song ->
                ShelfItem(
                    title = song.title,
                    subtitle = song.artist,
                    thumbnailUrl = song.artworkUrl,
                    videoId = song.videoId,
                    browseId = null,
                )
            },
        )
    }

    private suspend fun fetchHistory(): List<Song> = historyLock.withLock {
        val cookie = Innertube.cookie
        historyMemo?.takeIf {
            it.cookie == cookie && System.currentTimeMillis() - it.at < HISTORY_SHARE_MS
        }?.let { return@withLock it.songs }

        InnertubeParser.collectSongsDeep(Innertube.browse(HISTORY_BROWSE_ID))
            .distinctBy { it.videoId }
            .also { historyMemo = HistoryMemo(cookie, System.currentTimeMillis(), it) }
    }

    private val HISTORY_SHARE_MS = 5_000L

    fun invalidateHistoryCache() {
        historyMemo = null
    }

    suspend fun getHistory(): Result<List<Song>> = withContext(Dispatchers.IO) {
        runCatching { fetchHistory() }
    }

    data class ActivePlaybackTracking(
        val videoId: String,
        val cpn: String,
        val watchtimeUrl: String?,
        val atrUrl: String?,
        val atrAfterSeconds: Long,
    )

    /**
     * Reports playback start to YouTube Music (`videostatsPlaybackUrl`) for signed-in accounts so
     * played tracks sync directly into Google / YouTube Music account history (`FEmusic_history`).
     */
    suspend fun reportPlaybackStart(videoId: String): ActivePlaybackTracking? = withContext(Dispatchers.IO) {
        if (Innertube.cookie == null || videoId.isBlank()) return@withContext null
        runCatching {
            val tracking = Innertube.playbackTracking(videoId, signatureTimestamp = null)
                ?: return@withContext null
            val cpn = generateCpn()
            Innertube.pingPlayback(tracking.playbackUrl, cpn)
            invalidateHistoryCache()
            ActivePlaybackTracking(
                videoId = videoId,
                cpn = cpn,
                watchtimeUrl = tracking.watchtimeUrl,
                atrUrl = tracking.atrUrl,
                atrAfterSeconds = tracking.atrAfterSeconds,
            )
        }.onFailure { e ->
            Log.w(TAG, "YouTube playback tracking start failed for $videoId: ${e.message}")
        }.getOrNull()
    }

    suspend fun reportPlaybackProgress(
        session: ActivePlaybackTracking,
        listenedSeconds: Long,
        atrSent: Boolean,
        isFinal: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (Innertube.cookie == null) return@withContext atrSent
        var sentAtr = atrSent
        runCatching {
            if (!sentAtr && session.atrUrl != null && listenedSeconds >= session.atrAfterSeconds) {
                Innertube.pingAtr(session.atrUrl, session.cpn)
                sentAtr = true
            }
            val watchUrl = session.watchtimeUrl
            if (watchUrl != null && listenedSeconds >= 1L) {
                Innertube.pingWatchtime(watchUrl, session.cpn, listenedSeconds, final = isFinal)
                invalidateHistoryCache()
            }
        }.onFailure { e ->
            Log.w(TAG, "YouTube watchtime ping failed for ${session.videoId}: ${e.message}")
        }
        sentAtr
    }

    private fun generateCpn(): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-_"
        return buildString(16) {
            repeat(16) {
                append(alphabet[kotlin.random.Random.nextInt(alphabet.length)])
            }
        }
    }

    // ---- Top Picks ----------------------------------------------------------

    /**
     * Builds Top Picks from the actual home feed's quick-picks / recommendation
     * shelf. No hardcoded entries.
     */
    suspend fun getTopPicksData(feedShelves: List<HomeShelf>? = null): List<TopPick> = withContext(Dispatchers.IO) {
        try {
            // The feed on screen came from the same FEmusic_home request, so
            // browsing it again here is a second call for an answer in hand.
            val shelves = feedShelves ?: runCatching {
                InnertubeParser.parseHome(Innertube.browse("FEmusic_home"))
            }.getOrDefault(emptyList())

            val picks = mutableListOf<TopPick>()

            // 1. Quick picks / recommendations shelf
            val qpShelf = shelves.firstOrNull {
                it.title.contains("quick", ignoreCase = true) ||
                    it.title.contains("pick", ignoreCase = true) ||
                    it.title.contains("recommend", ignoreCase = true) ||
                    it.title.contains("mix", ignoreCase = true)
            }
            qpShelf?.items?.take(5)?.forEach { item ->
                val vid = item.videoId ?: return@forEach
                picks.add(
                    TopPick(
                        kind = TopPickKind.PERSONAL_STATION,
                        title = item.title,
                        subtitle = item.subtitle,
                        images = listOfNotNull(item.thumbnailUrl),
                        browseId = vid,
                        watch = com.musx.player.data.model.WatchTarget(
                            playlistId = "RDAMVM$vid",
                            videoId = vid,
                        ),
                    )
                )
            }

            // 2. Recently played as a pick
            val recent = runCatching { fetchHistory() }.getOrDefault(emptyList())
            if (recent.isNotEmpty()) {
                val lead = recent.first()
                picks.add(
                    TopPick(
                        kind = TopPickKind.LATEST_RELEASE,
                        title = lead.title,
                        subtitle = lead.artist,
                        images = listOfNotNull(lead.artworkUrl),
                        browseId = lead.videoId,
                        watch = com.musx.player.data.model.WatchTarget(
                            playlistId = "RDAMVM${lead.videoId}",
                            videoId = lead.videoId,
                        ),
                    )
                )
            }

            // 3. Discovery station (always present, navigates to YouTube Music's mix)
            picks.add(
                TopPick(
                    kind = TopPickKind.DISCOVERY_STATION,
                    title = "Discovery Mix",
                    subtitle = "New tracks you'll love",
                )
            )

            picks.take(6)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "getTopPicksData failed: ${e.message}")
            emptyList()
        }
    }

    // ---- Moods --------------------------------------------------------------

    /** Explore categories, kept so a mood tap does not refetch the whole page. */
    @Volatile
    private var moodGenresCache: List<MoodGenre>? = null

    /**
     * Titles YouTube Music uses for each curated mood.
     *
     * The browse params blob that opens a mood page is opaque and generated per
     * category, so it can only be taken from the Explore page; these aliases are
     * how a [TopPickMood] is matched to the right category there.
     */
    private fun moodAliases(mood: TopPickMood): List<String> = when (mood) {
        TopPickMood.ENERGY -> listOf("energize", "energise", "energy")
        TopPickMood.RELAX -> listOf("relax", "calm", "unwind")
        TopPickMood.FEELING_BLUE -> listOf("feeling blue", "sad")
        TopPickMood.FEEL_GOOD -> listOf("feel good", "feel-good")
        TopPickMood.FOCUS -> listOf("focus", "concentrate")
        TopPickMood.HEARTBREAK -> listOf("heartbreak", "break up", "breakup")
        TopPickMood.LOVE -> listOf("romance", "love")
        TopPickMood.CHILL -> listOf("chill", "chill out")
        TopPickMood.WORKOUT -> listOf("workout", "work out", "gym")
        TopPickMood.PARTY -> listOf("party", "party time")
    }

    private fun moodKey(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }

    private suspend fun moodGenres(): List<MoodGenre> {
        moodGenresCache?.let { return it }
        val genres = runCatching {
            val resp = runCatching { Innertube.moodAndGenres() }.getOrElse { Innertube.explore() }
            val parsed = InnertubeParser.parseMoodAndGenres(resp).flatMap { it.items }
            if (parsed.isNotEmpty()) parsed else InnertubeParser.parseMoodAndGenres(Innertube.explore()).flatMap { it.items }
        }.getOrDefault(emptyList())
        if (genres.isNotEmpty()) moodGenresCache = genres
        return genres
    }

    suspend fun getMoodGenres(): List<MoodGenre> = moodGenres()

    /**
     * Resolves an arbitrary category or genre title to a [MoodGenre] endpoint with browseId and params.
     */
    suspend fun resolveCategory(title: String): MoodGenre? = withContext(Dispatchers.IO) {
        val genres = moodGenres()
        if (genres.isEmpty()) return@withContext null
        val target = moodKey(title)
        genres.firstOrNull { moodKey(it.title) == target }
            ?: genres.firstOrNull { genre ->
                val gk = moodKey(genre.title)
                gk.contains(target) || target.contains(gk)
            }
    }

    /**
     * Resolves a curated [TopPickMood] to its real "Moods & moments" page.
     *
     * The returned [MoodGenre] carries the browse id and params that actually
     * open the category, so callers browse the mood instead of searching its
     * title.
     */
    suspend fun resolveMoodGenre(mood: TopPickMood): MoodGenre? = withContext(Dispatchers.IO) {
        val genres = moodGenres()
        if (genres.isEmpty()) return@withContext null
        val keys = (moodAliases(mood) + mood.params).map(::moodKey)
        genres.firstOrNull { moodKey(it.title) in keys }
            ?: genres.firstOrNull { genre ->
                keys.any { key -> key.isNotBlank() && moodKey(genre.title).contains(key) }
            }
    }

    // ---- Search -------------------------------------------------------------

    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        // Try InnerTube search first (authenticated, full results)
        val innertubeResult = runCatching {
            InnertubeParser.parseSearchSongs(Innertube.search(query, anonymous = false))
        }.getOrNull()

        if (!innertubeResult.isNullOrEmpty()) return@withContext innertubeResult

        // Fallback to NewPipe (anonymous, broader compatibility)
        try {
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            extractor.initialPage.items.filterIsInstance<StreamInfoItem>().map { item ->
                val videoId = item.url.substringAfter("watch?v=", item.url.substringAfterLast("/"))
                Song(
                    id = videoId,
                    title = item.name,
                    artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                    album = "YouTube",
                    duration = (item.duration.coerceAtLeast(0) * 1000L),
                    artworkUrl = item.thumbnails.firstOrNull()?.url,
                    videoId = videoId,
                    isOnline = true,
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "searchSongs fallback failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchPage(
        query: String,
        filter: com.musx.player.data.model.SearchFilter = com.musx.player.data.model.SearchFilter.ALL,
        filterNonMusicAudio: Boolean = false,
    ): InnertubeParser.SearchPage? = searchPageStrict(query, filter, filterNonMusicAudio).getOrNull()

    suspend fun searchPageStrict(
        query: String,
        filter: com.musx.player.data.model.SearchFilter = com.musx.player.data.model.SearchFilter.ALL,
        filterNonMusicAudio: Boolean = false,
    ): Result<InnertubeParser.SearchPage> = withContext(Dispatchers.IO) {
        val innertubeAttempt = runCatching {
            InnertubeParser.parseSearchPage(
                Innertube.search(query, params = filter.params, anonymous = false),
                includeVideos = filter == com.musx.player.data.model.SearchFilter.VIDEOS,
                filterNonMusicAudio = filterNonMusicAudio,
            )
        }
        val page = innertubeAttempt.getOrNull()
        if (page != null && (page.rows.isNotEmpty() || filter !in listOf(
                com.musx.player.data.model.SearchFilter.ALL,
                com.musx.player.data.model.SearchFilter.SONGS,
            ))
        ) {
            return@withContext Result.success(page)
        }

        // Fall back to NewPipe search for general/song queries when Innertube search fails
        if (filter == com.musx.player.data.model.SearchFilter.ALL ||
            filter == com.musx.player.data.model.SearchFilter.SONGS
        ) {
            val fallbackSongs = runCatching { searchSongs(query) }.getOrDefault(emptyList())
            if (fallbackSongs.isNotEmpty()) {
                return@withContext Result.success(
                    InnertubeParser.SearchPage(
                        rows = fallbackSongs.map { com.musx.player.data.model.SearchResult.Track(it) },
                        continuation = null,
                    )
                )
            }
        }

        innertubeAttempt
    }

    suspend fun searchContinuation(
        token: String,
        includeVideos: Boolean = false,
        filterNonMusicAudio: Boolean = false,
    ): InnertubeParser.SearchPage? = withContext(Dispatchers.IO) {
        runCatching {
            InnertubeParser.parseSearchPage(
                Innertube.searchContinuation(token),
                includeVideos = includeVideos,
                filterNonMusicAudio = filterNonMusicAudio,
            )
        }.getOrNull()
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            InnertubeParser.parseSearchSuggestions(Innertube.searchSuggestions(query))
        }.getOrDefault(emptyList())
    }

    // ---- Stream resolution --------------------------------------------------

    private val probeOkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun invalidateStreamCache(
        videoId: String,
        failedStreamUrl: String? = null,
        excludeFailedClient: Boolean = true,
    ) {
        if (videoId.isBlank()) return
        val prefix = "$videoId:"
        streamUrlCache.keys.removeAll { it.startsWith(prefix) }
        if (excludeFailedClient) {
            val failedUrl = failedStreamUrl ?: lastResolvedStreamUrl[videoId]
            if (!failedUrl.isNullOrBlank()) {
                val clientKey = PlayerClient.forStreamUrl(failedUrl).clientKey()
                failedClientsByVideo
                    .computeIfAbsent(videoId) { ConcurrentHashMap.newKeySet() }
                    .add(clientKey)
            }
        }
    }

    fun clearStreamFailures(videoId: String) {
        if (videoId.isBlank()) return
        failedClientsByVideo.remove(videoId)
    }

    internal fun failedClientKeysForVideo(videoId: String): Set<String> =
        failedClientsByVideo[videoId]?.toSet().orEmpty()

    suspend fun resolveAudioStream(videoId: String, quality: AudioQuality = AudioQuality.AUTO): String? =
        withContext(Dispatchers.IO) {
            val cacheKey = "$videoId:${quality.name}"
            val excludedClients = failedClientsByVideo[videoId]?.toSet().orEmpty()
            streamUrlCache[cacheKey]?.let { cached ->
                val cachedClientKey = PlayerClient.forStreamUrl(cached).clientKey()
                if (cachedClientKey !in excludedClients && isStreamUrlFresh(cached) && probeStreamUrl(cached)) {
                    lastResolvedStreamUrl[videoId] = cached
                    return@withContext cached
                }
                streamUrlCache.remove(cacheKey)
            }

            // 1. Try direct InnerTube player clients ordered by whole-file capability, skipping
            //    clients that already failed mid-stream for this track.
            val directPlayerUrl = runCatching {
                Innertube.resolvePlayerAudioStream(
                    videoId = videoId,
                    maxBitrate = quality.maxBitrate,
                    excludedClients = excludedClients,
                ) { candidate ->
                    probeStreamUrl(candidate)
                }
            }.onFailure { e ->
                Log.w(TAG, "InnerTube player stream resolution failed for $videoId: ${e.message}")
            }.getOrNull()

            if (!directPlayerUrl.isNullOrBlank()) {
                lastResolvedStreamUrl[videoId] = directPlayerUrl
                streamUrlCache[cacheKey] = directPlayerUrl
                return@withContext directPlayerUrl
            }

            // 2. Fallback: Authenticated WEB_REMIX /player + NewPipe JS signature/n-param decryption
            if (Innertube.cookie != null) {
                val webRemixUrl = resolveAuthenticatedWebRemixStream(videoId, quality.maxBitrate)
                if (!webRemixUrl.isNullOrBlank()) {
                    lastResolvedStreamUrl[videoId] = webRemixUrl
                    streamUrlCache[cacheKey] = webRemixUrl
                    return@withContext webRemixUrl
                }
            }

            // 3. Fallback: NewPipeExtractor (with authenticated web cookies in NewPipeDownloader)
            val newPipeUrl = try {
                val url = "https://www.youtube.com/watch?v=$videoId"
                val extractor = ServiceList.YouTube.getStreamExtractor(url)
                extractor.fetchPage()

                val audioStreams: List<AudioStream> = extractor.audioStreams
                val progressiveAudio = audioStreams.filter {
                    !it.content.isNullOrBlank() &&
                        it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                }
                val available = if (progressiveAudio.isNotEmpty()) progressiveAudio else audioStreams.filter { !it.content.isNullOrBlank() }
                val maxBitrate = quality.maxBitrate
                val bestAudio = if (available.isNotEmpty()) {
                    if (maxBitrate == null) {
                        available.maxByOrNull { it.averageBitrate }
                    } else {
                        available.filter { it.averageBitrate <= maxBitrate }.maxByOrNull { it.averageBitrate }
                            ?: available.minByOrNull { it.averageBitrate }
                    }
                } else null

                bestAudio?.content?.ifBlank { null }
                    ?: extractor.videoStreams.firstOrNull {
                        !it.content.isNullOrBlank() &&
                            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP
                    }?.content?.ifBlank { null }
                    ?: extractor.videoOnlyStreams.firstOrNull { !it.content.isNullOrBlank() }?.content?.ifBlank { null }
            } catch (e: Exception) {
                Log.w(TAG, "NewPipe stream extraction failed for $videoId: ${e.message}")
                null
            }

            if (!newPipeUrl.isNullOrBlank() && probeStreamUrl(newPipeUrl)) {
                lastResolvedStreamUrl[videoId] = newPipeUrl
                streamUrlCache[cacheKey] = newPipeUrl
                return@withContext newPipeUrl
            }

            // 4. Last resort: if excluded clients caused all candidates to miss, clear exclusions
            //    and allow one clean unfiltered InnerTube pass.
            if (excludedClients.isNotEmpty()) {
                failedClientsByVideo.remove(videoId)
                val retryAllClientsUrl = runCatching {
                    Innertube.resolvePlayerAudioStream(
                        videoId = videoId,
                        maxBitrate = quality.maxBitrate,
                    ) { candidate ->
                        probeStreamUrl(candidate)
                    }
                }.getOrNull()
                if (!retryAllClientsUrl.isNullOrBlank()) {
                    lastResolvedStreamUrl[videoId] = retryAllClientsUrl
                    streamUrlCache[cacheKey] = retryAllClientsUrl
                    return@withContext retryAllClientsUrl
                }
            }
            null
        }

    private suspend fun resolveAuthenticatedWebRemixStream(videoId: String, maxBitrate: Int?): String? {
        return runCatching {
            val sts = runCatching { YoutubeJavaScriptPlayerManager.getSignatureTimestamp(videoId) }
                .onFailure { Log.w(TAG, "getSignatureTimestamp failed for $videoId: ${it.message}") }
                .getOrNull()
            val payload = Innertube.playerWithMusicSession(videoId, sts) ?: return null
            val status = payload["playabilityStatus"]?.jsonObject
                ?.get("status")?.jsonPrimitive?.contentOrNull
            if (status != null && status != "OK") {
                Log.w(TAG, "WEB_REMIX player($videoId) status=$status")
                return null
            }
            val streamingData = payload["streamingData"]?.jsonObject ?: return null

            data class FormatCandidate(
                val bitrate: Int,
                val isMp4: Boolean,
                val url: String?,
                val cipher: String?,
            )

            fun collect(key: String, audioOnly: Boolean): List<FormatCandidate> {
                val arr = streamingData[key]?.jsonArray ?: return emptyList()
                return arr.mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val mime = obj["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (audioOnly && !mime.startsWith("audio/")) return@mapNotNull null
                    val rawUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val cipher = (obj["signatureCipher"] ?: obj["cipher"])?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    if (rawUrl == null && cipher == null) return@mapNotNull null
                    val bitrate = obj["averageBitrate"]?.jsonPrimitive?.intOrNull
                        ?: obj["bitrate"]?.jsonPrimitive?.intOrNull
                        ?: 0
                    FormatCandidate(bitrate, mime.startsWith("audio/mp4"), rawUrl, cipher)
                }
            }

            val allAudio = collect("adaptiveFormats", audioOnly = true).ifEmpty { collect("formats", audioOnly = false) }
            if (allAudio.isEmpty()) return null

            val ordered = if (maxBitrate == null) {
                allAudio.sortedWith(compareByDescending<FormatCandidate> { it.bitrate }.thenByDescending { it.isMp4 })
            } else {
                val underCap = allAudio.filter { it.bitrate <= maxBitrate }
                    .sortedWith(compareByDescending<FormatCandidate> { it.bitrate }.thenByDescending { it.isMp4 })
                val overCap = allAudio.filter { it.bitrate > maxBitrate }
                    .sortedBy { it.bitrate }
                underCap + overCap
            }

            for (candidate in ordered.take(3)) {
                val signedUrl = decryptCandidateUrl(videoId, candidate.url, candidate.cipher) ?: continue
                val deobfuscatedUrl = runCatching {
                    YoutubeJavaScriptPlayerManager.getUrlWithThrottlingParameterDeobfuscated(videoId, signedUrl)
                }.getOrDefault(signedUrl)
                if (probeStreamUrl(deobfuscatedUrl)) {
                    Log.i(TAG, "WEB_REMIX resolved verified stream for $videoId (${candidate.bitrate} bps)")
                    return deobfuscatedUrl
                }
            }
            null
        }.onFailure { err ->
            Log.w(TAG, "resolveAuthenticatedWebRemixStream failed for $videoId: ${err.message}")
        }.getOrNull()
    }

    private fun decryptCandidateUrl(videoId: String, directUrl: String?, cipherBlob: String?): String? {
        if (!directUrl.isNullOrBlank()) return directUrl
        if (cipherBlob.isNullOrBlank()) return null
        val params = cipherBlob.split('&').mapNotNull { part ->
            val eq = part.indexOf('=')
            if (eq <= 0) null
            else URLDecoder.decode(part.substring(0, eq), "UTF-8") to URLDecoder.decode(part.substring(eq + 1), "UTF-8")
        }.toMap()
        val baseUrl = params["url"]?.takeIf { it.isNotBlank() } ?: return null
        val rawSig = params["s"]
        if (rawSig.isNullOrBlank()) return baseUrl
        val sp = params["sp"]?.takeIf { it.isNotBlank() } ?: "sig"
        val sig = runCatching {
            YoutubeJavaScriptPlayerManager.deobfuscateSignature(videoId, rawSig)
        }.onFailure {
            Log.w(TAG, "deobfuscateSignature failed for $videoId: ${it.message}")
        }.getOrNull() ?: return null
        val separator = if ('?' in baseUrl) '&' else '?'
        return "$baseUrl$separator$sp=${URLEncoder.encode(sig, "UTF-8")}"
    }

    private fun probeStreamUrl(streamUrl: String): Boolean {
        val headers = PlayerClient.forStreamUrl(streamUrl).mediaHeaders()
        val target = buildStreamProbeTarget(streamUrl)
        val request = Request.Builder()
            .url(target.url)
            .apply {
                target.rangeHeader?.let { header("Range", it) }
                headers.forEach { (k, v) -> header(k, v) }
            }
            .get()
            .build()
        return runCatching {
            probeOkHttpClient.newCall(request).execute().use { response ->
                val ok = response.code in 200..299
                if (!ok) {
                    Log.w(
                        TAG,
                        "Stream probe HTTP ${response.code} for client=${PlayerClient.forStreamUrl(streamUrl).clientName} url=${target.url.substringBefore('?')}",
                    )
                }
                ok
            }
        }.getOrElse { err ->
            Log.w(TAG, "Stream probe error: ${err.message}")
            false
        }
    }

    private fun isStreamUrlFresh(streamUrl: String): Boolean {
        val match = EXPIRE_PARAM_REGEX.find(streamUrl) ?: return true
        val expireEpochSec = match.groupValues[1].toLongOrNull() ?: return true
        val nowSec = System.currentTimeMillis() / 1000L
        return (expireEpochSec - nowSec) > 120L
    }

    suspend fun radio(videoId: String): Result<List<Song>> = runCatching {
        withContext(Dispatchers.IO) {
            val response = Innertube.next(videoId)
            InnertubeParser.parseWatchQueue(response)
        }
    }

    // ---- Lyrics -------------------------------------------------------------

    suspend fun getLyrics(videoId: String): List<String>? = withContext(Dispatchers.IO) {
        try {
            val info = org.schabi.newpipe.extractor.stream.StreamInfo.getInfo(
                ServiceList.YouTube,
                "https://www.youtube.com/watch?v=$videoId"
            )
            val tracks = info.subtitles
            if (tracks.isNullOrEmpty()) return@withContext null
            listOf(tracks.firstOrNull()?.displayLanguageName ?: "Captions available")
        } catch (_: Exception) {
            null
        }
    }

    // ---- Legacy compat stubs (avoid breaking callers) -----------------------

    @Deprecated("Use getHomeFeed()")
    suspend fun getTrendingTracks(): List<Song> = withContext(Dispatchers.IO) {
        searchSongs("Top Hits Popular Music").ifEmpty { emptyList() }
    }

    @Deprecated("Use getTopPicksData()")
    suspend fun getTopPicks(): List<Song> = withContext(Dispatchers.IO) {
        searchSongs("Global Top 50 Songs").ifEmpty { emptyList() }
    }

    @Deprecated("Use getHomeFeed()")
    suspend fun getNewReleases(): List<Song> = withContext(Dispatchers.IO) {
        runCatching {
            InnertubeParser.collectSongsDeep(Innertube.browse("FEmusic_new_releases"))
        }.getOrDefault(emptyList())
    }

    suspend fun getArtistPage(
        artistId: String,
        artistName: String = "Artist",
        thumbnailUrl: String? = null,
        subtitle: String? = null,
    ): ArtistPage = withContext(Dispatchers.IO) {
        val resp = Innertube.browse(artistId)
        val songs = InnertubeParser.collectSongsDeep(resp)
        val shelves = InnertubeParser.parseHomeContinuation(resp)
            .ifEmpty { InnertubeParser.parseHome(resp) }

        val albums = mutableListOf<BrowseItem>()
        val singles = mutableListOf<BrowseItem>()
        val featuredPlaylists = mutableListOf<BrowseItem>()
        val videos = mutableListOf<Song>()
        val similar = mutableListOf<BrowseItem>()

        shelves.forEach { shelf ->
            val lower = shelf.title.lowercase()
            when {
                lower.contains("album") -> {
                    shelf.items.forEach { item ->
                        item.browseId?.let { id ->
                            albums.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ALBUM))
                        }
                    }
                }
                lower.contains("single") || lower.contains("ep") -> {
                    shelf.items.forEach { item ->
                        item.browseId?.let { id ->
                            singles.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ALBUM))
                        }
                    }
                }
                lower.contains("video") -> {
                    shelf.items.forEach { item ->
                        item.videoId?.let { vid ->
                            videos.add(
                                Song(
                                    id = vid,
                                    title = item.title,
                                    artist = item.subtitle.ifBlank { artistName },
                                    artworkUrl = item.thumbnailUrl,
                                    videoId = vid,
                                    isVideo = true,
                                    isOnline = true,
                                )
                            )
                        }
                    }
                }
                lower.contains("playlist") || lower.contains("featured") -> {
                    shelf.items.forEach { item ->
                        item.browseId?.let { id ->
                            featuredPlaylists.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.PLAYLIST))
                        }
                    }
                }
                lower.contains("fans might like") || lower.contains("similar") || lower.contains("artist") -> {
                    shelf.items.forEach { item ->
                        item.browseId?.let { id ->
                            similar.add(BrowseItem(id, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ARTIST))
                        }
                    }
                }
                else -> {
                    shelf.items.forEach { item ->
                        val bId = item.browseId ?: return@forEach
                        when {
                            bId.startsWith("UC") -> similar.add(BrowseItem(bId, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ARTIST))
                            bId.startsWith("MPRE") -> albums.add(BrowseItem(bId, item.title, item.subtitle, item.thumbnailUrl, BrowseType.ALBUM))
                            com.musx.player.data.model.isPlaylistBrowseId(bId) -> featuredPlaylists.add(BrowseItem(bId, item.title, item.subtitle, item.thumbnailUrl, BrowseType.PLAYLIST))
                        }
                    }
                }
            }
        }

        val header = resp["header"] as? kotlinx.serialization.json.JsonObject
        val headerRenderer = (header?.get("musicImmersiveHeaderRenderer")
            ?: header?.get("musicVisualHeaderRenderer")) as? kotlinx.serialization.json.JsonObject
        val headerThumbs = ((headerRenderer?.get("thumbnail") as? kotlinx.serialization.json.JsonObject)
            ?.get("musicThumbnailRenderer") as? kotlinx.serialization.json.JsonObject)
            ?.get("thumbnail") as? kotlinx.serialization.json.JsonObject
        val headerBanner = (headerThumbs?.get("thumbnails") as? kotlinx.serialization.json.JsonArray)
            ?.lastOrNull()?.let { (it as? kotlinx.serialization.json.JsonObject)?.get("url") }
            ?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
        val resolvedBanner = thumbnailUrl ?: headerBanner ?: songs.firstOrNull()?.artworkUrl

        val subRuns = (((headerRenderer?.get("subscriptionButton") as? kotlinx.serialization.json.JsonObject)
            ?.get("subscribeButtonRenderer") as? kotlinx.serialization.json.JsonObject)
            ?.get("subscriberCountText") as? kotlinx.serialization.json.JsonObject)
            ?.get("runs") as? kotlinx.serialization.json.JsonArray
        val headerSubs = subRuns
            ?.mapNotNull { ((it as? kotlinx.serialization.json.JsonObject)?.get("text") as? kotlinx.serialization.json.JsonPrimitive)?.content }
            ?.joinToString("")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val headerMeta = InnertubeParser.parseBrowseHeaderMeta(resp)
        val resolvedName = artistName.takeIf { it.isNotBlank() && it != "Artist" }
            ?: headerMeta.title
            ?: artistName

        ArtistPage(
            id = artistId,
            name = resolvedName,
            bio = headerMeta.description,
            bannerUrl = resolvedBanner,
            avatarUrl = resolvedBanner,
            subscribers = subtitle?.takeIf { it.isNotBlank() } ?: headerSubs,
            topSongs = songs.filter { !it.isVideo }.ifEmpty { songs }.take(20),
            albums = albums.distinctBy { it.browseId },
            singles = singles.distinctBy { it.browseId },
            featuredPlaylists = featuredPlaylists.distinctBy { it.browseId },
            videos = videos.distinctBy { it.id },
            similarArtists = similar.distinctBy { it.browseId },
            isSubscribed = false,
        )
    }

    /**
     * Fetches the signed-in YouTube Music library landing sections (e.g. Recent activity)
     * plus dedicated library feeds (Playlists, Songs, Albums, Artists, Subscriptions, Podcasts)
     * in parallel. Each feed fails independently so one empty or erroring section never fails the page.
     */
    suspend fun getLibraryPage(): UiState<LibraryPage> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val landingDeferred = async {
                    runCatching {
                        InnertubeParser.parseLibraryLandingShelves(Innertube.browse(LIBRARY_LANDING_BROWSE_ID))
                    }.getOrDefault(emptyList())
                }
                val feedDeferreds = LIBRARY_FEEDS.map { (title, browseId) ->
                    async {
                        runCatching {
                            val items = InnertubeParser.parseLibraryItems(Innertube.browse(browseId))
                            if (items.isNotEmpty()) HomeShelf(title = title, items = items) else null
                        }.getOrNull()
                    }
                }
                val landingShelves = landingDeferred.await()
                val feedShelves = feedDeferreds.awaitAll().filterNotNull()
                val playlistShelf = feedShelves.firstOrNull { it.title == PLAYLISTS_SHELF }
                val remainingFeeds = feedShelves.filterNot { it.title == PLAYLISTS_SHELF }
                val seenTitles = HashSet<String>()
                val merged = buildList {
                    playlistShelf?.takeIf { seenTitles.add(it.title.lowercase()) }?.let(::add)
                    landingShelves.forEach { shelf ->
                        if (seenTitles.add(shelf.title.lowercase())) add(shelf)
                    }
                    remainingFeeds.forEach { shelf ->
                        if (seenTitles.add(shelf.title.lowercase())) add(shelf)
                    }
                }
                UiState.Success(LibraryPage(shelves = merged))
            }
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            UiState.Error(e.message ?: "Failed to load library")
        }
    }

    internal data class StreamProbeTarget(
        val url: String,
        val rangeHeader: String? = null,
    )

    companion object {
        const val PLAYLISTS_SHELF = "Playlists"
        private const val LIBRARY_LANDING_BROWSE_ID = "FEmusic_library_landing"
        private val EXPIRE_PARAM_REGEX = Regex("""[?&]expire=(\d+)""")

        /**
         * Targets the last byte when `clen` is known on `googlevideo.com` URLs so preview-capped
         * streams (which only serve ~1 MiB and answer 403 beyond it) are rejected upfront instead
         * of failing mid-song.
         */
        internal fun buildStreamProbeTarget(streamUrl: String): StreamProbeTarget {
            val parsed = streamUrl.toHttpUrlOrNull()
            val isGoogleVideo = parsed?.host?.contains("googlevideo.com", ignoreCase = true) == true
                || streamUrl.contains("googlevideo.com", ignoreCase = true)
            val hasRangeParam = parsed?.queryParameter("range") != null || streamUrl.contains("range=")
            if (isGoogleVideo && !hasRangeParam) {
                val contentLength = parsed?.queryParameter("clen")?.toLongOrNull()?.takeIf { it > 0L }
                val rangeParam = when {
                    contentLength != null && contentLength > 1024L ->
                        "${contentLength - 1}-${contentLength - 1}"
                    contentLength != null -> "0-${contentLength - 1}"
                    else -> "0-1023"
                }
                val sep = if ('?' in streamUrl) '&' else '?'
                return StreamProbeTarget(url = "${streamUrl}${sep}range=$rangeParam", rangeHeader = null)
            }
            return StreamProbeTarget(
                url = streamUrl,
                rangeHeader = if (!isGoogleVideo || hasRangeParam) "bytes=0-1" else null,
            )
        }

        private val LIBRARY_FEEDS = listOf(
            PLAYLISTS_SHELF to "FEmusic_liked_playlists",
            "Albums" to "FEmusic_liked_albums",
            "Artists" to "FEmusic_library_corpus_track_artists",
            "Subscriptions" to "FEmusic_library_corpus_artists",
            "Podcasts" to "FEmusic_library_non_music_audio_list",
        )
    }
}
