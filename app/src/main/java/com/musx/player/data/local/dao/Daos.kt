package com.musx.player.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.musx.player.data.local.entity.FavoriteEntity
import com.musx.player.data.local.entity.HistoryEntity
import com.musx.player.data.local.entity.PlaylistEntity
import com.musx.player.data.local.entity.PlaylistTrackEntity
import com.musx.player.data.local.entity.SongEntity
import com.musx.player.data.local.entity.SongPlayCount
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {

    @Upsert
    suspend fun upsert(song: SongEntity)

    @Upsert
    suspend fun upsertAll(songs: List<SongEntity>)

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun find(id: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    suspend fun findMany(ids: List<String>): List<SongEntity>

    @Query("SELECT * FROM songs ORDER BY lastSeenAt DESC")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isDownloaded = 1")
    fun observeDownloaded(): Flow<List<SongEntity>>

    @Query("UPDATE songs SET durationMs = :durationMs WHERE id = :id AND :durationMs > 0")
    suspend fun updateDuration(id: String, durationMs: Long)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface FavoriteDao {

    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    suspend fun ids(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun contains(songId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun remove(songId: String)

    @Query("DELETE FROM favorites")
    suspend fun clear()
}

@Dao
interface HistoryDao {

    @Insert
    suspend fun insert(entry: HistoryEntity): Long

    @Query("UPDATE history SET playedMs = :playedMs WHERE id = :id")
    suspend fun updatePlayedMs(id: Long, playedMs: Long)

    @Query("SELECT * FROM history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY playedAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE playedAt >= :since ORDER BY playedAt DESC")
    fun observeSince(since: Long): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY playedAt DESC")
    suspend fun allHistory(): List<HistoryEntity>

    @Query("SELECT * FROM history ORDER BY playedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<HistoryEntity>

    @Query("SELECT songId, COUNT(*) AS playCount FROM history GROUP BY songId ORDER BY playCount DESC LIMIT :limit")
    suspend fun mostPlayed(limit: Int): List<SongPlayCount>

    @Query("SELECT songId, COUNT(*) AS playCount FROM history GROUP BY songId ORDER BY playCount ASC LIMIT :limit")
    suspend fun leastPlayed(limit: Int): List<SongPlayCount>

    @Query("SELECT COUNT(*) FROM history")
    suspend fun playCount(): Int

    @Query("SELECT COALESCE(SUM(playedMs), 0) FROM history")
    suspend fun totalPlayedMs(): Long

    @Query("DELETE FROM history WHERE songId = :songId")
    suspend fun removeSong(songId: String)

    @Query("DELETE FROM history")
    suspend fun clear()
}

@Dao
interface PlaylistDao {

    data class PlaylistWithCount(
        val id: String,
        val title: String,
        val thumbnailUrl: String?,
        val isEditable: Boolean,
        val createdAt: Long,
        val trackCount: Int,
    )

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query(
        "SELECT p.id, p.title, p.thumbnailUrl, p.isEditable, p.createdAt, " +
            "(SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount " +
            "FROM playlists p ORDER BY p.createdAt DESC"
    )
    fun observeAllWithCount(): Flow<List<PlaylistWithCount>>

    @Upsert
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Query("UPDATE playlists SET thumbnailUrl = :thumb WHERE id = :id AND (thumbnailUrl IS NULL OR thumbnailUrl = '')")
    suspend fun fillThumbnailIfEmpty(id: String, thumb: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observeTracks(playlistId: String): Flow<List<PlaylistTrackEntity>>

    @Upsert
    suspend fun upsertTrack(track: PlaylistTrackEntity)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: String): Int

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeTrack(playlistId: String, songId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearTracks(playlistId: String)
}
