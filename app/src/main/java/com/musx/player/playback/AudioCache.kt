package com.musx.player.playback

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.SimpleCache
import com.musx.player.data.model.Song
import com.musx.player.data.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

@UnstableApi
object AudioCache {

    private const val TAG = "MusxAudioCache"
    private const val CACHE_DIR_NAME = "audio_cache"
    private const val CACHE_FORMAT = 1
    const val DEFAULT_CACHE_LIMIT_BYTES = 512L * 1024 * 1024

    private val evictor = DynamicLruCacheEvictor(DEFAULT_CACHE_LIMIT_BYTES)

    enum class Origin { YOUTUBE, JIOSAAVN, OTHER }

    data class CachedSong(
        val song: Song,
        val origin: Origin,
        val bytes: Long,
        val lastUsedMs: Long,
        val complete: Boolean,
    )

    private lateinit var cache: SimpleCache
    private lateinit var appContext: Context
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _currentCacheBytes = MutableStateFlow(0L)
    val currentCacheBytes: StateFlow<Long> = _currentCacheBytes.asStateFlow()

    private val _contentsChanged = MutableStateFlow(0)
    val contentsChanged: StateFlow<Int> = _contentsChanged.asStateFlow()

    private val notedSongs = ConcurrentHashMap<String, Song>()
    private val playedIds = ConcurrentHashMap.newKeySet<String>()

    private val keyFactory = CacheKeyFactory { spec ->
        spec.key
            ?: spec.uri.getQueryParameter("videoId")
            ?: spec.uri.getQueryParameter("v")
            ?: spec.uri.toString()
    }

    fun init(context: Context, prefsRepository: PreferencesRepository? = null) {
        if (::cache.isInitialized) return
        appContext = context.applicationContext
        val dir = File(context.noBackupFilesDir, CACHE_DIR_NAME)
        dir.mkdirs()
        val databaseProvider = StandaloneDatabaseProvider(context)
        evictor.onSizeChanged = { bytes ->
            _currentCacheBytes.value = bytes
            _contentsChanged.value++
        }
        runCatching {
            cache = SimpleCache(dir, evictor, databaseProvider)
            _currentCacheBytes.value = cache.cacheSpace
        }
        if (prefsRepository != null && ::cache.isInitialized) {
            val initialLimit = prefsRepository.audioCacheLimitBytes.value
            evictor.maxBytes = initialLimit
            evictor.applyNow(cache)
            scope.launch {
                prefsRepository.audioCacheLimitBytes.collectLatest { limitBytes ->
                    evictor.maxBytes = limitBytes
                    evictor.applyNow(cache)
                }
            }
        }
    }

    fun clear(onComplete: () -> Unit = {}) {
        if (!::cache.isInitialized) return
        scope.launch {
            cache.keys.toList().forEach { runCatching { cache.removeResource(it) } }
            _currentCacheBytes.value = 0L
            _contentsChanged.value++
            onComplete()
        }
    }

    fun discard(uri: Uri) {
        if (!::cache.isInitialized) return
        val key = keyFactory.buildCacheKey(DataSpec(uri))
        runCatching { cache.removeResource(key) }
    }

    fun discardByKey(key: String) {
        if (!::cache.isInitialized || key.isBlank()) return
        runCatching { cache.removeResource(key) }
    }

    fun isCached(videoId: String): Boolean {
        if (!::cache.isInitialized || videoId.isBlank()) return false
        val spans = cache.getCachedSpans(videoId)
        return !spans.isNullOrEmpty()
    }

    fun isOffline(): Boolean {
        if (!::appContext.isInitialized) return false
        val connectivity = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = runCatching { connectivity.getNetworkCapabilities(connectivity.activeNetwork) }
            .getOrNull()
        return capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true
    }

    fun noteSongs(songs: List<Song>) {
        val playable = songs.filter { it.localUri == null && it.videoId.isNotBlank() }
        if (playable.isEmpty()) return
        playable.forEach { notedSongs[it.videoId] = it }
    }

    fun notePlayed(song: Song, uri: Uri?) {
        if (song.localUri != null || song.videoId.isBlank()) return
        playedIds += song.videoId
        noteSongs(listOf(song))
    }

    fun getDataSourceFactory(upstreamFactory: DataSource.Factory): CacheDataSource.Factory {
        check(::cache.isInitialized) { "AudioCache not initialized" }
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setCacheKeyFactory(keyFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun getSimpleCache(): SimpleCache? = if (::cache.isInitialized) cache else null

    /**
     * Ensures the cache is open and hands back the [SimpleCache] instance.
     * Used by the cache-management screen, which needs `cacheSpace`, `keys`
     * and `removeResource`, all of which are [SimpleCache] members.
     */
    fun instance(context: Context): SimpleCache {
        init(context)
        check(::cache.isInitialized) { "AudioCache could not be opened" }
        return cache
    }
}
