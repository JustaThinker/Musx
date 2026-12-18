package com.musx.player.viewmodels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class StatsInsightsTest {
    private val utc = TimeZone.getTimeZone("UTC")

    private fun timestampAt(dayOffset: Int, hourOfDay: Int): Long =
        Calendar.getInstance(utc).apply {
            set(2026, Calendar.MAY, 1 + dayOffset, hourOfDay, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun insightsDoNotDuplicateTopListsOrSummaryMetrics() {
        val timestamps = listOf(
            timestampAt(0, 22),
            timestampAt(0, 23),
            timestampAt(1, 22),
            timestampAt(1, 14),
        )
        val insights = buildListeningInsights(
            playTimestamps = timestamps,
            uniqueSongsCount = 2,
            totalPlays = 4,
            totalPlayTimeMs = 150L * 60_000L, // 2h 30m over 2 active days => 1h 15m/day
            timeZone = utc,
        )

        val titles = insights.map { it.title }
        assertEquals(listOf("Total Streams", "Daily Average", "Peak Window", "Rotation Style"), titles)
        assertFalse(titles.any { it in setOf("Top Vibe", "Top Album", "Repeat Obsession", "Discovery Volume", "Stream Time") })

        assertEquals("4 Plays", insights[0].value)
        assertEquals("Avg 2.0× per unique song", insights[0].subtitle)
        assertEquals("1h 15m", insights[1].value)
        assertEquals("Across 2 active days", insights[1].subtitle)
        assertEquals("Night Owl", insights[2].value)
        assertTrue(insights[2].subtitle.startsWith("75%"))
        assertEquals("Balanced", insights[3].value)
    }

    @Test
    fun peakWindowIsOmittedWhenNoPositiveTimestampsExist() {
        val insights = buildListeningInsights(
            playTimestamps = listOf(0L, -1L),
            uniqueSongsCount = 5,
            totalPlays = 5,
            totalPlayTimeMs = 45L * 60_000L,
            timeZone = utc,
        )

        assertEquals(listOf("Total Streams", "Daily Average", "Rotation Style"), insights.map { it.title })
        assertEquals("Explorer", insights.last().value)
    }

    @Test
    fun resolveEntryPlayedMsUsesActualListenedDurationInsteadOfSongLength() {
        assertEquals(60_000L, resolveEntryPlayedMs(60_000L))
        assertEquals(0L, resolveEntryPlayedMs(0L))
        assertEquals(0L, resolveEntryPlayedMs(-500L))
    }
}
