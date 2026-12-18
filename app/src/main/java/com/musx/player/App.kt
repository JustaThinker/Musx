package com.musx.player

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.musx.player.di.MusxGraph
import com.musx.player.data.smb.SmbCoverFetcher
import com.musx.player.data.webdav.WebDavCoverFetcher
import com.musx.player.data.sources.RemoteSources
import java.io.File

class App : Application(), SingletonImageLoader.Factory {

    /**
     * The one object graph for the process. Lazy, so nothing is built until a
     * screen or ViewModel actually needs it.
     */
    val graph: MusxGraph by lazy { MusxGraph(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Loads the saved SMB / WebDAV credentials and publishes them to the
        // holders the player reads, before any screen can ask for a listing.
        RemoteSources.install(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(context.cacheDir, "artwork_cache"))
                    .maxSizeBytes(128L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            // Covers the default fetchers cannot reach: `smb://` addresses from
            // the share, and the configured WebDAV host (which needs its Basic
            // credentials and, when enabled, its self-signed trust). Each
            // factory declines what it does not own, so every other URL still
            // goes through Coil's own fetcher.
            .components {
                add(SmbCoverFetcher.Factory())
                add(SmbCoverFetcher.UriFactory())
                add(WebDavCoverFetcher.Factory())
                add(WebDavCoverFetcher.UriFactory())
            }
            .build()
    }

    companion object {
        @Volatile
        private var instance: App? = null

        /** The running application, for code that cannot reach a Context. */
        fun get(): App = requireNotNull(instance) { "App has not been created yet" }
    }
}
