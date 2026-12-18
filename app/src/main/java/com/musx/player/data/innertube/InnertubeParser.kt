package com.musx.player.data.innertube

import com.musx.player.data.model.AccountChannel
import com.musx.player.data.model.BrowseItem
import com.musx.player.data.model.BrowseResult
import com.musx.player.data.model.BrowseType
import com.musx.player.data.model.HomeChip
import com.musx.player.data.model.HomeFeedData
import com.musx.player.data.model.HomeShelf
import com.musx.player.data.model.MoodGenre
import com.musx.player.data.model.MoodGenreSection
import com.musx.player.data.model.SearchResult
import com.musx.player.data.model.ShelfItem
import com.musx.player.data.model.Song
import com.musx.player.data.model.normalizeDataSyncId
import com.musx.player.data.model.shelfLayoutFor
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

/**
 * Innertube response parser adapted for Musx's data models.
 *
 * Parses YouTube Music's deeply nested JSON responses into Musx model types.
 */
object InnertubeParser {

    fun parseWatchQueue(root: JsonElement, preferVideo: Boolean = false): List<Song> {
        val out = LinkedHashMap<String, Song>()
        collectRenderers(root, "playlistPanelVideoRenderer").forEach { found ->
            val foundId = found.s("videoId") ?: return@forEach
            val song = panelSong(found) ?: return@forEach
            out[song.videoId] = song
        }
        return out.values.toList()
    }

    private fun panelSong(renderer: JsonObject): Song? {
        val videoId = renderer.s("videoId") ?: return null
        val title = renderer.o("title").runs()
        if (title.isBlank()) return null
        val bylineRuns = renderer.o("longBylineText").a("runs").orEmpty()
        val byline = bylineRuns.mapNotNull { (it as? JsonObject)?.s("text") }
        val artist = byline.takeWhile { !it.contains("•") }.joinToString("").trim().ifBlank { "Unknown Artist" }
        val durationStr = renderer.o("lengthText").runs().takeIf { it.isNotBlank() }
        val durationMs = durationStr?.let { parseDuration(it) } ?: 0L
        val isVideo = byline.any { it.contains("views", ignoreCase = true) }
        val artworkUrl = renderer.o("thumbnail").a("thumbnails").best()

        return Song(
            id = videoId,
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            duration = durationMs,
            videoId = videoId,
            isOnline = true,
            isVideo = isVideo,
        )
    }

