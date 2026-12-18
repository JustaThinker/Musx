package com.musx.player.di

import android.app.Application
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.repository.AuthStore
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.playback.PlayerManager
import com.musx.player.viewmodels.MusxViewModelFactory

/**
 * The application-scoped object graph.
 *
 * Musx has no DI framework, and adding one is a build-file change that also
 * drags in annotation processing. This is the smallest thing that fixes the
 * three problems the hand-written wiring in `MainActivity` caused:
 *
 *  1. **A second PlayerManager.** `MainViewModel`'s default parameter built its
 *     own `PlayerManager`, which opens its own `MediaController` against the
 *     playback service. Two controllers, one player.
 *
 *  2. **Playback dying on rotation.** `MainActivity.onDestroy` released the
 *     player, so every configuration change tore down the media session. A
 *     controller tied to the process — not to an Activity — is the correct
 *     lifetime.
 *
 *  3. **A repository per ViewModel.** Each ViewModel default-constructed its own
 *     [PreferencesRepository] and [YouTubeRepository], so preference writes and
 *     stream caches were not shared.
 *
 * Everything is lazy: constructing the graph on first use keeps application
 * start-up cheap, and the player is only connected when a screen asks for it.
 */
class MusxGraph(val application: Application) {

    val preferences: PreferencesRepository by lazy { PreferencesRepository(application) }

    /** The durable library: songs, favorites, play history, playlists, EQ curves. */
    val database: MusxDatabase by lazy { MusxDatabase.get(application) }

    val library: LibraryRepository by lazy { LibraryRepository(database) }

    val authStore: AuthStore by lazy { AuthStore(application) }

    val youTube: YouTubeRepository by lazy { YouTubeRepository(preferences) }

    val player: PlayerManager by lazy {
        PlayerManager(application, preferences, youTube, library)
    }

    /** Factory handed to `viewModel(factory = ...)` at call sites. */
    val viewModelFactory: MusxViewModelFactory by lazy {
        MusxViewModelFactory(
            app = application,
            preferencesRepository = preferences,
            youTubeRepository = youTube,
            playerManager = player,
            authStore = authStore,
            libraryRepository = library,
        )
    }
}
