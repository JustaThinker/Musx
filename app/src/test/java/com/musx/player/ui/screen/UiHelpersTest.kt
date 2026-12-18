package com.musx.player.ui.screen

import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.ShareLinks
import com.musx.player.data.model.Song
import com.musx.player.ui.component.CollectionSortOrder
import com.musx.player.ui.component.applyCollectionSortAndFilter
import com.musx.player.ui.component.formatCollectionDuration
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiHelpersTest {
    private fun song(
        id: String,
        title: String,
        artist: String,
        album: String = "",
        duration: Long = 0L,
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = duration,
    )

    @Test
    fun collectionDurationFormatsMinutesAndHours() {
        assertNull(formatCollectionDuration(emptyList()))
        assertNull(formatCollectionDuration(listOf(song("1", "Zero", "Artist", duration = 0L))))

        val shortAlbum = listOf(
            song("1", "Track 1", "A", duration = 210_000L),
            song("2", "Track 2", "A", duration = 180_000L),
        )
        assertEquals("6 min", formatCollectionDuration(shortAlbum))

        val longAlbum = listOf(
            song("1", "Track 1", "A", duration = 3_600_000L),
            song("2", "Track 2", "A", duration = 900_000L),
        )
        assertEquals("1 hr 15 min", formatCollectionDuration(longAlbum))

        val exactHour = listOf(song("1", "Long", "A", duration = 3_600_000L))
        assertEquals("1 hr", formatCollectionDuration(exactHour))
    }

    @Test
    fun filterLibrarySongsMatchesTitleArtistAndAlbum() {
        val library = listOf(
            song("1", "Midnight Signal", "Klang", album = "Neon Drift"),
            song("2", "Glass Horizon", "Vespera", album = "Solar Echoes"),
            song("3", "Subzero Pulse", "Klang", album = "Telemetry"),
        )

        assertEquals(emptyList<Song>(), filterLibrarySongs(library, "   "))
        assertEquals(listOf("1"), filterLibrarySongs(library, "signal").map { it.id })
        assertEquals(listOf("1", "3"), filterLibrarySongs(library, "KLANG").map { it.id })
        assertEquals(listOf("2"), filterLibrarySongs(library, "solar").map { it.id })
    }

    @Test
    fun collectionSortAndFilterOrdersAndMatchesTracks() {
        val tracks = listOf(
            song("1", "Zeta", "Blur", duration = 120_000L),
            song("2", "Alpha", "Blur", duration = 240_000L),
            song("3", "Midway", "Guest", duration = 180_000L),
        )

        assertEquals(listOf("1", "2", "3"), applyCollectionSortAndFilter(tracks, "", CollectionSortOrder.DEFAULT).map { it.id })
        assertEquals(listOf("2", "3", "1"), applyCollectionSortAndFilter(tracks, "", CollectionSortOrder.TITLE).map { it.id })
        assertEquals(listOf("2", "3", "1"), applyCollectionSortAndFilter(tracks, "", CollectionSortOrder.DURATION).map { it.id })
        assertEquals(listOf("3", "2", "1"), applyCollectionSortAndFilter(tracks, "", CollectionSortOrder.REVERSE).map { it.id })
        assertEquals(listOf("2", "1"), applyCollectionSortAndFilter(tracks, "blur", CollectionSortOrder.TITLE).map { it.id })
    }

    @Test
    fun shareLinksFormatsBrowseUrlsByPrefix() {
        assertEquals("https://music.youtube.com/channel/UC123", ShareLinks.browseUrl("UC123"))
        assertEquals("https://music.youtube.com/playlist?list=PL456", ShareLinks.browseUrl("VLPL456"))
        assertEquals("https://music.youtube.com/browse/MPREb_789", ShareLinks.browseUrl("MPREb_789"))
        assertEquals(
            "13 — Blur\nhttps://music.youtube.com/browse/MPREb_789",
            ShareLinks.shareCollectionText("13", "Blur", "MPREb_789"),
        )
    }

    @Test
    fun browseHeaderMetaExtractsYearArtistAndDescription() {
        val raw = """
            {
              "header": {
                "musicResponsiveHeaderRenderer": {
                  "title": { "runs": [{"text": "The Car"}] },
                  "subtitle": { "runs": [{"text": "Album • 2022"}] },
                  "straplineTextOne": { "runs": [{"text": "Arctic Monkeys"}] },
                  "straplineThumbnail": {
                    "musicThumbnailRenderer": {
                      "thumbnail": {
                        "thumbnails": [{"url": "//yt3.googleusercontent.com/avatar", "width": 120}]
                      }
                    }
                  },
                  "description": {
                    "musicDescriptionShelfRenderer": {
                      "description": { "runs": [{"text": "Seventh studio album."}] }
                    }
                  }
                }
              }
            }
        """.trimIndent()
        val json = Json.parseToJsonElement(raw) as JsonObject
        val meta = InnertubeParser.parseBrowseHeaderMeta(json)
        assertEquals("The Car", meta.title)
        assertEquals("Arctic Monkeys", meta.strapline)
        assertEquals("2022", meta.year)
        assertEquals("Seventh studio album.", meta.description)
        assertEquals("https://yt3.googleusercontent.com/avatar", meta.straplineThumbUrl)
    }
}
