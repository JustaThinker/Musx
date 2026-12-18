package com.musx.player.data.webdav

import android.net.Uri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okio.FileSystem
import okio.buffer
import okio.source
import java.io.IOException

/**
 * Covers from the configured WebDAV server.
 *
 * Coil's own network fetcher neither sends this server's Basic credentials nor
 * trusts its certificate when it is self-signed — so artwork would fail while
 * the tracks played fine. This fetcher takes over requests for exactly that
 * host and reads them with [WebDavClient.http]: the same client (and the same
 * credentials, and the same trust decision) the listing uses. Every other URL
 * falls through to Coil's defaults untouched.
 */
class WebDavCoverFetcher private constructor(private val url: String) : Fetcher {

    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url)
        WebDavConfig.basicAuthHeader(WebDavAuth.username, WebDavAuth.password)
            ?.let { builder.header("Authorization", it) }
        WebDavClient.http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Cover fetch failed with ${response.code}")
            val body = response.body ?: throw IOException("Empty cover")
            val bytes = body.bytes()
            SourceFetchResult(
                source = ImageSource(bytes.inputStream().source().buffer(), FileSystem.SYSTEM),
                mimeType = body.contentType()?.toString(),
                dataSource = DataSource.NETWORK,
            )
        }
    }

    class Factory : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            val configured = WebDavConfig.hostOf(WebDavAuth.url) ?: return null
            val host = runCatching { Uri.parse(data).host }.getOrNull() ?: return null
            return if (host.equals(configured, ignoreCase = true)) WebDavCoverFetcher(data) else null
        }
    }

    /** The same claim, for a request whose data is already a parsed Uri. */
    class UriFactory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val configured = WebDavConfig.hostOf(WebDavAuth.url) ?: return null
            return if (data.host?.equals(configured, ignoreCase = true) == true) {
                WebDavCoverFetcher(data.toString())
            } else {
                null
            }
        }
    }
}
