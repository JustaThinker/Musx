package com.musx.player.data.model

import android.net.Uri
import java.util.Locale

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val duration: Long = 0L,
    val artworkUrl: String? = null,
    val videoId: String = id,
    val streamUrl: String? = null,
    val isOnline: Boolean = true,
    val localUri: Uri? = null
) {
    val formattedDuration: String
        get() {
            if (duration <= 0) return "0:00"
            val totalSeconds = duration / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val hours = minutes / 60
            return if (hours > 0) {
                String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes % 60, seconds)
            } else {
                String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
            }
        }
}
