package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.MoodGenre
import com.musx.player.data.model.MoodGenreSection
import com.musx.player.data.model.SearchSource
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxPageTitle
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.MusxSlidingPill
import com.musx.player.ui.component.ShimmerBox
import com.musx.player.ui.component.glasmioPressFeedback
import com.musx.player.ui.component.musxGlassCardSurface
import com.musx.player.ui.component.rememberGlasmioPressState
import com.musx.player.ui.theme.MusxTheme

/** Gap between blocks on the Search landing screen. */
private val SEARCH_BLOCK_GAP = 22.dp
private const val CATEGORY_TILE_ASPECT = 1.48f

private fun fallbackMoodColor(title: String): Color =
    when ((title.hashCode() and Int.MAX_VALUE) % 8) {
        0 -> Color(0xFFD94A5A)
        1 -> Color(0xFFC94F8A)
        2 -> Color(0xFF7C5CFF)
        3 -> Color(0xFF4778E8)
        4 -> Color(0xFFD98B2B)
        5 -> Color(0xFF2096A8)
        6 -> Color(0xFF3A9BD4)
        else -> Color(0xFF359E6E)
    }

@Composable
fun MoodAndGenreCard(
    title: String,
    stripeColor: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnailUrl: String? = null,
) {
    val tileShape = remember { ContinuousCornerShape(16.dp) }
    val tintColor = remember(stripeColor, title) {
        stripeColor?.let { Color(it.toInt()) } ?: fallbackMoodColor(title)
    }
    val topColor = remember(tintColor) { lerp(tintColor, Color.Black, 0.14f) }
    val bottomColor = remember(tintColor) { lerp(tintColor, Color.Black, 0.48f) }

    Box(
        modifier = modifier
            .aspectRatio(CATEGORY_TILE_ASPECT)
            .clip(tileShape)
            .background(Brush.linearGradient(listOf(topColor, bottomColor)))
            .clickable(onClick = onClick),
    ) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.84f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to tintColor.copy(alpha = 0.22f),
                                0.48f to Color.Black.copy(alpha = 0.20f),
                                1.00f to Color.Black.copy(alpha = 0.72f),
                            )
                        )
                    )
            )
        } else {
            // Soft luminous corner orb when category has no artwork
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 22.dp, y = (-22).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }

        BasicText(
            text = title,
            style = MusxTheme.typography.titleMedium.copy(
                fontSize = 15.5.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun SearchDiscoverTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    secondaryTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tileShape = remember { ContinuousCornerShape(16.dp) }
    val startColor = remember(tint) { lerp(tint, Color.Black, 0.24f) }
    val endColor = remember(secondaryTint) { lerp(secondaryTint, Color.Black, 0.56f) }
    Box(
        modifier = modifier
            .aspectRatio(CATEGORY_TILE_ASPECT)
            .clip(tileShape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.TopEnd)
                .offset(x = 14.dp, y = (-14).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.20f))
                .align(Alignment.TopEnd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MusxTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.80f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A section heading on the search landing — one weight, one size, every block. */
@Composable
private fun SearchSectionHeading(text: String) {
    BasicText(
        text = text,
        style = MusxTheme.typography.titleLarge.copy(
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MusxTheme.colors.textPrimary,
        ),
    )
}

@Composable
private fun BrowsableCategoryGrid(
    items: List<MoodGenre>,
    artworks: Map<String, String>,
    onItemClick: (MoodGenre) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    MoodAndGenreCard(
                        title = item.title,
                        stripeColor = item.stripeColor,
                        thumbnailUrl = artworks["${item.browseId}|${item.params}"],
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun SearchScreen(
    query: String,
    source: SearchSource,
    onOpenSearchHistory: () -> Unit,
    onCategoryClick: (String, String?, String?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState = rememberLazyListState(),
    exploreSections: List<MoodGenreSection> = emptyList(),
    moodGenreArtworks: Map<String, String> = emptyMap(),
    onClearQuery: (() -> Unit)? = null,
    sectionsLoading: Boolean = false,
    sectionsError: String? = null,
    onRetrySections: (() -> Unit)? = null,
    onOpenCharts: (() -> Unit)? = null,
    onOpenNewReleases: (() -> Unit)? = null,
) {
    MusxLiquidWashLayer(
        washColor = LocalAmbientWashTint.current,
        isDark = MusxTheme.colors.isDark,
        listState = listState,
        modifier = modifier,
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(SEARCH_BLOCK_GAP)
    ) {
        item(key = "search_header") {
            if (onBack != null) {
                MusxOverlayHeader(
                    title = stringResource(R.string.search_title),
                    onBack = onBack,
                )
            } else {
                MusxPageTitle(title = stringResource(R.string.search_title))
            }
        }

        // The bar opens SearchHistoryScreen where live query input, history, and suggestions live.
        item(key = "search_input") {
            val searchShape = ContinuousCornerShape(18.dp)
            val liquidGlass = LocalLiquidGlass.current
            val pressState = rememberGlasmioPressState { 260f }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MusxScreenInset)
                    .glasmioPressFeedback(
                        state = pressState,
                        liftDp = 3f,
                        glowColor = if (MusxTheme.colors.isDark) Color.White else Color.Black,
                        glowMaxAlpha = if (liquidGlass) 0.24f else 0.14f,
                        shape = searchShape,
                    )
                    .musxGlassCardSurface(
                        shape = searchShape,
                        blurRadius = 8.dp,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenSearchHistory
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 18.dp)
                BasicText(
                    text = query.ifBlank { source.placeholder },
                    style = MusxTheme.typography.bodyLarge.copy(
                        color = if (query.isBlank()) {
                            MusxTheme.colors.textTertiary
                        } else {
                            MusxTheme.colors.textPrimary
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (query.isNotBlank() && onClearQuery != null) {
                    MusxIconButton(
                        onClick = onClearQuery,
                        size = 24.dp,
                        contentDescription = stringResource(R.string.action_search_clear),
                    ) {
                        MusxIconClose(tint = MusxTheme.colors.textTertiary, size = 14.dp)
                    }
                }
            }
        }

        when {
            exploreSections.isNotEmpty() -> {
                exploreSections.forEachIndexed { sectionIndex, section ->
                    item(key = "explore_section_$sectionIndex") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MusxScreenInset),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SearchSectionHeading(section.title)

                            BrowsableCategoryGrid(
                                items = section.items,
                                artworks = moodGenreArtworks,
                                onItemClick = { item ->
                                    onCategoryClick(item.title, item.browseId, item.params)
                                }
                            )
                        }
                    }
                }
            }
            sectionsLoading -> {
                items(2, key = { "explore_skeleton_$it" }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MusxScreenInset),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .width(140.dp)
                                .height(20.dp),
                        )
                        repeat(3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ShimmerBox(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(CATEGORY_TILE_ASPECT),
                                    shape = ContinuousCornerShape(16.dp),
                                )
                                ShimmerBox(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(CATEGORY_TILE_ASPECT),
                                    shape = ContinuousCornerShape(16.dp),
                                )
                            }
                        }
                    }
                }
            }
            sectionsError != null && onRetrySections != null -> {
                item(key = "explore_error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MusxScreenInset, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MusxTheme.colors.surfaceElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MusxTheme.colors.textSecondary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        BasicText(
                            text = "Couldn't load explore categories",
                            style = MusxTheme.typography.titleMedium.copy(
                                color = MusxTheme.colors.textPrimary,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        BasicText(
                            text = "You can still search above, or retry loading categories.",
                            style = MusxTheme.typography.bodySmall.copy(
                                color = MusxTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            ),
                        )
                        MusxButton(
                            text = stringResource(R.string.action_retry),
                            onClick = onRetrySections,
                            variant = MusxButtonVariant.CONTAINER,
                        )
                    }
                }
            }
        }
    }
    }
}

/**
 * Compact sliding pill to switch between YouTube and JioSaavn on the search input screen.
 */
@Composable
fun SearchSourceSelector(
    selected: SearchSource,
    onSelect: (SearchSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    MusxSlidingPill(
        options = SearchSource.entries,
        selected = selected,
        labelOf = { it.label },
        onSelect = onSelect,
        modifier = modifier,
    )
}
