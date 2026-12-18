package com.musx.player.data.scrobbling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastFmConfigTest {

    @Test
    fun normalizesEndpointAndBuildsCorrectAuthUrl() {
        val normalized = LastFM.normalizeEndpoint("https://ws.audioscrobbler.com")
        assertEquals("https://ws.audioscrobbler.com/2.0/", normalized)

        LastFM.configure(
            endpoint = LastFM.DEFAULT_API_ENDPOINT,
            apiKey = "test-key",
            secret = "test-secret",
            sessionKey = "test-session",
        )
        assertTrue(LastFM.isInitialized())
        assertFalse(LastFM.currentConfig().apiKey.isBlank())
        assertEquals("test-session", LastFM.sessionKey)
        assertEquals(
            "https://www.last.fm/api/auth/?api_key=test-key&token=tok123",
            LastFM.getAuthUrl("tok123"),
        )

        LastFM.configure(
            endpoint = LastFM.LIBREFM_API_ENDPOINT,
            apiKey = "libre-key",
            secret = "libre-secret",
            sessionKey = null,
        )
        assertEquals(
            "https://libre.fm/api/auth?api_key=libre-key&token=tok456",
            LastFM.getAuthUrl("tok456"),
        )

        LastFM.clearSession()
        assertNull(LastFM.sessionKey)
    }

    @Test
    fun stripsCollaboratorsForPrimaryArtistScrobbling() {
        assertEquals("The Weeknd", "The Weeknd & Daft Punk".primaryArtist())
        assertEquals("Kendrick Lamar", "Kendrick Lamar, SZA".primaryArtist())
        assertEquals("AC/DC", "AC/DC".primaryArtist())
    }
}
