package com.musx.player.playback

import android.os.Bundle
import android.net.Uri
import androidx.media3.common.MediaItem
import com.musx.player.data.model.PlaybackSourceType
import com.musx.player.data.model.QueueTier
import com.musx.player.data.model.Song
import java.util.WeakHashMap

const val ACTION_TOGGLE_AUTOPLAY = "musx.action.toggleAutoplay"
const val ACTION_TOGGLE_SHUFFLE = "musx.action.toggleShuffle"

const val EXTRA_QUEUE_ENTRY_ID = "musx.queueEntryId"
const val EXTRA_CANONICAL_INDEX = "musx.canonicalIndex"
const val EXTRA_QUEUE_TIER = "musx.queueTier"
const val EXTRA_CONTEXT_CYCLE_ID = "musx.contextCycleId"
const val EXTRA_PLAYBACK_SOURCE = "musx.playbackSource"
const val EXTRA_PLAYBACK_SOURCE_TYPE = "musx.playbackSourceType"
const val EXTRA_RADIO_NAME = "musx.radioName"
const val EXTRA_IS_VIDEO = "musx.isVideo"
const val EXTRA_DURATION_MS = "com.musx.player.duration_ms"
const val EXTRA_VIDEO_ID = "com.musx.player.video_id"

internal val mediaItemEntryIds = WeakHashMap<MediaItem, String>()
internal val mediaItemCanonicalIndices = WeakHashMap<MediaItem, Int>()
internal val mediaItemTiers = WeakHashMap<MediaItem, QueueTier>()

val MediaItem.queueEntryId: String?
    get() = mediaItemEntryIds[this]
        ?: mediaMetadata.extras?.getString(EXTRA_QUEUE_ENTRY_ID)

val MediaItem.canonicalIndex: Int?
    get() = mediaItemCanonicalIndices[this]
        ?: mediaMetadata.extras?.let {
            if (it.containsKey(EXTRA_CANONICAL_INDEX)) it.getInt(EXTRA_CANONICAL_INDEX) else null
        }

val MediaItem.queueTier: QueueTier
    get() = mediaItemTiers[this]
        ?: mediaMetadata.extras?.getString(EXTRA_QUEUE_TIER)?.let {
            runCatching { QueueTier.valueOf(it) }.getOrNull()
        }
        ?: QueueTier.CONTEXT

val MediaItem.contextCycleId: Long?
    get() = mediaMetadata.extras
        ?.takeIf { it.containsKey(EXTRA_CONTEXT_CYCLE_ID) }
        ?.getLong(EXTRA_CONTEXT_CYCLE_ID)

fun Song.toMediaItem(
    queueEntryId: String? = this.queueEntryId,
    canonicalIndex: Int? = null,
    queueTier: QueueTier = this.queueTier,
): MediaItem {
    val extras = Bundle().apply {
        if (queueEntryId != null) putString(EXTRA_QUEUE_ENTRY_ID, queueEntryId)
        if (canonicalIndex != null) putInt(EXTRA_CANONICAL_INDEX, canonicalIndex)
        putString(EXTRA_QUEUE_TIER, queueTier.name)
        if (playbackSource != null) putString(EXTRA_PLAYBACK_SOURCE, playbackSource)
        if (playbackSourceType != null) putString(EXTRA_PLAYBACK_SOURCE_TYPE, playbackSourceType.name)
        if (radioName != null) putString(EXTRA_RADIO_NAME, radioName)
        putBoolean(EXTRA_IS_VIDEO, isVideo)
        putLong(EXTRA_DURATION_MS, duration)
        putString(EXTRA_VIDEO_ID, videoId)
    }
    val sourceUri = when {
        localUri != null -> localUri
        !streamUrl.isNullOrBlank() -> Uri.parse(streamUrl)
        else -> Uri.parse("musx://stream?videoId=$videoId")
    }
    val metadata = androidx.media3.common.MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setArtworkUri(artworkUrl?.let(Uri::parse) ?: localUri)
        .setExtras(extras)
        .build()
    val item = MediaItem.Builder()
        .setMediaId(videoId)
        .setUri(sourceUri)
        .setCustomCacheKey(videoId.ifBlank { null })
        .setMediaMetadata(metadata)
        .build()
    if (queueEntryId != null) mediaItemEntryIds[item] = queueEntryId
    if (canonicalIndex != null) mediaItemCanonicalIndices[item] = canonicalIndex
    mediaItemTiers[item] = queueTier
    return item
}

fun MediaItem.toSong(): Song {
    val meta = mediaMetadata
    val extras = meta.extras
    val uri = localConfiguration?.uri
    val localUri = uri?.takeIf { it.scheme == "content" || it.scheme == "file" }
    val id = mediaId.takeIf(String::isNotBlank) ?: uri?.toString().orEmpty()
    val vid = extras?.getString(EXTRA_VIDEO_ID) ?: uri?.getQueryParameter("videoId") ?: id
    val durationMs = extras?.getLong(EXTRA_DURATION_MS, 0L)?.coerceAtLeast(0L) ?: 0L
    val tier = this.queueTier
    val entryId = this.queueEntryId
    val source = extras?.getString(EXTRA_PLAYBACK_SOURCE)
    val sourceType = extras?.getString(EXTRA_PLAYBACK_SOURCE_TYPE)?.let {
        runCatching { PlaybackSourceType.valueOf(it) }.getOrNull()
    }
    val radio = extras?.getString(EXTRA_RADIO_NAME)
    val isVid = extras?.getBoolean(EXTRA_IS_VIDEO, false) ?: false

    return Song(
        id = id,
        title = meta.title?.toString().orEmpty().ifBlank { id },
        artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown artist" },
        album = meta.albumTitle?.toString().orEmpty(),
        artworkUrl = meta.artworkUri?.toString(),
        videoId = vid,
        duration = durationMs,
        isOnline = localUri == null,
        localUri = localUri,
        queueEntryId = entryId,
        queueTier = tier,
        playbackSource = source,
        playbackSourceType = sourceType,
        radioName = radio,
        isVideo = isVid,
    )
}
