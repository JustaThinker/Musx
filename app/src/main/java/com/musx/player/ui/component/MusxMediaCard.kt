package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.musx.player.ui.theme.MusxTheme

/**
 * Unified shelf/grid media card used across Home, Search, Album, Artist, Detail,
 * Explore, Library, and Stats so corner radii, art-to-text spacing, typography,
 * and active-playback indicators stay consistent everywhere.
 */
@Composable
fun MusxMediaCard(
    title: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    subtitleSuffix: String? = null,
    compact: Boolean = false,
    circular: Boolean = false,
    aspectRatio: Float = 1f,
    cardWidth: Dp? = when {
        compact && circular -> 108.dp
        compact -> COMPACT_SHELF_CARD_WIDTH
        circular -> ARTIST_SHELF_CARD_WIDTH
        else -> SHELF_CARD_WIDTH
    },
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    titleMaxLines: Int = 1,
    subtitleMaxLines: Int = 1,
    artworkOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val cardShape = remember(compact, circular) {
        when {
            circular -> CircleShape
            else -> ContinuousCornerShape(12.dp)
        }
    }
    val alignment = if (circular) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (circular) TextAlign.Center else TextAlign.Start
    val widthModifier = if (cardWidth != null) Modifier.width(cardWidth) else Modifier

    Column(
        modifier = widthModifier
            .then(modifier)
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress),
        horizontalAlignment = alignment,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(cardShape)
                .background(MusxTheme.colors.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val density = LocalDensity.current
                val (targetWidthPx, targetHeightPx) = remember(cardWidth, aspectRatio, density) {
                    with(density) {
                        val widthPx = (cardWidth ?: 180.dp).roundToPx().coerceAtLeast(1)
                        val heightPx = (widthPx / aspectRatio).roundToInt().coerceAtLeast(1)
                        widthPx to heightPx
                    }
                }
                val request = remember(thumbnailUrl, targetWidthPx, targetHeightPx, context) {
                    ImageRequest.Builder(context)
                        .data(thumbnailUrl)
                        .crossfade(160)
                        .size(targetWidthPx, targetHeightPx)
                        .precision(Precision.INEXACT)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CoverPlaceholder(modifier = Modifier.fillMaxSize())
            }

            if (isCurrent && isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(if (compact) 28.dp else 34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SearchPlayingBars(Modifier.size(if (compact) 14.dp else 16.dp))
                }
            }

            artworkOverlay?.invoke(this)
        }

        Spacer(Modifier.height(8.dp))

        val titleStyle = if (compact) {
            MusxTheme.typography.rowTitle.copy(
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                textAlign = textAlign,
            )
        } else {
            MusxTheme.typography.rowTitle.copy(
                color = if (isCurrent) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                textAlign = textAlign,
            )
        }
        BasicText(
            text = title,
            style = titleStyle,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            val subtitleStyle = if (compact) {
                MusxTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = MusxTheme.colors.textSecondary,
                    textAlign = textAlign,
                )
            } else {
                MusxTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MusxTheme.colors.textSecondary,
                    textAlign = textAlign,
                )
            }
            if (subtitleSuffix.isNullOrEmpty()) {
                BasicText(
                    text = subtitle,
                    style = subtitleStyle,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = subtitle,
                        style = subtitleStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    BasicText(
                        text = subtitleSuffix,
                        style = subtitleStyle,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
