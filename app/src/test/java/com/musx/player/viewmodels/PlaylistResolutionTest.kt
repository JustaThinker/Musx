package com.musx.player.viewmodels

import com.musx.player.data.innertube.InnertubeParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistResolutionTest {

    @Test
    fun resolvePlaylistBrowseIdPreservesVlForRdMixes() {
        assertEquals("VLRDCLAK5uy_mix", resolvePlaylistBrowseId("VLRDCLAK5uy_mix"))
        assertEquals("VLRDCLAK5uy_mix", resolvePlaylistBrowseId("RDCLAK5uy_mix"))
        assertEquals("VLPL123", resolvePlaylistBrowseId("PL123"))
        assertEquals("VLLM", resolvePlaylistBrowseId("LM"))
        assertEquals("FEmusic_liked_videos", resolvePlaylistBrowseId("FEmusic_liked_videos"))
    }

    @Test
    fun parseTwoRowItemSupportsWatchPlaylistEndpointCards() {
        val raw = Json.parseToJsonElement(
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicCarouselShelfRenderer": {
                              "header": {
                                "musicCarouselShelfBasicHeaderRenderer": {
                                  "title": { "runs": [{ "text": "Mixed for you" }] }
                                }
                              },
                              "contents": [{
                                "musicTwoRowItemRenderer": {
                                  "title": { "runs": [{ "text": "My Mix 1" }] },
                                  "subtitle": { "runs": [{ "text": "Artist A, Artist B" }] },
                                  "thumbnailRenderer": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": { "thumbnails": [{ "url": "https://img/1.jpg", "width": 544 }] }
                                    }
                                  },
                                  "navigationEndpoint": {
                                    "watchPlaylistEndpoint": { "playlistId": "RDCLAK5uy_test" }
                                  }
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
            """.trimIndent(),
        ).jsonObject

        val shelves = InnertubeParser.parseHome(raw)
        assertEquals(1, shelves.size)
        val item = shelves.single().items.single()
        assertEquals("RDCLAK5uy_test", item.browseId)
    }

    @Test
    fun headerlessSingleCardGridIsSkippedInsteadOfCreatingOneCardForYouShelf() {
        val raw = Json.parseToJsonElement(
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "gridRenderer": {
                              "items": [{
                                "musicTwoRowItemRenderer": {
                                  "title": { "runs": [{ "text": "RELEASED" }] },
                                  "subtitle": { "runs": [{ "text": "Playlist" }] },
                                  "navigationEndpoint": {
                                    "browseEndpoint": { "browseId": "VLRDCLAK5uy_rel" }
                                  }
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
            """.trimIndent(),
        ).jsonObject

        val shelves = InnertubeParser.parseHome(raw)
        assertEquals(0, shelves.size)
    }

    @Test
    fun parseTwoRowItemSupportsThumbnailOverlayWatchPlaylistEndpoint() {
        val raw = Json.parseToJsonElement(
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicCarouselShelfRenderer": {
                              "header": {
                                "musicCarouselShelfBasicHeaderRenderer": {
                                  "title": { "runs": [{ "text": "For you" }] }
                                }
                              },
                              "contents": [{
                                "musicTwoRowItemRenderer": {
                                  "title": { "runs": [{ "text": "Daily Mix" }] },
                                  "subtitle": { "runs": [{ "text": "Mix" }] },
                                  "thumbnailOverlay": {
                                    "musicItemThumbnailOverlayRenderer": {
                                      "content": {
                                        "musicPlayButtonRenderer": {
                                          "playNavigationEndpoint": {
                                            "watchPlaylistEndpoint": { "playlistId": "RDTMAK5uy_mix" }
                                          }
                                        }
                                      }
                                    }
                                  }
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
            """.trimIndent(),
        ).jsonObject

        val shelves = InnertubeParser.parseHome(raw)
        assertEquals(1, shelves.size)
        assertEquals("RDTMAK5uy_mix", shelves.single().items.single().browseId)
    }
}
