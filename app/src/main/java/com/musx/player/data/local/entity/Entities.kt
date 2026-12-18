package com.musx.player.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A track Musx knows about.
 *
 * Kept separate from the UI-facing `Song` model on purpose: `Song` carries
 * transient fields (stream URLs, queue ids, playback source) that have no
 * business being persisted, and persisting them would stale immediately.
 */
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val videoId: String,
    val isOnline: Boolean,
    val isDownloaded: Boolean = false,
    val localPath: String? = null,
    val lastSeenAt: Long = System.currentTimeMillis(),
)

/** A liked track. The id is the song id, so liking twice is idempotent. */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

/**
 * One entry per play, not one per song.
 *
 * The old SharedPreferences implementation kept a de-duplicated list, which made
 * "most played" impossible to compute — it had no history to count. Storing
 * every play lets the stats, smart-playlist and insights screens all work from
 * one table.
 */
@Entity(tableName = "history", indices = [Index("playedAt"), Index("songId")])
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: String,
    val playedAt: Long,
    val playedMs: Long = 0,
)

/** A user playlist. Built-in playlists (Favorites, History) are not stored here. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val isEditable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Membership of a song in a playlist, ordered by [position]. */
@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "songId"],
    indices = [Index("playlistId"), Index("songId")],
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val songId: String,
    val position: Int,
)

/** Projection for a play-count query. */
data class SongPlayCount(
    val songId: String,
    val playCount: Int,
)
