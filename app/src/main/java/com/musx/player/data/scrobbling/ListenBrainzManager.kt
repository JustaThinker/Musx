package com.musx.player.data.scrobbling

import android.util.Log
import com.musx.player.data.model.Song
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.json.JSONObject

object ListenBrainzManager {
    private const val TAG = "Musx:Scrobble"
    private const val API_URL = "https://api.listenbrainz.org/1/submit-listens"
    private const val VALIDATE_URL = "https://api.listenbrainz.org/1/validate-token"

    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(json)
            }
            expectSuccess = false
        }
    }

    suspend fun submitPlayingNow(
        token: String,
        song: Song?,
        positionMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        return withContext(Dispatchers.IO) {
            try {
                val durationMs = durationMsOverride ?: song.duration
                // The API rejects a zero/negative duration_ms, and it is
                // optional — so only send it when it is actually known.
                val durationPart = if (durationMs > 0) "\"duration_ms\":$durationMs," else ""
                val releaseName = song.album
                val releasePart = if (releaseName.isBlank()) "" else "\"release_name\":\"${escapeJson(releaseName)}\","
                val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
                val trackMetadata = """{"track_metadata":{"artist_name":"${escapeJson(artist)}","track_name":"${escapeJson(song.title)}",$releasePart"additional_info":{${durationPart}"position_ms":$positionMs,"submission_client":"Musx"}}}"""
                val bodyJson = "{\"listen_type\":\"playing_now\",\"payload\":[$trackMetadata]}"
                Log.d(TAG, "submitPlayingNow: $bodyJson")

                val response = client.post(API_URL) {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.Authorization, "Token $token")
                    setBody(bodyJson)
                }

                if (response.status.isSuccess()) {
                    Log.d(TAG, "playing_now submitted for ${song.title}")
                    true
                } else {
                    val bodyText = try { response.bodyAsText() } catch (_: Exception) { "" }
                    Log.w(TAG, "playing_now submit failed: ${response.status.value} - $bodyText")
                    false
                }
            } catch (ex: Exception) {
                Log.e(TAG, "submitPlayingNow failed", ex)
                false
            }
        }
    }

    suspend fun submitFinished(
        token: String,
        song: Song?,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        return withContext(Dispatchers.IO) {
            try {
                val durationMs = durationMsOverride ?: song.duration
                val durationPart = if (durationMs > 0) "\"duration_ms\":$durationMs," else ""
                val releaseName = song.album
                val releasePart = if (releaseName.isBlank()) "" else "\"release_name\":\"${escapeJson(releaseName)}\","
                var listenedAtStart = startMs / 1000L
                val MIN_LISTEN_TS = 1033430400L
                if (listenedAtStart < MIN_LISTEN_TS) {
                    listenedAtStart = System.currentTimeMillis() / 1000L
                }
                val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
                val trackMetadata = """{"listened_at":$listenedAtStart,"track_metadata":{"artist_name":"${escapeJson(artist)}","track_name":"${escapeJson(song.title)}",$releasePart"additional_info":{${durationPart}"start_ms":$startMs,"end_ms":$endMs,"submission_client":"Musx"}}}"""
                val bodyJson = "{\"listen_type\":\"single\",\"payload\":[$trackMetadata]}"
                Log.d(TAG, "submitFinished: $bodyJson")

                val response = client.post(API_URL) {
                    contentType(ContentType.Application.Json)
                    header(HttpHeaders.Authorization, "Token $token")
                    setBody(bodyJson)
                }

                if (response.status.isSuccess()) {
                    Log.d(TAG, "finished listen submitted for ${song.title}")
                    true
                } else {
                    val bodyText = try { response.bodyAsText() } catch (_: Exception) { "" }
                    Log.w(TAG, "finished listen submit failed: ${response.status.value} - $bodyText")
                    false
                }
            } catch (ex: Exception) {
                Log.e(TAG, "submitFinished failed", ex)
                false
            }
        }
    }

    /** Validates a ListenBrainz user token and returns the associated username on success. */
    suspend fun validateToken(token: String): Result<String> {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) return Result.failure(IllegalArgumentException("Enter a user token first"))
        return withContext(Dispatchers.IO) {
            runCatching {
                val response = client.get(VALIDATE_URL) {
                    header(HttpHeaders.Authorization, "Token $cleanToken")
                }
                val body = response.bodyAsText()
                if (!response.status.isSuccess()) {
                    throw IllegalStateException("HTTP ${response.status.value}")
                }
                val jsonObj = JSONObject(body)
                if (!jsonObj.optBoolean("valid", false)) {
                    throw IllegalStateException(jsonObj.optString("message", "Invalid ListenBrainz token"))
                }
                jsonObj.optString("user_name").ifBlank { "Verified" }
            }
        }
    }

    private fun escapeJson(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
}