package com.musx.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The EQ screen and the playback DSP chain both read presets through this enum,
 * so its shape matters: `ALL` drives the preset list, `id` is what persists, and
 * `displayName` is what the user sees.
 */
class EqualizerPresetTest {

    @Test
    fun `every preset except custom has a seven band curve`() {
        val banded = EqualizerPreset.entries.filterNot { it == EqualizerPreset.CUSTOM }

        assertTrue(banded.isNotEmpty())
        banded.forEach { preset ->
            assertEquals("${preset.name} should have 7 bands", 7, preset.bands.size)
        }
    }

    @Test
    fun `custom carries no fixed curve`() {
        assertTrue(EqualizerPreset.CUSTOM.bands.isEmpty())
    }

    @Test
    fun `id is the stable enum name`() {
        assertEquals("BASS_BOOST", EqualizerPreset.BASS_BOOST.id)
        assertEquals("FLAT", EqualizerPreset.FLAT.id)
    }

    @Test
    fun `display name humanises the enum name`() {
        assertEquals("Flat", EqualizerPreset.FLAT.displayName)
        assertEquals("Bass Boost", EqualizerPreset.BASS_BOOST.displayName)
        assertEquals("Spoken Word", EqualizerPreset.SPOKEN_WORD.displayName)
    }

    @Test
    fun `ALL exposes the full preset list in declaration order`() {
        assertEquals(EqualizerPreset.entries.toList(), EqualizerPreset.ALL)
    }

    @Test
    fun `matching recovers the preset from its own curve`() {
        EqualizerPreset.entries
            .filterNot { it == EqualizerPreset.CUSTOM }
            .forEach { preset ->
                assertEquals(preset, EqualizerPreset.matching(preset.bands))
            }
    }

    @Test
    fun `matching tolerates sub-tenth deviations`() {
        val nudged = EqualizerPreset.BASS_BOOST.bands.map { it + 0.04f }

        assertEquals(EqualizerPreset.BASS_BOOST, EqualizerPreset.matching(nudged))
    }

    @Test
    fun `matching falls back to custom for an unknown curve`() {
        val unknown = listOf(1f, 2f, 3f, 4f, 5f, 6f, 7f)

        assertEquals(EqualizerPreset.CUSTOM, EqualizerPreset.matching(unknown))
    }

    @Test
    fun `matching rejects a curve of the wrong length`() {
        assertEquals(EqualizerPreset.CUSTOM, EqualizerPreset.matching(listOf(0f, 0f, 0f)))
    }

    @Test
    fun `custom is not offered as a match for itself`() {
        assertNotEquals(EqualizerPreset.BASS_BOOST, EqualizerPreset.matching(EqualizerPreset.CUSTOM.bands))
    }
}
