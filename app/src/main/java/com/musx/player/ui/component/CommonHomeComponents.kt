package com.musx.player.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.launch

val PAGE_GUTTER = 20.dp
val BAR_GUTTER = PAGE_GUTTER
val COMPACT_SHELF_CARD_WIDTH = 138.dp
val ARTIST_SHELF_CARD_WIDTH = 124.dp
val SHELF_CARD_WIDTH = 138.dp
val LIBRARY_CARD_WIDTH = 138.dp
val VIDEO_CARD_WIDTH = 245.dp
val VIDEO_ASPECT = 16f / 9f

private const val TRACK_COLUMN_FRACTION = 0.88f
private val TRACK_COLUMN_MAX_WIDTH = 400.dp

fun trackColumnWidth(available: Dp): Dp =
    minOf(available * TRACK_COLUMN_FRACTION, TRACK_COLUMN_MAX_WIDTH)

fun Modifier.trackArtSize(height: Dp, isVideo: Boolean): Modifier =
    if (isVideo) size(width = height * (16f / 9f), height = height) else size(height)

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.longPressMenuClickable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier = if (onLongClick != null) {
    this.combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick
    )
} else {
    this.clickable(onClick = onClick)
}

@Composable
fun SearchPlayingBars(modifier: Modifier = Modifier) {
    val bar1 = remember { Animatable(0.3f) }
    val bar2 = remember { Animatable(0.7f) }
    val bar3 = remember { Animatable(0.5f) }

    LaunchedEffect(Unit) {
        launch {
            bar1.animateTo(
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse)
            )
        }
        launch {
            bar2.animateTo(
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse)
            )
        }
        launch {
            bar3.animateTo(
                targetValue = 0.85f,
                animationSpec = infiniteRepeatable(tween(550, easing = LinearEasing), RepeatMode.Reverse)
            )
        }
    }

    val primary = MusxTheme.colors.accent
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width / 3f - 2.dp.toPx()
        val corner = CornerRadius(2.dp.toPx())
        val h1 = size.height * bar1.value
        val h2 = size.height * bar2.value
        val h3 = size.height * bar3.value

        drawRoundRect(primary, Offset(0f, size.height - h1), Size(w, h1), cornerRadius = corner)
        drawRoundRect(primary, Offset(w + 3.dp.toPx(), size.height - h2), Size(w, h2), cornerRadius = corner)
        drawRoundRect(primary, Offset((w + 3.dp.toPx()) * 2, size.height - h3), Size(w, h3), cornerRadius = corner)
    }
}

@Composable
fun RowMoreButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(38.dp)) {
        MusxIconMoreHoriz(
            tint = MusxTheme.colors.textSecondary,
            size = 19.dp,
        )
    }
}

@Composable
fun ShelfRow(
    contentPadding: PaddingValues,
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
    state: LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    LazyRow(
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement,
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
fun SignInBanner(
    onSignIn: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = remember { ContinuousCornerShape(16.dp) }
    Box(
        modifier = modifier
            .padding(horizontal = PAGE_GUTTER)
            .fillMaxWidth()
            .clip(shape)
            .background(MusxTheme.colors.surfaceElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MusxTheme.colors.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MusxTheme.colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.sign_in_banner_title),
                    style = MusxTheme.typography.rowTitle,
                    color = MusxTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.sign_in_banner_description),
                    style = MusxTheme.typography.bodySmall,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onSignIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MusxTheme.colors.accent,
                    contentColor = MusxTheme.colors.onAccent,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(stringResource(R.string.action_sign_in), style = MusxTheme.typography.labelMedium)
            }
            if (onDismiss != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    MusxIconClose(
                        tint = MusxTheme.colors.textSecondary.copy(alpha = 0.7f),
                        size = 14.dp
                    )
                }
            }
        }
    }
}

@Composable
fun TopBarAccountButton(
    account: YouTubeAccount?,
    onClick: () -> Unit,
    onSwipeProfile: ((forward: Boolean) -> Boolean)? = null,
    avatarSize: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val translation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    IconButton(
        onClick = onClick,
        modifier = modifier
            .graphicsLayer { translationY = translation.value }
            .pointerInput(onSwipeProfile) {
                if (onSwipeProfile == null) return@pointerInput
                var drag = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { change, amount -> change.consume(); drag += amount },
                    onDragEnd = {
                        if (kotlin.math.abs(drag) < 28f) return@detectVerticalDragGestures
                        if (!onSwipeProfile.invoke(drag > 0f)) scope.launch {
                            translation.snapTo(if (drag > 0f) 9f else -9f)
                            translation.animateTo(0f, spring())
                        }
                    },
                )
            },
    ) {
        val photo = account?.avatarUrl?.takeIf { it.isNotBlank() }
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = stringResource(R.string.accessibility_account_settings),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(MusxTheme.colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = stringResource(R.string.accessibility_account_settings),
                    tint = MusxTheme.colors.textSecondary,
                    modifier = Modifier.size(avatarSize * 0.56f),
                )
            }
        }
    }
}
