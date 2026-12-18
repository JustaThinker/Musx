package com.musx.player.data.model

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

/** UI State wrapper for async content loading. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

/** How a shelf's items are laid out in the feed. */
enum class ShelfLayout {
    /** Square cards in one scrolling row. */
    CARDS,
    /** Track rows, four to a column — Quick picks, Listen again, Recents. */
    LIST,
    /** Widescreen cards for music videos. */
    VIDEO,
}

/** A card in a home-feed carousel. */
data class ShelfItem(
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val videoId: String?,
    val browseId: String?,
    val isVideo: Boolean = false,
    val isYouTubeUpload: Boolean = false,
)

/** A section/shelf of items on the home screen. */
data class HomeShelf(
    val title: String,
    val items: List<ShelfItem>,
    val subtitle: String = "",
    val moreBrowseId: String? = null,
    val moreParams: String? = null,
    val layout: ShelfLayout = ShelfLayout.CARDS,
)

/** Dynamic mood/genre/category chip from YouTube Music home feed. */
data class HomeChip(
    val title: String,
    val browseId: String = "FEmusic_home",
    val params: String? = null,
    val isSelected: Boolean = false,
)

/** Full home feed data including dynamic chips and shelves. */
data class HomeFeedData(
    val chips: List<HomeChip> = emptyList(),
    val shelves: List<HomeShelf> = emptyList(),
    val continuation: String? = null,
)

/** Signed-in YouTube Music library shelves (Playlists, Albums, Artists, Subscriptions, Podcasts). */
data class LibraryPage(
    val shelves: List<HomeShelf> = emptyList(),
)

enum class LibrarySort(val displayName: String) {
    DEFAULT("Default"),
    TITLE_ASC("Title (A–Z)"),
    TITLE_DESC("Title (Z–A)"),
}

data class WatchTarget(
    val playlistId: String,
    val videoId: String? = null,
    val params: String? = null,
)

enum class TopPickKind {
    LATEST_RELEASE,
    PERSONAL_STATION,
    MOOD,
    ARTIST_AND_SIMILAR,
    FEATURED_ARTIST,
    NEW_RELEASE_MIX,
    DISCOVERY_STATION,
}

enum class TopPickMood(val params: String, val title: String, val subtitle: String) {
    ENERGY("ENERGIZE", "Energize", "Get your energy boost"),
    RELAX("CHILL", "Relax", "Unwind and de-stress"),
    FEELING_BLUE("SAD", "Feeling Blue", "Melancholic melodies"),
    FEEL_GOOD("FEEL_GOOD", "Feel Good", "Upbeat happy tracks"),
    FOCUS("FOCUS", "Focus", "Deep concentration"),
    HEARTBREAK("HEARTBREAK", "Heartbreak", "Songs for healing"),
    LOVE("ROMANCE", "Romance", "Love and intimacy"),
    CHILL("CHILL", "Chill Out", "Laidback vibes"),
    WORKOUT("WORKOUT", "Workout", "Power your session"),
    PARTY("PARTY", "Party", "Celebration & dance"),
}

data class TopPick(
    val kind: TopPickKind,
    val title: String = "",
    val subtitle: String = "",
    val artistName: String? = null,
    val artistBrowseId: String? = null,
    val images: List<String> = emptyList(),
    val browseId: String? = null,
    val watch: WatchTarget? = null,
    val mood: TopPickMood? = null,
)

/** Item for Daily Discover recommendation carousel. */
data class DailyDiscoverItem(
    val seed: Song,
    val song: Song,
    val reason: String = "",
)

/** Grouped recommendations based on an artist, album, or track. */
data class SimilarRecommendation(
    val title: String,
    val eyebrow: String = "Similar to",
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val browseId: String? = null,
    val isArtistsShelf: Boolean = false,
    val items: List<ShelfItem> = emptyList(),
)

/** Item for Speed Dial 3x3 pinned & quick access grid. */
data class SpeedDialItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val isPinned: Boolean = false,
    val isVideo: Boolean = false,
    val song: Song? = null,
)

fun localizeShelfTitle(title: String): String {
    val trimmed = title.trim()
    return when {
        trimmed.equals("Recents", ignoreCase = true) ||
            trimmed.equals("Recently played", ignoreCase = true) -> "Recents"
        trimmed.equals("Quick picks", ignoreCase = true) -> "Quick picks"
        trimmed.equals("Listen again", ignoreCase = true) -> "Listen again"
        trimmed.equals("Featured playlists for you", ignoreCase = true) -> "Featured playlists for you"
        trimmed.equals("Top music videos", ignoreCase = true) -> "Top music videos"
        trimmed.equals("Trending", ignoreCase = true) -> "Trending"
        trimmed.equals("Charts", ignoreCase = true) -> "Top Charts"
        trimmed.equals("New releases", ignoreCase = true) -> "New releases"
        else -> title
    }
}

fun localizeShelfSubtitle(subtitle: String): String = subtitle.trim()

fun localizeCardSubtitle(subtitle: String): String = subtitle.trim()

private val NON_MUSIC_WORD = Regex("""\b(podcast|podcasts|episode|episodes|audiobook|audiobooks)\b""", RegexOption.IGNORE_CASE)

/** Filters out podcast/non-music shelves and items when [filterNonMusicAudio] is enabled. */
fun List<HomeShelf>.withoutNonMusicAudio(): List<HomeShelf> = mapNotNull { shelf ->
    if (NON_MUSIC_WORD.containsMatchIn(shelf.title) || NON_MUSIC_WORD.containsMatchIn(shelf.subtitle)) {
        return@mapNotNull null
    }
    val items = shelf.items.filterNot { NON_MUSIC_WORD.containsMatchIn(it.subtitle) }
    if (items.isEmpty()) null else shelf.copy(items = items)
}

