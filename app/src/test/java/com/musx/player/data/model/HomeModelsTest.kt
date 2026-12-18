package com.musx.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeModelsTest {
    private fun item(title: String, isVideo: Boolean = false) = ShelfItem(
        title = title,
        subtitle = "",
        thumbnailUrl = null,
        videoId = title,
        browseId = null,
        isVideo = isVideo,
    )

    @Test
    fun videosComeOutOfAMixedShelf() {
        val shelf = HomeShelf("Quick picks", listOf(item("song"), item("video", isVideo = true)))

        val filtered = listOf(shelf).withoutVideos()

        assertEquals(listOf("song"), filtered.single().items.map { it.title })
    }

    @Test
    fun aShelfLeftEmptyGoesWithThem() {
        val shelf = HomeShelf("Videos", listOf(item("video", isVideo = true)))

        assertEquals(emptyList<HomeShelf>(), listOf(shelf).withoutVideos())
    }

    @Test
    fun aVideoShelfGoesEvenIfARowWasNotMarkedAsOne() {
        val shelf = HomeShelf("Music videos", listOf(item("unmarked")), layout = ShelfLayout.VIDEO)

        assertEquals(emptyList<HomeShelf>(), listOf(shelf).withoutVideos())
    }

    @Test
    fun shelvesWithoutVideosAreUntouched() {
        val shelves = listOf(HomeShelf("Albums", listOf(item("album"))))

        assertEquals(shelves, shelves.withoutVideos())
    }

    @Test
    fun nonMusicAudioShelvesAndItemsAreFiltered() {
        val podcastShelf = HomeShelf("Podcasts for you", listOf(item("show")))
        val mixedShelf = HomeShelf(
            "Listen again",
            listOf(
                ShelfItem("Song A", "Artist", null, "a", null),
                ShelfItem("Ep 1", "Podcast • Host", null, "b", null),
            ),
        )
        val filtered = listOf(podcastShelf, mixedShelf).withoutNonMusicAudio()
        assertEquals(1, filtered.size)
        assertEquals(listOf("Song A"), filtered.single().items.map { it.title })
    }

    @Test
    fun playlistBrowseIdsIncludeAllMixesAndLikedMusic() {
        assertTrue(isPlaylistBrowseId("VLPL123"))
        assertTrue(isPlaylistBrowseId("VLRDCLAK5uy_abc"))
        assertTrue(isPlaylistBrowseId("RDCLAK5uy_abc"))
        assertTrue(isPlaylistBrowseId("RDAMPLabc"))
        assertTrue(isPlaylistBrowseId("OLAK5uy_xyz"))
        assertTrue(isPlaylistBrowseId("FEmusic_liked_videos"))
        assertTrue(isPlaylistBrowseId("LM"))
        assertFalse(isPlaylistBrowseId("MPREb_123"))
        assertFalse(isPlaylistBrowseId("UC123"))
    }

    @Test
    fun aiGeneratedTracksAndShelvesAreFilteredWithoutHidingRegularMusic() {
        val aiShelf = HomeShelf("AI Covers", listOf(item("Midnight City")))
        val mixedShelf = HomeShelf(
            "Quick picks",
            listOf(
                ShelfItem("Houdini", "Dua Lipa • 200M plays", null, "v1", null),
                ShelfItem("Starboy (AI Cover)", "The Weeknd AI", null, "v2", null),
                ShelfItem("Rain Song", "Made with Suno AI", null, "v3", null),
                ShelfItem("YouTube Fan Upload", "Random Channel", null, "v4", null, isYouTubeUpload = true),
                ShelfItem("Mystery AI Clip", "Random Channel • 891K views", null, "v5", null),
            ),
        )
        val filteredAi = listOf(aiShelf, mixedShelf).withoutAiContent()
        assertEquals(1, filteredAi.size)
        assertEquals(listOf("Houdini", "YouTube Fan Upload", "Mystery AI Clip"), filteredAi.single().items.map { it.title })

        val filteredAll = filteredAi.withoutYouTubeUploads()
        assertEquals(1, filteredAll.size)
        assertEquals(listOf("Houdini"), filteredAll.single().items.map { it.title })
    }
}
