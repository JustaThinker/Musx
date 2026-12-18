package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.ui.theme.MusxTheme

/**
 * Shared Spotify-inspired dark settings blocks used across Settings and sub-settings screens.
 */

/** A labelled card of rows — "STORAGE", "PLAYBACK". */
@Composable
fun MusxSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = ContinuousCornerShape(12.dp)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (title.isNotBlank()) {
            MusxSectionLabel(text = title, modifier = Modifier.padding(start = 2.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .musxCardSurface(shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

/** Crisp hairline divider separating rows inside a [MusxSettingsGroup]. */
@Composable
fun MusxSettingsDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp)
            .height(0.5.dp)
            .background(MusxTheme.colors.divider.copy(alpha = 0.5f)),
    )
}

/**
 * One titled row with a control at the end.
 */
@Composable
fun MusxSettingsRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BasicText(
                text = title,
                style = MusxTheme.typography.rowTitle.copy(color = MusxTheme.colors.textPrimary),
            )
            BasicText(
                text = subtitle,
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = MusxTheme.colors.textSecondary,
                ),
            )
        }
        control()
    }
}

/** Selectable radio/check row inside a settings option list. */
@Composable
fun MusxSettingsRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ContinuousCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            BasicText(
                text = title,
                style = MusxTheme.typography.rowTitle.copy(color = MusxTheme.colors.textPrimary),
            )
            BasicText(
                text = subtitle,
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = MusxTheme.colors.textSecondary,
                ),
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MusxTheme.colors.accent,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(1.5.dp, MusxTheme.colors.surfaceBorder, CircleShape),
            )
        }
    }
}

/**
 * A paragraph inside a group — an explanation with no control beside it.
 */
@Composable
fun MusxSettingsNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        style = MusxTheme.typography.bodySmall.copy(
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            color = MusxTheme.colors.textSecondary,
        ),
        modifier = modifier,
    )
}
