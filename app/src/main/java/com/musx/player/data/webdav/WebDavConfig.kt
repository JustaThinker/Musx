package com.musx.player.data.webdav

import com.musx.player.data.model.Song
import java.util.Locale

/**
 * WebDAV music library configuration and mapping.
 *
 * Ported from BitChord's `WebDavConfig.kt`. A WebDAV server is treated as a
 * remote folder of audio files: tracks are listed with PROPFIND, streamed over
 * plain HTTPS with Basic auth, and shown in the same Songs / Artists / Albums
 * view as on-device files.
 */
object WebDavConfig {

    val audioExtensions = setOf(
        "mp3", "m4a", "flac", "ogg", "opus", "aac", "wav", "wma", "aif", "aiff", "webm",
    )

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun isConfigured(url: String): Boolean {
        val normalized = normalizeUrl(url)
        if (!normalized.startsWith("http://", ignoreCase = true) &&
            !normalized.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        // "not a url" normalizes to "https://not a url" — only a parseable
        // host counts as configured.
        return hostOf(normalized) != null
    }

    fun basicAuthHeader(username: String, password: String): String? {
        if (username.isBlank() && password.isBlank()) return null
        val credentials = "$username:$password"
        val encoded = java.util.Base64.getEncoder()
            .encodeToString(credentials.toByteArray(Charsets.UTF_8))
        return "Basic $encoded"
    }

    fun hostOf(url: String): String? = runCatching {
        java.net.URI(normalizeUrl(url)).host?.lowercase(Locale.ROOT)
    }.getOrNull()?.takeIf { it.isNotBlank() }

    fun isAudioFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in audioExtensions
    }

    /**
     * Stable track id for a remote file. Prefixed so it never collides with a
     * YouTube id, a MediaStore content URI or an SMB id.
     */
    fun idFor(fileUrl: String): String = "webdav:$fileUrl"

    fun isWebDavId(videoId: String): Boolean = videoId.startsWith("webdav:")

    fun fileUrlOf(videoId: String): String? =
        videoId.removePrefix("webdav:").takeIf { isWebDavId(videoId) && it.startsWith("http") }

    /**
     * A row for a remote file. Title and artist come from the filename —
     * "Artist - Title.ext" splits, anything else is a title by an unknown
     * artist — and the parent folder names the album when there is one.
     */
    fun songFor(fileUrl: String, albumName: String? = null, artworkUrl: String? = null): Song {
        val decoded = runCatching {
            java.net.URLDecoder.decode(fileUrl.substringAfterLast('/'), "UTF-8")
        }.getOrDefault(fileUrl.substringAfterLast('/'))
        val base = decoded.substringBeforeLast('.').ifBlank { decoded }
        val split = if (" - " in base) {
            base.split(" - ", limit = 2).let { it[0].trim() to it[1].trim() }
        } else {
            "" to base.trim()
        }
        val id = idFor(fileUrl)
        return Song(
            id = id,
            title = split.second.ifBlank { base },
            artist = split.first,
            album = albumName.orEmpty(),
            artworkUrl = artworkUrl,
            videoId = id,
            streamUrl = fileUrl,
            isOnline = false,
        )
    }
}

/**
 * The saved server's parameters, read by the client and the repository.
 *
 * Held here rather than in [com.musx.player.data.repository.PreferencesRepository]
 * so the network layer never touches storage: the settings screen publishes on
 * init and on every edit.
 */
object WebDavAuth {
    @Volatile var url: String = ""
    @Volatile var username: String = ""
    @Volatile var password: String = ""
    /** Accept an unsigned certificate from a server the user runs themselves. */
    @Volatile var allowSelfSigned: Boolean = false

    fun update(url: String, username: String, password: String, allowSelfSigned: Boolean = false) {
        this.url = WebDavConfig.normalizeUrl(url)
        this.username = username.trim()
        this.password = password
        this.allowSelfSigned = allowSelfSigned
    }

    fun isConfigured(): Boolean = WebDavConfig.isConfigured(url)
}
