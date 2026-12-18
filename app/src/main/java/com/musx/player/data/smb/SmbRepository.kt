package com.musx.player.data.smb

import com.musx.player.data.model.RemoteEntry
import com.musx.player.data.model.RemoteFolderListing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * The SMB library as playable rows, one folder at a time.
 *
 * Ported from BitChord's `SmbRepository.kt`. Stateless apart from [SmbAuth]:
 * every call re-lists the folder it was asked for. A track's album is its
 * parent folder, which turns a `Music/Artist/Album` share layout back into
 * releases without any tags — and a cover is a picture filed in the same
 * folder.
 */
object SmbRepository {

    fun isConfigured(): Boolean = SmbAuth.isConfigured()

    suspend fun testConnection(
        host: String,
        share: String,
        basePath: String,
        username: String,
        password: String,
    ): Result<Unit> = SmbClient.testConnection(host, share, basePath, username, password)

    /**
     * One folder, as a browse screen draws it.
     *
     * [dir] is share-relative (empty for the configured base folder). It walks
     * a single level, so a folder of a thousand albums opens without reading
     * any of them.
     */
    suspend fun browse(dir: String): RemoteFolderListing = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext RemoteFolderListing(emptyList(), emptyList())
        val host = SmbAuth.host
        val share = SmbAuth.share
        val entries = SmbClient.listDirectory(dir).getOrThrow()
        val folders = entries.filter { it.isDirectory }
            .map { RemoteEntry(name = it.path, path = childPath(dir, it.path)) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
        val files = entries.filter { !it.isDirectory }
        // A cover is chosen per folder, so stepping into an album shows that
        // album's art rather than the first picture anywhere in the share.
        val cover = files.firstOrNull { SmbConfig.isImageFile(it.path) && coverName(it.path) in PREFERRED_COVERS }
            ?: files.firstOrNull { SmbConfig.isImageFile(it.path) }
        val album = dir.trim('/').substringAfterLast('/').ifBlank { share }
        val songs = files.filter { SmbConfig.isAudioFile(it.path) }
            .sortedBy { it.path.lowercase(Locale.ROOT) }
            .map { entry ->
                SmbConfig.songFor(
                    host = host,
                    share = share,
                    path = childPath(dir, entry.path),
                    albumName = album,
                    artworkUrl = cover?.let { SmbConfig.streamUri(host, share, childPath(dir, it.path)) },
                )
            }
        RemoteFolderListing(folders, songs)
    }

    private fun childPath(dir: String, name: String): String =
        if (dir.isBlank()) name else "${dir.trimEnd('/')}/$name"

    private fun coverName(path: String): String =
        path.substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)

    private val PREFERRED_COVERS = setOf("cover", "folder", "front", "album", "artwork")
}
