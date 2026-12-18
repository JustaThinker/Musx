package com.musx.player.data.smb

import android.net.Uri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.FileSystem
import okio.buffer
import okio.source

/**
 * Covers off the share for Coil. Reads the whole picture — covers are
 * kilobytes, and listings already cap what can be one — then hands Coil bytes
 * it decodes and caches exactly like any network image.
 *
 * Registered in [com.musx.player.App.newImageLoader] alongside the defaults:
 * anything that isn't `smb://` falls straight through to them.
 */
class SmbCoverFetcher private constructor(private val url: String) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bytes = SmbClient.readFully(url)
        val mime = when (url.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> null
        }
        return SourceFetchResult(
            source = ImageSource(bytes.inputStream().source().buffer(), FileSystem.SYSTEM),
            mimeType = mime,
            dataSource = DataSource.NETWORK,
        )
    }

    class Factory : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (SmbConfig.isSmbUrl(data)) SmbCoverFetcher(data) else null
    }

    /**
     * Coil may hand the request over as a parsed Uri rather than the string it
     * came from; both entry points have to claim the same addresses or covers
     * would load or vanish depending on how the request was built.
     */
    class UriFactory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (SmbConfig.isSmbUrl(data.toString())) SmbCoverFetcher(data.toString()) else null
    }
}
