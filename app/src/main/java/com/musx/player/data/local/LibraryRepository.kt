package com.musx.player.data.local

import com.musx.player.data.local.entity.FavoriteEntity
import com.musx.player.data.local.entity.HistoryEntity
import com.musx.player.data.local.entity.PlaylistEntity
import com.musx.player.data.local.entity.PlaylistTrackEntity
import com.musx.player.data.local.entity.SongEntity
import com.musx.player.data.local.entity.SongPlayCount
import com.musx.player.data.model.Song
import com.musx.player.data.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The durable side of the library.
 *
 * Deliberately takes and returns the UI-facing [Song] type so screens never see
 * entities, and keeps the mapping in one place.
 *
 * `PreferencesRepository` remains the synchronous, in-memory cache the UI reads
 * from; this is where truth is written so it survives a process death.
 */
class LibraryRepository(private val database: MusxDatabase) {

    private val songs = database.songs()
    private val favorites = database.favorites()
    private val history = database.history()
    private val playlists = database.playlists()

    // ── Songs ─────────────────────────────────────────────────────────────

    suspend fun rememberAll(entries: List<Song>) {
        if (entries.isEmpty()) return
        val existingDurations = songs.findMany(entries.map { it.id })
            .associate { it.id to it.durationMs }
        songs.upsertAll(
            entries.map { entry ->
                val resolvedDuration = entry.duration.takeIf { it > 0L } ?: existingDurations[entry.id] ?: 0L
                entry.copy(duration = resolvedDuration).toEntity()
            }
        )
    }

    suspend fun remember(song: Song) {
        val resolvedDuration = song.duration.takeIf { it > 0L }
            ?: songs.find(song.id)?.durationMs?.takeIf { it > 0L }
            ?: 0L
        songs.upsert(song.copy(duration = resolvedDuration).toEntity())
    }

    suspend fun updateSongDuration(songId: String, durationMs: Long) {
        if (songId.isNotBlank() && durationMs > 0L) {
            songs.updateDuration(songId, durationMs)
        }
    }

    suspend fun find(id: String): Song? = songs.find(id)?.toSong()

    fun observeDownloaded(): Flow<List<Song>> =
        songs.observeDownloaded().map { list -> list.map { it.toSong() } }

    suspend fun markDownloaded(song: Song, localPath: String) {
        val existing = songs.find(song.id)
        if (existing != null) {
            songs.upsert(existing.copy(isDownloaded = true, localPath = localPath))
        } else {
            songs.upsert(song.toEntity().copy(isDownloaded = true, localPath = localPath))
        }
    }

    // ── Favorites ─────────────────────────────────────────────────────────

    fun observeFavoriteIds(): Flow<Set<String>> =
        favorites.observeIds().map { it.toSet() }

    suspend fun isFavorite(songId: String): Boolean = favorites.contains(songId)

    /** Adds or removes the favorite, returning the state it ended in. */
    suspend fun toggleFavorite(song: Song): Boolean {
        remember(song)
        return if (favorites.contains(song.id)) {
            favorites.remove(song.id)
            false
        } else {
            favorites.add(FavoriteEntity(song.id))
            true
        }
    }

    suspend fun clearFavorites() = favorites.clear()

    // ── History ───────────────────────────────────────────────────────────

    suspend fun recordPlay(song: Song, playedMs: Long = 0L): Long {
        remember(song)
        return history.insert(
            HistoryEntity(
                songId = song.id,
                playedAt = System.currentTimeMillis(),
                playedMs = playedMs,
            )
        )
    }

    suspend fun updatePlayDuration(historyId: Long, playedMs: Long) {
        if (historyId > 0L) {
            history.updatePlayedMs(historyId, playedMs.coerceAtLeast(0L))
        }
    }

    fun observeRecent(limit: Int = 200): Flow<List<Song>> =
        history.observeRecent(limit).map { entries ->
            val byId = songs.findMany(entries.map { it.songId }).associateBy { it.id }
            entries.mapNotNull { byId[it.songId]?.toSong() }
        }

    suspend fun recent(limit: Int = 200): List<Song> =
        history.recent(limit).mapNotNull { songs.find(it.songId)?.toSong() }

    suspend fun mostPlayed(limit: Int = 50): List<Pair<Song, Int>> {
        val counts: List<SongPlayCount> = history.mostPlayed(limit)
        val byId = songs.findMany(counts.map { it.songId }).associateBy { it.id }
        return counts.mapNotNull { count ->
            byId[count.songId]?.toSong()?.let { it to count.playCount }
        }
    }

