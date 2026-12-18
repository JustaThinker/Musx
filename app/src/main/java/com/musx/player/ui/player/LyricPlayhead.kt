package com.musx.player.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.abs

/**
 * The song position, ticking every frame.
 *
 * The player reports where it is every 250 ms, which is fine for a scrubber and
 * far too coarse for a highlight that has to keep up with a singer — and it is
 * what made the lyrics here lag by up to a quarter second and the word sweep
 * advance in four visible steps a second. This runs a clock on the frames in
 * between and lets the readings steer it: [LyricClock].
 *
 * Returned as state rather than a plain value on purpose: read inside a draw
 * lambda (or a `derivedStateOf`), only the draw phase re-runs each frame. Read in
 * composition, the whole line would recompose sixty times a second.
 */
@Composable
fun rememberLyricClock(
    /** Changing this starts a new run — the words must not glide across a track change. */
    trackKey: Any?,
    /** The player's latest reading, already adjusted by any lyrics offset. */
    positionMs: Long,
    isPlaying: Boolean,
): MutableLongState {
    val clock = remember(trackKey) { mutableLongStateOf(positionMs) }
    val engine = remember(trackKey) { LyricClock(positionMs) }

    // When the current reading was taken, on the System.nanoTime clock. Dated at
    // the effect rather than where the value is read, so a frame that is busy
    // does not make an old reading look new.
    val sampledAtNanos = remember(trackKey) { mutableLongStateOf(0L) }
    val currentPosition by rememberUpdatedState(positionMs)
    LaunchedEffect(trackKey, positionMs) {
        sampledAtNanos.longValue = System.nanoTime()
    }

    // Not moving: each reading is the truth, including a seek made while paused.
    if (!isPlaying) {
        LaunchedEffect(engine, positionMs) {
            engine.hold(positionMs, nanosToMs(System.nanoTime()))
            clock.longValue = positionMs
        }
    }

    // Gated on playing: the loop asks for a frame, writes a value that
    // invalidates a drawing, and is handed the next frame for it — a request to
    // render continuously for as long as it runs. Right for a lyric being read,
    // wrong for a paused player.
    LaunchedEffect(engine, trackKey, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        engine.restart()
        while (true) {
            withFrameNanos { frameNanos ->
                // Readings are stamped on the System.nanoTime clock. The frame
                // time is that clock too wherever it is a vsync stamp, and is
                // preferred for being evenly spaced; anywhere it is not, the two
                // are seconds apart and the real clock is used instead.
                val system = System.nanoTime()
                val now = if (abs(system - frameNanos) < SAME_CLOCK_NANOS) frameNanos else system
                val sampledAt = sampledAtNanos.longValue
                clock.longValue = engine.frame(
                    nowMs = nanosToMs(now),
                    reportedMs = currentPosition,
                    sampledAtMs = if (sampledAt > 0L) nanosToMs(sampledAt) else Double.NaN,
                    discontinuity = trackKey?.hashCode()?.toLong() ?: 0L,
                )
            }
        }
    }
    return clock
}

private fun nanosToMs(nanos: Long): Double = nanos / 1_000_000.0

/** A frame time this close to [System.nanoTime] is on the same clock. */
private const val SAME_CLOCK_NANOS = 250_000_000L
