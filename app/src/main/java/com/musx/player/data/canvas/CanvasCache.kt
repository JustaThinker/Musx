package com.musx.player.data.canvas

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * Disk cache for canvas clips — the looping video played over the cover art.
 *
 * Without this, the player fetches a clip straight off the network while it
 * repeats for as long as the track does. ExoPlayer frees a sample's buffer as
 * soon as the renderer has consumed it, so once a loop finishes there is
 * nothing in memory to loop back to and reaching position zero asks the data
 * source for those bytes again: a five-second clip behind a four-minute track
 * loops around fifty times, which without this is fifty downloads of the same
 * few seconds of video rather than one.
 *
 * Ported from BitChord's `CanvasCache.kt`. Wrapped in [CacheDataSource], only
 * the first loop of a clip ever reaches the network.
 */
@UnstableApi
object CanvasCache {

    private const val CACHE_LIMIT_BYTES = 150L * 1024 * 1024

    @Volatile private var cache: SimpleCache? = null

    /** Opened lazily on first use; safe to call from any thread. */
    fun init(context: Context) {
        if (cache != null) return
        synchronized(this) {
            if (cache != null) return
            val appContext = context.applicationContext
            cache = SimpleCache(
                File(appContext.cacheDir, "canvas"),
                LeastRecentlyUsedCacheEvictor(CACHE_LIMIT_BYTES),
                StandaloneDatabaseProvider(appContext),
            )
        }
    }

    /**
     * [upstream] wrapped so a clip already on disk never touches the network
     * again. A cache write that fails (full disk, evicted mid-write) drops back
     * to plain streaming rather than surfacing as a playback error.
     */
    @UnstableApi
    fun dataSourceFactory(upstream: DataSource.Factory): DataSource.Factory {
        val open = cache ?: return upstream
        return CacheDataSource.Factory()
            .setCache(open)
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
}