    suspend fun forgottenFavorites(limit: Int = 30): List<Song> {
        val counts = history.leastPlayed(limit)
        val byId = songs.findMany(counts.map { it.songId }).associateBy { it.id }
        return counts.mapNotNull { byId[it.songId]?.toSong() }
    }

    suspend fun totalPlayedMs(): Long = history.totalPlayedMs()

    suspend fun totalPlayCount(): Int = history.playCount()

    fun observeAllHistory(): Flow<List<HistoryEntity>> = history.observeAll()

    fun observeHistorySince(since: Long): Flow<List<HistoryEntity>> = history.observeSince(since)

    suspend fun findSongs(ids: List<String>): List<Song> =
        songs.findMany(ids).map { it.toSong() }

    suspend fun removeFromHistory(songId: String) = history.removeSong(songId)

    suspend fun clearHistory() = history.clear()

    // ── Playlists ─────────────────────────────────────────────────────────

    fun observePlaylists(): Flow<List<UserPlaylist>> =
        playlists.observeAllWithCount().map { list ->
            list.map { UserPlaylist(it.id, it.title, it.thumbnailUrl, it.trackCount, it.isEditable) }
        }

    suspend fun createPlaylist(title: String): PlaylistEntity {
        val entity = PlaylistEntity(id = java.util.UUID.randomUUID().toString(), title = title.trim())
        playlists.upsert(entity)
        return entity
    }

    suspend fun renamePlaylist(id: String, title: String) =
        playlists.rename(id, title.trim())

    suspend fun deletePlaylist(id: String) {
        playlists.clearTracks(id)
        playlists.delete(id)
    }

    suspend fun addToPlaylist(playlistId: String, song: Song) {
        remember(song)
        val position = playlists.nextPosition(playlistId)
        playlists.upsertTrack(PlaylistTrackEntity(playlistId, song.id, position))
        song.artworkUrl?.takeIf { it.isNotBlank() }?.let { thumb ->
            playlists.fillThumbnailIfEmpty(playlistId, thumb)
        }
    }

    suspend fun addAllToPlaylist(playlistId: String, songList: List<Song>) {
        if (songList.isEmpty()) return
        rememberAll(songList)
        var position = playlists.nextPosition(playlistId)
        songList.forEach { song ->
            playlists.upsertTrack(PlaylistTrackEntity(playlistId, song.id, position++))
        }
        songList.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl?.let { thumb ->
            playlists.fillThumbnailIfEmpty(playlistId, thumb)
        }
    }

    suspend fun removeFromPlaylist(playlistId: String, songId: String) =
        playlists.removeTrack(playlistId, songId)

    fun observePlaylistSongs(playlistId: String): Flow<List<Song>> =
        playlists.observeTracks(playlistId).map { tracks ->
            val byId = songs.findMany(tracks.map { it.songId }).associateBy { it.id }
            tracks.mapNotNull { byId[it.songId]?.toSong() }
        }

    // ── Legacy import ─────────────────────────────────────────────────────

    /**
     * One-time copy of the SharedPreferences history and favorites into Room.
     *
     * The old history was de-duplicated, so this records each song once. Call it
     * behind a "has imported" flag; it is idempotent for favorites and additive
     * for history.
     */
    suspend fun importLegacy(historySongs: List<Song>, favoriteSongIds: Set<String>) {
        if (historySongs.isEmpty() && favoriteSongIds.isEmpty()) return
        rememberAll(historySongs)
        favoriteSongIds.forEach { id -> favorites.add(FavoriteEntity(id)) }
        if (history.playCount() == 0 && historySongs.isNotEmpty()) {
            val now = System.currentTimeMillis()
            historySongs.forEachIndexed { index, song ->
                history.insert(
                    HistoryEntity(
                        songId = song.id,
                        playedAt = now - (index * 60_000L * 15L),
                        playedMs = if (song.duration > 0) song.duration else 210_000L
                    )
                )
            }
        }
    }
}

// ── Mapping ───────────────────────────────────────────────────────────────

fun Song.toEntity(): SongEntity = SongEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = duration,
    artworkUrl = artworkUrl,
    videoId = videoId,
    isOnline = isOnline,
    isDownloaded = isDownloaded,
)

fun SongEntity.toSong(): Song = Song(
    id = id,
    title = title,
    artist = artist,
    album = album,
    duration = durationMs,
    artworkUrl = artworkUrl,
    videoId = videoId,
    isOnline = isOnline,
    isDownloaded = isDownloaded,
)
