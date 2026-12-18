package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.SearchSource
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages live search typeahead and suggestions from YouTube Music.
 */
class OnlineSearchSuggestionViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : AndroidViewModel(app) {

    private val _suggestions = MutableStateFlow<List<String>>(emptyList())
    val suggestions: StateFlow<List<String>> = _suggestions.asStateFlow()

    private var debounceJob: Job? = null

    fun onQueryChanged(
        query: String,
        source: SearchSource = SearchSource.YOUTUBE,
        isHistoryOpen: Boolean = true,
    ) {
        debounceJob?.cancel()
        val clean = query.trim()
        if (!isHistoryOpen || clean.isBlank() || source != SearchSource.YOUTUBE) {
            _suggestions.value = emptyList()
            return
        }
        debounceJob = viewModelScope.launch {
            delay(250L)
            _suggestions.value = youTubeRepository.getSearchSuggestions(clean).distinct()
        }
    }

    fun clear() {
        debounceJob?.cancel()
        _suggestions.value = emptyList()
    }
}