private val AI_GENERATED_PATTERN = Regex(
    """(?:\b(?:ai\s*(?:covers?|generated|versions?|remix(?:es)?|songs?|music|tracks?|voices?|vocals?|mashups?|edits?|mix(?:es)?|tributes?|artists?)|made\s+with\s+ai|created\s+with\s+ai|suno(?:\s+ai)?|udio(?:\s+ai)?|tommymuzzic|gtavi|grand\s+theft\s+auto\s+vi)\b|(?:\(|\[)\s*(?:ai|a\.i\.)\s*(?:\)|\]))""",
    RegexOption.IGNORE_CASE,
)

private val YOUTUBE_VIEWS_BADGE = Regex("""\b\d[\d,.]*\s*[KMB]?\s*views\b""", RegexOption.IGNORE_CASE)

fun isAiGeneratedLabel(title: String, subtitle: String = ""): Boolean =
    AI_GENERATED_PATTERN.containsMatchIn(title) ||
        AI_GENERATED_PATTERN.containsMatchIn(subtitle)

fun isYouTubeUploadLabel(subtitle: String): Boolean =
    YOUTUBE_VIEWS_BADGE.containsMatchIn(subtitle)

/** Filters out AI-generated tracks, covers, and shelves when enabled. */
fun List<HomeShelf>.withoutAiContent(): List<HomeShelf> = mapNotNull { shelf ->
    if (isAiGeneratedLabel(shelf.title, shelf.subtitle)) return@mapNotNull null
    val items = shelf.items.filterNot { isAiGeneratedLabel(it.title, it.subtitle) }
    if (items.isEmpty()) null else shelf.copy(items = items)
}

/** Filters out user-generated YouTube uploads and view-count clips when enabled. */
fun List<HomeShelf>.withoutYouTubeUploads(): List<HomeShelf> = mapNotNull { shelf ->
    val items = shelf.items.filterNot { it.isYouTubeUpload || isYouTubeUploadLabel(it.subtitle) }
    if (items.isEmpty()) null else shelf.copy(items = items)
}

/** These shelves without their music videos, and without any shelf that leaves empty. */
fun List<HomeShelf>.withoutVideos(): List<HomeShelf> = mapNotNull { shelf ->
    if (shelf.layout == ShelfLayout.VIDEO) return@mapNotNull null
    val items = shelf.items.filterNot { it.isVideo }
    if (items.isEmpty()) null else shelf.copy(items = items)
}

/** Shelf titles that are explicitly music-video rails. */
private val VIDEO_SHELF_WORD = Regex("""\bvideo\b""", RegexOption.IGNORE_CASE)

fun isVideoShelfTitle(title: String): Boolean = VIDEO_SHELF_WORD.containsMatchIn(title)

fun shelfLayoutFor(title: String, items: List<ShelfItem>, fromList: Boolean): ShelfLayout {
    if (items.isEmpty()) return ShelfLayout.CARDS
    // A rail is a video rail when the shelf says it is one. This used to be
    // inferred from the items themselves (`isVideo` counted against the real
    // row type), so a song chart whose thumbnails happen to be 16:9 was turned
    // into a video rail — which also hid it from the Songs category.
    if (isVideoShelfTitle(title)) return ShelfLayout.VIDEO
    // A rail whose rows are all videos is a video rail whatever it is called —
    // YouTube's "Trending" is one, and it used to render as square song cards
    // cropping its widescreen artwork. Only an explicit video row counts here;
    // this is not the old aspect-ratio guess that mislabelled song charts.
    if (items.all { it.isVideo }) return ShelfLayout.VIDEO
    val first = items.first()
    if (fromList && first.videoId != null) return ShelfLayout.LIST
    if (title.trim().equals("Listen again", ignoreCase = true)) return ShelfLayout.LIST
    return ShelfLayout.CARDS
}

fun List<HomeShelf>.withoutRepeatsOf(existing: List<HomeShelf>): List<HomeShelf> {
    val shown = existing.toMutableList()
    return filter { shelf ->
        val keys = shelf.repeatKeys()
        val repeat = keys.isNotEmpty() && shown.any { other ->
            val otherKeys = other.repeatKeys()
            if (otherKeys.isEmpty()) return@any false
            val shared = otherKeys.count { it in keys }
            shared > 0 && shared >= REPEAT_SHELF_SHARE * minOf(keys.size, otherKeys.size)
        }
        if (!repeat) shown += shelf
        !repeat
    }
}

private const val REPEAT_SHELF_SHARE = 0.6

/**
 * Identity of the things a shelf shows.
 *
 * This used to look only at `browseId`, so two video rails — whose items are
 * watch links with no browse id — produced empty key sets and were never seen
 * as repeats. That is how "Music videos" and "New music videos" both sat in the
 * feed with the same clips.
 */
private fun HomeShelf.repeatKeys(): Set<String> =
    items.mapNotNullTo(HashSet()) { it.browseId ?: it.videoId }

/** True when a YouTube Music [browseId] represents a playlist, mix, radio, or Liked Music feed. */
fun isPlaylistBrowseId(browseId: String): Boolean =
    browseId.startsWith("VL") ||
        browseId.startsWith("PL") ||
        browseId.startsWith("RDCLAK") ||
        browseId.startsWith("RDAMPL") ||
        browseId.startsWith("RDAO") ||
        browseId.startsWith("RDEM") ||
        browseId.startsWith("OLAK5uy_") ||
        browseId == "FEmusic_liked_videos" ||
        browseId == "LM"
