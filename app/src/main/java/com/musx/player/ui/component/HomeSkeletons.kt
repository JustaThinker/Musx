package com.musx.player.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme

private const val SKELETON_PULSE_MS = 1050
private val BlockShape = ContinuousCornerShape(6.dp)
private val LineShape = ContinuousCornerShape(4.dp)

private val TitleWidths = listOf(0.68f, 0.46f, 0.58f, 0.74f, 0.52f)
private val SubtitleWidths = listOf(0.34f, 0.44f, 0.27f, 0.38f, 0.31f)

/** Shared skeleton highlight alpha (`0.06f..0.13f`) driven by a single root transition. */
val LocalSkeletonAlpha = compositionLocalOf { 0.09f }

@Composable
fun ProvideHomeSkeletonPulse(
    active: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (!active) {
        content()
        return
    }
    val transition = rememberInfiniteTransition(label = "home_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SKELETON_PULSE_MS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )
    CompositionLocalProvider(LocalSkeletonAlpha provides alpha, content = content)
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: Shape = BlockShape) {
    val base = MusxTheme.colors.surfaceElevated
    val tint = MusxTheme.colors.textPrimary
    val pulseAlpha = LocalSkeletonAlpha.current
    Box(
        modifier
            .clip(shape)
            .background(base)
            .drawBehind {
                drawRect(tint.copy(alpha = pulseAlpha))
            },
    )
}

@Composable
private fun SkeletonLine(fraction: Float, height: Dp, modifier: Modifier = Modifier) {
    ShimmerBox(
        modifier = modifier.fillMaxWidth(fraction).height(height),
        shape = LineShape,
    )
}

@Composable
fun SectionHeaderSkeleton(index: Int = 0) {
    Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
        SkeletonLine(fraction = TitleWidths[index % TitleWidths.size] * 0.7f, height = 25.dp)
    }
}

/**
 * Exact dimension-locked placeholder for `HeroSquareCoverCard` ("Pick up where you left off").
 */
@Composable
fun ResumeCarouselSkeleton(modifier: Modifier = Modifier) {
    val cardCorner = remember { ContinuousCornerShape(12.dp) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 22.dp),
    ) {
        items(
            count = 3,
            key = { "sk_resume_$it" },
            contentType = { "skeleton_resume_card" },
        ) { card ->
            Column(Modifier.width(SHELF_CARD_WIDTH)) {
                ShimmerBox(
                    modifier = Modifier.size(SHELF_CARD_WIDTH),
                    shape = cardCorner,
                )
                Spacer(Modifier.height(6.dp))
                SkeletonLine(fraction = TitleWidths[card % TitleWidths.size], height = 17.dp)
                Spacer(Modifier.height(1.dp))
                SkeletonLine(fraction = SubtitleWidths[card % SubtitleWidths.size], height = 15.dp)
            }
        }
    }
}

/**
 * Exact dimension-locked placeholder for `"Song mixes"` / 4-row horizontal track-list pager.
 */
@Composable
fun TrackMixPagerSkeleton(index: Int = 0) {
    Column(Modifier.padding(bottom = 22.dp)) {
        SectionHeaderSkeleton(index = index)
        BoxWithConstraints {
            val columnWidth = minOf(this.maxWidth * 0.84f, 380.dp)
            LazyRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = false,
            ) {
                items(
                    count = 2,
                    key = { "sk_mix_col_$it" },
                    contentType = { "skeleton_mix_col" },
                ) {
                    Column(Modifier.width(columnWidth)) {
                        repeat(4) { row -> CompactSongRowSkeleton(row) }
                    }
                }
            }
        }
    }
}

@Composable
fun ShelfSkeleton(index: Int = 0, cardWidth: Dp = SHELF_CARD_WIDTH, cardCorner: Dp = 12.dp) {
    val corner = remember(cardCorner) { ContinuousCornerShape(cardCorner) }
    Column(Modifier.padding(bottom = 24.dp)) {
        SectionHeaderSkeleton(index = index)
        LazyRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
        ) {
            items(
                count = 3,
                key = { "sk_card_$it" },
                contentType = { "skeleton_card" },
            ) { card ->
                Column(Modifier.width(cardWidth)) {
                    ShimmerBox(
                        modifier = Modifier.width(cardWidth).aspectRatio(1f),
                        shape = corner,
                    )
                    Spacer(Modifier.height(8.dp))
                    SkeletonLine(fraction = TitleWidths[card % TitleWidths.size], height = 20.dp)
                    Spacer(Modifier.height(2.dp))
                    SkeletonLine(fraction = SubtitleWidths[card % SubtitleWidths.size], height = 17.dp)
                }
            }
        }
    }
}

