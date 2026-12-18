package com.musx.player.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelProvider

/**
 * The shared ViewModel factory, available to any composable.
 *
 * Screens adopt ViewModels with:
 *
 * ```
 * val vm: HomeViewModel = viewModel(factory = LocalViewModelFactory.current)
 * ```
 *
 * Because the factory is fed by [com.musx.player.di.MusxGraph], every ViewModel it
 * builds shares one `PreferencesRepository`, one `YouTubeRepository` and — the
 * reason this exists — one `PlayerManager`.
 */
val LocalViewModelFactory = staticCompositionLocalOf<ViewModelProvider.Factory> {
    error(
        "No ViewModel factory in scope. Provide it with " +
            "CompositionLocalProvider(LocalViewModelFactory provides graph.viewModelFactory)."
    )
}
