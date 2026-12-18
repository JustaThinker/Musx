package com.musx.player.ui.component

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.playback.SleepTimer
import com.musx.player.ui.theme.MusxTheme

@Composable
fun SleepTimerDialog(onDismiss: () -> Unit) {
    val minutes by SleepTimer.minutes.collectAsState()
    val afterTrack by SleepTimer.afterTrack.collectAsState()
    var customFraction by remember { mutableFloatStateOf(0f) }
    val customMinutes = SleepTimer.minutesAt(customFraction)
    MusxDialogContainer(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MusxDialogDefaults.PaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MusxDialogHeader(
                title = stringResource(R.string.player_sleep_timer),
                subtitle = stringResource(R.string.player_sleep_timer_description)
            )

            MusxDialogDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { option ->
                    TimerOption(
                        label = stringResource(R.string.player_timer_option_minutes, option),
                        selected = minutes == option && !afterTrack,
                        modifier = Modifier.weight(1f),
                        onClick = { SleepTimer.start(option); onDismiss() }
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(
                        stringResource(R.string.player_sleep_timer_custom),
                        style = MusxTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MusxTheme.colors.textPrimary
                        )
                    )
                    BasicText(
                        stringResource(R.string.player_timer_option_minutes, customMinutes),
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent)
                    )
                }
                MusxSlider(
                    value = customFraction,
                    onValueChange = { customFraction = it },
                    onValueChangeFinished = {},
                    trackHeight = 3.dp
                )
                BasicText(
                    stringResource(R.string.player_sleep_timer_range),
                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary)
                )
            }
            TimerOption(
                label = stringResource(R.string.player_sleep_timer_ends_with_song),
                selected = afterTrack,
                modifier = Modifier.fillMaxWidth(),
                onClick = { SleepTimer.startAfterTrack(); onDismiss() }
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (minutes != null || afterTrack) {
                    BasicText(
                        stringResource(R.string.player_cancel_timer),
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent),
                        modifier = Modifier
                            .clip(MusxDialogDefaults.ItemShape)
                            .clickable { SleepTimer.cancel(); onDismiss() }
                            .padding(8.dp)
                    )
                } else Spacer(Modifier.size(1.dp))
                BasicText(
                    stringResource(R.string.player_start_custom),
                    style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent),
                    modifier = Modifier
                        .clip(MusxDialogDefaults.ItemShape)
                        .clickable { SleepTimer.start(customMinutes); onDismiss() }
                        .padding(8.dp)
                )
            }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun TimerOption(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(MusxDialogDefaults.ItemShape)
            .background(if (selected) MusxTheme.colors.accentContainer else MusxTheme.colors.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            label,
            style = MusxTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (selected) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
            )
        )
    }
}
