package com.musx.player.data.repository

import android.util.Log
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.model.YouTubeAccount
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

internal const val YOUTUBE_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

private const val NEXT_ENDPOINT = "/youtubei/v1/next"
private const val EMPTY_NEXT_RESPONSE =
    """{"responseContext":{},"contents":{},"currentVideoEndpoint":{},"trackingParams":""}"""

class NewPipeDownloader(
    private val activeAccount: () -> YouTubeAccount? = { null },
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) : Downloader() {

    @Throws(IOException::class)
    override fun execute(request: Request): Response {
        if (NEXT_ENDPOINT in request.url()) {
            return Response(200, "OK", emptyMap(), EMPTY_NEXT_RESPONSE, request.url())
        }

        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBody = if (httpMethod == "POST" || httpMethod == "PUT" || httpMethod == "PATCH") {
            dataToSend?.toRequestBody() ?: ByteArray(0).toRequestBody(null)
        } else {
            null
        }

        val reqBuilder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)

        var hasUserAgent = false
        headers.forEach { (name, values) ->
            if (name.equals("User-Agent", ignoreCase = true) && values.isNotEmpty()) {
                hasUserAgent = true
            }
            when {
                values.size > 1 -> {
                    reqBuilder.removeHeader(name)
                    values.forEach { reqBuilder.addHeader(name, it) }
                }
                values.size == 1 -> reqBuilder.header(name, values[0])
            }
        }

        if (!hasUserAgent) {
            reqBuilder.header("User-Agent", YOUTUBE_USER_AGENT)
        }

        val parsedUrl = url.toHttpUrlOrNull()
        val host = parsedUrl?.host?.lowercase(Locale.ROOT).orEmpty()
        val isYouTubeHost = host == "www.youtube.com" || host == "music.youtube.com" || host.endsWith(".youtube.com")
        val ytClientId = headers.entries.firstOrNull { it.key.equals("X-YouTube-Client-Name", ignoreCase = true) }
            ?.value?.firstOrNull()
        // Only attach user session cookies to web/tv YouTube requests (never Android=3 / iOS=5 / googlevideo CDN).
        if (isYouTubeHost && ytClientId != "3" && ytClientId != "5") {
            val cookie = activeAccount()?.cookie?.takeIf { it.isNotBlank() } ?: Innertube.cookie
            if (!cookie.isNullOrBlank()) {
                val hasCookie = headers.keys.any { it.equals("Cookie", ignoreCase = true) }
                if (!hasCookie) {
                    reqBuilder.header("Cookie", cookie)
                }
                if (url.contains("/youtubei/", ignoreCase = true)) {
                    val origin = headers.entries.firstOrNull { it.key.equals("Origin", ignoreCase = true) }
                        ?.value?.firstOrNull()
                        ?: "https://$host"
                    sapisidHashFromCookie(cookie, origin)?.let { auth ->
                        if (headers.keys.none { it.equals("Authorization", ignoreCase = true) }) {
                            reqBuilder.header("Authorization", auth)
                        }
                    }
                    if (headers.keys.none { it.equals("X-Goog-AuthUser", ignoreCase = true) }) {
                        reqBuilder.header("X-Goog-AuthUser", "0")
                    }
                }
            }
        }

        val call = client.newCall(reqBuilder.build())
        val okResponse = call.execute()
        val bodyString = okResponse.body?.string().orEmpty()
        val headerMap = okResponse.headers.toMultimap()
        if (okResponse.code >= 400) {
            Log.w("Musx:NewPipe", "HTTP ${okResponse.code} for $httpMethod $url")
        }

        return Response(
            okResponse.code,
            okResponse.message,
            headerMap,
            bodyString,
            okResponse.request.url.toString()
        )
    }

    private fun sapisidHashFromCookie(cookieHeader: String, origin: String): String? {
        val jar = cookieHeader.split(';')
            .mapNotNull { entry ->
                val name = entry.substringBefore('=').trim()
                val value = entry.substringAfter('=', "").trim()
                if (name.isEmpty() || value.isEmpty()) null else name to value
            }
            .toMap()
        val sapisid = jar["SAPISID"] ?: jar["__Secure-3PAPISID"] ?: jar["__Secure-1PAPISID"] ?: return null
        val timestamp = System.currentTimeMillis() / 1000
        val digest = MessageDigest.getInstance("SHA-1")
            .digest("$timestamp $sapisid $origin".toByteArray())
            .joinToString("") { "%02x".format(Locale.ROOT, it) }
        return "SAPISIDHASH ${timestamp}_$digest"
    }
}
