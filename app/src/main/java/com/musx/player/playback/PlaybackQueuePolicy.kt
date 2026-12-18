package com.musx.player.playback

import com.musx.player.data.model.Song
import kotlin.random.Random

/** Pure queue rules shared by playback controls and their unit tests. */
internal object PlaybackQueuePolicy {
    fun normalize(selected: Song, queue: List<Song>): List<Song> =
        if (queue.any { it.id == selected.id }) queue.toList() else listOf(selected) + queue

    fun shuffled(queue: List<Song>, selectedIndex: Int, random: Random = Random.Default): List<Song> {
        if (queue.isEmpty()) return emptyList()
        val current = selectedIndex.coerceIn(queue.indices)
        val remaining = queue.filterIndexed { index, _ -> index != current }.shuffled(random)
        return listOf(queue[current]) + remaining
    }

    fun indexOfSong(queue: List<Song>, song: Song?): Int =
        song?.let { selected -> queue.indexOfFirst { it.id == selected.id }.takeIf { it >= 0 } } ?: -1

    fun nextIndex(index: Int, size: Int, repeatAll: Boolean): Int? = when {
        size <= 0 -> null
        index < size - 1 -> index + 1
        repeatAll -> 0
        else -> null
    }

    fun previousIndex(index: Int, size: Int, positionMs: Long, repeatAll: Boolean): Int? = when {
        size <= 0 -> null
        positionMs > RESTART_THRESHOLD_MS -> index.coerceIn(0, size - 1)
        index > 0 -> index - 1
        repeatAll -> size - 1
        else -> 0
    }

    const val RESTART_THRESHOLD_MS = 3_000L
}
