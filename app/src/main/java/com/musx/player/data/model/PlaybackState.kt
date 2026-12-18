package com.musx.player.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class MusxPlaybackState(
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val isBuffering: Boolean = false,
    val currentSong: Song? = null,
    val currentQueueIndex: Int = -1,
    val queue: List<Song> = emptyList(),
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1f,
    val autoplayEnabled: Boolean = true,
    val errorMessage: String? = null,
    val audioFormatLabel: String = "",
) {
    val progress: Float
        get() = if (duration > 0) (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
}
