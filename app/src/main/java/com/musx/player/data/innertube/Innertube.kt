package com.musx.player.data.innertube

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.IOException
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Minimal Innertube (youtubei) client for YouTube Music.
 *
 * WEB_REMIX against music.youtube.com for browse/search/library. It returns
 * the full YT Music shelf layout and honours the signed-in session. Stream
 * URLs are resolved by the separate InnerTubeXResolver / NewPipe layer.
 *
 * Authenticated requests are signed with Google's SAPISIDHASH scheme derived
 * from the stored cookie; no long-lived token is ever minted or stored.
 */
object Innertube {

    @Volatile
    var appLanguage: () -> String? = { null }

    val currentLocaleTag: String
        get() {
            val raw = appLanguage()?.ifEmpty { null }
                ?: Locale.getDefault().toLanguageTag().ifEmpty { "en" }
            return LocaleTags.normalizeAppTag(raw)
        }

    val currentLanguage: String
        get() = LocaleTags.ytHl(currentLocaleTag)

    val currentRegion: String
        get() = LocaleTags.ytGl(currentLocaleTag)

    private val searchRegion: String?
        get() = LocaleTags.ytSearchGl(currentLocaleTag)

    private val acceptLanguageHeader: String
        get() = LocaleTags.acceptLanguage(currentLocaleTag)

    private const val MUSIC_BASE = "https://music.youtube.com/youtubei/v1"
    private const val MUSIC_ORIGIN = "https://music.youtube.com"
    private const val YOUTUBE_ORIGIN = "https://www.youtube.com"
    private const val WEB_REMIX_VERSION = "1.20250101.01.00"
    private const val WEB_REMIX_CLIENT_ID = "67"
    private const val TAG = "Musx:Innertube"

    /** Session cookie captured by the login WebView; null = browse as guest. */
    var cookie: String? = null
        set(value) {
            if (field != value) {
                scope = null
                visitorData = null
                visitorDataIsSessionBound = false
                channelOverride = null
            }
            field = value
        }

    @Volatile
    private var visitorData: String? = null

    @Volatile
    private var visitorDataIsSessionBound = false

    suspend fun ensureVisitorData(refresh: Boolean = false): String? {
        if (!refresh && visitorData != null) return visitorData
        runCatching { fetchVisitorData() }
            .onFailure { Log.w(TAG, "could not mint a visitor id: ${it.message}") }
            .getOrNull()
            ?.let {
                if (refresh || !visitorDataIsSessionBound) {
                    visitorData = it
                    visitorDataIsSessionBound = false
                }
            }
        return visitorData
    }

    private suspend fun fetchVisitorData(): String? {
        val body = client.get("https://www.youtube.com/sw.js_data") {
            header("User-Agent", WEB_USER_AGENT)
        }.bodyAsText()
        val payload = Json.parseToJsonElement(body.substringAfter("\n", body.drop(5)))
        return findVisitorData(payload)
    }

    private fun findVisitorData(element: JsonElement): String? = when (element) {
        is JsonArray -> element.firstNotNullOfOrNull { findVisitorData(it) }
        is JsonPrimitive -> element.contentOrNull?.takeIf { VISITOR_DATA.matches(it) }
        else -> null
    }

    private val VISITOR_DATA = Regex("""Cg[A-Za-z0-9_%-]{40,}""")

    private class SessionScope(
        val dataSyncId: String?,
        val pageId: String?,
        val authUser: String,
        val clientVersion: String?,
    )

    @Volatile
    private var scope: SessionScope? = null

    private val scopeLock = Mutex()

    class ChannelSelection(
        val pageId: String?,
        val dataSyncId: String?,
        val authUser: String? = null,
    )

    @Volatile
    private var channelOverride: ChannelSelection? = null

    fun selectChannel(pageId: String?, dataSyncId: String?, authUser: String? = null) {
        channelOverride = if (pageId == null && dataSyncId == null) {
            null
        } else {
            ChannelSelection(pageId, dataSyncId, authUser)
        }
    }

    fun clearChannel() {
        channelOverride = null
    }

