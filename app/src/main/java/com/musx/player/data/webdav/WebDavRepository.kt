package com.musx.player.data.webdav

import com.musx.player.data.model.Song
import com.musx.player.data.model.RemoteEntry
import com.musx.player.data.model.RemoteFolderListing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLDecoder
import java.util.Locale

/**
 * WebDAV library as [Song] rows, shaped like the on-device library so the same
 * Songs / Artists / Albums view can draw it.
 *
 * Ported from BitChord's `WebDavRepository.kt`. Stateless apart from
 * [WebDavAuth]: every load re-lists the server. The album of a track is its
 * parent folder, which groups a "Music/Artist/Album" remote layout back into
 * releases without any tags.
 */
object WebDavRepository {

    fun isConfigured(): Boolean = WebDavAuth.isConfigured()

    suspend fun testConnection(
        url: String,
        username: String,
        password: String,
    ): Result<Unit> = WebDavClient.testConnection(url, username, password)

    /**
     * One folder of the server, as a browse screen draws it. [dirUrl] is an
     * absolute URL; the root is [WebDavAuth.url]. A single PROPFIND, so opening
     * a deep album does not re-walk everything above it.
     */
    suspend fun browse(dirUrl: String): RemoteFolderListing = withContext(Dispatchers.IO) {
        if (!WebDavAuth.isConfigured()) return@withContext RemoteFolderListing(emptyList(), emptyList())
        // getOrThrow, not orEmpty: a refused or unreachable server has to reach
        // the screen as a failure, not as an empty folder.
        val entries = WebDavClient
            .listDirectory(dirUrl, WebDavAuth.username, WebDavAuth.password)
            .getOrThrow()
        val folders = entries.filter { it.isCollection }
            .map { RemoteEntry(name = it.displayName.ifBlank { nameOfUrl(it.url) }, path = it.url) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
        val files = entries.filter { !it.isCollection }
        val images = files.filter { WebDavClient.isImageFile(it.displayName.ifBlank { it.url }) }
        // One cover for the folder, chosen by the shared rule, so an album
        // folder shows its own front.jpg instead of whatever PROPFIND returned
        // first.
        val cover = artworkFor(dirUrl, images)
        val songs = files
            .filter { WebDavConfig.isAudioFile(it.displayName.ifBlank { it.url }) }
            .sortedBy { it.displayName.lowercase(Locale.ROOT) }
            .map { entry -> entry.toSong(artworkUrl = cover) }
        RemoteFolderListing(folders, songs)
    }

    private fun nameOfUrl(url: String): String {
        val raw = url.trimEnd('/').substringAfterLast('/')
        return runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }

    /**
     * A row for a listing entry.
     *
     * The server's own display name is preferred over the URL-decoded guess
     * when it carries one: it survives whatever encoding the href had.
     */
    fun WebDavClient.Entry.toSong(artworkUrl: String? = null): Song {
        val album = parentFolderName(url)
        val base = displayName.substringBeforeLast('.').ifBlank {
            displayName.ifBlank { url.substringAfterLast('/') }
        }
        val split = if (" - " in base) {
            base.split(" - ", limit = 2).let { it[0].trim() to it[1].trim() }
        } else {
            "" to base.trim()
        }
        val id = WebDavConfig.idFor(url)
        return Song(
            id = id,
            title = split.second.ifBlank { base },
            artist = split.first,
            album = album.orEmpty(),
            artworkUrl = artworkUrl,
            videoId = id,
            streamUrl = url,
            isOnline = false,
        )
    }

    /**
     * The cover for a track: a picture filed beside it. Embedded pictures inside
     * the audio itself are not read — that would be a ranged fetch per track at
     * list time.
     */
    fun artworkFor(fileUrl: String, siblings: List<WebDavClient.Entry>): String? {
        if (siblings.isEmpty()) return null
        // Conventional names first, then anything: a folder of album art
        // usually contains one picture, but "back.jpg" should never beat
        // "cover.jpg" when both are there.
        val preferred = listOf("cover", "folder", "front", "album", "artwork")
        siblings.forEach { entry ->
            val name = entry.displayName.substringBeforeLast('.').lowercase(Locale.ROOT)
            if (name in preferred) return entry.url
        }
        return siblings.first().url
    }

    internal fun parentFolderName(fileUrl: String): String? = runCatching {
        val path = URI(fileUrl).path.orEmpty().trimEnd('/')
        val parent = path.substringBeforeLast('/', "").substringAfterLast('/').trim()
        URLDecoder.decode(parent, "UTF-8").takeIf { it.isNotBlank() }
    }.getOrNull()
}
