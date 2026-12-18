package com.musx.player.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.glass.render.Backdrop
import com.musx.player.R
import com.musx.player.data.update.UpdateState
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.util.Locale

private fun formatUpdateSize(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun UpdateOverlay(
    state: UpdateState,
    backdrop: Backdrop?,
    hazeState: HazeState?,
    liquidGlass: Boolean,
    reduceBlur: Boolean,
) {
    val context = LocalContext.current
    val update = state.info
    val isDark = MusxTheme.colors.isDark
    val container = MusxTheme.colors.surfaceElevated
    val cardShape = ContinuousCornerShape(28.dp)

    val surfaceMod = if (liquidGlass && backdrop != null) {
        Modifier.musxLiquidGlassSurface(
            backdrop = backdrop,
            shape = { cardShape },
            containerColor = if (isDark) Color(0xFF121212).copy(alpha = 0.50f) else Color(0xFFFAFAFA).copy(alpha = 0.56f),
            overlayColor = Color.Transparent,
            isDark = isDark,
            blurRadius = 12.dp,
            refractionHeight = 18.dp,
            refractionAmount = 22.dp,
            shadowElevation = 20.dp,
        )
    } else if (!reduceBlur && hazeState != null) {
        Modifier.optimizedHazeEffect(
            state = hazeState,
            style = HazeMaterials.regular(container),
        )
    } else {
        Modifier.background(container)
    }

    AnimatedVisibility(
        visible = state.visible && update != null,
        enter = fadeIn(tween(durationMillis = GlasmioControlMotion.AlertDurationMillis, easing = GlasmioControlMotion.AlertTiming)),
        exit = fadeOut(tween(durationMillis = GlasmioControlMotion.AlertDurationMillis, easing = GlasmioControlMotion.AlertTiming)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { state.dismiss() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = state.visible && update != null,
                enter = scaleIn(
                    animationSpec = tween(
                        durationMillis = GlasmioControlMotion.AlertDurationMillis,
                        easing = GlasmioControlMotion.AlertTiming,
                    ),
                    initialScale = GlasmioControlMotion.AlertInitialScale,
                ) + fadeIn(
                    tween(
                        durationMillis = GlasmioControlMotion.AlertDurationMillis,
                        easing = GlasmioControlMotion.AlertTiming,
                    ),
                ),
                exit = fadeOut(
                    tween(
                        durationMillis = GlasmioControlMotion.AlertDurationMillis,
                        easing = GlasmioControlMotion.AlertTiming,
                    ),
                ),
            ) {
                Surface(
                    modifier = Modifier
                        .padding(22.dp)
                        .widthIn(max = 410.dp)
                        .fillMaxWidth()
                        .then(
                            if (!(liquidGlass && backdrop != null)) {
                                Modifier
                                    .shadow(20.dp, shape = cardShape, spotColor = Color.Black.copy(alpha = 0.4f))
                                    .clip(cardShape)
                            } else Modifier
                        )
                        .then(surfaceMod)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = cardShape,
                    color = Color.Transparent,
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MusxTheme.colors.accentContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MusxTheme.colors.accent,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(13.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.update_available_title),
                                    style = MusxTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                    ),
                                    color = MusxTheme.colors.textPrimary,
                                )
                                val sizeLabel = formatUpdateSize(update?.sizeBytes ?: 0L)
                                Text(
                                    text = buildString {
                                        append("Musx ")
                                        append(update?.version.orEmpty())
                                        if (sizeLabel.isNotBlank()) {
                                            append(" · ")
                                            append(sizeLabel)
                                        }
                                    },
                                    style = MusxTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                    color = MusxTheme.colors.textSecondary,
                                )
                            }
                            if (!state.downloading) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { state.dismiss() },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = MusxTheme.colors.textSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.update_whats_new),
                            style = MusxTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MusxTheme.colors.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        val releaseNotes = update?.notes?.trim()?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.update_default_notes)
                        Text(
                            text = releaseNotes,
                            style = MusxTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            ),
                            color = MusxTheme.colors.textPrimary.copy(alpha = 0.88f),
                            maxLines = 10,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState()),
                        )

                        state.error?.let { message ->
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = message,
                                style = MusxTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MusxTheme.colors.error,
                            )
                        }

                        if (state.downloading) {
                            Spacer(Modifier.height(16.dp))
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = MusxTheme.colors.accent,
                                trackColor = MusxTheme.colors.surfaceBorder,
                            )
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = stringResource(
                                    R.string.update_downloading_progress,
                                    (state.progress * 100f).toInt().coerceIn(0, 100),
                                ),
                                style = MusxTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = MusxTheme.colors.textSecondary,
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    if (state.downloading) state.cancelDownload() else state.dismiss()
                                },
                            ) {
                                Text(
                                    text = stringResource(
                                        if (state.downloading) R.string.action_cancel else R.string.update_later
                                    ),
                                    color = MusxTheme.colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val primaryLabel = when {
                                state.downloading -> stringResource(R.string.update_downloading)
                                state.hasReadyDownload() -> stringResource(R.string.update_install_now)
                                else -> stringResource(R.string.update_action)
                            }
                            MusxButton(
                                text = primaryLabel,
                                onClick = { state.downloadOrInstall(context) },
                                enabled = !state.downloading && !state.checking,
                                variant = MusxButtonVariant.FILLED,
                                icon = if (state.checking) {
                                    {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = MusxTheme.colors.onAccent,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.update_source_footer, update?.tag.orEmpty()),
                            style = MusxTheme.typography.labelSmall,
                            color = MusxTheme.colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