    fun adoptSessionScope(
        pageId: String?,
        dataSyncId: String?,
        authUser: String?,
        visitorData: String?,
        clientVersion: String?,
        loggedIn: Boolean,
    ) {
        val version = clientVersion ?: scope?.clientVersion
        if (!loggedIn) {
            scope = version?.let { SessionScope(null, null, "0", it) }
            return
        }
        scope = SessionScope(
            dataSyncId = dataSyncId?.takeIf { it.isNotBlank() },
            pageId = pageId?.takeIf { it.isNotBlank() },
            authUser = authUser?.takeIf { it.isNotBlank() } ?: "0",
            clientVersion = version,
        )
        visitorData?.takeIf { it.isNotBlank() }?.let {
            this.visitorData = it
            visitorDataIsSessionBound = true
        }
    }

    private fun pageIdFor(session: SessionScope?): String? =
        (channelOverride ?: return session?.pageId).pageId

    private fun dataSyncIdFor(session: SessionScope?): String? =
        (channelOverride ?: return session?.dataSyncId).dataSyncId

    private fun authUserFor(session: SessionScope?): String =
        channelOverride?.authUser ?: session?.authUser ?: "0"

    private val webRemixVersion: String
        get() = scope?.clientVersion ?: WEB_REMIX_VERSION

    suspend fun ensureSessionScope() {
        val session = cookie ?: return
        if (scope != null) return
        scopeLock.withLock {
            if (scope != null || cookie != session) return
            runCatching { fetchSessionScope(session) }
                .onFailure { Log.w(TAG, "could not read the session scope: ${it.message}") }
                .getOrNull()
                ?.let { fresh ->
                    if (cookie != session) return@let
                    scope = fresh
                }
        }
    }

    suspend fun refreshSessionScope() {
        if (cookie == null) return
        scopeLock.withLock { scope = null }
        ensureSessionScope()
    }

    private suspend fun fetchSessionScope(session: String): SessionScope? {
        val html = client.get("$MUSIC_ORIGIN/") {
            header("User-Agent", WEB_USER_AGENT)
            header("Accept-Language", acceptLanguageHeader)
            header("Cookie", session)
        }.bodyAsText()

        val signedIn = CONFIG_LOGGED_IN.find(html)?.groupValues?.get(1) == "true"
        val clientVersion = CONFIG_CLIENT_VERSION.find(html)?.groupValues?.get(1)
        if (!signedIn) {
            return clientVersion?.let { SessionScope(null, null, "0", it) }
        }

        val pageId = CONFIG_PAGE_ID.find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
        val dataSyncId = pageId ?: normalizeDataSyncId(
            CONFIG_DATASYNC_ID.find(html)?.groupValues?.get(1),
        )
        val authUser = CONFIG_SESSION_INDEX.find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }

        CONFIG_VISITOR_DATA.find(html)?.groupValues?.get(1)
            ?.takeIf { it.isNotBlank() }
            ?.let {
                visitorData = it
                visitorDataIsSessionBound = true
            }

