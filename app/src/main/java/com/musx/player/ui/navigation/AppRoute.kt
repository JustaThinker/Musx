package com.musx.player.ui.navigation

/**
 * The four top-level destinations.
 *
 * A tab is not a route: it is the floor of the stack. Everything else is an
 * [Overlay] pushed on top of whichever tab is current. That split is what makes
 * back navigation predictable — see [AppNavigator].
 */
enum class MusxTab {
    EXPLORE,
    SEARCH,
    LIBRARY,
    STATS,
}

/** What kind of release page an [Overlay.Detail] represents. */
enum class DetailKind {
    ALBUM,
    ARTIST,
    PLAYLIST,
    OTHER,
}

/**
 * A page pushed over the current tab.
 *
 * These used to be independent `Boolean` flags in `AppUi` — `isHistoryVisible`,
 * `isSearchResultsVisible`, `settingsSection` — with one `BackHandler` each and
 * every handler guessing from the others whether its page was the one on top.
 * Two pages could be open at once, and back could close the page underneath.
 * As a stack, only the top page is ever visible and back is unambiguous.
 */
sealed interface Overlay {

    /** Full Settings page, opened from the profile menu or dialog. */
    data object Settings : Overlay

    /** Listening history. */
    data object History : Overlay

    /** History and live suggestions, opened by tapping the search bar. */
    data object SearchHistory : Overlay

    /** Results for the active search query. */
    data object SearchResults : Overlay

    /** One category of Settings, opened from its row on the Settings page. */
    data class SettingsSection(val id: String) : Overlay

    /** An album, artist or playlist page. */
    data class Detail(
        val browseId: String,
        val title: String,
        val kind: DetailKind = DetailKind.OTHER,
        val thumbnailUrl: String? = null,
        val subtitle: String? = null,
    ) : Overlay

    /** A YouTube category, mood/genre, or topic browse grid (matching SonicSpace). */
    data class YouTubeBrowse(
        val browseId: String,
        val title: String,
        val params: String? = null,
    ) : Overlay

    /** Credentials for the SMB, WebDAV and JioSaavn libraries. */
    data object RemoteSources : Overlay

    /** The contents of one remote library. */
    data class RemoteBrowse(val source: com.musx.player.data.model.RemoteSource) : Overlay

    /** The Listen Together / Party room. */
    data object ListenTogether : Overlay

    /** Full vertical grid for a Library shelf's "Show all" action. */
    data class LibraryShowAll(
        val shelf: com.musx.player.data.model.HomeShelf,
        val isPlaylists: Boolean = false,
    ) : Overlay

    /** Dedicated Artist page powered by ArtistViewModel. */
    data class Artist(
        val artistId: String,
        val name: String,
        val thumbnailUrl: String? = null,
        val subtitle: String? = null,
    ) : Overlay

    /** Dedicated Album page powered by AlbumViewModel. */
    data class Album(
        val albumId: String,
        val title: String,
        val artist: String = "",
        val thumbnailUrl: String? = null,
    ) : Overlay

    /** Dedicated Online Playlist page powered by OnlinePlaylistViewModel. */
    data class OnlinePlaylist(
        val playlistId: String,
        val title: String,
        val author: String? = null,
        val thumbnailUrl: String? = null,
    ) : Overlay

    /** Dedicated Local Room Playlist page powered by LocalPlaylistViewModel. */
    data class LocalPlaylist(
        val playlistId: String,
        val title: String,
    ) : Overlay

    /** Offline downloaded tracks page powered by DownloadLibraryViewModel. */
    data object Downloads : Overlay

    /** Cached streamed tracks page powered by CachePlaylistViewModel. */
    data object CacheFolder : Overlay

    /** Top charts page powered by ChartsViewModel. */
    data object Charts : Overlay

    /** New releases page powered by NewReleaseViewModel. */
    data object NewReleases : Overlay

    /** Launcher app icon chooser ported from SonicSpace. */
    data object AppIcon : Overlay
}

/**
 * Stable visual destination rendered inside [com.musx.player.ui.AppUi]'s
 * animated content switcher, mirroring BitChord's `AppDestination`.
 */
sealed interface AppDestination {
    val key: String

    data class Tab(val tab: com.musx.player.ui.component.BottomTab) : AppDestination {
        override val key: String get() = "tab:${tab.name}"
    }

    data class Detail(val browseId: String) : AppDestination {
        override val key: String get() = "detail:$browseId"
    }

    data class Route(val overlay: Overlay) : AppDestination {
        override val key: String
            get() = when (overlay) {
                Overlay.Settings -> "overlay:settings"
                Overlay.History -> "overlay:history"
                Overlay.SearchHistory -> "overlay:search_history"
                Overlay.SearchResults -> "overlay:search_results"
                is Overlay.SettingsSection -> "overlay:settings_section:${overlay.id}"
                is Overlay.Detail -> "overlay:detail:${overlay.browseId}"
                is Overlay.YouTubeBrowse -> "overlay:yt_browse:${overlay.browseId}:${overlay.params.orEmpty()}"
                Overlay.RemoteSources -> "overlay:remote_sources"
                is Overlay.RemoteBrowse -> "overlay:remote_browse:${overlay.source.name}"
                Overlay.ListenTogether -> "overlay:listen_together"
                is Overlay.LibraryShowAll -> "overlay:library_show_all:${overlay.shelf.title}:${overlay.isPlaylists}"
                is Overlay.Artist -> "overlay:artist:${overlay.artistId}"
                is Overlay.Album -> "overlay:album:${overlay.albumId}"
                is Overlay.OnlinePlaylist -> "overlay:online_playlist:${overlay.playlistId}"
                is Overlay.LocalPlaylist -> "overlay:local_playlist:${overlay.playlistId}"
                Overlay.Downloads -> "overlay:downloads"
                Overlay.CacheFolder -> "overlay:cache_folder"
                Overlay.Charts -> "overlay:charts"
                Overlay.NewReleases -> "overlay:new_releases"
                Overlay.AppIcon -> "overlay:app_icon"
            }
    }
}
