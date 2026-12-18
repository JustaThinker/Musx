package com.musx.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioQualityTest {
    @Test
    fun qualityOptionsUseDocumentedBitrateCeilings() {
        assertEquals(48_000, AudioQuality.LOW.maxBitrate)
        assertEquals(128_000, AudioQuality.NORMAL.maxBitrate)
        assertEquals(256_000, AudioQuality.HIGH.maxBitrate)
        assertNull(AudioQuality.AUTO.maxBitrate)
    }
}
