package com.musx.player.data.repository

import android.content.Context
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeFeedData
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.ShelfLayout
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The last home feed the server actually sent, kept on disk.
 *
 * When the next request fails — offline, or a connection slow enough to time
 * out — the app shows this feed instead of a "cannot connect" card, so the
 * user opens onto the content they left rather than an empty screen.
 *
 * Stored per account: the signed-in feed and the guest feed are different
 * catalogues, so a cache written for one is never shown for the other.
 * The continuation token is deliberately not stored — it belongs to a session
 * that has since expired, so paging simply resumes on the next live request.
 */
object HomeFeedCache {

    private const val FILE_NAME = "home_feed_cache.json"
    private const val CACHE_VERSION = 2
    private const val MAX_SHELVES = 40
    private const val MAX_ITEMS_PER_SHELF = 40
    private const val MAX_CHIPS = 20

    suspend fun load(context: Context, accountKey: String): HomeFeedData? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(context.filesDir, FILE_NAME)
                if (!file.exists()) return@runCatching null
                val root = JSONObject(file.readText())
                if (root.optInt("cacheVersion", 1) < CACHE_VERSION) return@runCatching null
                if (root.optString("account") != accountKey) return@runCatching null
                val shelves = root.optJSONArray("shelves").toShelves()
                if (shelves.isEmpty()) return@runCatching null
                HomeFeedData(
                    chips = root.optJSONArray("chips").toChips(),
                    shelves = shelves,
                    continuation = null,
                )
            }.getOrNull()
        }

    suspend fun save(context: Context, accountKey: String, data: HomeFeedData) =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject()
                    .put("cacheVersion", CACHE_VERSION)
                    .put("account", accountKey)
                    .put("cachedAtMs", System.currentTimeMillis())
                    .put(
                        "shelves",
                        JSONArray().apply {
                            data.shelves.take(MAX_SHELVES).forEach { put(it.toJson()) }
                        },
                    )
                    .put(
                        "chips",
                        JSONArray().apply {
                            data.chips.take(MAX_CHIPS).forEach { put(it.toJson()) }
                        },
                    )
                File(context.filesDir, FILE_NAME).writeText(root.toString())
            }
            Unit
        }

    private fun HomeShelf.toJson(): JSONObject = JSONObject()
        .put("title", title)
        .put("subtitle", subtitle)
        .put("layout", layout.name)
        .put("moreBrowseId", moreBrowseId)
        .put("moreParams", moreParams)
        .put(
            "items",
            JSONArray().apply {
                items.take(MAX_ITEMS_PER_SHELF).forEach { put(it.toJson()) }
            },
        )

    private fun ShelfItem.toJson(): JSONObject = JSONObject()
        .put("title", title)
        .put("subtitle", subtitle)
        .put("thumbnailUrl", thumbnailUrl)
        .put("videoId", videoId)
        .put("browseId", browseId)
        .put("isVideo", isVideo)
        .put("isYouTubeUpload", isYouTubeUpload)

    private fun HomeChip.toJson(): JSONObject = JSONObject()
        .put("title", title)
        .put("browseId", browseId)
        .put("params", params)
        .put("isSelected", isSelected)

    private fun JSONArray?.toShelves(): List<HomeShelf> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val json = optJSONObject(index) ?: continue
                val items = json.optJSONArray("items").toItems()
                if (items.isEmpty()) continue
                add(
                    HomeShelf(
                        title = json.optString("title"),
                        items = items,
                        subtitle = json.optString("subtitle"),
                        moreBrowseId = json.optString("moreBrowseId").ifBlank { null },
                        moreParams = json.optString("moreParams").ifBlank { null },
                        layout = runCatching {
                            ShelfLayout.valueOf(json.optString("layout"))
                        }.getOrDefault(ShelfLayout.CARDS),
                    )
                )
            }
        }
    }

    private fun JSONArray?.toItems(): List<ShelfItem> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val json = optJSONObject(index) ?: continue
                val title = json.optString("title")
                if (title.isBlank()) continue
                add(
                    ShelfItem(
                        title = title,
                        subtitle = json.optString("subtitle"),
                        thumbnailUrl = json.optString("thumbnailUrl").ifBlank { null },
                        videoId = json.optString("videoId").ifBlank { null },
                        browseId = json.optString("browseId").ifBlank { null },
                        isVideo = json.optBoolean("isVideo"),
                        isYouTubeUpload = json.optBoolean("isYouTubeUpload"),
                    )
                )
            }
        }
    }

    private fun JSONArray?.toChips(): List<HomeChip> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val json = optJSONObject(index) ?: continue
                val title = json.optString("title")
                if (title.isBlank()) continue
                add(
                    HomeChip(
                        title = title,
                        browseId = json.optString("browseId").ifBlank { "FEmusic_home" },
                        params = json.optString("params").ifBlank { null },
                        isSelected = json.optBoolean("isSelected"),
                    )
                )
            }
        }
    }
}
