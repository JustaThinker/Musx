package com.musx.player.playback

import com.musx.player.data.innertube.PlayerClient
import com.musx.player.data.repository.YouTubeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackStreamRecoveryTest {

    @Test
    fun streamFallbackClientsPrioritizeWholeFileCapableVisionOsFirst() {
        val clients = PlayerClient.STREAM_FALLBACK_CLIENTS
        assertTrue(clients.isNotEmpty())
        assertEquals("VISIONOS", clients.first().clientName)
        assertTrue(clients.indexOfFirst { it.clientName == "ANDROID_VR" } < clients.indexOfFirst { it.clientName == "IOS" })
    }

    @Test
    fun streamUrlProbeTargetsLastByteWhenContentLengthKnown() {
        val target = YouTubeRepository.buildStreamProbeTarget(
            "https://rr1---sn-test.googlevideo.com/videoplayback?itag=251&c=IOS&clen=4194304",
        )
        assertTrue(target.url.contains("range=4194303-4194303"))
        assertEquals(null, target.rangeHeader)
    }

    @Test
    fun streamUrlProbeFallsBackToInitialRangeWhenContentLengthMissing() {
        val target = YouTubeRepository.buildStreamProbeTarget(
            "https://rr1---sn-test.googlevideo.com/videoplayback?itag=251&c=VISIONOS",
        )
        assertTrue(target.url.contains("range=0-1023"))
        assertEquals(null, target.rangeHeader)
    }

    @Test
    fun invalidateStreamCacheRecordsAndClearsFailedClient() {
        val repo = YouTubeRepository(preferencesRepository = null)
        val url = "https://rr1---sn-test.googlevideo.com/videoplayback?itag=251&c=IOS&cver=21.26.4"

        repo.invalidateStreamCache(videoId = "abc123", failedStreamUrl = url)
        assertEquals(setOf("IOS:21.26.4"), repo.failedClientKeysForVideo("abc123"))

        repo.clearStreamFailures("abc123")
        assertTrue(repo.failedClientKeysForVideo("abc123").isEmpty())
    }
}
