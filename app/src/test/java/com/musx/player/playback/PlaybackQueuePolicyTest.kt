package com.musx.player.playback

import com.musx.player.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class PlaybackQueuePolicyTest {
    private val songs = listOf(song("a"), song("b"), song("c"), song("d"))

    @Test fun selectedSongIsAddedWhenAbsentFromQueue() {
        val selected = song("x")
        assertEquals(listOf(selected) + songs, PlaybackQueuePolicy.normalize(selected, songs))
    }

    @Test fun shufflePinsCurrentSongAndKeepsEveryQueueEntryOnce() {
        val shuffled = PlaybackQueuePolicy.shuffled(songs, 2, Random(12))
        assertEquals(songs[2], shuffled.first())
        assertEquals(songs.map { it.id }.sorted(), shuffled.map { it.id }.sorted())
        assertEquals(songs.size, shuffled.distinctBy { it.id }.size)
    }

    @Test fun nextAndPreviousRespectQueueEdgesAndRepeatAll() {
        assertEquals(1, PlaybackQueuePolicy.nextIndex(0, songs.size, false))
        assertNull(PlaybackQueuePolicy.nextIndex(songs.lastIndex, songs.size, false))
        assertEquals(0, PlaybackQueuePolicy.nextIndex(songs.lastIndex, songs.size, true))
        assertEquals(songs.lastIndex, PlaybackQueuePolicy.previousIndex(0, songs.size, 0, true))
        assertEquals(1, PlaybackQueuePolicy.previousIndex(2, songs.size, 0, false))
    }

    @Test fun previousRestartsCurrentSongAfterThreshold() {
        assertEquals(2, PlaybackQueuePolicy.previousIndex(2, songs.size, 3_001, true))
        assertEquals(0, PlaybackQueuePolicy.previousIndex(0, songs.size, 3_001, false))
    }

    private fun song(id: String) = Song(id = id, title = id, artist = "artist")
}
