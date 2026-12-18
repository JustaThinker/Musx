package com.musx.player.data.model

import android.net.Uri

/**
 * The links a track can be shared as.
 *
 * The share sheet used to always emit a YouTube Music URL, which is wrong for a
 * track that came from local storage — that file has no YouTube page at all. A
 * link is now built from what the track actually is.
 */
object ShareLinks {

    /** Private scheme. Only Musx declares it, so the system never offers a browser. */
    const val SCHEME = "musx"

    private const val HOST = "track"

    /**
     * The in-app form of the link.
     *
     * Because `musx://` is not a web scheme, no other installed app can claim
     * it: the intent filter is registered by Musx alone and Android hands the
     * link straight back here. That is what makes it "open only in this app"
     * without needing a hosted `assetlinks.json` for an https origin.
     */
    fun appLink(song: Song): String {
        val builder = Uri.Builder()
            .scheme(SCHEME)
            .authority(HOST)
            .appendPath(song.videoId.ifBlank { song.id })
        song.playbackSource?.takeIf { it.isNotBlank() }?.let { source ->
            builder.appendQueryParameter("src", source)
        }
        return builder.build().toString()
    }

    /**
     * The real external page for the track, or null when it only exists on this
     * device. A local file has nothing to link to, so the share text falls back
     * to the in-app link plus the track's own metadata.
     */
    fun externalUrl(song: Song): String? {
        if (song.localUri != null) return null
        val videoId = song.videoId.takeIf { it.isNotBlank() } ?: return null
        return "https://music.youtube.com/watch?v=$videoId"
    }

    fun isAppLink(uri: Uri?): Boolean =
        uri != null &&
            uri.scheme.equals(SCHEME, ignoreCase = true) &&
            uri.host.equals(HOST, ignoreCase = true)

    /** The video id carried by `musx://track/<videoId>`. */
    fun videoIdFrom(uri: Uri?): String? {
        if (!isAppLink(uri)) return null
        return uri?.lastPathSegment?.takeIf { it.isNotBlank() }
    }

    /**
     * The full body of the share sheet for [song]: the real source link when
     * there is one, always followed by the in-app link.
     */
    fun shareText(song: Song): String {
        val external = externalUrl(song)
        return if (external != null) {
            "${song.title} — ${song.artist}\n$external\n${appLink(song)}"
        } else {
            "${song.title} — ${song.artist}\n${appLink(song)}"
        }
    }

    /** External YouTube Music link for an album, playlist, or artist browse id. */
    fun browseUrl(browseId: String): String {
        val clean = browseId.trim()
        return when {
            clean.startsWith("UC") -> "https://music.youtube.com/channel/$clean"
            clean.startsWith("VL") -> "https://music.youtube.com/playlist?list=${clean.removePrefix("VL")}"
            clean.startsWith("PL") -> "https://music.youtube.com/playlist?list=$clean"
            else -> "https://music.youtube.com/browse/$clean"
        }
    }

    /** Share body for an Album, Playlist, or Artist page. */
    fun shareCollectionText(
        title: String,
        subtitle: String?,
        browseId: String,
    ): String {
        val label = if (!subtitle.isNullOrBlank()) "$title — $subtitle" else title
        return "$label\n${browseUrl(browseId)}"
    }
}
