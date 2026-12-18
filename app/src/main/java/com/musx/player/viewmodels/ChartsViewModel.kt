package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.Song
import com.musx.player.data.model.UiState
import com.musx.player.data.repository.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Top Music Charts: Global Top 100 and Regional Charts.
 */
class ChartsViewModel(
    app: Application,
    private val youTubeRepository: YouTubeRepository = YouTubeRepository()
) : AndroidViewModel(app) {

    private val regionCodes = mapOf(
        "Global" to "ZZ",
        "India" to "IN",
        "United States" to "US",
        "United Kingdom" to "GB",
        "Japan" to "JP",
    )

    val regions: List<String> = regionCodes.keys.toList()

    private val _chartSongs = MutableStateFlow<UiState<List<Song>>>(UiState.Loading)
    val chartSongs: StateFlow<UiState<List<Song>>> = _chartSongs.asStateFlow()

    private val _selectedRegion = MutableStateFlow("Global")
    val selectedRegion: StateFlow<String> = _selectedRegion.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadCharts()
    }

    fun loadCharts(region: String = _selectedRegion.value) {
        val regionChanged = region != _selectedRegion.value
        _selectedRegion.value = region
        val regionCode = regionCodes[region] ?: "ZZ"
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (regionChanged || _chartSongs.value !is UiState.Success) {
                _chartSongs.value = UiState.Loading
            }
            _isRefreshing.value = true
            runCatching {
                val resp = Innertube.browse("FEmusic_charts", region = regionCode)
                InnertubeParser.collectSongsDeep(resp)
            }.onSuccess { songs ->
                if (songs.isNotEmpty()) {
                    _chartSongs.value = UiState.Success(songs)
                } else {
                    val trending = youTubeRepository.getTrendingTracks()
                    _chartSongs.value = if (trending.isNotEmpty()) {
                        UiState.Success(trending)
                    } else {
                        UiState.Error("No chart tracks available")
                    }
                }
            }.onFailure {
                val trending = youTubeRepository.getTrendingTracks()
                _chartSongs.value = if (trending.isNotEmpty()) {
                    UiState.Success(trending)
                } else {
                    UiState.Error(it.message ?: "Failed to load charts")
                }
            }
            _isRefreshing.value = false
        }
    }
}
