package com.musx.player.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.ui.player.highResArtwork
import com.musx.player.ui.player.computeMeshTintColor
import com.musx.player.ui.player.rememberArtworkMesh
import com.musx.player.ui.theme.MusxTheme

@Composable
fun detailHeroGlassBackground(): Color =
    if (MusxTheme.colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)

@Composable
fun detailHeroTopBarPillBackground(): Color =
    if (MusxTheme.colors.isDark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.72f)

/**
 * Palette-matched hero backdrop driven by [rememberArtworkMesh], fading
 * cleanly into [MusxTheme.colors.background] at the bottom edge so hero cover,
 * metadata, and frosted glass buttons share one continuous color wash.
 */
@Composable
fun HeroArtworkBackdropWash(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    fillFullScreen: Boolean = false,
) {
    val mesh = rememberArtworkMesh(artworkUrl)
    val bgColor = MusxTheme.colors.background
    val isDark = MusxTheme.colors.isDark
    val dominantTint = remember(mesh, isDark) {
        mesh?.let { computeMeshTintColor(it, isDark) }
    }

    Canvas(modifier = modifier) {
        drawRect(bgColor)
        if (mesh != null) {
            drawImage(
                image = mesh,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                alpha = when {
                    fillFullScreen && isDark -> 0.16f
                    fillFullScreen -> 0.09f
                    isDark -> 0.48f
                    else -> 0.15f
                },
                filterQuality = FilterQuality.Low,
            )
            val tint = dominantTint ?: bgColor
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = when {
                        fillFullScreen && isDark -> arrayOf(
                            0.00f to Color.Black.copy(alpha = 0.32f),
                            0.34f to tint.copy(alpha = 0.52f),
                            0.64f to bgColor.copy(alpha = 0.86f),
                            1.00f to bgColor.copy(alpha = 0.96f),
                        )
                        fillFullScreen -> arrayOf(
                            0.00f to Color.White.copy(alpha = 0.55f),
                            0.38f to tint.copy(alpha = 0.72f),
                            0.72f to bgColor.copy(alpha = 0.90f),
                            1.00f to bgColor.copy(alpha = 0.98f),
                        )
                        isDark -> arrayOf(
                            0.00f to Color.Black.copy(alpha = 0.26f),
                            0.36f to tint.copy(alpha = 0.36f),
                            0.72f to bgColor.copy(alpha = 0.82f),
                            0.90f to bgColor.copy(alpha = 0.95f),
                            1.00f to bgColor,
                        )
                        else -> arrayOf(
                            0.00f to Color.White.copy(alpha = 0.55f),
                            0.42f to tint.copy(alpha = 0.60f),
                            0.82f to bgColor.copy(alpha = 0.94f),
                            1.00f to bgColor,
                        )
                    }
                )
            )
        }
    }
}

/**
 * Floating top bar for edge-to-edge detail pages (Album, Playlist, Artist).
 * Uses floating circular/capsule pills over the artwork hero and fades in the
 * page title once the user scrolls past the header.
 */
