package com.musx.player.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.musx.player.data.webdav.WebDavAuth
import com.musx.player.data.webdav.WebDavClient
import com.musx.player.data.webdav.WebDavConfig
import java.io.IOException

/**
 * Picks the right transport for a track's URI.
 *
 * Media3's default chain handles `file`, `content`, `asset`, `data` and
 * `http(s)`. Two of this app's sources need more than that: SMB has no
 * registered handler at all, and WebDAV answers 401 without the saved Basic
 * credentials. Both decisions are made inside [open] rather than by swapping
 * factories, because the player builds one factory for the whole session and
 * the URIs it is handed change per track.
 *
 * The comparison is against the configured WebDAV host, not the scheme, so
 * YouTube's own HTTPS streams keep the headers and cache behaviour they had.
 */
@UnstableApi
class RemoteDataSourceFactory(
    private val context: Context,
    private val upstream: DataSource.Factory,
    private val onHttpForbidden: ((videoId: String, streamUrl: String?) -> Unit)? = null,
) : DataSource.Factory {

    override fun createDataSource(): DataSource =
        SwitchingDataSource(context, upstream, onHttpForbidden)

    private class SwitchingDataSource(
        private val context: Context,
        private val upstreamFactory: DataSource.Factory,
        private val onHttpForbidden: ((videoId: String, streamUrl: String?) -> Unit)?,
    ) : DataSource {

        private val upstream: DataSource = upstreamFactory.createDataSource()
        private var active: DataSource? = null
        private var openedSpec: DataSpec? = null
        private var openedPosition: Long = 0L
        private var bytesReadFromActive: Long = 0L
        private var activeIsGoogleVideo: Boolean = false
        private var resumedPrematureEof: Boolean = false
        private val listeners = ArrayList<TransferListener>()

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
            upstream.addTransferListener(transferListener)
            val current = active
            if (current != null && current !== upstream) {
                current.addTransferListener(transferListener)
            }
        }

        override fun open(dataSpec: DataSpec): Long {
            if (active != null) {
                runCatching { close() }
            }
            val uri = dataSpec.uri
            openedSpec = dataSpec
            openedPosition = dataSpec.position.coerceAtLeast(0L)
            bytesReadFromActive = 0L
            activeIsGoogleVideo = uri.scheme in HTTP_SCHEMES && isGoogleVideoHost(uri)
            resumedPrematureEof = false

            val target = when {
                uri.scheme.equals("smb", ignoreCase = true) -> SmbDataSource()
                uri.scheme in HTTP_SCHEMES && isConfiguredWebDavHost(uri) -> httpWithCredentials()
                uri.scheme in HTTP_SCHEMES && requiresChunkedYouTube(uri) ->
                    YoutubeChunkedDataSource(upstreamFactory, listeners)
                else -> upstream
            }
            if (target !== upstream && target !is YoutubeChunkedDataSource) {
                listeners.forEach(target::addTransferListener)
            }
            active = target
            return try {
                target.open(dataSpec)
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                if (e.responseCode == 403 && target === upstream && activeIsGoogleVideo) {
                    runCatching { upstream.close() }
                    Log.w(TAG, "Direct YouTube GET returned 403; retrying in 256 KB &range chunks")
                    return openChunkedFallback(dataSpec)
                }
                if (e.responseCode == 403 || e.responseCode == 410) {
                    notifyForbidden(dataSpec)
                }
                throw e
            }
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            val current = active ?: upstream
            return try {
                val read = current.read(buffer, offset, length)
                if (read == C.RESULT_END_OF_INPUT) {
                    val spec = openedSpec
                    if (current === upstream && activeIsGoogleVideo && !resumedPrematureEof && spec != null) {
                        val currentPos = openedPosition + bytesReadFromActive
                        val expectedEnd = expectedEndPosition(spec, openedPosition)
                        if (bytesReadFromActive > 0L && expectedEnd != null && currentPos < expectedEnd) {
                            resumedPrematureEof = true
                            Log.w(
                                TAG,
                                "Direct YouTube stream ended early at $currentPos/$expectedEnd; resuming with 256 KB &range chunks",
                            )
                            val resumeLen = openChunkedAtCurrentPosition(spec, currentPos)
                            if (resumeLen == 0L) return C.RESULT_END_OF_INPUT
                            val resumedRead = active?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
                            if (resumedRead > 0) bytesReadFromActive += resumedRead
                            return resumedRead
                        }
                    }
                    return C.RESULT_END_OF_INPUT
                }
                if (read > 0) {
                    bytesReadFromActive += read
                }
                read
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                val spec = openedSpec
                if (e.responseCode == 403 && current === upstream && activeIsGoogleVideo && spec != null) {
                    val resumePos = openedPosition + bytesReadFromActive
                    Log.w(TAG, "Direct YouTube GET returned 403 mid-stream at $resumePos; switching to 256 KB &range chunks")
                    val resumeLen = openChunkedAtCurrentPosition(spec, resumePos)
                    if (resumeLen == 0L) return C.RESULT_END_OF_INPUT
                    val fallbackRead = try {
                        active?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
                    } catch (chunkErr: HttpDataSource.InvalidResponseCodeException) {
                        if (chunkErr.responseCode == 403 || chunkErr.responseCode == 410) {
                            notifyForbidden(spec)
                        }
                        throw chunkErr
                    }
                    if (fallbackRead > 0) bytesReadFromActive += fallbackRead
                    return fallbackRead
                }
                if (e.responseCode == 403 || e.responseCode == 410) {
                    notifyForbidden(spec)
                }
                throw e
            }
        }

        private fun openChunkedFallback(dataSpec: DataSpec): Long {
            val chunked = YoutubeChunkedDataSource(upstreamFactory, listeners)
            active = chunked
            return try {
                chunked.open(dataSpec)
            } catch (chunkErr: HttpDataSource.InvalidResponseCodeException) {
                if (chunkErr.responseCode == 403 || chunkErr.responseCode == 410) {
                    notifyForbidden(dataSpec)
                }
                throw chunkErr
            }
        }

        private fun openChunkedAtCurrentPosition(spec: DataSpec, currentPos: Long): Long {
            runCatching { upstream.close() }
            val remainingLength = if (spec.length != C.LENGTH_UNSET.toLong()) {
                (spec.length - bytesReadFromActive).coerceAtLeast(0L)
            } else {
                C.LENGTH_UNSET.toLong()
            }
            if (remainingLength == 0L) return 0L
            val resumeSpec = spec.buildUpon()
                .setPosition(currentPos)
                .setLength(remainingLength)
                .build()
            return openChunkedFallback(resumeSpec)
        }

        private fun expectedEndPosition(spec: DataSpec, startPos: Long): Long? {
            if (spec.length != C.LENGTH_UNSET.toLong()) {
                return startPos + spec.length.coerceAtLeast(0L)
            }
            return spec.uri.getQueryParameter("clen")?.toLongOrNull()?.takeIf { it > 0L }
        }

        private fun notifyForbidden(spec: DataSpec?) {
            val videoId = spec?.key?.takeIf { it.isNotBlank() } ?: return
            onHttpForbidden?.invoke(videoId, spec.uri.toString())
        }

        override fun getUri(): Uri? = active?.uri ?: upstream.uri

        override fun close() {
            val target = active
            active = null
            openedSpec = null
            openedPosition = 0L
            bytesReadFromActive = 0L
            activeIsGoogleVideo = false
            resumedPrematureEof = false
            if (target != null && target !== upstream && target !is YoutubeChunkedDataSource) {
                target.close()
            } else {
                target?.close() ?: upstream.close()
            }
        }

        override fun getResponseHeaders(): Map<String, List<String>> =
            active?.responseHeaders ?: upstream.responseHeaders

        private fun isConfiguredWebDavHost(uri: Uri): Boolean {
            if (!WebDavAuth.isConfigured()) return false
            val configuredHost = WebDavConfig.hostOf(WebDavAuth.url) ?: return false
            return uri.host?.equals(configuredHost, ignoreCase = true) == true
        }

        private fun httpWithCredentials(): DataSource {
            val headers = WebDavConfig.basicAuthHeader(WebDavAuth.username, WebDavAuth.password)
                ?.let { mapOf("Authorization" to it) }
                .orEmpty()
            if (WebDavAuth.allowSelfSigned) {
                // DefaultHttpDataSource exposes no socket factory, so an
                // unsigned certificate needs the OkHttp-backed source — and
                // the same trust-all client the listing already walks.
                return OkHttpDataSource.Factory(WebDavClient.http)
                    .setDefaultRequestProperties(headers)
                    .setUserAgent(context.packageName)
                    .createDataSource()
            }
            return DefaultHttpDataSource.Factory()
                .setDefaultRequestProperties(headers)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(30_000)
                .setUserAgent(context.packageName)
                .createDataSource()
        }
    }

    /**
     * YouTube's `ANDROID_VR` and SABR-throttled CDN URLs reject unchunked GETs and HTTP `Range`
     * headers > ~450 KB with 403 Forbidden, while accepting sequential 256 KB `&range=start-end`
     * query chunks with HTTP 200. This wrapper streams continuous bytes to ExoPlayer / CacheDataSource
     * by paging `upstream` across 256 KB `&range=` windows and retries transient chunk IO drops.
     */
    internal class YoutubeChunkedDataSource(
        private val upstreamFactory: DataSource.Factory,
        sharedListeners: List<TransferListener>,
    ) : DataSource {
        private val listeners = ArrayList<TransferListener>(sharedListeners)
        private var currentChunk: DataSource? = null
        private var baseDataSpec: DataSpec? = null
        private var cleanUri: Uri? = null
        private var currentPosition = 0L
        private var bytesRemaining = C.LENGTH_UNSET.toLong()
        private var chunkBytesRemaining = C.LENGTH_UNSET.toLong()
        private var chunkBytesReadInCurrentChunk = 0L
        private var hasReadAnyBytes = false
        private var transientChunkRetries = 0
        private var totalContentLength = C.LENGTH_UNSET.toLong()
        private var lastHeaders: Map<String, List<String>> = emptyMap()

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
            currentChunk?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            closeCurrentChunk()
            baseDataSpec = dataSpec
            val stripped = stripQueryParameter(dataSpec.uri, "range")
            cleanUri = stripped
            totalContentLength = stripped.getQueryParameter("clen")?.toLongOrNull()?.takeIf { it > 0L }
                ?: C.LENGTH_UNSET.toLong()
            currentPosition = dataSpec.position.coerceAtLeast(0L)
            hasReadAnyBytes = false
            transientChunkRetries = 0
            if (totalContentLength > 0L && currentPosition >= totalContentLength) {
                bytesRemaining = 0L
                return 0L
            }
            bytesRemaining = when {
                dataSpec.length != C.LENGTH_UNSET.toLong() && totalContentLength > 0L ->
                    minOf(dataSpec.length, totalContentLength - currentPosition).coerceAtLeast(0L)
                dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length.coerceAtLeast(0L)
                totalContentLength > 0L -> (totalContentLength - currentPosition).coerceAtLeast(0L)
                else -> C.LENGTH_UNSET.toLong()
            }
            if (bytesRemaining == 0L) return 0L
            openNextChunkWithRetry()
            return bytesRemaining
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
            while (true) {
                val activeChunk = currentChunk
                if (activeChunk == null || chunkBytesRemaining == 0L) {
                    closeCurrentChunk()
                    if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
                    if (!openNextChunkWithRetry()) return C.RESULT_END_OF_INPUT
                }
                val chunk = currentChunk ?: return C.RESULT_END_OF_INPUT
                val maxRead = length.toLong()
                    .let { if (bytesRemaining != C.LENGTH_UNSET.toLong()) minOf(it, bytesRemaining) else it }
                    .let { if (chunkBytesRemaining != C.LENGTH_UNSET.toLong()) minOf(it, chunkBytesRemaining) else it }
                    .toInt()
                if (maxRead <= 0) {
                    closeCurrentChunk()
                    if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
                    continue
                }
                val read = try {
                    chunk.read(buffer, offset, maxRead)
                } catch (e: IOException) {
                    closeCurrentChunk()
                    if (!isTerminalHttpError(e) && transientChunkRetries < MAX_CHUNK_RETRIES) {
                        transientChunkRetries++
                        sleepBeforeChunkRetry(transientChunkRetries)
                        continue
                    }
                    throw e
                }
                if (read == C.RESULT_END_OF_INPUT) {
                    val readInThisChunk = chunkBytesReadInCurrentChunk
                    closeCurrentChunk()
                    if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
                    if (totalContentLength > 0L && currentPosition >= totalContentLength) {
                        bytesRemaining = 0L
                        return C.RESULT_END_OF_INPUT
                    }
                    // When `clen` is unknown, an empty chunk means true EOF, whereas a partial
                    // chunk simply advances to openNextChunk() at `currentPosition` to distinguish
                    // real EOF from a truncated HTTP response.
                    if (totalContentLength <= 0L && readInThisChunk == 0L) {
                        bytesRemaining = 0L
                        return C.RESULT_END_OF_INPUT
                    }
                    continue
                }
                if (read > 0) {
                    hasReadAnyBytes = true
                    chunkBytesReadInCurrentChunk += read
                    transientChunkRetries = 0
                    currentPosition += read
                    if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
                        bytesRemaining = (bytesRemaining - read).coerceAtLeast(0L)
                    }
                    if (chunkBytesRemaining != C.LENGTH_UNSET.toLong()) {
                        chunkBytesRemaining = (chunkBytesRemaining - read).coerceAtLeast(0L)
                    }
                    return read
                }
            }
        }

        private fun openNextChunkWithRetry(): Boolean {
            while (true) {
                try {
                    val opened = openNextChunk()
                    transientChunkRetries = 0
                    return opened
                } catch (e: IOException) {
                    closeCurrentChunk()
                    if (e is HttpDataSource.InvalidResponseCodeException &&
                        e.responseCode == 416 &&
                        totalContentLength <= 0L &&
                        hasReadAnyBytes
                    ) {
                        bytesRemaining = 0L
                        return false
                    }
                    if (!isTerminalHttpError(e) && transientChunkRetries < MAX_CHUNK_RETRIES) {
                        transientChunkRetries++
                        sleepBeforeChunkRetry(transientChunkRetries)
                        continue
                    }
                    throw e
                }
            }
        }

        private fun openNextChunk(): Boolean {
            closeCurrentChunk()
            if (bytesRemaining == 0L) return false
            if (totalContentLength > 0L && currentPosition >= totalContentLength) {
                bytesRemaining = 0L
                return false
            }
            val spec = baseDataSpec ?: return false
            val base = cleanUri ?: return false
            val maxByRemaining = when {
                bytesRemaining != C.LENGTH_UNSET.toLong() -> bytesRemaining
                totalContentLength > 0L -> (totalContentLength - currentPosition).coerceAtLeast(0L)
                else -> CHUNK_SIZE
            }
            val fetchLen = minOf(CHUNK_SIZE, maxByRemaining)
            if (fetchLen <= 0L) {
                bytesRemaining = 0L
                return false
            }
            val endInclusive = currentPosition + fetchLen - 1L
            val chunkUri = base.buildUpon()
                .appendQueryParameter("range", "$currentPosition-$endInclusive")
                .build()
            val chunkSpec = spec.buildUpon()
                .setUri(chunkUri)
                .setPosition(0L)
                .setLength(C.LENGTH_UNSET.toLong())
                .build()
            val chunkSource = upstreamFactory.createDataSource()
            listeners.forEach(chunkSource::addTransferListener)
            currentChunk = chunkSource
            chunkBytesReadInCurrentChunk = 0L
            val openedLen = try {
                chunkSource.open(chunkSpec)
            } catch (t: Throwable) {
                closeCurrentChunk()
                throw t
            }
            lastHeaders = chunkSource.responseHeaders
            chunkBytesRemaining = openedLen
            return openedLen != 0L
        }

        private fun isTerminalHttpError(error: IOException): Boolean {
            if (error !is HttpDataSource.InvalidResponseCodeException) return false
            return error.responseCode in 400..499 && error.responseCode != 408 && error.responseCode != 429
        }

        private fun sleepBeforeChunkRetry(attempt: Int) {
            try {
                Thread.sleep((CHUNK_RETRY_DELAY_MS * attempt).coerceAtMost(600L))
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Interrupted while retrying stream chunk", interrupted)
            }
        }

        private fun closeCurrentChunk() {
            val chunk = currentChunk ?: return
            currentChunk = null
            chunkBytesRemaining = C.LENGTH_UNSET.toLong()
            chunkBytesReadInCurrentChunk = 0L
            runCatching { chunk.close() }
        }

        override fun getUri(): Uri? = baseDataSpec?.uri ?: currentChunk?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            currentChunk?.responseHeaders ?: lastHeaders

        override fun close() {
            baseDataSpec = null
            cleanUri = null
            transientChunkRetries = 0
            hasReadAnyBytes = false
            closeCurrentChunk()
        }
    }

    private companion object {
        private const val TAG = "RemoteDataSourceFactory"
        private const val CHUNK_SIZE = 256L * 1024L
        private const val MAX_CHUNK_RETRIES = 2
        private const val CHUNK_RETRY_DELAY_MS = 150L
        val HTTP_SCHEMES = setOf("http", "https")

        fun isGoogleVideoHost(uri: Uri): Boolean =
            uri.host?.contains("googlevideo.com", ignoreCase = true) == true

        fun requiresChunkedYouTube(uri: Uri): Boolean {
            if (!isGoogleVideoHost(uri)) return false
            val client = uri.getQueryParameter("c")
            return client.equals("ANDROID_VR", ignoreCase = true) ||
                client.equals("ANDROID_TESTSUITE", ignoreCase = true)
        }

        fun stripQueryParameter(uri: Uri, name: String): Uri {
            if (uri.getQueryParameter(name) == null) return uri
            val builder = uri.buildUpon().clearQuery()
            for (param in uri.queryParameterNames) {
                if (param == name) continue
                for (value in uri.getQueryParameters(param)) {
                    builder.appendQueryParameter(param, value)
                }
            }
            return builder.build()
        }
    }
}
