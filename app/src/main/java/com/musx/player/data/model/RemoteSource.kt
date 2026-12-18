package com.musx.player.data.model

/**
 * A library that lives somewhere other than this device or YouTube.
 *
 * Ported along with the SMB, WebDAV and JioSaavn data layers so one screen can
 * list all three, and so a browse page knows which repository to ask.
 */
enum class RemoteSource(val title: String, val subtitle: String) {
    SMB("SMB Share", "A folder on a NAS or PC over SMB"),
    WEBDAV("WebDAV Server", "Nextcloud, ownCloud or any WebDAV folder"),
    JIOSAAVN("JioSaavn", "Search and stream from JioSaavn");
}