    private fun parseDuration(duration: String): Long {
        val parts = duration.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            1 -> parts[0] * 1000L
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 0L
        }
    }

    private fun collectRenderers(root: JsonElement, name: String): List<JsonObject> {
        val out = mutableListOf<JsonObject>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    (node[name] as? JsonObject)?.let(out::add)
                    node.values.forEach(::walk)
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
        return out
    }

    // ---- Home feed ----------------------------------------------------------

    fun parseHomeChips(response: JsonObject): List<HomeChip> {
        val sectionList = response.o("contents")
            ?.o("singleColumnBrowseResultsRenderer")?.a("tabs")?.firstOrNull()
            ?.o("tabRenderer")?.o("content")?.o("sectionListRenderer")
            ?: return emptyList()

        val chipsArray = sectionList.o("header")?.o("chipCloudRenderer")?.a("chips")
            ?: return emptyList()

        return chipsArray.mapNotNull { element ->
            val renderer = (element as? JsonObject)?.o("chipCloudChipRenderer") ?: return@mapNotNull null
            val title = renderer.o("text").runs().ifBlank {
                renderer.o("text")?.s("simpleText").orEmpty()
            }.trim()
            if (title.isBlank()) return@mapNotNull null
            val navEndpoint = renderer.o("navigationEndpoint")?.o("browseEndpoint")
            val browseId = navEndpoint?.s("browseId") ?: "FEmusic_home"
            val params = navEndpoint?.s("params")
            val isSelected = (renderer["isSelected"] as? JsonPrimitive)?.contentOrNull == "true"
            HomeChip(
                title = title,
                browseId = browseId,
                params = params,
                isSelected = isSelected
            )
        }
    }

    fun parseHomeFeedData(response: JsonObject): HomeFeedData {
        return HomeFeedData(
            chips = parseHomeChips(response),
            shelves = parseHome(response),
            continuation = continuationToken(response)
        )
    }

    fun parseHome(response: JsonObject): List<HomeShelf> {
        val sections = response.o("contents")
            .o("singleColumnBrowseResultsRenderer").a("tabs")?.firstOrNull()
            .o("tabRenderer").o("content").o("sectionListRenderer").a("contents")
            .orEmpty()

        return sections.flatMap { section ->
            val direct = section.o("musicCarouselShelfRenderer")?.let(::carouselShelf)
                ?: section.o("musicShelfRenderer")?.let(::plainShelf)
                ?: section.o("gridRenderer")?.let(::gridShelf)
            if (direct != null) {
                listOf(direct)
            } else {
                section.o("itemSectionRenderer")?.a("contents").orEmpty().mapNotNull { inner ->
                    inner.o("musicCarouselShelfRenderer")?.let(::carouselShelf)
                        ?: inner.o("musicShelfRenderer")?.let(::plainShelf)
                        ?: inner.o("gridRenderer")?.let(::gridShelf)
                }
            }
        }
    }

    fun parseHomeContinuation(root: JsonElement): List<HomeShelf> {
        val out = mutableListOf<HomeShelf>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    (node["musicCarouselShelfRenderer"] as? JsonObject)
                        ?.let(::carouselShelf)?.let(out::add)
                    (node["musicShelfRenderer"] as? JsonObject)
                        ?.let(::plainShelf)?.let(out::add)
                    (node["gridRenderer"] as? JsonObject)
                        ?.let(::gridShelf)?.let(out::add)
                    node.values.forEach(::walk)
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
        return out
    }

    fun parseMoodAndGenres(response: JsonObject): List<MoodGenreSection> {
        val sections = response.o("contents")
            .o("singleColumnBrowseResultsRenderer").a("tabs")?.firstOrNull()
            .o("tabRenderer").o("content").o("sectionListRenderer").a("contents")
            .orEmpty()
        val parsed = sections.mapNotNull { section ->
            val grid = section.o("gridRenderer")
            if (grid != null) {
                val title = grid.o("header").o("gridHeaderRenderer").o("title").runs()
                val items = grid.a("items").orEmpty().mapNotNull { item ->
                    val button = item.o("musicNavigationButtonRenderer") ?: return@mapNotNull null
                    val endpoint = button.o("clickCommand").o("browseEndpoint")
                        ?: button.o("navigationEndpoint").o("browseEndpoint")
                        ?: return@mapNotNull null
                    val browseId = endpoint.s("browseId") ?: return@mapNotNull null
                    val label = button.o("buttonText").runs().takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    MoodGenre(
                        title = label,
                        browseId = browseId,
                        params = endpoint.s("params"),
                        stripeColor = button.o("solid").s("leftStripeColor")?.toLongOrNull(),
                    )
                }
                if (title.isBlank() || items.isEmpty()) null else MoodGenreSection(title, items)
            } else {
                val carousel = section.o("musicCarouselShelfRenderer") ?: return@mapNotNull null
                val title = carousel.o("header").o("musicCarouselShelfBasicHeaderRenderer").o("title").runs()
                val items = carousel.a("contents").orEmpty().mapNotNull { item ->
                    val button = item.o("musicNavigationButtonRenderer") ?: return@mapNotNull null
                    val endpoint = button.o("clickCommand").o("browseEndpoint")
                        ?: button.o("navigationEndpoint").o("browseEndpoint")
                        ?: return@mapNotNull null
                    val browseId = endpoint.s("browseId") ?: return@mapNotNull null
                    val label = button.o("buttonText").runs().takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    MoodGenre(
                        title = label,
                        browseId = browseId,
                        params = endpoint.s("params"),
                        stripeColor = button.o("solid").s("leftStripeColor")?.toLongOrNull(),
                    )
                }
                if (title.isBlank() || items.isEmpty()) null else MoodGenreSection(title, items)
            }
        }
        return parsed.filterIndexed { index, section ->
            val later = parsed.drop(index + 1)
                .flatMapTo(HashSet()) { it.items.map { item -> item.browseId to item.params } }
            val shortcuts = section.items.any { (it.browseId to it.params) in later }
            !shortcuts && !section.title.equals("For you", ignoreCase = true)
        }
    }

    private fun carouselShelf(carousel: JsonObject): HomeShelf? {
        val header = carousel.o("header").o("musicCarouselShelfBasicHeaderRenderer")
        val title = header.o("title").runs()
        val strapline = header.o("strapline").runs()
        val moreEndpoint = header.o("moreContentButton").o("buttonRenderer")
            .o("navigationEndpoint").o("browseEndpoint")
            ?: header.o("moreContentButton").o("musicMoreContentButtonRenderer")
                .o("navigationEndpoint").o("browseEndpoint")
        val moreBrowseId = moreEndpoint.s("browseId")
        val moreParams = moreEndpoint.s("params")
        val contents = carousel.a("contents").orEmpty()
        val parsed = contents.mapNotNull { item ->
            parseTwoRowItem(item.o("musicTwoRowItemRenderer"))
                ?: parseResponsiveListItemAsShelfItem(item.o("musicResponsiveListItemRenderer"))
                ?: parseMultiRowListItemAsShelfItem(item.o("musicMultiRowListItemRenderer"))
                ?: parseArtistRow(item.o("musicResponsiveListItemRenderer"))
        }
        val isVideoShelf = VIDEO_WORD.containsMatchIn(title)
        // Items in a video rail are videos even when their own title and
        // subtitle never say "video" — which is usual for music videos. Without
        // this the shelf kept its default CARDS layout and rendered as a rail of
        // square thumbnails.
        val items = if (isVideoShelf) {
            parsed.filter { it.videoId != null || it.browseId != null }
                .map { if (it.videoId != null) it.copy(isVideo = true) else it }
        } else {
            parsed
        }
        if (items.isEmpty()) return null
        if (title.isBlank() && strapline.isBlank() && items.size <= 1) return null
        val shelfTitle = title.ifBlank { strapline }.ifBlank { "For you" }
        val fromList = contents.firstOrNull().o("musicResponsiveListItemRenderer") != null ||
            contents.firstOrNull().o("musicMultiRowListItemRenderer") != null
        return HomeShelf(
            title = shelfTitle,
            items = items,
            subtitle = if (title.isNotBlank()) strapline else "",
            moreBrowseId = moreBrowseId,
            moreParams = moreParams,
            layout = shelfLayoutFor(shelfTitle, items, fromList),
        )
    }

    private fun plainShelf(shelf: JsonObject): HomeShelf? {
        val title = shelf.o("title").runs()
        val parsed = shelf.a("contents").orEmpty().mapNotNull {
            parseResponsiveListItemAsShelfItem(it.o("musicResponsiveListItemRenderer"))
                ?: parseMultiRowListItemAsShelfItem(it.o("musicMultiRowListItemRenderer"))
                ?: parseTwoRowItem(it.o("musicTwoRowItemRenderer"))
        }
        if (parsed.isEmpty()) return null
        if (title.isBlank() && parsed.size <= 1) return null
        val shelfTitle = title.ifBlank { "For you" }
        val items = if (VIDEO_WORD.containsMatchIn(shelfTitle)) {
            parsed.map { if (it.videoId != null) it.copy(isVideo = true) else it }
        } else {
            parsed
        }
        return HomeShelf(shelfTitle, items, layout = shelfLayoutFor(shelfTitle, items, fromList = true))
    }

    private fun gridShelf(grid: JsonObject): HomeShelf? {
        val header = grid.o("header").o("gridHeaderRenderer")
        val title = header.o("title").runs()
        val parsed = grid.a("items").orEmpty().mapNotNull { item ->
            parseTwoRowItem(item.o("musicTwoRowItemRenderer"))
                ?: parseResponsiveListItemAsShelfItem(item.o("musicResponsiveListItemRenderer"))
                ?: parseMultiRowListItemAsShelfItem(item.o("musicMultiRowListItemRenderer"))
                ?: parseArtistRow(item.o("musicResponsiveListItemRenderer"))
        }
        if (parsed.isEmpty()) return null
        if (title.isBlank() && parsed.size <= 1) return null
        val shelfTitle = title.ifBlank { "For you" }
        val items = if (VIDEO_WORD.containsMatchIn(shelfTitle)) {
            parsed.map { if (it.videoId != null) it.copy(isVideo = true) else it }
        } else {
            parsed
        }
        return HomeShelf(
            title = shelfTitle,
            items = items,
            layout = shelfLayoutFor(shelfTitle, items, fromList = false),
        )
    }

    // ---- Search -------------------------------------------------------------

    fun parseSearchSongs(response: JsonObject): List<Song> =
        parseSearch(response).filterIsInstance<SearchResult.Track>().map { it.song }

    data class SearchPage(val rows: List<SearchResult>, val continuation: String?)

    fun parseSearch(response: JsonObject): List<SearchResult> = parseSearchPage(response).rows

    fun parseSearchPage(
        response: JsonObject,
        includeVideos: Boolean = false,
        filterNonMusicAudio: Boolean = false,
    ): SearchPage {
        val topResults: List<SearchResult> = if (includeVideos) emptyList() else {
            collectRenderers(response, "musicCardShelfRenderer").mapNotNull { card ->
                parseCardShelfSong(card)?.let(SearchResult::TopTrack)
                    ?: parseCardShelfBrowse(card, filterNonMusicAudio)?.let(SearchResult::Browse)
            }
        }
        val rows = collectRenderers(response, "musicResponsiveListItemRenderer")
        val cardCredits: List<Pair<JsonObject, String?>> = if (includeVideos) emptyList() else {
            collectRenderers(response, "musicCardShelfRenderer").flatMap { card ->
                val credit = cardShelfCredit(card) ?: return@flatMap emptyList()
                collectRenderers(card, "musicResponsiveListItemRenderer").map { it to credit }
            }
        }
        val seen = HashSet<String>()
        val parsed = buildList {
            topResults.forEach { result ->
                when (result) {
                    is SearchResult.TopTrack -> if (seen.add("v:${result.song.videoId}")) add(result)
                    is SearchResult.Browse -> if (seen.add("b:${result.item.browseId}")) add(result)
                    is SearchResult.Track -> Unit
                }
            }
            rows.forEach { renderer ->
                val browse = parseBrowseItem(renderer, filterNonMusicAudio)
                if (browse != null) {
                    if (seen.add("b:${browse.browseId}")) add(SearchResult.Browse(browse))
                } else {
                    val fallback = cardCredits.firstOrNull { it.first === renderer }?.second
                    parseResponsiveListItemAsSong(renderer, fallback)?.let { song ->
                        val isVideo = isVideoTrack(renderer)
                        val isNonMusic = filterNonMusicAudio && isNonMusicTrack(renderer, song.artist)
                        if (!isNonMusic && isVideo == includeVideos && seen.add("v:${song.videoId}")) {
                            add(SearchResult.Track(if (isVideo) song.copy(isVideo = true) else song))
                        }
                    }
                }
            }
        }
        return SearchPage(parsed, continuationToken(response))
    }

    fun parseSearchSuggestions(response: JsonObject): List<String> =
        collectRenderers(response, "searchSuggestionRenderer")
            .mapNotNull { renderer ->
                val query = renderer.o("navigationEndpoint").o("searchEndpoint").s("query")
                    ?: renderer.o("suggestion").runs()
                query.takeIf { it.isNotBlank() }
            }.distinct()

    // ---- Songs (deep walk) --------------------------------------------------

    fun collectSongsDeep(root: JsonElement): List<Song> {
        val out = LinkedHashMap<String, Song>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    node["musicResponsiveListItemRenderer"]?.let { renderer ->
                        parseResponsiveListItemAsSong(renderer as? JsonObject)
                            ?.let { out[it.videoId] = it }
                    }
                    node.values.forEach(::walk)
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
        return out.values.toList()
    }

    fun artistFromSubtitle(subtitle: String): String {
        if (subtitle.isBlank()) return "Unknown artist"
        val parts = subtitle.split(" • ").filter { it.isNotBlank() }
        return parts.firstOrNull {
            !it.matches(DURATION) && it.lowercase(Locale.ROOT) !in TYPE_WORDS && !it.matches(TALLY)
        } ?: parts.firstOrNull() ?: "Unknown artist"
    }

    fun parseTwoRowItemsDeep(root: JsonElement): List<ShelfItem> =
        collectRenderers(root, "musicTwoRowItemRenderer").mapNotNull(::parseTwoRowItem)

    fun parseBrowseResult(response: JsonObject): BrowseResult {
        val header = response.o("header")
        val title = header.o("musicHeaderRenderer").o("title").runs().takeIf { it.isNotBlank() }
            ?: header.o("musicCarouselShelfBasicHeaderRenderer").o("title").runs().takeIf { it.isNotBlank() }
            ?: header.o("gridHeaderRenderer").o("title").runs().takeIf { it.isNotBlank() }

        val twoRowItems = parseTwoRowItemsDeep(response)
        val responsiveItems = collectRenderers(response, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveListItemAsShelfItem)

        val combined = (twoRowItems + responsiveItems).distinctBy { it.videoId ?: it.browseId }
        return BrowseResult(title = title, items = combined)
    }

    fun parseBrowseResultContinuation(response: JsonObject): List<ShelfItem> {
        val twoRowItems = parseTwoRowItemsDeep(response)
        val responsiveItems = collectRenderers(response, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveListItemAsShelfItem)
        return (twoRowItems + responsiveItems).distinctBy { it.videoId ?: it.browseId }
    }

    // ---- Continuation -------------------------------------------------------

    fun continuationToken(root: JsonElement): String? {
        val endpoint = collectRenderers(root, "continuationItemRenderer").firstOrNull()
            .o("continuationEndpoint")
        (endpoint.o("continuationCommand")
            ?: endpoint.o("commandExecutorCommand").a("commands")
                ?.firstNotNullOfOrNull { it.o("continuationCommand") })
            .s("token")
            ?.let { return it }
        return collectRenderers(root, "nextContinuationData").firstOrNull().s("continuation")
    }

    // ---- Library items ------------------------------------------------------

    data class LibraryItemPage(val items: List<ShelfItem>, val continuation: String?)

    fun parseLibraryItems(root: JsonElement): List<ShelfItem> = parseLibraryItemPage(root).items

    fun parseLibraryLandingShelves(root: JsonObject): List<HomeShelf> =
        parseHome(root).filter { it.items.isNotEmpty() }

    fun parseLibraryItemPage(root: JsonElement): LibraryItemPage {
        val out = LinkedHashMap<String, ShelfItem>()
        collectRenderers(root, "musicTwoRowItemRenderer").forEach { renderer ->
            val item = parseTwoRowItem(renderer) ?: return@forEach
            val key = item.browseId ?: item.videoId ?: return@forEach
            out.putIfAbsent(key, item)
        }
        collectRenderers(root, "musicResponsiveListItemRenderer").forEach { renderer ->
            val browse = parseBrowseItem(renderer)
            if (browse != null) {
                out.putIfAbsent(
                    browse.browseId,
                    ShelfItem(browse.title, browse.subtitle, browse.thumbnailUrl, null, browse.browseId),
                )
            } else {
                val songItem = parseResponsiveListItemAsShelfItem(renderer) ?: return@forEach
                val key = songItem.browseId ?: songItem.videoId ?: return@forEach
                out.putIfAbsent(key, songItem)
            }
        }
        return LibraryItemPage(out.values.toList(), continuationToken(root))
    }

    // ---- Renderers ----------------------------------------------------------

    private fun parseBrowseItem(renderer: JsonObject, filterNonMusicAudio: Boolean = false): BrowseItem? {
        val endpoint = renderer.o("navigationEndpoint").o("browseEndpoint") ?: return null
        val browseId = endpoint.s("browseId") ?: return null
        val pageType = endpoint.o("browseEndpointContextSupportedConfigs")
            .o("browseEndpointContextMusicConfig").s("pageType").orEmpty()
        if (filterNonMusicAudio && "NON_MUSIC_AUDIO" in pageType) return null
        val columns = renderer.a("flexColumns").orEmpty()
        val title = columns.getOrNull(0)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        if (title.isBlank()) return null
        val subtitle = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        if (VIDEO_WORD.containsMatchIn(title) || VIDEO_WORD.containsMatchIn(subtitle)) return null
        if (filterNonMusicAudio && (NON_MUSIC_WORD.containsMatchIn(title) || NON_MUSIC_WORD.containsMatchIn(subtitle))) {
            return null
        }
        return BrowseItem(
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = renderer.o("thumbnail").o("musicThumbnailRenderer")
                .o("thumbnail").a("thumbnails").best(),
            type = when {
                "ALBUM" in pageType -> BrowseType.ALBUM
                "ARTIST" in pageType -> BrowseType.ARTIST
                "PLAYLIST" in pageType -> BrowseType.PLAYLIST
                else -> BrowseType.OTHER
            },
        )
    }

    private fun parseTwoRowItem(renderer: JsonObject?): ShelfItem? {
        if (renderer == null) return null
        val title = renderer.o("title").runs()
        if (title.isBlank()) return null
        val subtitle = renderer.o("subtitle").runs()
        val isVideo = VIDEO_WORD.containsMatchIn(title) || VIDEO_WORD.containsMatchIn(subtitle)
        val thumbnails = renderer.o("thumbnailRenderer").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
            ?: renderer.o("thumbnail").o("musicThumbnailRenderer")
                .o("thumbnail").a("thumbnails")
        val nav = renderer.o("navigationEndpoint")
        val watchEndpoint = nav.o("watchEndpoint")
        val overlayPlayNav = (renderer.o("overlay") ?: renderer.o("thumbnailOverlay"))
            .o("musicItemThumbnailOverlayRenderer").o("content")
            .o("musicPlayButtonRenderer").o("playNavigationEndpoint")
        val watchPlaylistId = nav.o("watchPlaylistEndpoint").s("playlistId")
            ?: watchEndpoint.s("playlistId")
            ?: overlayPlayNav.o("watchPlaylistEndpoint").s("playlistId")
        val browseEndpoint = nav.o("browseEndpoint")
        val browseId = browseEndpoint.s("browseId")
        val overlayWatch = overlayPlayNav.o("watchEndpoint")
        val videoId = watchEndpoint.s("videoId")
            ?: overlayWatch.s("videoId")
            ?: browseId?.takeIf { it.startsWith("MPED") }?.removePrefix("MPED")
        val videoType = watchEndpoint.watchMusicVideoType() ?: overlayWatch.watchMusicVideoType()
        val isYouTubeUpload = videoType == "MUSIC_VIDEO_TYPE_UGC"
        val resolvedBrowseId = browseId?.takeUnless { it.startsWith("MPED") }
            ?: watchPlaylistId?.takeIf { it.isNotBlank() }?.let { plId ->
                if (plId.startsWith("VL") || plId.startsWith("RD") || plId.startsWith("FE")) plId else "VL$plId"
            }
        if (videoId == null && resolvedBrowseId == null) return null
        return ShelfItem(title, subtitle, thumbnails.best(), videoId, resolvedBrowseId, isVideo, isYouTubeUpload)
    }

    private fun parseResponsiveListItemAsShelfItem(renderer: JsonObject?): ShelfItem? {
        if (renderer == null) return null
        val browseId = renderer.o("navigationEndpoint").o("browseEndpoint").s("browseId")
        val overlayWatch = renderer.o("overlay")
            .o("musicItemThumbnailOverlayRenderer").o("content")
            .o("musicPlayButtonRenderer").o("playNavigationEndpoint")
            .o("watchEndpoint")
        val navWatch = renderer.o("navigationEndpoint").o("watchEndpoint")
        val playWatch = renderer.o("playNavigationEndpoint").o("watchEndpoint")
        val videoId = renderer.o("playlistItemData").s("videoId")
            ?: overlayWatch.s("videoId")
            ?: navWatch.s("videoId")
            ?: playWatch.s("videoId")
            ?: browseId?.takeIf { it.startsWith("MPED") }?.removePrefix("MPED")
            ?: return null
        val videoType = navWatch.watchMusicVideoType()
            ?: overlayWatch.watchMusicVideoType()
            ?: playWatch.watchMusicVideoType()
        val isYouTubeUpload = videoType == "MUSIC_VIDEO_TYPE_UGC"
        val columns = renderer.a("flexColumns").orEmpty()
        val title = columns.getOrNull(0)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        if (title.isBlank()) return null
        val subtitleRuns = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").a("runs").orEmpty()
        val subtitle = subtitleRuns.joinToString("") { it.s("text").orEmpty() }
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        val isVideo = isVideoTrack(renderer)
        return ShelfItem(title, subtitle, thumbnails.best(), videoId, null, isVideo, isYouTubeUpload)
    }

    private fun parseMultiRowListItemAsShelfItem(renderer: JsonObject?): ShelfItem? {
        if (renderer == null) return null
        val title = renderer.o("title").runs()
        if (title.isBlank()) return null
        val subtitle = renderer.o("subtitle").runs().ifBlank {
            renderer.o("secondTitle").runs()
        }
        val overlayWatch = renderer.o("overlay")
            .o("musicItemThumbnailOverlayRenderer").o("content")
            .o("musicPlayButtonRenderer").o("playNavigationEndpoint")
            .o("watchEndpoint")
        val onTap = renderer.o("onTap")
        val nav = renderer.o("navigationEndpoint")
        val watchEndpoint = onTap.o("watchEndpoint") ?: nav.o("watchEndpoint")
        val browseId = (onTap.o("browseEndpoint") ?: nav.o("browseEndpoint")).s("browseId")
        val videoId = watchEndpoint.s("videoId")
            ?: overlayWatch.s("videoId")
            ?: browseId?.takeIf { it.startsWith("MPED") }?.removePrefix("MPED")
        val resolvedBrowseId = browseId?.takeUnless { it.startsWith("MPED") }
        if (videoId == null && resolvedBrowseId == null) return null
        val videoType = watchEndpoint.watchMusicVideoType() ?: overlayWatch.watchMusicVideoType()
        val isYouTubeUpload = videoType == "MUSIC_VIDEO_TYPE_UGC"
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        val isVideo = VIDEO_WORD.containsMatchIn(title) || VIDEO_WORD.containsMatchIn(subtitle)
        return ShelfItem(
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumbnails.best(),
            videoId = videoId,
            browseId = resolvedBrowseId,
            isVideo = isVideo,
            isYouTubeUpload = isYouTubeUpload,
        )
    }

    private fun JsonObject?.watchMusicVideoType(): String? =
        o("watchEndpointMusicSupportedConfigs")?.o("watchEndpointMusicConfig")?.s("musicVideoType")

    private fun parseResponsiveListItemAsSong(
        renderer: JsonObject?,
        fallbackArtist: String? = null,
    ): Song? {
        if (renderer == null) return null
        val browseId = renderer.o("navigationEndpoint").o("browseEndpoint").s("browseId")
        val videoId = renderer.o("playlistItemData").s("videoId")
            ?: renderer.o("overlay")
                .o("musicItemThumbnailOverlayRenderer").o("content")
                .o("musicPlayButtonRenderer").o("playNavigationEndpoint")
                .o("watchEndpoint").s("videoId")
            ?: renderer.o("navigationEndpoint").o("watchEndpoint").s("videoId")
            ?: renderer.o("playNavigationEndpoint").o("watchEndpoint").s("videoId")
            ?: browseId?.takeIf { it.startsWith("MPED") }?.removePrefix("MPED")
            ?: return null
        val columns = renderer.a("flexColumns").orEmpty()
        val title = columns.getOrNull(0)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        if (title.isBlank()) return null
        val subtitleRuns = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").a("runs").orEmpty()
        val subtitle = subtitleRuns.joinToString("") { it.s("text").orEmpty() }
        val parts = subtitle.split(" • ").filter { it.isNotBlank() }
        val artist = parts.firstOrNull {
            !it.matches(DURATION) && it.lowercase(Locale.ROOT) !in TYPE_WORDS && !it.matches(TALLY)
        } ?: fallbackArtist ?: "Unknown artist"
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        val fixedDurationMs = renderer.a("fixedColumns").orEmpty().firstNotNullOfOrNull { col ->
            val text = col.o("musicResponsiveListItemFixedColumnRenderer").o("text").runs().trim()
            if (text.matches(DURATION)) parseDuration(text) else null
        } ?: 0L
        val durationMs = parseDurationMs(parts).takeIf { it > 0L } ?: fixedDurationMs
        return Song(
            id = videoId,
            videoId = videoId,
            title = title,
            artist = artist,
            duration = durationMs,
            artworkUrl = thumbnails.best(),
            isOnline = true,
        )
    }

    private fun isNonMusicTrack(renderer: JsonObject, artistOrSubtitle: String): Boolean {
        val columns = renderer.a("flexColumns").orEmpty()
        val subtitleRuns = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").a("runs").orEmpty()
        val subtitle = subtitleRuns.joinToString("") { it.s("text").orEmpty() }
        return NON_MUSIC_WORD.containsMatchIn(subtitle) || NON_MUSIC_WORD.containsMatchIn(artistOrSubtitle)
    }

    private fun parseDurationMs(parts: List<String>): Long {
        val raw = parts.firstOrNull { it.trim().matches(DURATION) }?.trim() ?: return 0L
        val segments = raw.split(":").mapNotNull { it.toLongOrNull() }
        return when (segments.size) {
            2 -> (segments[0] * 60L + segments[1]) * 1000L
            3 -> (segments[0] * 3600L + segments[1] * 60L + segments[2]) * 1000L
            else -> 0L
        }
    }

    /** Determine if a responsive list item is a video (not music audio). */
    private fun isVideoTrack(renderer: JsonObject): Boolean {
        val columns = renderer.a("flexColumns").orEmpty()
        val subtitleRuns = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").a("runs").orEmpty()
        val subtitle = subtitleRuns.joinToString("") { it.s("text").orEmpty() }
        val parts = subtitle.split(" • ").filter { it.isNotBlank() }
        val rowType = parts.firstOrNull { it.lowercase(Locale.ROOT) in TYPE_WORDS }?.lowercase(Locale.ROOT)
        if (rowType == "video") return true
        // A row that says it is a song is a song, whatever its thumbnail shape.
        // Falling through to the aspect-ratio guess marked whole song charts as
        // video because their artwork is widescreen.
        if (rowType in SONG_ROW_TYPES) return false
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        return thumbnails.isNotSquare()
    }

    private fun parseArtistRow(renderer: JsonObject?): ShelfItem? {
        if (renderer == null) return null
        val endpoint = renderer.o("navigationEndpoint").o("browseEndpoint")
        val pageType = endpoint.o("browseEndpointContextSupportedConfigs")
            .o("browseEndpointContextMusicConfig").s("pageType").orEmpty()
        if ("ARTIST" !in pageType) return null
        val browseId = endpoint.s("browseId") ?: return null
        val columns = renderer.a("flexColumns").orEmpty()
        val title = columns.getOrNull(0)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        if (title.isBlank()) return null
        val subtitle = columns.getOrNull(1)
            .o("musicResponsiveListItemFlexColumnRenderer").o("text").runs()
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        return ShelfItem(title, subtitle, thumbnails.best(), null, browseId)
    }

    private fun parseCardShelfSong(renderer: JsonObject): Song? {
        val videoId = renderer.o("onTap").o("watchEndpoint").s("videoId") ?: return null
        val title = renderer.o("title").runs()
        if (title.isBlank()) return null
        val subtitleRuns = renderer.o("subtitle").a("runs").orEmpty()
        val subtitle = subtitleRuns.joinToString("") { it.s("text").orEmpty() }
        val parts = subtitle.split(" • ").filter { it.isNotBlank() }
        val artist = parts.firstOrNull {
            !it.matches(DURATION) && it.lowercase(Locale.ROOT) !in TYPE_WORDS && !it.matches(TALLY)
        } ?: "Unknown artist"
        val thumbnails = renderer.o("thumbnail").o("musicThumbnailRenderer")
            .o("thumbnail").a("thumbnails")
        return Song(id = videoId, videoId = videoId, title = title, artist = artist,
            duration = parseDurationMs(parts), artworkUrl = thumbnails.best(), isOnline = true)
    }

    private fun cardShelfCredit(card: JsonObject): String? {
        val endpoint = card.o("onTap").o("browseEndpoint") ?: return null
        val pageType = endpoint.o("browseEndpointContextSupportedConfigs")
            .o("browseEndpointContextMusicConfig").s("pageType").orEmpty()
        if ("ARTIST" !in pageType) return null
        return card.o("title").runs().takeIf { it.isNotBlank() }
    }

    private fun parseCardShelfBrowse(renderer: JsonObject, filterNonMusicAudio: Boolean = false): BrowseItem? {
        val endpoint = renderer.o("onTap").o("browseEndpoint") ?: return null
        val browseId = endpoint.s("browseId") ?: return null
        val pageType = endpoint.o("browseEndpointContextSupportedConfigs")
            .o("browseEndpointContextMusicConfig").s("pageType").orEmpty()
        if ("NON_MUSIC_AUDIO" in pageType) return null
        val title = renderer.o("title").runs()
        if (title.isBlank()) return null
        val subtitle = renderer.o("subtitle").runs()
        if (VIDEO_WORD.containsMatchIn(title) || VIDEO_WORD.containsMatchIn(subtitle)) return null
        if (filterNonMusicAudio && (NON_MUSIC_WORD.containsMatchIn(title) || NON_MUSIC_WORD.containsMatchIn(subtitle))) {
            return null
        }
        return BrowseItem(
            browseId = browseId, title = title, subtitle = subtitle,
            thumbnailUrl = renderer.o("thumbnail").o("musicThumbnailRenderer")
                .o("thumbnail").a("thumbnails").best(),
            type = when {
                "ALBUM" in pageType -> BrowseType.ALBUM
                "ARTIST" in pageType -> BrowseType.ARTIST
                "PLAYLIST" in pageType -> BrowseType.PLAYLIST
                else -> BrowseType.OTHER
            },
        )
    }

    // ---- Account Profile & Channels ----------------------------------------

    data class AccountInfo(
        val name: String,
        val email: String,
        val handle: String,
        val avatarUrl: String
    )

    fun parseAccount(response: JsonElement): AccountInfo? {
        val header = collectRenderers(response, "activeAccountHeaderRenderer").firstOrNull()
            ?: return null
        val name = header.o("accountName").runs()
            .ifBlank { header.o("accountName").s("simpleText").orEmpty() }
            .ifBlank { header.o("accountByline").runs() }
        if (name.isBlank()) return null
        val email = header.o("email").runs()
            .ifBlank { header.o("email").s("simpleText").orEmpty() }
            .ifBlank { header.o("channelHandle").runs() }
        val avatar = header.o("accountPhoto").a("thumbnails").best()
        val handle = header.o("channelHandle").runs()
            .ifBlank { header.o("channelHandle").s("simpleText").orEmpty() }
        return AccountInfo(
            name = name,
            email = email,
            handle = handle,
            avatarUrl = avatar.orEmpty()
        )
    }

    fun parseAccountChannels(root: JsonElement): List<AccountChannel> =
        collectRenderers(root, "accountItem").mapNotNull { item ->
            val name = item.o("accountName").runs()
                .ifBlank { item.o("accountName").s("simpleText").orEmpty() }
            if (name.isBlank()) return@mapNotNull null
            val pageId = item.findString("pageId")
            val dataSyncId = normalizeDataSyncId(item.findString("datasyncIdToken"))
            if (pageId == null && dataSyncId == null) return@mapNotNull null
            AccountChannel(
                name = name,
                subtitle = item.o("channelHandle").runs()
                    .ifBlank { item.o("channelHandle").s("simpleText").orEmpty() }
                    .ifBlank { item.o("accountByline").runs() }
                    .ifBlank { item.o("accountByline").s("simpleText").orEmpty() },
                thumbnailUrl = item.o("accountPhoto").a("thumbnails").best(),
                pageId = pageId,
                dataSyncId = dataSyncId,
                activeOnWeb = (item["isSelected"] as? JsonPrimitive)?.contentOrNull == "true",
            )
        }.distinctBy { it.key }

    // ---- Collection & Artist headers ---------------------------------------

    data class BrowseHeaderMeta(
        val title: String? = null,
        val strapline: String? = null,
        val straplineThumbUrl: String? = null,
        val year: String? = null,
        val description: String? = null,
        val thumbnailUrl: String? = null,
    )

    fun parseBrowseHeaderMeta(root: JsonElement): BrowseHeaderMeta {
        val responsive = collectRenderers(root, "musicResponsiveHeaderRenderer").firstOrNull()
        val detail = collectRenderers(root, "musicDetailHeaderRenderer").firstOrNull()
        val immersive = collectRenderers(root, "musicImmersiveHeaderRenderer").firstOrNull()
            ?: collectRenderers(root, "musicVisualHeaderRenderer").firstOrNull()
        val descShelf = collectRenderers(root, "musicDescriptionShelfRenderer").firstOrNull()

        val title = responsive?.o("title")?.runs()?.takeIf { it.isNotBlank() }
            ?: detail?.o("title")?.runs()?.takeIf { it.isNotBlank() }
            ?: immersive?.o("title")?.runs()?.takeIf { it.isNotBlank() }

        val strapline = responsive?.o("straplineTextOne")?.runs()?.takeIf { it.isNotBlank() }
            ?: detail?.o("subtitle")?.runs()
                ?.split("•")
                ?.map { it.trim() }
                ?.firstOrNull { part ->
                    part.isNotBlank() &&
                        part.lowercase(Locale.ROOT) !in TYPE_WORDS &&
                        !YEAR_REGEX.matches(part)
                }

        val straplineThumbUrl = responsive
            ?.o("straplineThumbnail")
            ?.o("musicThumbnailRenderer")
            ?.o("thumbnail")
            ?.a("thumbnails")
            ?.best()

        val subtitleText = responsive?.o("subtitle")?.runs().orEmpty() +
            " " +
            detail?.o("subtitle")?.runs().orEmpty()
        val year = YEAR_REGEX.find(subtitleText)?.value

        val description = responsive
            ?.o("description")
            ?.o("musicDescriptionShelfRenderer")
            ?.o("description")
            ?.runs()
            ?.takeIf { it.isNotBlank() }
            ?: detail?.o("description")?.runs()?.takeIf { it.isNotBlank() }
            ?: immersive?.o("description")?.runs()?.takeIf { it.isNotBlank() }
            ?: descShelf?.o("description")?.runs()?.takeIf { it.isNotBlank() }

        val thumbnailUrl = responsive?.o("thumbnail")?.o("musicThumbnailRenderer")?.o("thumbnail")?.a("thumbnails")?.best()
            ?: detail?.o("thumbnail")?.o("croppedSquareThumbnailRenderer")?.o("thumbnail")?.a("thumbnails")?.best()
            ?: detail?.o("thumbnail")?.o("musicThumbnailRenderer")?.o("thumbnail")?.a("thumbnails")?.best()
            ?: immersive?.o("thumbnail")?.o("musicThumbnailRenderer")?.o("thumbnail")?.a("thumbnails")?.best()

        return BrowseHeaderMeta(
            title = title,
            strapline = strapline,
            straplineThumbUrl = straplineThumbUrl,
            year = year,
            description = description,
            thumbnailUrl = thumbnailUrl,
        )
    }

    // ---- Helpers ------------------------------------------------------------

    // Safe nullable JSON navigation extensions
    private fun JsonElement?.findString(key: String): String? = when (this) {
        is JsonObject -> (this[key] as? JsonPrimitive)?.contentOrNull
            ?: values.firstNotNullOfOrNull { it.findString(key) }
        is JsonArray -> firstNotNullOfOrNull { it.findString(key) }
        else -> null
    }

    private fun JsonElement?.o(key: String): JsonObject? =
        (this as? JsonObject)?.get(key) as? JsonObject

    private fun JsonElement?.a(key: String): List<JsonElement>? =
        ((this as? JsonObject)?.get(key) as? JsonArray)?.toList()

    private fun JsonElement?.s(key: String): String? =
        ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.contentOrNull

    private fun JsonElement?.runs(): String =
        ((this as? JsonObject)?.get("runs") as? JsonArray)?.joinToString("") {
            ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty()
        }.orEmpty()

    private fun List<JsonElement>?.best(): String? {
        val raw = this?.maxByOrNull {
            ((it as? JsonObject)?.get("width") as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
        }?.let { (it as? JsonObject)?.get("url") as? JsonPrimitive }?.contentOrNull ?: return null
        return if (raw.startsWith("//")) "https:$raw" else raw
    }

    private fun List<JsonElement>?.isNotSquare(): Boolean {
        val first = (this?.firstOrNull() as? JsonObject) ?: return false
        val w = (first["width"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: return false
        val h = (first["height"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: return false
        return w > h + 10
    }

    private val DURATION = Regex("""\d+:\d{2}(:\d{2})?""")
    private val YEAR_REGEX = Regex("""\b(19|20)\d{2}\b""")
    private val TALLY = Regex("""\d[\d,]*(\.\d+)?\s*(M|K|B)?\s*(plays|views|songs|listeners)""", RegexOption.IGNORE_CASE)
    private val VIDEO_WORD = Regex("""\bvideo\b""", RegexOption.IGNORE_CASE)
    private val NON_MUSIC_WORD = Regex("""\b(podcast|podcasts|episode|episodes|audiobook|audiobooks)\b""", RegexOption.IGNORE_CASE)
    private val RUNTIME_PART = Regex("""(\d+)\s*([hms])""", RegexOption.IGNORE_CASE)
    private val SONG_ROW_TYPES = setOf("song", "songs", "single", "singles", "ep")

    private val TYPE_WORDS = setOf(
        "song", "songs", "video", "videos", "album", "albums", "artist", "artists",
        "playlist", "playlists", "ep", "single", "singles", "episode", "episodes",
        "podcast", "podcasts",
    )
}
