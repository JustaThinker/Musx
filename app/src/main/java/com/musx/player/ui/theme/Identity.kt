package com.musx.player.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * The Musx identity.
 *
 * Most music clients pick one metaphor and stop: BitChord is monochrome and
 * still, SonicSpace follows the album art. Musx is built around *motion* —
 * the app already carries genuinely unusual audio work (beat tracking, lo-pass
 * transitions, loop mixing), and the visual language should say so.
 *
 * The signature is **Aurora**: a violet-to-cyan sweep that reads as a waveform
 * caught mid-motion. It is the one colour in an otherwise monochrome system,
 * which is what makes it identifiable — a single accent used for "this is
 * alive" (now playing, active filters, progress) and nothing else.
 *
 * Rules of use:
 *  - Base surfaces stay black/white. Aurora never fills a large area.
 *  - [aurora] marks active/playing state. [auroraFull] is reserved for the
 *    brand mark and transition moments, never for body text.
 *  - Never use Aurora behind text without contrast checking; prefer it as a
 *    stroke, an indicator, or a thin progress fill.
 */
object MusxIdentity {

    const val NAME = "Musx"
    const val WORDMARK = "MUSX"
    const val TAGLINE = "Sound, in motion."

    // ── Aurora ────────────────────────────────────────────────────────────

    /** Primary brand hue: the violet the aurora starts from. */
    val AuroraViolet = Color(0xFF7C5CFF)

    /** Midpoint: the cyan the aurora resolves into. */
    val AuroraCyan = Color(0xFF35D6ED)

    /** Warm third stop, only for the full brand sweep. */
    val AuroraRose = Color(0xFFFF6B9D)

    /** Two-stop sweep for active state, progress fills and indicators. */
    val auroraStops: List<Color> = listOf(AuroraViolet, AuroraCyan)

    /** Three-stop sweep, for the wordmark and celebratory transitions only. */
    val auroraFullStops: List<Color> = listOf(AuroraViolet, AuroraCyan, AuroraRose)

    /** The working gradient. */
    val aurora: Brush get() = Brush.linearGradient(auroraStops)

    /** The brand gradient. Use sparingly. */
    val auroraFull: Brush get() = Brush.linearGradient(auroraFullStops)

    // ── Flat aliases, for wiring into MusxColors ──────────────────────────

    val AuroraStart = AuroraViolet
    val AuroraMid = AuroraCyan
    val AuroraEnd = AuroraRose

    // ── Motion ────────────────────────────────────────────────────────────

    /** Standard easing duration, in milliseconds, for identity motion. */
    const val MotionQuickMs = 180
    const val MotionStandardMs = 280
    const val MotionExpressiveMs = 420
}
