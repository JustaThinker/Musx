package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages offline downloaded tracks from Room and calculates app storage usage.
 */
class DownloadLibraryViewModel(
    app: Application,
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app)),
) : AndroidViewModel(app) {

    val downloadedSongs: StateFlow<List<Song>> = libraryRepository.observeDownloaded()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _storageUsedBytes = MutableStateFlow(0L)
    val storageUsedBytes: StateFlow<Long> = _storageUsedBytes.asStateFlow()

    init {
        refreshStorageSize()
    }

    fun refreshStorageSize() {
        viewModelScope.launch {
            val size = withContext(Dispatchers.IO) {
                val dir = getApplication<Application>().getExternalFilesDir(null)
                dir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            }
            _storageUsedBytes.value = size
        }
    }
}
