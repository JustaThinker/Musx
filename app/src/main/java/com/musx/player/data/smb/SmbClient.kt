package com.musx.player.data.smb

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.EnumSet

/**
 * Directory access over [SmbConnection]: one listing per folder for the browse
 * screen, plus the open/read primitives playback and covers use.
 *
 * Ported from BitChord's `SmbClient.kt`. Server paths are backslash-joined —
 * the wire's own separator. Anything with a forward slash in it is a
 * client-side display path and never goes out.
 */
object SmbClient {

    data class Entry(
        /** Display path with forward slashes, relative to the share. */
        val path: String,
        val isDirectory: Boolean,
        val size: Long,
    )

    suspend fun testConnection(
        host: String,
        share: String,
        basePath: String,
        username: String,
        password: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(SmbConfig.isConfigured(host, share)) { "Enter a server and a share" }
            SmbAuth.update(host, share, basePath, username, password)
            SmbConnection.withShare { diskShare ->
                diskShare.list(smbPath(SmbAuth.basePath))
            }
        }.map { }
    }

    /**
     * One directory only, for a browse screen: never recursive, so stepping
     * into a folder is the caller's next call and opening a share with a
     * hundred thousand files costs one round trip, not all of them.
     */
    fun listDirectory(path: String): Result<List<Entry>> = runCatching {
        SmbConnection.withShare { diskShare -> listDir(diskShare, path) }
    }

    /**
     * Opens [path] (display form) for reading. The handle is the caller's to
     * close — one per player open, so seeks never share a cursor.
     */
    fun openFile(path: String): com.hierynomus.smbj.share.File =
        SmbConnection.withShare { diskShare ->
            diskShare.openFile(
                smbPath(path),
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )
        }

    /**
     * Reads a whole small file — a cover, never audio. Capped so a mislabeled
     * video file can't balloon the heap on a list scroll.
     */
    fun readFully(streamUrl: String, maxBytes: Long = 16 * 1024 * 1024): ByteArray {
        val path = SmbConfig.relativePath(streamUrl, SmbAuth.share)
            ?: throw SmbConnection.SmbException("Not an SMB file: $streamUrl")
        val file = openFile(path)
        try {
            val length = runCatching { file.length }.getOrNull() ?: -1
            val out = java.io.ByteArrayOutputStream(
                length.takeIf { it > 0 }?.coerceAtMost(maxBytes)?.toInt() ?: 8192,
            )
            val chunk = ByteArray(64 * 1024)
            var offset = 0L
            // Bounded by the known length: some servers answer a read past EOF
            // with bytes no parser accepts instead of an empty one, so the end
            // of the file is taken from the entry, never probed for.
            while (length < 0 || offset < length) {
                val read = file.read(chunk, offset, 0, chunk.size)
                if (read <= 0) break
                offset += read
                if (offset > maxBytes) throw SmbConnection.SmbException("File too large for a cover")
                out.write(chunk, 0, read)
            }
            return out.toByteArray()
        } finally {
            runCatching { file.close() }
        }
    }

    /** Display path back to the wire form. */
    fun smbPath(displayPath: String): String =
        displayPath.replace('/', '\\').trim('\\').ifBlank { "" }

    private fun listDir(diskShare: DiskShare, dir: String): List<Entry> {
        return diskShare.list(smbPath(dir)).mapNotNull { info ->
            val name = info.fileName
            if (name == "." || name == "..") return@mapNotNull null
            val isDir = (info.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
            Entry(name, isDir, info.endOfFile)
        }
    }
}
