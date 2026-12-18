package com.musx.player.data.smb

import com.musx.player.data.model.Song
import java.util.Locale

/**
 * SMB file-share music library configuration and mapping.
 *
 * Ported from BitChord's `SmbConfig.kt`. Tracks are addressed as
 * `smb://host/share/path/to/file`. Credentials never ride in the URI (it is
 * logged, cached and keyed on); readers authenticate from [SmbAuth] at open
 * time instead.
 */
object SmbConfig {

    const val SCHEME = "smb"
    const val DEFAULT_PORT = 445

    val audioExtensions = setOf(
        "mp3", "m4a", "flac", "ogg", "opus", "aac", "wav", "wma", "aif", "aiff", "webm",
    )

    val imageExtensions = setOf("jpg", "jpeg", "png", "webp")

    fun normalizeHost(raw: String): String = splitHostPort(raw).first

    /**
     * `host`, `host:port` or `smb://host:port/…` — the port defaults to 445.
     * Bracketed IPv6 (`[::1]:445`) keeps its colons.
     */
    fun splitHostPort(raw: String): Pair<String, Int> {
        val authority = raw.trim().removePrefix("smb://").removePrefix("\\\\")
            .substringBefore('/').substringBefore('\\')
        if (authority.startsWith("[")) {
            val host = authority.substringAfter('[').substringBefore(']').lowercase(Locale.ROOT)
            val port = authority.substringAfter("]:", "").toIntOrNull()
            return host to validPort(port)
        }
        val port = authority.substringAfterLast(':', "").takeIf { ':' in authority }?.toIntOrNull()
        val host = authority.substringBeforeLast(':').lowercase(Locale.ROOT).trim()
        return host to validPort(port)
    }

    private fun validPort(port: Int?): Int =
        if (port != null && port in 1..65535) port else DEFAULT_PORT

    fun isConfigured(host: String, share: String): Boolean =
        normalizeHost(host).isNotBlank() && share.trim().isNotBlank()

    fun isAudioFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in audioExtensions
    }

    fun isImageFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in imageExtensions
    }

    /**
     * Stable track id. Prefixed so it never collides with a YouTube id, a
     * MediaStore URI or a WebDAV id.
     */
    fun idFor(host: String, share: String, path: String): String =
        "smb:${normalizeHost(host)}/${share.trim().trim('/')}/${path.trim('/')}".trimEnd('/')

    fun isSmbId(videoId: String): Boolean = videoId.startsWith("smb:")

    fun isSmbUrl(url: String): Boolean = url.startsWith("smb://")

    /**
     * `smb://host/share/a%20b.mp3` for a share-relative path.
     *
     * Encoded one segment at a time rather than concatenated: a folder called
     * `Søund #1 100%` otherwise loses everything from the `#` on, `?` turns the
     * rest into a query, and a literal `%` gets decoded twice — all of which
     * arrive at the share as a file that does not exist. Encoding stays in the
     * JVM's own encoder so this object keeps working off the framework stub.
     */
    fun streamUri(host: String, share: String, path: String): String {
        val encodedShare = encodeSegment(share.trim().trim('/'))
        val encodedPath = path.trim().trim('/')
            .split('/')
            .filter { it.isNotEmpty() }
            .joinToString("/") { encodeSegment(it) }
        return "smb://${normalizeHost(host)}/$encodedShare/$encodedPath".trimEnd('/')
    }

    data class SmbLocation(val host: String, val share: String, val relativePath: String)

    /**
     * [streamUri] back to its parts — the exact inverse of the encoder above,
     * so a name survives one round trip unchanged. Entries saved before
     * encoding existed still resolve: a literal `#` is carried in the string
     * Media3 hands back and decodes like any other character.
     */
    fun parseLocation(streamUrl: String): SmbLocation? {
        val schemeEnd = streamUrl.indexOf("://")
        if (schemeEnd <= 0) return null
        if (!streamUrl.substring(0, schemeEnd).equals(SCHEME, ignoreCase = true)) return null
        val rest = streamUrl.substring(schemeEnd + 3)
        val host = normalizeHost(rest.substringBefore('/').substringBefore('\\'))
        if (host.isBlank()) return null
        val segments = rest.substringAfter('/', "")
            .split('/')
            .filter { it.isNotBlank() }
        if (segments.size < 2) return null
        return SmbLocation(
            host = host,
            share = decodeSegment(segments.first()),
            relativePath = segments.drop(1).joinToString("/") { decodeSegment(it) },
        )
    }

    /**
     * `smb://host/share/a/b.mp3` back to the share-relative path `a/b.mp3`.
     * The share segment must name [share]: a URL baked under a previous share
     * fails loudly rather than opening a same-named stranger.
     */
    fun relativePath(streamUrl: String, share: String): String? {
        val location = parseLocation(streamUrl) ?: return null
        if (!location.share.equals(share.trim().trim('/'), ignoreCase = true)) return null
        return location.relativePath.takeIf { it.isNotBlank() }
    }

    private fun encodeSegment(segment: String): String =
        java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    /**
     * Decodes only when something was escaped: a name saved before [streamUri]
     * existed can hold a literal `+`, which URLDecoder would otherwise turn
     * into a space.
     */
    private fun decodeSegment(segment: String): String =
        if ('%' in segment) {
            runCatching { java.net.URLDecoder.decode(segment, "UTF-8") }.getOrDefault(segment)
        } else {
            segment
        }

    /**
     * One share entry as a playable [Song].
     *
     * Musx's [Song] keeps its own field set, so this is the one place the
     * remote shape is mapped onto it: the file name becomes the title (there
     * are no tags to read), the parent folder becomes the album, and the
     * stream URL is the `smb://` address [SmbClient.openFile] understands.
     */
    fun songFor(
        host: String,
        share: String,
        path: String,
        albumName: String? = null,
        artist: String = "",
        artworkUrl: String? = null,
    ): Song {
        val fileName = path.substringAfterLast('/').substringAfterLast('\\')
        val streamUrl = streamUri(host, share, path)
        val id = idFor(host, share, path)
        return Song(
            id = id,
            title = fileName.substringBeforeLast('.').ifBlank { fileName },
            artist = artist,
            album = albumName.orEmpty(),
            artworkUrl = artworkUrl,
            videoId = id,
            streamUrl = streamUrl,
            isOnline = false,
        )
    }
}

/**
 * Live connection parameters for [SmbConnection] and company.
 *
 * Held outside SharedPreferences so the network layer never touches storage:
 * the settings screen publishes here on every edit, which also drops the
 * pooled connection — a server or credential change must never keep reading on
 * the old session.
 */
object SmbAuth {
    @Volatile var host: String = ""
    @Volatile var port: Int = SmbConfig.DEFAULT_PORT
    @Volatile var share: String = ""
    @Volatile var basePath: String = ""
    @Volatile var username: String = ""
    @Volatile var password: String = ""

    fun update(host: String, share: String, basePath: String, username: String, password: String) {
        val (parsedHost, parsedPort) = SmbConfig.splitHostPort(host)
        this.host = parsedHost
        this.port = parsedPort
        this.share = share.trim().trim('/')
        this.basePath = basePath.trim().trim('/').replace('\\', '/')
        this.username = username.trim()
        this.password = password
        SmbConnection.invalidate()
    }

    fun isConfigured(): Boolean = SmbConfig.isConfigured(host, share)
}