@Composable
fun DetailHeroTopBar(
    title: String,
    showScrolledTitle: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val pillBg = detailHeroTopBarPillBackground()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showScrolledTitle) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MusxTheme.colors.background.copy(alpha = 0.94f),
                                MusxTheme.colors.background.copy(alpha = 0.78f),
                                Color.Transparent,
                            )
                        )
                    )
                } else {
                    Modifier
                }
            )
            .statusBarsPadding()
            .padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
    ) {
        TopBarBackButton(
            onClick = onBack,
            size = 44.dp,
            backgroundColor = pillBg,
            modifier = Modifier.align(Alignment.CenterStart),
        )

        AnimatedVisibility(
            visible = showScrolledTitle && title.isNotBlank(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 96.dp),
        ) {
            Text(
                text = title,
                style = MusxTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }

        if (trailing != null) {
            val isDark = MusxTheme.colors.isDark
            val liquidBackdrop = if (LocalLiquidGlass.current) LocalLiquidBackdrop.current else null
            val trailingSurface = if (liquidBackdrop != null) {
                Modifier.musxLiquidGlassSurface(
                    backdrop = liquidBackdrop,
                    shape = { CircleShape },
                    containerColor = Color.Unspecified,
                    overlayColor = Color.Transparent,
                    isDark = isDark,
                    blurRadius = 8.dp,
                    refractionHeight = 14.dp,
                    refractionAmount = 18.dp,
                    shadowElevation = 9.dp,
                )
            } else {
                Modifier.clip(CircleShape).background(pillBg)
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(44.dp)
                    .then(trailingSurface)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
    }
}

/**
 * Apple Music iOS 26/27 editorial hero shared by Album (477:11695) and Playlist (689:33603) screens.
 */
@Composable
fun DetailCollectionHero(
    title: String,
    subtitle: String?,
    metadata: String?,
    thumbnailUrl: String?,
    hasTracks: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitleAvatarUrl: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    description: String? = null,
    onAddAllToQueue: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    hasActiveCanvas: Boolean = false,
    canvasBackdrop: (@Composable BoxScope.() -> Unit)? = null,
    isPlaylist: Boolean = false,
    showLosslessBadge: Boolean = true,
    showBackdropWash: Boolean = true,
) {
    var descriptionExpanded by remember(title, description) { mutableStateOf(false) }
    val artworkCorner = if (isPlaylist) 10.dp else 20.dp
    val artworkShape = remember(artworkCorner) { RoundedCornerShape(artworkCorner) }
    val resolvedArt = remember(thumbnailUrl) { thumbnailUrl?.highResArtwork() }
    val bgColor = MusxTheme.colors.background
    val isDark = MusxTheme.colors.isDark
    val playPillBg = Color.White
    val playPillContent = Color.Black

    Box(modifier = modifier.fillMaxWidth()) {
        if (showBackdropWash) {
            HeroArtworkBackdropWash(
                artworkUrl = resolvedArt,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Apple Music iOS 26/27 full-bleed motion Canvas hero melting via alpha mask into the backdrop
        if (hasActiveCanvas && canvasBackdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
                    .align(Alignment.TopCenter)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Black,
                                    0.58f to Color.Black,
                                    0.84f to Color.Black.copy(alpha = 0.40f),
                                    1.00f to Color.Transparent,
                                )
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                if (!resolvedArt.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                canvasBackdrop()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 60.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (hasActiveCanvas && canvasBackdrop != null) {
                Spacer(Modifier.height(238.dp))
            } else {
                // Centered artwork card (249.dp, Figma 477:11695 / 689:33603)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PAGE_GUTTER),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(249.dp)
                            .shadow(
                                elevation = 24.dp,
                                shape = artworkShape,
                                ambientColor = Color.Black.copy(alpha = 0.35f),
                                spotColor = Color.Black.copy(alpha = 0.45f),
                            )
                            .clip(artworkShape)
                            .background(MusxTheme.colors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!resolvedArt.isNullOrBlank()) {
                            AsyncImage(
                                model = resolvedArt,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            CoverPlaceholder(Modifier.fillMaxSize())
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Centered Title, Artist/Curator & Metadata (Figma 477:11695 & 689:33603)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MusxTheme.typography.headline.copy(
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.45).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MusxTheme.colors.textPrimary,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = if (onSubtitleClick != null) {
                            Modifier
                                .clip(ContinuousCornerShape(10.dp))
                                .clickable(onClick = onSubtitleClick)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        } else {
                            Modifier
                        },
                    ) {
                        Text(
                            text = subtitle,
                            style = MusxTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (onSubtitleClick != null) {
                                    MusxTheme.colors.accent
                                } else {
                                    MusxTheme.colors.textSecondary
                                },
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!metadata.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = metadata,
                        style = MusxTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color.White.copy(alpha = 0.62f) else MusxTheme.colors.textTertiary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Centered 3-Button Row: [ 50.dp Shuffle | 154x50.dp Play Pill | 50.dp Queue/Share ]
            if (hasTracks || onAddAllToQueue != null || onShare != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PAGE_GUTTER),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasTracks) {
                        MusxIconButton(
                            onClick = onShuffle,
                            size = 50.dp,
                            backgroundColor = detailHeroGlassBackground(),
                            useLiquidGlass = true,
                            contentDescription = stringResource(R.string.library_shuffle),
                        ) {
                            MusxIconShuffle(
                                tint = MusxTheme.colors.textPrimary,
                                size = 18.dp,
                            )
                        }

                        val playPressState = rememberGlasmioPressState { 154f }
                        val liquidGlassEnabled = LocalLiquidGlass.current
                        Row(
                            modifier = Modifier
                                .width(154.dp)
                                .height(50.dp)
                                .shadow(
                                    elevation = if (liquidGlassEnabled) 12.dp else if (isDark) 0.dp else 10.dp,
                                    shape = RoundedCornerShape(25.dp),
                                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.08f),
                                    spotColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f),
                                )
                                .glasmioPressFeedback(
                                    state = playPressState,
                                    liftDp = 4f,
                                    glowColor = Color.Black,
                                    glowMaxAlpha = if (liquidGlassEnabled) 0.18f else 0.10f,
                                    shape = RoundedCornerShape(25.dp),
                                )
                                .clip(RoundedCornerShape(25.dp))
                                .background(playPillBg)
                                .clickable(onClick = onPlay),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MusxIconApplePlay(
                                tint = playPillContent,
                                size = 24.dp,
                            )
                            Text(
                                text = stringResource(R.string.action_play),
                                style = MusxTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.43).sp,
                                ),
                                color = playPillContent,
                                maxLines = 1,
                            )
                        }
                    }

                    val secondaryAction = if (hasTracks && onAddAllToQueue != null) {
                        onAddAllToQueue
                    } else {
                        onShare
                    }
                    if (secondaryAction != null) {
                        MusxIconButton(
                            onClick = secondaryAction,
                            size = 50.dp,
                            backgroundColor = detailHeroGlassBackground(),
                            useLiquidGlass = true,
                            contentDescription = stringResource(
                                if (hasTracks && onAddAllToQueue != null) R.string.action_add_to_queue else R.string.action_share
                            ),
                        ) {
                            if (hasTracks && onAddAllToQueue != null) {
                                MusxIconQueueAdd(
                                    tint = MusxTheme.colors.textPrimary,
                                    size = 19.dp,
                                )
                            } else {
                                MusxIconShare(
                                    tint = MusxTheme.colors.textPrimary,
                                    size = 18.dp,
                                )
                            }
                        }
                    }
                }
            }

        }
    }
}

enum class CollectionSortOrder {
    DEFAULT,
    TITLE,
    DURATION,
    REVERSE,
}

fun applyCollectionSortAndFilter(
    songs: List<Song>,
    query: String,
    sortOrder: CollectionSortOrder,
): List<Song> {
    val cleanQuery = query.trim()
    val filtered = if (cleanQuery.isEmpty()) {
        songs
    } else {
        songs.filter {
            it.title.contains(cleanQuery, ignoreCase = true) ||
                it.artist.contains(cleanQuery, ignoreCase = true)
        }
    }
    return when (sortOrder) {
        CollectionSortOrder.DEFAULT -> filtered
        CollectionSortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
        CollectionSortOrder.DURATION -> filtered.sortedByDescending { it.duration }
        CollectionSortOrder.REVERSE -> filtered.asReversed()
    }
}

@Composable
fun CollectionTracksToolbar(
    trackCount: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchVisible: Boolean,
    onToggleSearch: () -> Unit,
    sortOrder: CollectionSortOrder,
    onSortOrderChange: (CollectionSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER)
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.detail_tracks),
                    style = MusxTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MusxTheme.colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.detail_song_count, trackCount),
                    style = MusxTheme.typography.bodySmall,
                    color = MusxTheme.colors.textTertiary,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MusxIconButton(
                    onClick = onToggleSearch,
                    size = 40.dp,
                    backgroundColor = if (searchVisible) MusxTheme.colors.surfaceElevated else Color.Transparent,
                    contentDescription = stringResource(R.string.collection_filter_hint),
                ) {
                    if (searchVisible) {
                        MusxIconClose(tint = MusxTheme.colors.accent, size = 18.dp)
                    } else {
                        MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 19.dp)
                    }
                }

                Box {
                    MusxIconButton(
                        onClick = { showSortMenu = true },
                        size = 40.dp,
                        backgroundColor = if (sortOrder != CollectionSortOrder.DEFAULT) MusxTheme.colors.surfaceElevated else Color.Transparent,
                        contentDescription = stringResource(R.string.collection_sort_label),
                    ) {
                        MusxIconSort(
                            tint = if (sortOrder != CollectionSortOrder.DEFAULT) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                            size = 19.dp,
                        )
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier.background(
                            MusxTheme.colors.surfaceElevated,
                            ContinuousCornerShape(14.dp),
                        ),
                    ) {
                        val options = listOf(
                            CollectionSortOrder.DEFAULT to R.string.collection_sort_default,
                            CollectionSortOrder.TITLE to R.string.collection_sort_title,
                            CollectionSortOrder.DURATION to R.string.collection_sort_duration,
                            CollectionSortOrder.REVERSE to R.string.collection_sort_reverse,
                        )
                        options.forEach { (option, labelRes) ->
                            val selected = sortOrder == option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MusxTheme.typography.bodyMedium,
                                        color = if (selected) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        MusxIconCheck(
                                            tint = MusxTheme.colors.accent,
                                            size = 17.dp,
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showSortMenu = false
                                    onSortOrderChange(option)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (searchVisible) {
            val shape = remember { ContinuousCornerShape(14.dp) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(shape)
                    .background(MusxTheme.colors.surfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MusxIconSearch(
                    tint = MusxTheme.colors.textTertiary,
                    size = 17.dp,
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.collection_filter_hint),
                            style = MusxTheme.typography.bodyMedium,
                            color = MusxTheme.colors.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                        cursorBrush = SolidColor(MusxTheme.colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    MusxIconClose(
                        tint = MusxTheme.colors.textSecondary,
                        size = 17.dp,
                        modifier = Modifier.clickable { onSearchQueryChange("") },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistSpotlightRow(
    artistName: String,
    avatarUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = remember { ContinuousCornerShape(16.dp) }
    val resolvedAvatar = remember(avatarUrl) { avatarUrl?.highResArtwork() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .clip(cardShape)
            .background(MusxTheme.colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MusxTheme.colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (!resolvedAvatar.isNullOrBlank()) {
                AsyncImage(
                    model = resolvedAvatar,
                    contentDescription = artistName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = artistName.trim().take(1).uppercase(),
                    style = MusxTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MusxTheme.colors.textPrimary,
                    ),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.action_go_to_artist).uppercase(),
                style = MusxTheme.typography.labelSmall.copy(
                    letterSpacing = 0.8.sp,
                    color = MusxTheme.colors.textTertiary,
                ),
                maxLines = 1,
            )
            Text(
                text = artistName,
                style = MusxTheme.typography.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                color = MusxTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        MusxIconChevronRight(
            tint = MusxTheme.colors.textTertiary,
            size = 18.dp,
        )
    }
}

/**
 * Formats total track duration for collection headers (e.g., "42 min" or "1 hr 18 min").
 */
fun formatCollectionDuration(songs: List<Song>): String? {
    val totalMs = songs.sumOf { it.duration.coerceAtLeast(0L) }
    if (totalMs <= 0L) return null
    val totalMinutes = (totalMs / 60_000L).toInt().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours hr $minutes min"
        hours > 0 -> "$hours hr"
        else -> "$totalMinutes min"
    }
}
