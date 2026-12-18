package com.musx.player.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.musx.player.R
import com.musx.player.data.model.AccountChannel
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Spotify-style left side drawer (`SettingDialoge`):
 * - Slides horizontally from screen start
 * - Structure:
 *     1. Active Account header & expandable profile/channel selector
 *     2. "Add account" action
 *     3. Navigation & utilities: Listening History, Listen Together, Settings, About & Updates
 *     4. Sign Out
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun SettingDialoge(
    visible: Boolean = true,
    onDismissRequest: () -> Unit,
    account: YouTubeAccount?,
    accounts: List<YouTubeAccount> = emptyList(),
    channels: List<AccountChannel> = emptyList(),
    isChannelsLoading: Boolean = false,
    onSelectAccount: ((YouTubeAccount) -> Unit)? = null,
    onSelectChannel: ((AccountChannel) -> Unit)? = null,
    onRequestLoadChannels: (() -> Unit)? = null,
    onAddAccountClick: () -> Unit,
    onHistoryClick: (() -> Unit)? = null,
    onListenTogetherClick: (() -> Unit)? = null,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onRemoveAccount: ((YouTubeAccount) -> Unit)? = null,
    onSignOutClick: (() -> Unit)? = null,
    onOpenChannelClick: (() -> Unit)? = null,
    hasUpdate: Boolean = false,
    hazeState: HazeState? = null,
    reduceBlur: Boolean = false,
) {
    val currentAccount: YouTubeAccount? = account
    val drawerShape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp)
    val container = MusxTheme.colors.surface
    val drawerSurfaceMod = if (!reduceBlur && hazeState != null) {
        Modifier.optimizedHazeEffect(
            state = hazeState,
            style = HazeMaterials.regular(container),
        )
    } else {
        Modifier.background(container)
    }
    var isExpanded by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()
    var drawerWidthPx by remember { mutableFloatStateOf(720f) }
    val dragOffsetX = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            dragOffsetX.snapTo(0f)
        } else {
            isExpanded = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.zIndex(50f),
        enter = fadeIn(tween(220, easing = MusxSheetEasing)),
        exit = fadeOut(tween(180, easing = MusxSheetEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(
                        alpha = 0.65f * (1f - (-dragOffsetX.value / drawerWidthPx.coerceAtLeast(1f))).coerceIn(0f, 1f),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = GlasmioControlMotion.SheetNormalDamping,
                                stiffness = GlasmioControlMotion.SheetStiffness,
                                visibilityThreshold = IntOffset(1, 1),
                            ),
                        ) { -it },
                        exit = slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = GlasmioControlMotion.SheetNormalDamping,
                                stiffness = GlasmioControlMotion.SheetStiffness,
                                visibilityThreshold = IntOffset(1, 1),
                            ),
                        ) { -it },
                    )
                    .onSizeChanged { if (it.width > 0) drawerWidthPx = it.width.toFloat() }
                    .graphicsLayer { translationX = dragOffsetX.value }
                    .pointerInput(viewConfig, density) {
                        val maxVelocity = viewConfig.maximumFlingVelocity
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val pointer = down.id
                            var start: PointerInputChange? = null
                            while (start == null) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer }
                                    ?: return@awaitEachGesture
                                if (!change.pressed || change.isConsumed) return@awaitEachGesture
                                val moved = change.position - down.position
                                if (moved.getDistance() < viewConfig.touchSlop) continue
                                if (moved.x >= 0f || abs(moved.x) <= abs(moved.y)) return@awaitEachGesture
                                change.consume()
                                start = change
                            }
                            val slopped = start
                            val tracker = VelocityTracker()
                            tracker.addPointerInputChange(down)
                            tracker.addPointerInputChange(slopped)
                            var offset = (slopped.position.x - down.position.x).coerceAtMost(0f)
                            scope.launch { dragOffsetX.snapTo(offset) }
                            val finished = drag(pointer) { change ->
                                val dx = change.positionChange().x
                                change.consume()
                                tracker.addPointerInputChange(change)
                                offset = (offset + dx).coerceAtMost(0f)
                                scope.launch { dragOffsetX.snapTo(offset) }
                            }
                            val velX = if (finished) {
                                tracker.calculateVelocity().x.coerceIn(-maxVelocity, maxVelocity)
                            } else {
                                0f
                            }
                            val projected = GlasmioControlMotion.projectedOffset(dragOffsetX.value, velX, density)
                            val shouldDismiss = velX <= -GlasmioControlMotion.SheetHighSpeedThresholdDp * density ||
                                projected < -drawerWidthPx * 0.42f
                            if (shouldDismiss) {
                                onDismissRequest()
                            } else {
                                scope.launch {
                                    dragOffsetX.animateTo(
                                        0f,
                                        GlasmioControlMotion.sheetSpring(
                                            highSpeed = abs(velX) >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    .fillMaxHeight()
                    .fillMaxWidth(0.84f)
                    .widthIn(max = 316.dp)
                    .clip(drawerShape)
                    .then(drawerSurfaceMod)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = drawerShape,
                color = Color.Transparent,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 1. Active Account Header Card with expandable switcher (tucks "+ Add YouTube account" inside)
                    val canExpandAccount = currentAccount != null || accounts.isNotEmpty()
                    item(key = "account_header") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (canExpandAccount) {
                                        val willExpand = !isExpanded
                                        isExpanded = willExpand
                                        if (willExpand && currentAccount != null && channels.isEmpty() && !isChannelsLoading) {
                                            onRequestLoadChannels?.invoke()
                                        }
                                    } else {
                                        onDismissRequest()
                                        onAddAccountClick()
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MusxTheme.colors.surfaceVariant,
                            border = BorderStroke(MusxCardBorderWidth, MusxTheme.colors.cardBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (currentAccount != null && currentAccount.avatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = currentAccount.avatarUrl,
                                            contentDescription = stringResource(R.string.settings_profile_photo),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MusxTheme.colors.surfaceElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Outlined.Person,
                                                contentDescription = stringResource(R.string.accessibility_account),
                                                tint = MusxTheme.colors.textSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentAccount?.name ?: stringResource(R.string.account_anonymous),
                                            style = MusxTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MusxTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currentAccount?.email?.takeIf { it.isNotBlank() }
                                                ?: if (currentAccount != null) stringResource(R.string.account_logged_in) else stringResource(R.string.account_tap_to_log_in),
                                            style = MusxTheme.typography.bodySmall,
                                            color = if (currentAccount != null) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (canExpandAccount) {
                                        val rotation by animateFloatAsState(
                                            targetValue = if (isExpanded) 180f else 0f,
                                            label = "chevron_rotation"
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = MusxTheme.colors.textSecondary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer { rotationZ = rotation }
                                        )
                                    }
                                }

                                // Shrinkable / expandable profile, channel switcher & "+ Add YouTube account"
                                AnimatedVisibility(
                                    visible = isExpanded && canExpandAccount,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MusxTheme.colors.divider,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                        )

                                        if (currentAccount != null) {
                                            // 1) Brand channels / profile list
                                            if (channels.isNotEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.account_channel_listening_as),
                                                    style = MusxTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MusxTheme.colors.textSecondary,
                                                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 2.dp)
                                                )
                                                channels.forEach { channel ->
                                                    val isChannelSelected = if (currentAccount.pageId != null) {
                                                        channel.pageId == currentAccount.pageId
                                                    } else {
                                                        channel.pageId == null && (channel.dataSyncId == currentAccount.dataSyncId || channel.name == currentAccount.name)
                                                    }
                                                    ProfileRowItem(
                                                        title = channel.name,
                                                        subtitle = channel.subtitle.takeIf(String::isNotBlank)
                                                            ?: stringResource(if (channel.pageId != null) R.string.account_channel_brand else R.string.account_channel_personal),
                                                        avatarUrl = channel.thumbnailUrl,
                                                        isSelected = isChannelSelected,
                                                        onClick = {
                                                            onSelectChannel?.invoke(channel)
                                                            onDismissRequest()
                                                        }
                                                    )
                                                }
                                            }

                                            // Channels loading state
                                            if (isChannelsLoading) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MusxTheme.colors.accent
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(R.string.account_channel_loading),
                                                        style = MusxTheme.typography.bodySmall,
                                                        color = MusxTheme.colors.textSecondary
                                                    )
                                                }
                                            }
                                        }

                                        // 2) Saved accounts
                                        val otherAccounts = if (currentAccount != null) {
                                            accounts.filter {
                                                it.email != currentAccount.email || (it.pageId != null && it.pageId != currentAccount.pageId)
                                            }
                                        } else {
                                            accounts
                                        }
                                        if (otherAccounts.isNotEmpty()) {
                                            Text(
                                                text = stringResource(R.string.account_switch_profile),
                                                style = MusxTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MusxTheme.colors.textSecondary,
                                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
                                            )
                                            otherAccounts.forEach { acc ->
                                                ProfileRowItem(
                                                    title = acc.name,
                                                    subtitle = acc.email,
                                                    avatarUrl = acc.avatarUrl,
                                                    isSelected = false,
                                                    onClick = {
                                                        onSelectAccount?.invoke(acc)
                                                        onDismissRequest()
                                                    }
                                                )
                                            }
                                        }

                                        // 3) Tucked "+ Add YouTube account" inside switcher
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .clip(MusxDialogDefaults.ItemShape)
                                                .clickable {
                                                    onDismissRequest()
                                                    onAddAccountClick()
                                                }
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                tint = MusxTheme.colors.accent,
                                                modifier = Modifier.size(19.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.account_add_youtube),
                                                style = MusxTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MusxTheme.colors.accent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "settings_divider") {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                            thickness = 0.5.dp,
                            color = MusxTheme.colors.divider
                        )
                    }

                    // 2. Listening History Row
                    if (onHistoryClick != null) {
                        item(key = "history_row") {
                            DialogActionItem(
                                icon = Icons.Outlined.History,
                                label = stringResource(R.string.history_title),
                                onClick = {
                                    onDismissRequest()
                                    onHistoryClick()
                                }
                            )
                        }
                    }

                    // 3. Listen Together Row
                    if (onListenTogetherClick != null) {
                        item(key = "listen_together_row") {
                            DialogActionItem(
                                icon = Icons.Outlined.Groups,
                                label = "Listen Together",
                                onClick = {
                                    onDismissRequest()
                                    onListenTogetherClick()
                                }
                            )
                        }
                    }

                    // 4. Settings Row (opens settings screen directly)
                    item(key = "settings_row") {
                        DialogActionItem(
                            icon = Icons.Outlined.Settings,
                            label = stringResource(R.string.action_settings),
                            onClick = {
                                onDismissRequest()
                                onSettingsClick()
                            }
                        )
                    }

                    // 5. About & Update Row
                    item(key = "about_row") {
                        DialogActionItem(
                            icon = Icons.Outlined.Info,
                            label = stringResource(R.string.about_musx_title),
                            trailing = {
                                Text(
                                    text = if (hasUpdate) {
                                        "v${com.musx.player.BuildConfig.VERSION_NAME} · ${stringResource(R.string.update_action_badge)}"
                                    } else {
                                        "v${com.musx.player.BuildConfig.VERSION_NAME}"
                                    },
                                    style = MusxTheme.typography.labelSmall,
                                    color = if (hasUpdate) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                                    fontWeight = if (hasUpdate) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            onClick = {
                                onDismissRequest()
                                onAboutClick()
                            }
                        )
                    }

                    if (currentAccount != null && onSignOutClick != null) {
                        item(key = "signout_divider") {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                thickness = 0.5.dp,
                                color = MusxTheme.colors.divider
                            )
                        }
                        item(key = "sign_out_row") {
                            DialogActionItem(
                                icon = Icons.AutoMirrored.Outlined.Logout,
                                label = stringResource(R.string.action_sign_out),
                                tint = MusxTheme.colors.error,
                                onClick = {
                                    onDismissRequest()
                                    onSignOutClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRowItem(
    title: String,
    subtitle: String,
    avatarUrl: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MusxDialogDefaults.ItemShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MusxTheme.colors.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MusxTheme.colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MusxTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MusxTheme.typography.labelSmall,
                    color = MusxTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = MusxTheme.colors.auroraMid,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DialogActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MusxTheme.colors.textPrimary,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MusxDialogDefaults.ItemShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MusxTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                color = tint
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}
