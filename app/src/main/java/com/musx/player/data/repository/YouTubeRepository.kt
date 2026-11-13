package com.musx.player.data.repository

import com.musx.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

class YouTubeRepository {

    private val streamUrlCache = ConcurrentHashMap<String, String>()

    init {
        try {
            NewPipe.init(NewPipeDownloader())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun searchSongs(query: String): List<Song> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val extractor = ServiceList.YouTube.getSearchExtractor(query)
            extractor.fetchPage()
            val items = extractor.initialPage.items

            items.filterIsInstance<StreamInfoItem>().map { item ->
                val videoId = item.url.substringAfter("watch?v=", item.url.substringAfterLast("/"))
                val thumb = item.thumbnails.firstOrNull()?.url
                Song(
                    id = videoId,
                    title = item.name,
                    artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                    album = "YouTube",
                    duration = (item.duration.coerceAtLeast(0) * 1000L),
                    artworkUrl = thumb,
                    videoId = videoId,
                    isOnline = true
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getTrendingTracks(): List<Song> = withContext(Dispatchers.IO) {
        searchSongs("Top Hits 2026 Popular Music")
    }

    suspend fun getTopPicks(): List<Song> = withContext(Dispatchers.IO) {
        searchSongs("Global Top 50 Songs")
    }

    suspend fun getNewReleases(): List<Song> = withContext(Dispatchers.IO) {
        searchSongs("New Music Friday")
    }

    suspend fun resolveAudioStream(videoId: String): String? = withContext(Dispatchers.IO) {
        streamUrlCache[videoId]?.let { return@withContext it }

        try {
            val url = "https://www.youtube.com/watch?v=$videoId"
            val extractor = ServiceList.YouTube.getStreamExtractor(url)
            extractor.fetchPage()

            val audioStreams: List<AudioStream> = extractor.audioStreams
            val bestAudio = audioStreams
                .filter { it.content.isNotBlank() }
                .maxByOrNull { it.averageBitrate }
                ?: audioStreams.firstOrNull()

            val streamUrl = bestAudio?.content
            if (!streamUrl.isNullOrBlank()) {
                streamUrlCache[videoId] = streamUrl
            }
            streamUrl
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
