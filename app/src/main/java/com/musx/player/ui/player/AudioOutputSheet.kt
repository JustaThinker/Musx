package com.musx.player.ui.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musx.player.App
import com.musx.player.R
import com.musx.player.data.model.OutputPcmMode
import com.musx.player.playback.AudioRouting
import com.musx.player.ui.component.IosSwitch
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.MusxIconSpeaker
import com.musx.player.ui.component.MusxSlider
import com.musx.player.ui.component.musxGlasmioChipSurface
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState

/**
 * Audio output picker backed by [GlasmioBottomSheet] with Glasmio `IosSheetMotion`
 * physics and real Liquid Glass / Haze surface frosting.
 */
@Composable
fun AudioOutputSheet(
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
    onOpenPipeline: (() -> Unit)? = null,
    onOpenQuality: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferencesRepository = remember(context) {
        (context.applicationContext as App).graph.preferences
    }
    val outputPcmMode by preferencesRepository.outputPcmMode.collectAsStateWithLifecycle()
    val manager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var outputs by remember(manager) { mutableStateOf(AudioRouting.outputs(manager)) }
    DisposableEffect(manager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                outputs = AudioRouting.outputs(manager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                outputs = AudioRouting.outputs(manager)
            }
        }
        manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { manager.unregisterAudioDeviceCallback(callback) }
    }
    val maxVolume = remember(manager) { manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember(manager) {
        mutableFloatStateOf(manager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var showDeviceList by remember { mutableStateOf(true) }
    val isDark = MusxTheme.colors.isDark
    val liquidGlass = LocalLiquidGlass.current

    val activeDevice = outputs.firstOrNull { it.isActive } ?: outputs.firstOrNull()
    val activeCapabilities = remember(activeDevice?.id, outputs) {
        activeDevice?.let { AudioRouting.capabilitiesLabel(manager, it.id) }
    }
    val hasUsbOutput = remember(outputs) { outputs.any { it.kind == AudioRouting.Kind.USB } }
    val chevronRotation by animateFloatAsState(
        targetValue = if (showDeviceList) 180f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "outputChevron",
    )

    val cardBg = if (liquidGlass) {
        if (isDark) Color(0xFF121212).copy(alpha = 0.36f) else Color(0xFFFAFAFA).copy(alpha = 0.56f)
    } else {
        MusxTheme.colors.surfaceElevated
    }

    GlasmioBottomSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        scrollable = true,
        headerContent = { dismiss ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = stringResource(R.string.audio_output_title),
                    style = MusxTheme.typography.titleLarge.copy(
                        color = MusxTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                BasicText(
                    text = stringResource(R.string.action_done),
                    style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent),
                    modifier = Modifier.clickable { dismiss() },
                )
            }
        },
    ) { dismiss ->
        Column(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // SonicSpace Active Device Hero Card + Circular Chevron Toggle
            activeDevice?.let { device ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musxGlasmioChipSurface(
                                shape = RoundedCornerShape(22.dp),
                                backgroundColor = cardBg,
                                isDark = isDark,
                                liquidGlass = liquidGlass,
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MusxTheme.colors.accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = deviceIconFor(device.kind),
                                    contentDescription = null,
                                    tint = MusxTheme.colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = device.name.ifBlank { context.getString(R.string.audio_output_this_phone) },
                                    style = MusxTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MusxTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append("Active • ${(volume * 100).toInt()}% volume")
                                        if (!activeCapabilities.isNullOrBlank()) {
                                            append(" • $activeCapabilities")
                                        }
                                    },
                                    style = MusxTheme.typography.bodySmall,
                                    color = MusxTheme.colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .musxGlasmioChipSurface(
                                shape = CircleShape,
                                backgroundColor = MusxTheme.colors.accentContainer.copy(alpha = if (liquidGlass) 0.48f else 1f),
                                isDark = isDark,
                                liquidGlass = liquidGlass,
                            )
                            .clickable { showDeviceList = !showDeviceList },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle devices",
                            tint = MusxTheme.colors.accent,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }

            // SonicSpace Live Volume Slider Row inside sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .musxGlasmioChipSurface(
                        shape = RoundedCornerShape(20.dp),
                        backgroundColor = cardBg,
                        isDark = isDark,
                        liquidGlass = liquidGlass,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MusxIconSpeaker(tint = MusxTheme.colors.textSecondary, size = 18.dp)
                MusxSlider(
                    value = volume,
                    onValueChange = { fraction ->
                        volume = fraction
                        manager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            (fraction * maxVolume).toInt().coerceIn(0, maxVolume),
                            0,
                        )
                    },
                    onValueChangeFinished = {},
                    trackHeight = 8.dp,
                    activeColor = MusxTheme.colors.accent,
                    inactiveColor = MusxTheme.colors.textTertiary.copy(alpha = 0.25f),
                    thumbColor = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(volume * 100).toInt()}%",
                    style = MusxTheme.typography.labelSmall,
                    color = MusxTheme.colors.textSecondary,
                )
            }

            // SonicSpace Segmented Audio Devices List
            AnimatedVisibility(
                visible = showDeviceList && outputs.isNotEmpty(),
                enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(250, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "AVAILABLE OUTPUTS",
                        style = MusxTheme.typography.labelSmall,
                        color = MusxTheme.colors.accent,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                    outputs.forEachIndexed { index, device ->
                        val itemShape = remember(index, outputs.size) {
                            when {
                                outputs.size == 1 -> RoundedCornerShape(22.dp)
                                index == 0 -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                                index == outputs.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
                                else -> RoundedCornerShape(6.dp)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(itemShape)
                                .background(
                                    when {
                                        device.isActive -> MusxTheme.colors.accent.copy(alpha = if (liquidGlass) 0.22f else 0.16f)
                                        liquidGlass -> cardBg
                                        else -> MusxTheme.colors.surfaceVariant
                                    }
                                )
                                .clickable {
                                    AudioRouting.select(device.id)
                                    outputs = AudioRouting.outputs(manager)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = deviceIconFor(device.kind),
                                contentDescription = device.name,
                                tint = if (device.isActive) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = device.name.ifBlank { context.getString(R.string.audio_output_this_phone) },
                                    style = MusxTheme.typography.bodyLarge.copy(
                                        color = if (device.isActive) MusxTheme.colors.textPrimary else MusxTheme.colors.textSecondary
                                    ),
                                )
                                val capLine = remember(device.id, outputs) {
                                    AudioRouting.capabilitiesLabel(manager, device.id)
                                }
                                if (!capLine.isNullOrBlank()) {
                                    Text(
                                        text = capLine,
                                        style = MusxTheme.typography.labelSmall,
                                        color = MusxTheme.colors.textTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (device.isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.accessibility_playback_active),
                                    tint = MusxTheme.colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (hasUsbOutput || outputPcmMode == OutputPcmMode.FLOAT_32) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .musxGlasmioChipSurface(
                            shape = RoundedCornerShape(20.dp),
                            backgroundColor = cardBg,
                            isDark = isDark,
                            liquidGlass = liquidGlass,
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "USB Direct Float32 PCM",
                                style = MusxTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MusxTheme.colors.textPrimary,
                            )
                            Text(
                                text = "Use 32-bit float output on supported USB DACs (bypasses 16-bit DSP next service start)",
                                style = MusxTheme.typography.bodySmall,
                                color = MusxTheme.colors.textSecondary,
                            )
                        }
                        IosSwitch(
                            checked = outputPcmMode == OutputPcmMode.FLOAT_32,
                            onCheckedChange = { enabled ->
                                preferencesRepository.setOutputPcmMode(
                                    if (enabled) OutputPcmMode.FLOAT_32 else OutputPcmMode.PCM_16
                                )
                            },
                        )
                    }
                }
            }

            if (onOpenPipeline != null || onOpenQuality != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    onOpenPipeline?.let { openPipeline ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .musxGlasmioChipSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = cardBg,
                                    isDark = isDark,
                                    liquidGlass = liquidGlass,
                                )
                                .clickable {
                                    dismiss()
                                    openPipeline()
                                },
                        ) {
                            Text(
                                text = "Audio Pipeline",
                                style = MusxTheme.typography.labelLarge,
                                color = MusxTheme.colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                    onOpenQuality?.let { openQuality ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .musxGlasmioChipSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = cardBg,
                                    isDark = isDark,
                                    liquidGlass = liquidGlass,
                                )
                                .clickable {
                                    dismiss()
                                    openQuality()
                                },
                        ) {
                            Text(
                                text = "Canvas & Quality",
                                style = MusxTheme.typography.labelLarge,
                                color = MusxTheme.colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun deviceIconFor(kind: AudioRouting.Kind): ImageVector = when (kind) {
    AudioRouting.Kind.PHONE -> Icons.Rounded.PhoneAndroid
    AudioRouting.Kind.BLUETOOTH -> Icons.Rounded.Bluetooth
    AudioRouting.Kind.WIRED -> Icons.Rounded.Headphones
    AudioRouting.Kind.USB -> Icons.Rounded.Usb
    else -> Icons.Rounded.Speaker
}
