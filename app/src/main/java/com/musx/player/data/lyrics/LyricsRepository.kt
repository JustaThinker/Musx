package com.musx.player.data.lyrics

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Where the player gets its lyrics.
 *
 * Sources are tried in [order] — the listener's own priority list, defaulting to
 * [LyricsSource.offered]; a [hidden][LyricsSource.hidden] one is never asked,
 * whatever the saved settings say.
 *
 * Every enabled source is asked *at the same time*, but their answers are taken
 * in [order]: the loop awaits them one at a time in that sequence, so a
 * lower-priority source finishing first never preempts one still pending ahead
 * of it. Asked one after another instead, a miss on each source would cost its
 * own round trip before the next was even tried.
 *
 * A word-timed answer wins outright. Failing that, a line-timed one is taken
 * from the highest-priority source that had it — better a whole line lighting
 * up in sync than the right animation on lyrics that don't exist.
 */
object LyricsRepository {

    /** Lyrics, and which source they turned out to come from. */
    data class Result(val source: LyricsSource, val lines: List<LyricLine>)

    suspend fun lyrics(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
        sources: Set<LyricsSource> = LyricsSource.entries.toSet(),
        order: List<LyricsSource> = LyricsSource.entries,
        prioritizeSyllableSync: Boolean = false,
        isrc: String? = null,
        onSourceStarted: ((LyricsSource) -> Unit)? = null,
        onSourceCompleted: ((LyricsSource, Result?) -> Unit)? = null,
        onSourceCancelled: ((LyricsSource) -> Unit)? = null,
    ): Result? = withContext(Dispatchers.IO) {
        val sequence = (order + LyricsSource.offered)
            .distinct()
            .filter { it in sources && !it.hidden }
        if (sequence.isEmpty()) return@withContext null

        // Every source but SimpMusic is asked for a name, and the name the app
        // has is YouTube's, which is not the name anyone catalogued.
        val searchTitle = title.forLyricsSearch()
        val searchArtist = artist.artistForLyricsSearch()

        coroutineScope {
            val racing = sequence.map { source ->
                // Genius is a plain-text web scraper: it starts lazily so it is
                // only contacted when every higher-priority source has missed.
                val start = if (source == LyricsSource.GENIUS) CoroutineStart.LAZY else CoroutineStart.DEFAULT
                source to async(Dispatchers.IO, start = start) {
                    onSourceStarted?.invoke(source)
                    try {
                        val found = fetch(
                            source = source,
                            videoId = videoId,
                            title = searchTitle,
                            artist = searchArtist,
                            durationMs = durationMs,
                            album = album,
                            isrc = isrc,
                        )?.let { Result(source, it.withBackgroundVocals()) }
                        onSourceCompleted?.invoke(source, found)
                        found
                    } catch (cancelled: CancellationException) {
                        onSourceCancelled?.invoke(source)
                        throw cancelled
                    } catch (_: Exception) {
                        onSourceCompleted?.invoke(source, null)
                        null
                    }
                }
            }

            try {
                var lineSynced: Result? = null
                for ((source, job) in racing) {
                    // Whatever is already better than plain text is enough; do not
                    // pay for the scraper after it.
                    if (lineSynced != null && source == LyricsSource.GENIUS) continue
                    val found = runCatching { job.await() }.getOrNull() ?: continue
                    if (found.lines.any { it.isWordSynced }) return@coroutineScope found
                    if (!prioritizeSyllableSync && found.lines.any { it.timeMs > 0 }) {
                        return@coroutineScope found
                    }
                    if (lineSynced == null) lineSynced = found
                }
                lineSynced
            } finally {
                // Whoever lost the race is no longer worth waiting on, and
                // coroutineScope will not return while they are still running.
                racing.forEach { it.second.cancel() }
            }
        }
    }

    private suspend fun fetch(
        source: LyricsSource,
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
        isrc: String?,
    ): List<LyricLine>? = when (source) {
        LyricsSource.LRC_RED -> LrcRed.lyrics(title, artist, durationMs, isrc)
        LyricsSource.BETTER_LYRICS -> BetterLyrics.lyrics(title, artist, durationMs, album)
        LyricsSource.BETTER_LYRICS_PORTATO -> BetterLyrics.portato(title, artist, durationMs, album)
        LyricsSource.LYRICS_PLUS -> LyricsPlus.lyrics(title, artist, durationMs, album, isrc)
        LyricsSource.BINI_LYRICS -> BiniLyrics.lyrics(title, artist, durationMs, album, isrc)?.lines
        LyricsSource.UNISON -> Unison.lyrics(title, artist, durationMs, album)
        LyricsSource.SIMP_MUSIC -> SimpMusicLyrics.lyrics(videoId, durationMs)
        LyricsSource.YOUTUBE_TRANSCRIPT -> YouTubeTranscriptLyrics.lyrics(videoId)
        LyricsSource.YOUTUBE_MUSIC -> YouTubeMusicLyrics.lyrics(videoId)
        LyricsSource.LRCLIB -> LrcLib.lyrics(title, artist, durationMs)
        LyricsSource.MUSIXMATCH -> Musixmatch.lyrics(title, artist, durationMs)
        LyricsSource.PAXSENIX -> PaxSenix.lyrics(title, artist, durationMs, album)
        LyricsSource.PAXSENIX_SPOTIFY -> PaxSenix.spotifyLyrics(title, artist, durationMs)
        LyricsSource.PAXSENIX_MUSIXMATCH -> PaxSenix.musixmatchLyrics(title, artist, durationMs)
        LyricsSource.KUGOU -> KuGou.lyrics(title, artist, durationMs, album)
        LyricsSource.GENIUS -> Genius.lyrics(title, artist)
    }
}
