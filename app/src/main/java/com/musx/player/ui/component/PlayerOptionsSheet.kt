package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.ui.player.GlasmioBottomSheet
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs

private val PLAYBACK_SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
private val CROSSFADE_STEPS = listOf(0, 3, 6, 9, 12)

/**
 * The player's secondary controls, presented in a Glasmio glass bottom sheet
 * with `IosSheetMotion` physics and borderless frosted tiles.
 */
@Composable
fun PlayerOptionsSheet(
    onDismiss: () -> Unit,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeChange: (Int) -> Unit,
    autoplayEnabled: Boolean,
    onToggleAutoplay: () -> Unit,
    onShare: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLyrics: () -> Unit,
    shuffleEnabled: Boolean? = null,
    onToggleShuffle: (() -> Unit)? = null,
    repeatMode: com.musx.player.data.model.RepeatMode? = null,
    onCycleRepeat: (() -> Unit)? = null,
    isFavorite: Boolean? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onOpenCredits: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    sleepTimerLabel: String? = null,
    onOpenSleepTimer: (() -> Unit)? = null,
    hazeState: HazeState? = null,
) {
    GlasmioBottomSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        forceDark = true,
        scrollable = true,
        headerContent = { dismiss ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    stringResource(R.string.player_options_title),
                    style = MusxTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    ),
                )
                BasicText(
                    text = "Done",
                    style = MusxTheme.typography.labelLarge.copy(color = Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.clickable { dismiss() },
                )
            }
        },
    ) { dismiss ->
        if (onToggleFavorite != null || onOpenCredits != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onToggleFavorite != null && isFavorite != null) {
                    QuickOptionTile(
                        label = stringResource(R.string.action_favorite),
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        active = isFavorite,
                        activeTint = MusxTheme.colors.auroraEnd,
                        onClick = onToggleFavorite,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (onOpenCredits != null) {
                    QuickOptionTile(
                        label = stringResource(R.string.player_option_credits),
                        icon = Icons.Rounded.Info,
                        active = false,
                        activeTint = Color.White,
                        onClick = {
                            dismiss()
                            onOpenCredits()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                QuickOptionTile(
                    label = stringResource(R.string.action_share),
                    icon = Icons.Rounded.IosShare,
                    active = false,
                    activeTint = Color.White,
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        OptionGroup(title = stringResource(R.string.player_option_speed)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PLAYBACK_SPEEDS.forEach { speed ->
                    OptionPill(
                        label = formatSpeed(speed),
                        selected = abs(playbackSpeed - speed) < 0.01f,
                        onClick = { onPlaybackSpeedChange(speed) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        OptionGroup(title = stringResource(R.string.player_option_crossfade)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CROSSFADE_STEPS.forEach { seconds ->
                    OptionPill(
                        label = if (seconds == 0) {
                            stringResource(R.string.player_option_off)
                        } else {
                            stringResource(R.string.player_crossfade_value, seconds)
                        },
                        selected = crossfadeSeconds == seconds,
                        onClick = { onCrossfadeChange(seconds) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (shuffleEnabled != null && onToggleShuffle != null) {
            ActionRow(
                title = "Shuffle",
                subtitle = null,
                stateLabel = stringResource(if (shuffleEnabled) R.string.player_option_on else R.string.player_option_off),
                stateActive = shuffleEnabled,
                onClick = onToggleShuffle,
            )
        }

        if (repeatMode != null && onCycleRepeat != null) {
            ActionRow(
                title = "Repeat",
                subtitle = null,
                stateLabel = when (repeatMode) {
                    com.musx.player.data.model.RepeatMode.OFF -> stringResource(R.string.player_option_off)
                    com.musx.player.data.model.RepeatMode.ALL -> "All"
                    com.musx.player.data.model.RepeatMode.ONE -> "One"
                },
                stateActive = repeatMode != com.musx.player.data.model.RepeatMode.OFF,
                onClick = onCycleRepeat,
            )
        }

        ActionRow(
            title = stringResource(R.string.player_option_autoplay),
            subtitle = stringResource(R.string.player_option_autoplay_desc),
            stateLabel = if (autoplayEnabled) {
                stringResource(R.string.player_option_on)
            } else {
                stringResource(R.string.player_option_off)
            },
            stateActive = autoplayEnabled,
            onClick = onToggleAutoplay,
        )

        ActionRow(
            title = stringResource(R.string.player_option_lyrics),
            subtitle = null,
            stateLabel = null,
            stateActive = false,
            onClick = {
                dismiss()
                onOpenLyrics()
            },
        )

        if (onOpenSleepTimer != null) {
            ActionRow(
                title = stringResource(R.string.player_sleep_label),
                subtitle = null,
                stateLabel = sleepTimerLabel,
                stateActive = !sleepTimerLabel.isNullOrBlank(),
                onClick = {
                    dismiss()
                    onOpenSleepTimer()
                },
            )
        }

        if (onAddToPlaylist != null) {
            ActionRow(
                title = "Add to playlist",
                subtitle = null,
                stateLabel = null,
                stateActive = false,
                onClick = {
                    dismiss()
                    onAddToPlaylist()
                },
            )
        }

        ActionRow(
            title = stringResource(R.string.player_option_equalizer),
            subtitle = stringResource(R.string.player_option_equalizer_desc),
            stateLabel = null,
            stateActive = false,
            onClick = {
                dismiss()
                onOpenEqualizer()
            },
        )
    }
}

@Composable
private fun OptionGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(
            title,
            style = MusxTheme.typography.labelLarge.copy(color = Color.White.copy(alpha = 0.68f)),
        )
        content()
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liquidGlass = LocalLiquidGlass.current
    val pressState = rememberGlasmioPressState { 64f }
    val pillShape = remember { RoundedCornerShape(12.dp) }
    Box(
        modifier = modifier
            .glasmioPressFeedback(
                state = pressState,
                liftDp = 2.5f,
                glowColor = if (selected) Color.Black else Color.White,
                glowMaxAlpha = if (liquidGlass) 0.24f else 0.14f,
                shape = pillShape,
            )
            .musxGlasmioChipSurface(
                shape = pillShape,
                backgroundColor = when {
                    selected -> Color.White
                    liquidGlass -> Color(0xFF121212).copy(alpha = 0.36f)
                    else -> Color.White.copy(alpha = 0.10f)
                },
                isDark = !selected,
                liquidGlass = liquidGlass,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = MusxTheme.typography.labelLarge.copy(
                color = if (selected) Color.Black else Color.White,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String?,
    stateLabel: String?,
    stateActive: Boolean,
    onClick: () -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val pressState = rememberGlasmioPressState { 240f }
    val rowShape = remember { ContinuousCornerShape(14.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glasmioPressFeedback(
                state = pressState,
                liftDp = 2f,
                glowColor = Color.White,
                glowMaxAlpha = if (liquidGlass) 0.20f else 0.10f,
                shape = rowShape,
            )
            .musxGlasmioChipSurface(
                shape = rowShape,
                backgroundColor = if (liquidGlass) Color(0xFF121212).copy(alpha = 0.36f) else Color.White.copy(alpha = 0.09f),
                isDark = true,
                liquidGlass = liquidGlass,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                title,
                style = MusxTheme.typography.bodyLarge.copy(color = Color.White),
                maxLines = 1,
            )
            if (subtitle != null) {
                BasicText(
                    subtitle,
                    style = MusxTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.65f)),
                    maxLines = 1,
                )
            }
        }
        if (stateLabel != null) {
            BasicText(
                stateLabel,
                style = MusxTheme.typography.labelLarge.copy(
                    color = if (stateActive) Color.White else Color.White.copy(alpha = 0.55f),
                ),
            )
        }
    }
}

@Composable
private fun QuickOptionTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liquidGlass = LocalLiquidGlass.current
    val pressState = rememberGlasmioPressState { 100f }
    val tileShape = remember { ContinuousCornerShape(16.dp) }
    Column(
        modifier = modifier
            .glasmioPressFeedback(
                state = pressState,
                liftDp = 3f,
                glowColor = Color.White,
                glowMaxAlpha = if (liquidGlass) 0.24f else 0.14f,
                shape = tileShape,
            )
            .musxGlasmioChipSurface(
                shape = tileShape,
                backgroundColor = when {
                    active -> Color.White.copy(alpha = 0.22f)
                    liquidGlass -> Color(0xFF121212).copy(alpha = 0.36f)
                    else -> Color.White.copy(alpha = 0.10f)
                },
                isDark = true,
                liquidGlass = liquidGlass,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeTint else Color.White,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(6.dp))
        BasicText(
            text = label,
            style = MusxTheme.typography.labelSmall.copy(
                color = if (active) Color.White else Color.White.copy(alpha = 0.72f),
            ),
            maxLines = 1,
        )
    }
}

private fun formatSpeed(speed: Float): String {
    val whole = speed.toInt().toFloat()
    val text = if (speed == whole) speed.toInt().toString() else speed.toString()
    return "$text×"
}
