package com.musx.player.viewmodels

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musx.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Scans device storage using MediaStore to load local MP3/FLAC/AAC/WAV audio files.
 */
class LocalSongsViewModel(
    app: Application
) : AndroidViewModel(app) {

    private val _localSongs = MutableStateFlow<List<Song>>(emptyList())
    val localSongs: StateFlow<List<Song>> = _localSongs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private fun hasAudioPermission(): Boolean {
        val context = getApplication<Application>()
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun scanLocalSongs() {
        if (_isScanning.value) return
        if (!hasAudioPermission()) {
            _localSongs.value = emptyList()
            _isScanning.value = false
            return
        }
        _isScanning.value = true

        viewModelScope.launch {
            val songs = withContext(Dispatchers.IO) {
                val list = mutableListOf<Song>()
                val context = getApplication<Application>()
                val projection = arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.ALBUM_ID
                )
                val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
                runCatching {
                    context.contentResolver.query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        selection,
                        null,
                        "${MediaStore.Audio.Media.TITLE} ASC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                        val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val title = cursor.getString(titleCol) ?: "Unknown"
                            val artist = cursor.getString(artistCol) ?: "Unknown"
                            val album = cursor.getString(albumCol) ?: "Unknown"
                            val duration = cursor.getLong(durationCol)
                            val albumId = cursor.getLong(albumIdCol)

                            val contentUri = ContentUris.withAppendedId(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                            )
                            val artworkUri = ContentUris.withAppendedId(
                                android.net.Uri.parse("content://media/external/audio/albumart"), albumId
                            )

                            list.add(
                                Song(
                                    id = "local:$id",
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    duration = duration,
                                    localUri = contentUri,
                                    artworkUrl = artworkUri.toString(),
                                    isOnline = false
                                )
                            )
                        }
                    }
                }
                list
            }
            _localSongs.value = songs
            _isScanning.value = false
        }
    }
}
