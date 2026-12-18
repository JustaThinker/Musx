package com.musx.player.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.local.LibraryRepository
import com.musx.player.data.local.MusxDatabase
import com.musx.player.data.model.Song
import com.musx.player.data.model.UserPlaylist
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages a user-created local Room playlist: live track observation, rename, remove track, and delete.
 */
class LocalPlaylistViewModel(
    app: Application,
    private val libraryRepository: LibraryRepository = LibraryRepository(MusxDatabase.get(app)),
) : AndroidViewModel(app) {

    private val _playlist = MutableStateFlow<UserPlaylist?>(null)
    val playlist: StateFlow<UserPlaylist?> = _playlist.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private var observeJob: Job? = null

    fun loadPlaylist(playlistId: String, title: String) {
        _playlist.value = UserPlaylist(playlistId, title, null, _songs.value.size, isEditable = true)
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            libraryRepository.observePlaylistSongs(playlistId).collect { list ->
                _songs.value = list
                _playlist.value = _playlist.value?.copy(
                    trackCount = list.size,
                    thumbnailUrl = list.firstOrNull()?.artworkUrl,
                )
            }
        }
    }

    fun renamePlaylist(newTitle: String) {
        val id = _playlist.value?.id ?: return
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(id, clean)
            _playlist.value = _playlist.value?.copy(title = clean)
        }
    }

    fun removeSong(songId: String) {
        val id = _playlist.value?.id ?: return
        viewModelScope.launch {
            libraryRepository.removeFromPlaylist(id, songId)
        }
    }

    fun deletePlaylist(onDeleted: () -> Unit) {
        val id = _playlist.value?.id ?: return
        viewModelScope.launch {
            libraryRepository.deletePlaylist(id)
            onDeleted()
        }
    }
}
