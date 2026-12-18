package com.musx.player.data.model

/**
 * A folder inside a remote library.
 *
 * [path] is whatever the owning client needs to list it again: a share-relative
 * path for SMB, an absolute URL for WebDAV.
 */
data class RemoteEntry(val name: String, val path: String)

/**
 * One directory of a remote library: what can be opened next, and what can be
 * played right here.
 */
data class RemoteFolderListing(
    val folders: List<RemoteEntry>,
    val songs: List<Song>,
) {
    val isEmpty: Boolean get() = folders.isEmpty() && songs.isEmpty()
}