fun LazyListScope.chipsSkeleton() {
    item(key = "skeleton:chips", contentType = "skeleton_chips") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 16.dp)
                .horizontalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.width(PAGE_GUTTER))
            val widths = listOf(68.dp, 84.dp, 76.dp, 92.dp, 72.dp)
            widths.forEach { width ->
                ShimmerBox(
                    modifier = Modifier
                        .width(width)
                        .height(34.dp),
                    shape = CircleShape
                )
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

fun LazyListScope.feedSkeleton(shelves: Int = 3) {
    if (shelves <= 0) return
    item(key = "skeleton:shelf:0", contentType = "skeleton_mixes") {
        TrackMixPagerSkeleton(index = 0)
    }
    if (shelves > 1) {
        items(
            count = shelves - 1,
            key = { "skeleton:shelf:${it + 1}" },
            contentType = { "skeleton_shelf" },
        ) { idx ->
            ShelfSkeleton(index = idx + 1)
        }
    }
}

fun LazyListScope.feedMoreSkeleton() {
    item(key = "skeleton:more", contentType = "skeleton_more") { ShelfSkeleton() }
}

/**
 * Placeholder for circular artist shelf while home sections load/refresh.
 */
fun LazyListScope.artistsSkeleton() {
    item(key = "skeleton:artists") {
        Column(Modifier.padding(bottom = 24.dp)) {
            SectionHeaderSkeleton(index = 1)
            LazyRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false,
            ) {
                items(4) { idx ->
                    Column(
                        modifier = Modifier.width(128.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ShimmerBox(
                            modifier = Modifier.size(128.dp),
                            shape = CircleShape,
                        )
                        Spacer(Modifier.height(10.dp))
                        SkeletonLine(fraction = TitleWidths[idx % TitleWidths.size], height = 13.dp)
                    }
                }
            }
        }
    }
}

/**
 * Placeholder for YouTube-style "Similar to [Artist]" shelf while home loads/refreshes.
 */
fun LazyListScope.similarSkeleton() {
    item(key = "skeleton:similar") {
        Column(Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(modifier = Modifier.size(40.dp), shape = CircleShape)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    SkeletonLine(fraction = 0.24f, height = 10.dp)
                    Spacer(Modifier.height(6.dp))
                    SkeletonLine(fraction = 0.45f, height = 20.dp)
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false,
            ) {
                items(4) { idx ->
                    Column(
                        modifier = Modifier.width(128.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ShimmerBox(
                            modifier = Modifier.size(128.dp),
                            shape = CircleShape,
                        )
                        Spacer(Modifier.height(10.dp))
                        SkeletonLine(fraction = TitleWidths[idx % TitleWidths.size], height = 13.dp)
                    }
                }
            }
        }
    }
}

/**
 * Placeholder for the Speed Dial grid while the rails are rebuilt. Mirrors the
 * header, 3×3 8dp-gapped grid, and pager dot height so the feed doesn't jump.
 */
fun LazyListScope.speedDialSkeleton() {
    item(key = "skeleton:speed-dial") {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
                SkeletonLine(fraction = 0.36f, height = 20.dp)
                Spacer(Modifier.height(6.dp))
                SkeletonLine(fraction = 0.56f, height = 13.dp)
            }
            Column(
                modifier = Modifier.padding(horizontal = PAGE_GUTTER),
            ) {
                repeat(3) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(3) {
                            ShimmerBox(
                                modifier = Modifier.weight(1f).aspectRatio(1f),
                                shape = ContinuousCornerShape(16.dp),
                            )
                        }
                    }
                    if (row < 2) Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** Placeholder for the Daily Discover header and its 16:9 carousel. */
fun LazyListScope.dailyDiscoverSkeleton() {
    item(key = "skeleton:daily-discover") {
        Column(Modifier.padding(bottom = 24.dp)) {
            Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
                SkeletonLine(fraction = 0.5f, height = 20.dp)
                Spacer(Modifier.height(6.dp))
                SkeletonLine(fraction = 0.72f, height = 13.dp)
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false,
            ) {
                items(4) {
                    ShimmerBox(
                        modifier = Modifier.width(260.dp).aspectRatio(16f / 9f),
                        shape = ContinuousCornerShape(16.dp),
                    )
                }
            }
        }
    }
}

// Skeleton for Forgotten Favorites so the section doesn't pop in without transition
fun LazyListScope.forgottenFavoritesSkeleton() {
    item(key = "skeleton:forgotten-favorites") {
        Column(Modifier.padding(bottom = 24.dp)) {
            Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
                SkeletonLine(fraction = 0.55f, height = 20.dp)
                Spacer(Modifier.height(6.dp))
                SkeletonLine(fraction = 0.42f, height = 13.dp)
            }
            BoxWithConstraints {
                val columnWidth = trackColumnWidth(this.maxWidth)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = false,
                ) {
                    items(2) {
                        Column(Modifier.width(columnWidth)) {
                            repeat(4) { index -> CompactSongRowSkeleton(index) }
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.recentlyPlayedSkeleton() {
    item(key = "skeleton:recently-played") {
        Column(Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    SkeletonLine(fraction = TitleWidths.first() * 0.7f, height = 20.dp)
                }
            }
            BoxWithConstraints {
                val columnWidth = trackColumnWidth(this.maxWidth)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = false,
                ) {
                    item {
                        Column(Modifier.width(columnWidth)) {
                            repeat(4) { index -> CompactSongRowSkeleton(index) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactSongRowSkeleton(index: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(Modifier.size(48.dp), ContinuousCornerShape(8.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            SkeletonLine(fraction = TitleWidths[index % TitleWidths.size], height = 14.dp)
            Spacer(Modifier.height(6.dp))
            SkeletonLine(fraction = SubtitleWidths[index % SubtitleWidths.size], height = 11.dp)
        }
    }
}
