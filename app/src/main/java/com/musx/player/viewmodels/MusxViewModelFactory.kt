package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.repository.AuthStore
import com.musx.player.data.repository.PreferencesRepository
import com.musx.player.data.repository.YouTubeRepository
import com.musx.player.playback.PlayerManager

/**
 * Constructs the active Musx ViewModels from shared, long-lived dependencies.
 */
class MusxViewModelFactory(
    private val app: Application,
    private val preferencesRepository: PreferencesRepository,
    private val youTubeRepository: YouTubeRepository,
    private val playerManager: PlayerManager,
    private val authStore: AuthStore = AuthStore(app),
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app)),
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(app, youTubeRepository, preferencesRepository, playerManager, authStore)

            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(app, youTubeRepository, preferencesRepository, libraryRepository)

            modelClass.isAssignableFrom(MoodAndGenresViewModel::class.java) ->
                MoodAndGenresViewModel(app)

            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(app, youTubeRepository, preferencesRepository)

            modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
                LibraryViewModel(app, preferencesRepository, youTubeRepository, libraryRepository)

            modelClass.isAssignableFrom(LocalPlaylistViewModel::class.java) ->
                LocalPlaylistViewModel(app, libraryRepository)

            modelClass.isAssignableFrom(AccountViewModel::class.java) ->
                AccountViewModel(app, authStore, preferencesRepository, youTubeRepository)

            modelClass.isAssignableFrom(LyricsMenuViewModel::class.java) ->
                LyricsMenuViewModel(app, youTubeRepository, preferencesRepository)

            modelClass.isAssignableFrom(StatsViewModel::class.java) ->
                StatsViewModel(app, preferencesRepository, libraryRepository)

            modelClass.isAssignableFrom(CachePlaylistViewModel::class.java) ->
                CachePlaylistViewModel(app, preferencesRepository)

            modelClass.isAssignableFrom(AlbumViewModel::class.java) ->
                AlbumViewModel(app, preferencesRepository)

            modelClass.isAssignableFrom(ArtistViewModel::class.java) ->
                ArtistViewModel(app, youTubeRepository, preferencesRepository)

            modelClass.isAssignableFrom(ChartsViewModel::class.java) ->
                ChartsViewModel(app, youTubeRepository)

            modelClass.isAssignableFrom(NewReleaseViewModel::class.java) ->
                NewReleaseViewModel(app, youTubeRepository)

            modelClass.isAssignableFrom(YouTubeBrowseViewModel::class.java) ->
                YouTubeBrowseViewModel(app)

            modelClass.isAssignableFrom(OnlineSearchViewModel::class.java) ->
                OnlineSearchViewModel(app, youTubeRepository)

            modelClass.isAssignableFrom(OnlineSearchSuggestionViewModel::class.java) ->
                OnlineSearchSuggestionViewModel(app, youTubeRepository)

            modelClass.isAssignableFrom(DownloadLibraryViewModel::class.java) ->
                DownloadLibraryViewModel(app, libraryRepository)

            modelClass.isAssignableFrom(LocalSongsViewModel::class.java) ->
                LocalSongsViewModel(app)

            modelClass.isAssignableFrom(OnlinePlaylistViewModel::class.java) ->
                OnlinePlaylistViewModel(app, preferencesRepository)

            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
        return viewModel as T
    }
}
