package com.musx.player.data.model

/**
 * Where a search is sent.
 *
 * The two catalogues answer completely different requests — YouTube through
 * InnerTube, JioSaavn through its public `api.php` and always songs only — so
 * the choice is part of the search, not a display preference: it decides which
 * request runs, which filters exist, and which results can be played.
 */
enum class SearchSource(val label: String, val placeholder: String) {
    YOUTUBE("YouTube", "Search YouTube Music"),
    JIOSAAVN("JioSaavn", "Search JioSaavn");

    /** JioSaavn only answers with songs, so YouTube's category filters do not apply. */
    val hasCategoryFilters: Boolean get() = this == YOUTUBE
}

/**
 * Filter categories for YouTube Music searches.
 *
 * [params] is the InnerTube `params` blob: base64 of a protobuf that tells the
 * server which search tab to answer with. It must be sent as base64 — these
 * values used to be stored percent-encoded (`%3D` instead of `=`), which is not
 * valid base64, so the server silently ignored the filter and every tab
 * returned the unfiltered "All" page. Keep them decoded here.
 */
enum class SearchFilter(val label: String, val params: String? = null) {
    ALL("All"),
    SONGS("Songs", "EgWKAQIIAWoKEAkQBRAKEAMQBA=="),
    VIDEOS("Videos", "EgWKAQIQAWoKEAkQChAFEAMQBA=="),
    ALBUMS("Albums", "EgWKAQIYAWoKEAkQChAFEAMQBA=="),
    ARTISTS("Artists", "EgWKAQIgAWoKEAkQChAFEAMQBA=="),
    FEATURED_PLAYLISTS("Featured Playlists", "EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ="),
    COMMUNITY_PLAYLISTS("Community Playlists", "EgeKAQQoAEABagoQAxAEEAoQCRAF"),
}

/**
 * Detailed representation of a browsed page (album, artist, playlist, or topic).
 */
data class DetailPage(
    val browseId: String,
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val songs: List<Song> = emptyList(),
    val shelves: List<HomeShelf> = emptyList(),
    val type: BrowseType = BrowseType.OTHER,
    val continuation: String? = null,
)

/**
 * Artist discography and metadata page.
 */
data class ArtistPage(
    val id: String,
    val name: String,
    val bio: String? = null,
    val bannerUrl: String? = null,
    val avatarUrl: String? = null,
    val subscribers: String? = null,
    val topSongs: List<Song> = emptyList(),
    val albums: List<BrowseItem> = emptyList(),
    val singles: List<BrowseItem> = emptyList(),
    val featuredPlaylists: List<BrowseItem> = emptyList(),
    val videos: List<Song> = emptyList(),
    val similarArtists: List<BrowseItem> = emptyList(),
    val isSubscribed: Boolean = false,
)

/**
 * Album details and tracks.
 */
data class AlbumPage(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val artistAvatarUrl: String? = null,
    val year: String? = null,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val songs: List<Song> = emptyList(),
    val otherVersions: List<BrowseItem> = emptyList(),
    val relatedAlbums: List<BrowseItem> = emptyList(),
    val isBookmarked: Boolean = false,
)

/**
 * Remote or local playlist details.
 */
data class PlaylistPage(
    val id: String,
    val title: String,
    val author: String? = null,
    val authorId: String? = null,
    val thumbnailUrl: String? = null,
    val description: String? = null,
    val songCount: Int = 0,
    val songs: List<Song> = emptyList(),
    val relatedPlaylists: List<BrowseItem> = emptyList(),
    val continuation: String? = null,
    val isEditable: Boolean = false,
    val isBookmarked: Boolean = false,
)

/**
 * Listening statistics and analytics data.
 */
data class ListeningStatsData(
    val totalPlayTimeMs: Long = 0L,
    val totalSongsPlayed: Int = 0,
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topTracks: List<Pair<Song, Int>> = emptyList(),
    val dailyPlayCount: Map<String, Int> = emptyMap(),
)

/**
 * Automatic smart playlist types.
 */
enum class AutoPlaylistType(val displayName: String) {
    LIKED("Liked Songs"),
    DOWNLOADED("Downloaded Songs"),
    MOST_PLAYED("Most Played"),
    RECENTLY_ADDED("Recently Added"),
    FORGOTTEN("Forgotten Favorites"),
}
