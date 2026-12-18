package com.musx.player.playback

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import com.musx.player.data.model.Song

/** A bounded, credential-free queue snapshot for restoring after process death. */
internal class PlaybackSnapshotStore(context: Context) {
    private val preferences = context.getSharedPreferences("musx_playback", Context.MODE_PRIVATE)

    data class Snapshot(val queue: List<Song>, val index: Int, val positionMs: Long, val originalQueue: List<Song>)

    fun save(queue: List<Song>, index: Int, positionMs: Long, originalQueue: List<Song> = queue) {
        if (queue.isEmpty()) {
            clear()
            return
        }
        val safeIndex = index.coerceIn(queue.indices)
        val start = (safeIndex - KEEP_HISTORY).coerceAtLeast(0)
        val end = (safeIndex + KEEP_AHEAD + 1).coerceAtMost(queue.size)
        val tracks = encode(queue.subList(start, end))
        val canonical = encode(originalQueue.take(MAX_QUEUE_SIZE))
        preferences.edit()
            .putString(KEY_QUEUE, tracks.toString())
            .putString(KEY_ORIGINAL_QUEUE, canonical.toString())
            .putInt(KEY_INDEX, safeIndex - start)
            .putLong(KEY_POSITION, positionMs.coerceAtLeast(0L))
            .apply()
    }

    private fun encode(songs: List<Song>) = JSONArray().apply {
        songs.forEach { song ->
            put(JSONObject().apply {
                put("id", song.id)
                put("title", song.title)
                put("artist", song.artist)
                put("album", song.album)
                put("duration", song.duration)
                put("artwork", song.artworkUrl)
                put("videoId", song.videoId)
                put("online", song.isOnline)
                put("localUri", song.localUri?.toString())
            })
        }
    }

    fun load(): Snapshot? {
        val raw = preferences.getString(KEY_QUEUE, null) ?: return null
        val tracks = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val songs = decode(tracks)
        if (songs.isEmpty()) return null
        val original = preferences.getString(KEY_ORIGINAL_QUEUE, null)
            ?.let { runCatching { decode(JSONArray(it)) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: songs
        return Snapshot(
            queue = songs,
            index = preferences.getInt(KEY_INDEX, 0).coerceIn(songs.indices),
            positionMs = preferences.getLong(KEY_POSITION, 0L).coerceAtLeast(0L),
            originalQueue = original
        )
    }

    private fun decode(tracks: JSONArray): List<Song> = buildList {
        for (index in 0 until tracks.length()) {
            val item = tracks.optJSONObject(index) ?: continue
            val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
            val localUri = item.optString("localUri").takeIf(String::isNotBlank)?.let { runCatching { Uri.parse(it) }.getOrNull() }
            add(
                Song(
                    id = id,
                    title = item.optString("title", id),
                    artist = item.optString("artist", "Unknown artist"),
                    album = item.optString("album"),
                    duration = item.optLong("duration").coerceAtLeast(0L),
                    artworkUrl = item.optString("artwork").takeIf(String::isNotBlank),
                    videoId = item.optString("videoId", id).ifBlank { id },
                    isOnline = item.optBoolean("online", true),
                    localUri = localUri
                )
            )
        }
    }

    fun clear() {
        preferences.edit().remove(KEY_QUEUE).remove(KEY_ORIGINAL_QUEUE).remove(KEY_INDEX).remove(KEY_POSITION).apply()
    }

    private companion object {
        const val KEY_QUEUE = "queue"
        const val KEY_ORIGINAL_QUEUE = "original_queue"
        const val KEY_INDEX = "index"
        const val KEY_POSITION = "position"
        const val KEEP_HISTORY = 25
        const val KEEP_AHEAD = 50
        const val MAX_QUEUE_SIZE = 200
    }
}
