# Musx

**Sound, in motion.**

Musx is an Android music client built on YouTube Music. It streams, it plays
local files, it keeps your library — and underneath all of that it does audio
work most players never attempt: beat tracking, transition-aware mixing, a
real-time equalizer and a per-track loudness chain.

The name is the brief. *Musx* — music, with the signal still moving through it.

---

## Identity

Most music clients pick one visual idea and stop. Two well-known references sit
at either end: **BitChord** is strictly monochrome and still; **SonicSpace**
follows the album artwork. Musx is built around *motion* instead — the same idea
the audio engine embodies.

The signature is **Aurora**: a violet-to-cyan sweep that reads as a waveform
caught mid-motion. It is the only colour in an otherwise monochrome system, and
that restraint is what makes it recognisable.

| Token | Value | Meaning |
| :--- | :--- | :--- |
| `AuroraViolet` | `#7C5CFF` | Where the sweep starts |
| `AuroraCyan` | `#35D6ED` | Where it resolves |
| `AuroraRose` | `#FF6B9D` | Warm third stop, brand marks only |

Surfaces stay black and white. Aurora is used for one job: marking what is
**alive** — the current track, the active filter, playback progress, a playing
indicator. It is never a background, never a large fill, never body text.

The full system lives in
[`ui/theme/Identity.kt`](app/src/main/java/com/musx/player/ui/theme/Identity.kt)
and is documented in [`docs/DESIGN.md`](docs/DESIGN.md).

---

## What it does

**Playback**
- YouTube Music streaming with no ads, plus a local file library
- Media3 / ExoPlayer with a proper foreground media session
- Gapless queue with shuffle history, repeat modes and queue tiers
  (context tracks, user-queued tracks, autoplay refills)
- Offline audio cache with an LRU evictor
- Crossfade and smart-fade transitions

**Audio**
- 10-band graphic equalizer with 17 presets and a custom curve
- Bass boost, virtualizer, spatial audio processing
- Per-track loudness normalisation with a peak limiter
- PCM output modes: 16-bit and 32-bit float
- Bit-perfect output paths for USB DACs
- On-device beat tracking (ONNX) for automix transitions and loop mixing

**Library & discovery**
- Home feed with dynamic chips and pagination
- Mood & genre exploration
- Search with per-type filters and continuation
- Favorites, listening history, and user playlists
- Smart playlists: liked, most played, recently added, forgotten favorites

**Lyrics**
- LRC parsing with word- and syllable-level timing
- Provider chain: LRCLIB and YouTube Music captions
- Per-track timing offset calibration

**Integrations**
- Last.fm and ListenBrainz scrobbling
- Discord Rich Presence
- Spotify and Google account connections

---

## Architecture

```
app/src/main/java/com/musx/player/
├── App.kt                    Application + image loader
├── MainActivity.kt           Single activity, wires the object graph
├── data/
│   ├── innertube/            YouTube Music client and parser
│   ├── lyrics/               LRC parsing, providers, timing
│   ├── model/                Pure data models
│   ├── repository/           Preferences, auth, YouTube access
│   └── scrobbling/           Last.fm, ListenBrainz, scrobble dispatch
├── playback/                 Media3 service, queue, DSP chain
│   └── smart/                Beat tracking, transition policy, automix
├── ui/
│   ├── component/            Reusable Compose components
│   ├── player/               Player-specific surfaces
│   ├── screen/               Full screens
│   └── theme/                Colors, type, shape, spacing, identity
└── viewmodels/               Screen and feature state holders
```

App-facing copy and accessibility labels are centralized in
[`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml) for
Android resource localization.

**Stack:** Kotlin · Jetpack Compose · Material 3 · Media3 · Coil 3 · Ktor ·
kotlinx.serialization · Haze · ONNX Runtime

---

## Building

```bash
./gradlew :app:assembleDebug
```

Requires JDK 17+ and Android SDK 37. `minSdk` is 26, `targetSdk` is 36.

---

## Design principles

1. **Audio first.** The DSP chain is the differentiating work; the UI exists to
   expose it clearly, not to decorate it.
2. **One accent.** A single identity colour used only for live state.
3. **No decoration without meaning.** Motion and colour communicate state.
4. **Local by default.** Preferences and library state stay on device; backups
   are explicit and versioned.

---

## Licence

GPL-3.0. Musx is an independent client and is not affiliated with, endorsed by,
or connected to Google or YouTube.
