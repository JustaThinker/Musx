package com.musx.player.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.hierynomus.smbj.share.File
import com.musx.player.data.smb.SmbAuth
import com.musx.player.data.smb.SmbClient
import com.musx.player.data.smb.SmbConfig
import java.io.IOException

/**
 * Plays a track straight off an SMB share.
 *
 * Media3 knows nothing about `smb://`, so the share is opened through smbj and
 * read at an offset: every seek the player performs is a read at a new file
 * position rather than a re-download, which is what makes scrubbing inside a
 * share-hosted FLAC behave like scrubbing a local file.
 *
 * One handle per open, matching BitChord's rule — sharing a cursor between two
 * readers would make a seek in one move the other.
 */
@UnstableApi
class SmbDataSource : BaseDataSource(/* alwaysStartsFromZero = */ false) {

    private var file: File? = null
    private var uri: Uri? = null
    private var position: Long = 0L
    private var remaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val location = SmbConfig.parseLocation(dataSpec.uri.toString())
            ?: throw IOException("Not an SMB file: ${dataSpec.uri}")
        // A queue entry can outlive a change of server; reading the same path
        // off a different host would be a silent wrong file, not an error.
        if (SmbAuth.host.isNotBlank() && !location.host.equals(SmbAuth.host, ignoreCase = true)) {
            throw IOException("${location.host} is not the configured server")
        }
        if (SmbAuth.share.isNotBlank() && !location.share.equals(SmbAuth.share, ignoreCase = true)) {
            throw IOException("${location.share} is not the configured share")
        }
        val path = location.relativePath
        uri = dataSpec.uri

        val openedFile = try {
            SmbClient.openFile(path)
        } catch (e: Exception) {
            throw IOException("Could not open $path on ${SmbAuth.host}", e)
        }
        file = openedFile

        val length = runCatching { openedFile.length }.getOrNull() ?: -1L
        if (length >= 0 && dataSpec.position > length) {
            runCatching { openedFile.close() }
            file = null
            throw IOException("Position ${dataSpec.position} is past the end of $path")
        }
        position = dataSpec.position
        remaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            length >= 0 -> length - dataSpec.position
            else -> C.LENGTH_UNSET.toLong()
        }

        opened = true
        transferStarted(dataSpec)
        return remaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        val handle = file ?: return C.RESULT_END_OF_INPUT
        val toRead = if (remaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            minOf(length.toLong(), remaining).toInt()
        }
        val read = try {
            handle.read(buffer, position, offset, toRead)
        } catch (e: Exception) {
            throw IOException("SMB read failed", e)
        }
        if (read <= 0) return C.RESULT_END_OF_INPUT
        position += read
        if (remaining != C.LENGTH_UNSET.toLong()) remaining -= read
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        val handle = file
        val wasOpen = opened
        file = null
        uri = null
        opened = false
        try {
            handle?.close()
        } catch (_: Exception) {
            // Closing a share that has already gone away is not a playback
            // error; the source is being thrown out either way.
        }
        if (wasOpen) transferEnded()
    }

    /** One reader per data source; the player creates as many as it needs. */
    class Factory : DataSource.Factory {
        override fun createDataSource(): DataSource = SmbDataSource()
    }
}
