package com.musx.player.data.canvas

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject

/**
 * Queries the ArchiveTune / Koiiverse motion-artwork endpoint (`https://artwork-archivetune.koiiverse.cloud/`).
 * Ported from SonicSpace's `ArtistVideoCanvasProvider` onto Musx's [canvasGet] client.
 */
object ArtistVideoCanvas {
    private const val BASE_URL = "https://artwork-archivetune.koiiverse.cloud/"

    fun search(title: String, artist: String, album: String? = null): CanvasArtwork? {
        if (title.isBlank() || artist.isBlank()) return null
        val url = BASE_URL.toHttpUrl().newBuilder()
            .addQueryParameter("s", title)
            .addQueryParameter("a", artist)
            .apply {
                if (!album.isNullOrBlank()) addQueryParameter("al", album)
            }
            .build()
            .toString()

        val body = canvasGet(url) ?: return null
        return runCatching {
            val json = JSONObject(body)
            val videoUrl = json.optString("animated").trim()
                .ifEmpty { json.optString("videoUrl").trim() }
            if (videoUrl.isEmpty()) return@runCatching null

            val fallback = json.optString("videoUrl").trim()
                .takeIf { it.isNotEmpty() && it != videoUrl }

            CanvasArtwork(
                url = videoUrl,
                fallbackUrl = fallback,
                title = json.optString("name").trim().ifEmpty { null },
                artist = json.optString("artist").trim().ifEmpty { null },
                source = CanvasSource.OTHER,
            )
        }.getOrNull()
    }
}