        return SessionScope(dataSyncId, pageId, authUser ?: "0", clientVersion)
    }

    private fun normalizeDataSyncId(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        // DATASYNC_ID arrives as `account||delegated`. The delegated half is the
        // identity the session is acting as; the account half names the Google
        // account, which is not what onBehalfOfUser wants.
        return raw.substringAfterLast("||").takeIf { it.isNotBlank() }
    }

    private val CONFIG_LOGGED_IN = Regex(""""LOGGED_IN"\s*:\s*(true|false)""")
    private val CONFIG_DATASYNC_ID = Regex(""""DATASYNC_ID"\s*:\s*"([^"]+)"""")
    private val CONFIG_PAGE_ID = Regex(""""DELEGATED_SESSION_ID"\s*:\s*"([^"]+)"""")
    private val CONFIG_SESSION_INDEX = Regex(""""SESSION_INDEX"\s*:\s*"?(\d+)""")
    private val CONFIG_VISITOR_DATA = Regex(""""VISITOR_DATA"\s*:\s*"([^"]+)"""")
    private val CONFIG_CLIENT_VERSION = Regex(""""INNERTUBE_CLIENT_VERSION"\s*:\s*"([^"]+)"""")

    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true }

    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            requestTimeoutMillis = 30_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 20_000
        }
        expectSuccess = true
    }

    private suspend fun <T> withRetry(attempts: Int = 3, block: suspend () -> T): T {
        var backoff = 500L
        repeat(attempts - 1) {
            try {
                return block()
            } catch (e: HttpRequestTimeoutException) {
                Log.d(TAG, "not retrying, request timed out: ${e.message}")
                throw e
            } catch (e: IOException) {
                Log.d(TAG, "retrying: ${e.message}")
            }
            delay(backoff)
            backoff *= 2
        }
        return block()
    }

    // ---- Public API ---------------------------------------------------------

    suspend fun browse(browseId: String, params: String? = null, region: String? = currentRegion): JsonObject {
        require(browseId.isNotBlank()) { "browseId must not be blank" }
        return postMusic("browse", region = region) {
            put("browseId", browseId)
            params?.takeIf { it.isNotBlank() }?.let { put("params", normalizeParams(it)) }
        }
    }

    /** The Moods & Genres browse page which carries all genre & mood category buttons (matching SonicSpace). */
    suspend fun moodAndGenres(): JsonObject = browse("FEmusic_moods_and_genres")

    /** The Explore landing page. */
    suspend fun explore(): JsonObject = browse("FEmusic_explore")

    suspend fun browseContinuation(token: String): JsonObject = postMusic(
        endpoint = "browse",
        query = mapOf("ctoken" to token, "continuation" to token, "type" to "next"),
    ) {
        put("continuation", token)
    }

    suspend fun accountMenu(): JsonObject = postMusic("account/account_menu") {}

    suspend fun accountsList(): JsonObject = postMusic("account/accounts_list") {}

    suspend fun accountSwitcher(): JsonObject {
        requireSession()
        ensureSessionScope()
        val session = scope
        val text = withRetry {
            client.get("$YOUTUBE_ORIGIN/getAccountSwitcherEndpoint") {
                header("User-Agent", WEB_USER_AGENT)
                header("Accept-Language", acceptLanguageHeader)
                header("X-Origin", YOUTUBE_ORIGIN)
                header("Referer", "$YOUTUBE_ORIGIN/")
                cookie?.let { c ->
                    header("Cookie", c)
                    header("X-Goog-AuthUser", authUserFor(session))
                    sapisidFrom(c)?.let {
                        header("Authorization", sapisidHash(it, YOUTUBE_ORIGIN))
                    }
                }
            }.bodyAsText()
        }
        val body = text.substringAfter(")]}'", text).trim()
        return Json.parseToJsonElement(body).jsonObject
    }

    suspend fun next(videoId: String): JsonObject = postMusic("next") {
        put("videoId", videoId)
        put("playlistId", "RDAMVM$videoId")
        put("isAudioOnly", true)
    }

    suspend fun nextPlaylist(playlistId: String, videoId: String? = null, params: String? = null): JsonObject =
        postMusic("next") {
            videoId?.let { put("videoId", it) }
            put("playlistId", playlistId)
            params?.let { put("params", it) }
            put("isAudioOnly", true)
        }

    suspend fun transcript(videoId: String): JsonObject = postMusic("get_transcript") {
        val bytes = byteArrayOf(10, videoId.toByteArray().size.toByte()) + videoId.toByteArray()
        put("params", Base64.getEncoder().encodeToString(bytes))
    }

    suspend fun search(query: String, params: String? = null, anonymous: Boolean = true): JsonObject =
        if (anonymous) {
            postMusicAnonymous("search", region = searchRegion) {
                put("query", query)
                params?.let { put("params", normalizeParams(it)) }
            }
        } else {
            postMusic("search", region = searchRegion) {
                put("query", query)
                params?.let { put("params", normalizeParams(it)) }
            }
        }

    /**
     * Params blobs are base64, and the server decodes them as-is. A
     * percent-encoded blob (`%3D` instead of `=`) is not valid base64; the
     * request still succeeds but the server drops the filter, so a filtered
     * search silently answers with the unfiltered page. Decoding here keeps
     * every caller — search filters, browse categories — correct.
     */
    private fun normalizeParams(params: String): String {
        if ('%' !in params) return params
        val out = StringBuilder(params.length)
        var i = 0
        while (i < params.length) {
            val c = params[i]
            if (c == '%' && i + 2 < params.length) {
                val hex = params.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.append(hex.toChar())
                    i += 3
                    continue
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }

    suspend fun searchContinuation(token: String): JsonObject = postMusic(
        endpoint = "search",
        query = mapOf("ctoken" to token, "continuation" to token, "type" to "next"),
        region = searchRegion,
    ) {
        put("continuation", token)
    }

    suspend fun searchSuggestions(input: String): JsonObject =
        postMusic("music/get_search_suggestions", region = searchRegion) {
            put("input", input)
        }

    suspend fun searchTypeahead(query: String): JsonObject =
        postMusicAnonymous("search", region = searchRegion) {
            put("query", query)
        }

    data class PlaybackTracking(
        val playbackUrl: String,
        val watchtimeUrl: String?,
        val atrUrl: String?,
        val atrAfterSeconds: Long,
    )

    suspend fun playerWithMusicSession(videoId: String, signatureTimestamp: Int?): JsonObject? {
        if (cookie == null) return null
        ensureSessionScope()
        return postMusic("player") {
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            putJsonObject("playbackContext") {
                putJsonObject("contentPlaybackContext") {
                    put("html5Preference", "HTML5_PREF_WANTS")
                    put("referer", "$MUSIC_ORIGIN/watch?v=$videoId")
                    signatureTimestamp?.let { put("signatureTimestamp", it) }
                }
            }
        }
    }

    suspend fun playbackTracking(videoId: String, signatureTimestamp: Int?): PlaybackTracking? {
        val response = playerWithMusicSession(videoId, signatureTimestamp) ?: return null
        val tracking = response["playbackTracking"]?.jsonObject ?: return null
        val playbackUrl = tracking.trackingUrl("videostatsPlaybackUrl") ?: return null
        return PlaybackTracking(
            playbackUrl = playbackUrl,
            watchtimeUrl = tracking.trackingUrl("videostatsWatchtimeUrl"),
            atrUrl = tracking.trackingUrl("atrUrl"),
            atrAfterSeconds = tracking["atrUrl"]?.jsonObject
                ?.get("elapsedMediaTimeSeconds")?.jsonPrimitive?.contentOrNull
                ?.toLongOrNull() ?: DEFAULT_ATR_SECONDS,
        )
    }

    private const val DEFAULT_ATR_SECONDS = 5L

    /**
     * Resolves a direct audio stream URL from YouTube's InnerTube `/player` API across unthrottled
     * clients (`ANDROID_VR`, `IOS`, `ANDROID_MUSIC`, `TVHTML5`, etc.), avoiding Rhino JS cipher
     * failures and Web throttling. Returns null if no direct (non-ciphered) audio format is
     * returned so callers can fall back to NewPipeExtractor.
     */
    private val clientVisitorIds = ConcurrentHashMap<String, String>()
    private val clientVisitorLock = Mutex()

    private suspend fun ensureClientVisitorId(
        playerClient: PlayerClient,
        forceRefresh: Boolean = false,
    ): String? {
        val key = "${playerClient.clientName}:${playerClient.clientVersion}"
        if (!forceRefresh) {
            clientVisitorIds[key]?.let { return it }
        }
        return clientVisitorLock.withLock {
            if (!forceRefresh) {
                clientVisitorIds[key]?.let { return@withLock it }
            }
            val fetched = runCatching {
                val resp = client.post("$YOUTUBE_ORIGIN/youtubei/v1/visitor_id") {
                    parameter("prettyPrint", "false")
                    contentType(ContentType.Application.Json)
                    header("User-Agent", playerClient.userAgent)
                    playerClient.clientId?.let { header("X-YouTube-Client-Name", it) }
                    header("X-YouTube-Client-Version", playerClient.clientVersion)
                    setBody(
                        buildJsonObject {
                            putJsonObject("context") {
                                putJsonObject("client") {
                                    put("clientName", playerClient.clientName)
                                    put("clientVersion", playerClient.clientVersion)
                                    put("hl", currentLanguage.substringBefore('-'))
                                    put("gl", currentRegion)
                                }
                            }
                        },
                    )
                }.body<JsonObject>()
                resp["responseContext"]?.jsonObject
                    ?.get("visitorData")?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
            if (fetched != null) {
                clientVisitorIds[key] = fetched
            }
            fetched
        }
    }

    suspend fun resolvePlayerAudioStream(
        videoId: String,
        maxBitrate: Int?,
        excludedClients: Set<String> = emptySet(),
        validate: suspend (String) -> Boolean = { true },
    ): String? {
        if (cookie != null) ensureSessionScope()
        val session = scope
        for (playerClient in PlayerClient.STREAM_FALLBACK_CLIENTS) {
            if (playerClient.clientKey() in excludedClients || playerClient.clientName in excludedClients) {
                continue
            }
            val clientVisitorId = if (!playerClient.supportsCookies) {
                ensureClientVisitorId(playerClient) ?: visitorData
            } else null

            var payload = runCatching {
                postPlayerBody(videoId, playerClient, session, clientVisitorId)
            }.onFailure { err ->
                Log.w(TAG, "player(${playerClient.clientName}) failed for $videoId: ${err.message}")
            }.getOrNull() ?: continue

            var status = payload["playabilityStatus"]?.jsonObject
                ?.get("status")?.jsonPrimitive?.contentOrNull
            if (status == "LOGIN_REQUIRED" && !playerClient.supportsCookies) {
                val freshVisitorId = ensureClientVisitorId(playerClient, forceRefresh = true)
                if (freshVisitorId != null && freshVisitorId != clientVisitorId) {
                    payload = runCatching {
                        postPlayerBody(videoId, playerClient, session, freshVisitorId)
                    }.getOrNull() ?: payload
                    status = payload["playabilityStatus"]?.jsonObject
                        ?.get("status")?.jsonPrimitive?.contentOrNull
                }
            }

            if (status != null && status != "OK" && status != "LIVE_STREAM_OFFLINE") {
                Log.d(TAG, "player(${playerClient.clientName}) for $videoId status=$status")
                continue
            }
            val streamingData = payload["streamingData"]?.jsonObject ?: continue
            val candidateUrls = pickOrderedAudioFormatUrls(streamingData, maxBitrate)
            for (url in candidateUrls) {
                if (validate(url)) {
                    Log.i(TAG, "player(${playerClient.clientName}) resolved stream for $videoId")
                    return url
                } else {
                    Log.w(TAG, "player(${playerClient.clientName}) candidate rejected for $videoId")
                }
            }
        }
        return null
    }

    private suspend fun postPlayerBody(
        videoId: String,
        playerClient: PlayerClient,
        session: SessionScope?,
        clientVisitorId: String? = null,
    ): JsonObject {
        val origin = playerClient.endpointOrigin
        val sendSessionContext = playerClient.supportsCookies
        val resolvedVisitorId = clientVisitorId ?: visitorData
        return client.post("$origin/youtubei/v1/player") {
            parameter("prettyPrint", "false")
            contentType(ContentType.Application.Json)
            header("User-Agent", playerClient.userAgent)
            header("X-Goog-Api-Format-Version", "2")
            playerClient.clientId?.let { header("X-YouTube-Client-Name", it) }
            header("X-YouTube-Client-Version", playerClient.clientVersion)
            playerClient.origin?.let {
                header("Origin", it)
                header("X-Origin", it)
                header("Referer", "$it/")
            }
            resolvedVisitorId?.let { header("X-Goog-Visitor-Id", it) }
            if (sendSessionContext) {
                cookie?.let { c ->
                    header("Cookie", c)
                    header("X-Goog-AuthUser", authUserFor(session))
                    sapisidFrom(c)?.let { header("Authorization", sapisidHash(it, origin)) }
                }
            }
            setBody(
                buildJsonObject {
                    putJsonObject("context") {
                        putJsonObject("client") {
                            put("clientName", playerClient.clientName)
                            put("clientVersion", playerClient.clientVersion)
                            put("hl", currentLanguage.substringBefore('-'))
                            put("gl", currentRegion)
                            playerClient.osName?.let { put("osName", it) }
                            playerClient.osVersion?.let { put("osVersion", it) }
                            playerClient.deviceMake?.let { put("deviceMake", it) }
                            playerClient.deviceModel?.let { put("deviceModel", it) }
                            playerClient.androidSdkVersion?.let { put("androidSdkVersion", it) }
                            resolvedVisitorId?.let { put("visitorData", it) }
                        }
                        if (playerClient.clientName == "TVHTML5_SIMPLY_EMBEDDED_PLAYER") {
                            putJsonObject("thirdParty") {
                                put("embedUrl", YOUTUBE_ORIGIN)
                            }
                        }
                    }
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                },
            )
        }.body<JsonObject>()
    }

    private fun pickOrderedAudioFormatUrls(streamingData: JsonObject, maxBitrate: Int?): List<String> {
        data class Candidate(val url: String, val bitrate: Int, val isMp4: Boolean)

        fun collect(arrayKey: String, audioOnlyFilter: Boolean): List<Candidate> {
            val array = streamingData[arrayKey]?.jsonArray ?: return emptyList()
            return array.mapNotNull { elem ->
                val obj = elem.jsonObject
                val mime = obj["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (audioOnlyFilter && !mime.startsWith("audio/")) return@mapNotNull null
                val url = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val bitrate = obj["averageBitrate"]?.jsonPrimitive?.intOrNull
                    ?: obj["bitrate"]?.jsonPrimitive?.intOrNull
                    ?: 0
                Candidate(url = url, bitrate = bitrate, isMp4 = mime.startsWith("audio/mp4"))
            }
        }

        val adaptive = collect("adaptiveFormats", audioOnlyFilter = true)
        val candidates = adaptive.ifEmpty { collect("formats", audioOnlyFilter = false) }
        if (candidates.isEmpty()) return emptyList()

        val ordered = if (maxBitrate == null) {
            candidates.sortedWith(compareByDescending<Candidate> { it.bitrate }.thenByDescending { it.isMp4 })
        } else {
            val underCap = candidates.filter { it.bitrate <= maxBitrate }
                .sortedWith(compareByDescending<Candidate> { it.bitrate }.thenByDescending { it.isMp4 })
            val overCap = candidates.filter { it.bitrate > maxBitrate }
                .sortedBy { it.bitrate }
            underCap + overCap
        }
        return ordered.map { it.url }.distinct().take(3)
    }

    private fun JsonObject.trackingUrl(key: String): String? =
        this[key]?.jsonObject?.get("baseUrl")?.jsonPrimitive?.content

    suspend fun pingPlayback(baseUrl: String, cpn: String) = pingStats(baseUrl, cpn) {}

    suspend fun pingWatchtime(baseUrl: String, cpn: String, seconds: Long, final: Boolean = false) =
        pingStats(baseUrl, cpn) {
            parameter("st", "0")
            parameter("et", seconds.toString())
            parameter("cmt", seconds.toString())
            parameter("state", if (final) "paused" else "playing")
            if (final) parameter("final", "1")
        }

    suspend fun pingAtr(baseUrl: String, cpn: String): Int {
        if (cookie != null) ensureSessionScope()
        val session = scope
        return client.get(baseUrl) {
            parameter("cpn", cpn)
            statsHeaders(session)
        }.status.value
    }

    private suspend fun pingStats(
        baseUrl: String,
        cpn: String,
        extras: HttpRequestBuilder.() -> Unit,
    ): Int {
        if (cookie != null) ensureSessionScope()
        val session = scope
        return client.get(baseUrl) {
            parameter("ver", "2")
            parameter("c", "WEB_REMIX")
            parameter("cver", webRemixVersion)
            parameter("cpn", cpn)
            parameter("cplayer", "UNIPLAYER")
            parameter("cbr", "Chrome")
            parameter("cbrver", "141.0.0.0")
            parameter("cos", "Windows")
            parameter("cosver", "10.0")
            parameter("hl", currentLanguage.replace('-', '_'))
            parameter("cr", currentRegion)
            extras()
            statsHeaders(session)
        }.status.value
    }

    private fun HttpRequestBuilder.statsHeaders(session: SessionScope?) {
        header("X-Origin", MUSIC_ORIGIN)
        header("Origin", MUSIC_ORIGIN)
        header("Referer", "$MUSIC_ORIGIN/")
        header("User-Agent", WEB_USER_AGENT)
        visitorData?.let { header("X-Goog-Visitor-Id", it) }
        cookie?.let { c ->
            header("Cookie", c)
            header("X-Goog-AuthUser", authUserFor(session))
            sapisidFrom(c)?.let { header("Authorization", sapisidHash(it)) }
        }
    }

    // ---- Writes -------------------------------------------------------------

    class NotSignedInException : IllegalStateException("Sign in to YouTube Music to do that")

    private fun requireSession() {
        if (cookie == null) throw NotSignedInException()
    }

    suspend fun sendFeedback(token: String) {
        requireSession()
        postMusic("feedback") {
            putJsonArray("feedbackTokens") { add(token) }
        }
    }

    // ---- Request plumbing ---------------------------------------------------

    private suspend fun postMusic(
        endpoint: String,
        query: Map<String, String> = emptyMap(),
        region: String? = currentRegion,
        bodyExtras: JsonObjectBuilder.() -> Unit,
    ): JsonObject {
        if (cookie != null) {
            ensureSessionScope()
        } else if (visitorData.isNullOrBlank()) {
            ensureVisitorData()
        }
        val session = scope
        val response = try {
            postMusicBody(endpoint, query, region, session, delegate = true, bodyExtras)
        } catch (e: ResponseException) {
            val status = e.response.status.value
            val isReadOnlyEndpoint = endpoint == "browse" ||
                endpoint == "search" ||
                endpoint == "music/get_search_suggestions" ||
                endpoint == "next"
            val canRetryWithoutDelegation = cookie != null && (status == 400 || status == 401 || status == 403 || status in 500..599)
            val accountRetry = if (canRetryWithoutDelegation) {
                Log.w(TAG, "$endpoint rejected delegated session ($status); retrying as account")
                try {
                    postMusicBody(endpoint, query, region, session, delegate = false, bodyExtras)
                } catch (_: ResponseException) {
                    null
                }
            } else {
                null
            }
            accountRetry ?: if (isReadOnlyEndpoint && (status == 400 || status == 401 || status == 403)) {
                Log.w(TAG, "$endpoint retrying anonymously without stale visitorData after $status")
                visitorData = null
                visitorDataIsSessionBound = false
                postMusicAnonymous(
                    endpoint = endpoint,
                    query = query,
                    region = region,
                    includeVisitorData = false,
                    bodyExtras = bodyExtras,
                )
            } else {
                throw e
            }
        }

        if (visitorData == null) {
            visitorData = response["responseContext"]?.jsonObject
                ?.get("visitorData")?.jsonPrimitive?.content
        }
        return response
    }

    private suspend fun postMusicBody(
        endpoint: String,
        query: Map<String, String>,
        region: String?,
        session: SessionScope?,
        delegate: Boolean,
        bodyExtras: JsonObjectBuilder.() -> Unit,
    ): JsonObject {
        val clientVersion = webRemixVersion
        return withRetry {
            client.post("$MUSIC_BASE/$endpoint") {
                contentType(ContentType.Application.Json)
                parameter("prettyPrint", "false")
                parameter("hl", currentLanguage)
                header("Accept-Language", acceptLanguageHeader)
                query.forEach { (key, value) -> parameter(key, value) }
                header("X-Origin", MUSIC_ORIGIN)
                header("Origin", MUSIC_ORIGIN)
                header("Referer", "$MUSIC_ORIGIN/")
                header("User-Agent", WEB_USER_AGENT)
                header("X-Goog-Api-Format-Version", "1")
                header("X-YouTube-Client-Name", WEB_REMIX_CLIENT_ID)
                header("X-YouTube-Client-Version", clientVersion)
                visitorData?.let { header("X-Goog-Visitor-Id", it) }
                cookie?.let { c ->
                    header("Cookie", c)
                    header("X-Goog-AuthUser", authUserFor(session))
                    sapisidFrom(c)?.let { header("Authorization", sapisidHash(it)) }
                }
                setBody(
                    buildJsonObject {
                        putJsonObject("context") {
                        putJsonObject("client") {
                            put("clientName", "WEB_REMIX")
                            put("clientVersion", clientVersion)
                            put("hl", currentLanguage.ifBlank { "en" })
                            region?.takeIf { it.isNotBlank() }?.let { put("gl", it) }
                            visitorData?.takeIf { it.isNotBlank() }?.let { put("visitorData", it) }
                        }
                            putJsonObject("user") {
                                put("lockedSafetyMode", false)
                                if (delegate) {
                                    // The account-scoped identity is dataSyncId; the
                                    // delegated page id is only a channel selector and
                                    // makes the backend reject the request when it does
                                    // not belong to the session.
                                    dataSyncIdFor(session)?.takeIf { it.isNotBlank() }
                                        ?.let { put("onBehalfOfUser", it) }
                                }
                            }
                            putJsonObject("request") { put("useSsl", true) }
                        }
                        bodyExtras()
                    },
                )
            }.body<JsonObject>()
        }
    }

    private suspend fun postMusicAnonymous(
        endpoint: String,
        region: String? = currentRegion,
        query: Map<String, String> = emptyMap(),
        includeVisitorData: Boolean = true,
        bodyExtras: JsonObjectBuilder.() -> Unit,
    ): JsonObject {
        val clientVersion = webRemixVersion
        val resolvedVisitorData = if (includeVisitorData) visitorData?.takeIf { it.isNotBlank() } else null
        return withRetry {
            client.post("$MUSIC_BASE/$endpoint") {
                contentType(ContentType.Application.Json)
                parameter("prettyPrint", "false")
                header("X-Origin", MUSIC_ORIGIN)
                header("Origin", MUSIC_ORIGIN)
                header("Referer", "$MUSIC_ORIGIN/")
                header("User-Agent", WEB_USER_AGENT)
                header("X-YouTube-Client-Name", WEB_REMIX_CLIENT_ID)
                header("X-YouTube-Client-Version", clientVersion)
                header("Accept-Language", acceptLanguageHeader)
                parameter("hl", currentLanguage)
                query.forEach { (key, value) -> parameter(key, value) }
                resolvedVisitorData?.let { header("X-Goog-Visitor-Id", it) }
                setBody(
                    buildJsonObject {
                        putJsonObject("context") {
                        putJsonObject("client") {
                            put("clientName", "WEB_REMIX")
                            put("clientVersion", clientVersion)
                            put("hl", currentLanguage.ifBlank { "en" })
                            region?.takeIf { it.isNotBlank() }?.let { put("gl", it) }
                            resolvedVisitorData?.let { put("visitorData", it) }
                        }
                            putJsonObject("user") {
                                put("lockedSafetyMode", false)
                            }
                            putJsonObject("request") { put("useSsl", true) }
                        }
                        bodyExtras()
                    },
                )
            }.body<JsonObject>()
        }
    }

    private fun findString(element: JsonElement, key: String): String? = when (element) {
        is JsonObject -> (element[key] as? JsonPrimitive)?.contentOrNull
            ?: element.values.firstNotNullOfOrNull { findString(it, key) }
        is JsonArray -> element.firstNotNullOfOrNull { findString(it, key) }
        else -> null
    }

    private fun sapisidFrom(cookieHeader: String): String? {
        val jar = cookieHeader.split(';')
            .mapNotNull { entry ->
                val name = entry.substringBefore('=').trim()
                val value = entry.substringAfter('=', "").trim()
                if (name.isEmpty() || value.isEmpty()) null else name to value
            }
            .toMap()
        return SAPISID_NAMES.firstNotNullOfOrNull { jar[it] }
    }

    private val SAPISID_NAMES = listOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")

    private fun sapisidHash(sapisid: String, origin: String = MUSIC_ORIGIN): String {
        val timestamp = System.currentTimeMillis() / 1000
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$timestamp $sapisid $origin".toByteArray())
            .joinToString("") { "%02x".format(Locale.ROOT, it) }
        return "SAPISIDHASH ${timestamp}_$digest"
    }

    fun newCpn(): String = (1..16).map { CPN_ALPHABET.random() }.joinToString("")

    private const val CPN_ALPHABET =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
}
