package com.musx.player.viewmodels

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.innertube.Innertube
import com.musx.player.data.innertube.InnertubeParser
import com.musx.player.data.model.MoodGenreSection
import com.musx.player.data.model.UiState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject

private var cachedMoodAndGenres: List<MoodGenreSection>? = null
private var cachedArtworks: Map<String, String>? = null

/**
 * Manages Mood & Genres browse categories, disk-cached category artworks,
 * and background thumbnail resolution. Loaded lazily when Search opens.
 */
class MoodAndGenresViewModel(
    private val app: Application
) : AndroidViewModel(app) {

    private val _sections = MutableStateFlow<UiState<List<MoodGenreSection>>>(
        cachedMoodAndGenres?.let { UiState.Success(it) } ?: UiState.Loading
    )
    val sections: StateFlow<UiState<List<MoodGenreSection>>> = _sections.asStateFlow()

    private val _moodGenreArtworks = MutableStateFlow<Map<String, String>>(cachedArtworks ?: emptyMap())
    val moodGenreArtworks: StateFlow<Map<String, String>> = _moodGenreArtworks.asStateFlow()

    private val cacheFile by lazy { File(app.filesDir, "mood_genre_artworks.json") }
    private var loadJob: Job? = null
    private var artworkJob: Job? = null

    init {
        if (cachedArtworks == null) {
            viewModelScope.launch(Dispatchers.IO) {
                val loaded = loadArtworksFromDisk()
                if (loaded.isNotEmpty()) {
                    cachedArtworks = loaded
                    _moodGenreArtworks.value = loaded
                }
            }
        }
    }

    fun ensureLoaded() {
        val current = cachedMoodAndGenres
        if (current != null) {
            fetchMissingArtworksInBackground(current)
            return
        }
        if (loadJob?.isActive == true) return
        loadMoodAndGenres()
    }

    fun loadMoodAndGenres() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _sections.value = UiState.Loading
            runCatching {
                val resp = runCatching { Innertube.moodAndGenres() }.getOrElse { Innertube.explore() }
                val parsed = InnertubeParser.parseMoodAndGenres(resp)
                if (parsed.isNotEmpty()) parsed else InnertubeParser.parseMoodAndGenres(Innertube.explore())
            }.onSuccess { list ->
                cachedMoodAndGenres = list
                _sections.value = UiState.Success(list)
                fetchMissingArtworksInBackground(list)
            }.onFailure { err ->
                Log.w("Musx:MoodGenresVM", "Failed to load explore categories: ${err.message}", err)
                _sections.value = UiState.Error("Couldn't load explore categories")
            }
        }
    }

    private fun fetchMissingArtworksInBackground(list: List<MoodGenreSection>) {
        if (artworkJob?.isActive == true) return
        artworkJob = viewModelScope.launch(Dispatchers.IO) {
            val currentMap = _moodGenreArtworks.value
            val missingItems = list.flatMap { it.items }.filter { item ->
                val key = "${item.browseId}|${item.params}"
                !currentMap.containsKey(key)
            }

            if (missingItems.isEmpty()) return@launch

            val semaphore = Semaphore(3)
            val newArtworks = mutableMapOf<String, String>()

            missingItems.forEach { item ->
                val key = "${item.browseId}|${item.params}"
                runCatching {
                    val artwork = semaphore.withPermit {
                        runCatching {
                            val resp = Innertube.browse(item.browseId, item.params)
                            InnertubeParser.parseTwoRowItemsDeep(resp).firstOrNull()?.thumbnailUrl
                        }.getOrNull()
                    }
                    if (!artwork.isNullOrBlank()) {
                        synchronized(newArtworks) {
                            newArtworks[key] = artwork
                        }
                    }
                }
            }

            if (newArtworks.isNotEmpty()) {
                val merged = _moodGenreArtworks.value + newArtworks
                cachedArtworks = merged
                _moodGenreArtworks.value = merged
                saveArtworksToDisk(merged)
            }
        }
    }

    private fun loadArtworksFromDisk(): Map<String, String> {
        if (!cacheFile.exists()) return emptyMap()
        return runCatching {
            val json = JSONObject(cacheFile.readText())
            val map = mutableMapOf<String, String>()
            json.keys().forEach { key ->
                map[key] = json.getString(key)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun saveArtworksToDisk(artworks: Map<String, String>) {
        runCatching {
            val json = JSONObject()
            artworks.forEach { (k, v) -> json.put(k, v) }
            cacheFile.writeText(json.toString())
        }
    }
}
