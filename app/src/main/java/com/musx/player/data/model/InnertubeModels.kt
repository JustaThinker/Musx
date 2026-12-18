package com.musx.player.data.model

/** Browse page types from InnerTube. */
enum class BrowseType { ALBUM, ARTIST, PLAYLIST, OTHER }

/** A card linking to a browse page (artist, album, playlist). */
data class BrowseItem(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val type: BrowseType,
)

/** A single row in a search result list. */
sealed interface SearchResult {
    /** A playable track. */
    data class Track(val song: Song) : SearchResult
    /** The promoted top-result track on an All-tab search. */
    data class TopTrack(val song: Song) : SearchResult
    /** An artist, album or playlist card. */
    data class Browse(val item: BrowseItem) : SearchResult

    fun identityKey(): String = when (this) {
        is Track -> "v:${song.videoId}"
        is TopTrack -> "v:${song.videoId}"
        is Browse -> "b:${item.browseId}"
    }
}

/** A single Mood or Genre navigation button. */
data class MoodGenre(
    val title: String,
    val browseId: String,
    val params: String?,
    val stripeColor: Long?,
)

/** A section of Mood/Genre buttons on the Explore page. */
data class MoodGenreSection(
    val title: String,
    val items: List<MoodGenre>,
)

/** Subscription state of an artist channel. */
data class SubscriptionState(
    val subscribed: Boolean,
    val channelId: String,
)

/** Like/dislike state of a track. */
enum class LikeStatus { LIKE, INDIFFERENT, DISLIKE }

/** A user's editable playlist in their library. */
data class UserPlaylist(
    val id: String,
    val title: String,
    val thumbnailUrl: String?,
    val trackCount: Int,
    val isEditable: Boolean,
)

/** Context menu data for a track. */
data class SongMenu(
    val song: Song,
    val likeStatus: LikeStatus?,
    val feedbackTokenLike: String?,
    val feedbackTokenDislike: String?,
    val feedbackTokenRemoveFromHistory: String?,
    val shareUrl: String?,
    val editablePlaylistId: String?,
)

/** Result of browsing a YouTube category, mood/genre, topic or feed (matching SonicSpace). */
data class BrowseResult(
    val title: String?,
    val items: List<ShelfItem>,
)
