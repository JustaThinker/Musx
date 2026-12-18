package com.musx.player.data.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A `musx://track/<id>` link that arrived while the UI was not listening.
 *
 * [MainActivity] is recreated on some launches and receives the intent before
 * the composition exists, so the video id is parked here and picked up by
 * `AppUi` once it is running. Mirroring [com.musx.player.playback.SleepTimer],
 * this is deliberately a plain object: it outlives configuration changes and
 * needs no injection.
 */
object PendingShare {

    private val _videoId = MutableStateFlow<String?>(null)
    val videoId: StateFlow<String?> = _videoId.asStateFlow()

    fun offer(id: String) {
        if (id.isNotBlank()) _videoId.value = id
    }

    /** Reads and clears the pending id, so a link is never handled twice. */
    fun consume(): String? {
        val current = _videoId.value
        if (current != null) _videoId.value = null
        return current
    }
}
