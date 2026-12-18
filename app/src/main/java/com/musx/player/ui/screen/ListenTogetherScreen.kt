package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.LocalAmbientWashTint
import com.musx.player.ui.component.MusxBottomInset
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.musxTopAmbientWash
import com.musx.player.ui.component.topBarStatusInset
import com.musx.player.ui.theme.MusxTheme
import java.util.Locale

/**
 * The Listen Together / Party room, design only.
 *
 * This is the visual half of BitChord's `listentogether` feature, ported for
 * its layout and language rather than its behaviour: there is no party server,
 * no sync, and no queue authority behind this screen.
 */
@Composable
fun ListenTogetherScreen(
    onClose: () -> Unit,
    members: List<PartyMemberUi>,
    queue: List<PartyQueueItemUi>,
    nowPlayingTitle: String,
    nowPlayingArtist: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = MusxBottomInset,
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
            .musxTopAmbientWash(LocalAmbientWashTint.current, listState, MusxTheme.colors.isDark),
        contentPadding = PaddingValues(
            start = MusxScreenInset,
            end = MusxScreenInset,
            top = topBarStatusInset(),
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            MusxOverlayHeader(
                title = "Listen Together",
                subtitle = "Not connected to a room yet",
                onBack = onClose,
                nav = MusxHeaderNav.CLOSE,
            )
        }

        // Room code slot
        item {
            val cardShape = ContinuousCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MusxTheme.colors.surfaceElevated,
                                MusxTheme.colors.surface,
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText(
                    text = "ROOM CODE",
                    style = MusxTheme.typography.labelSmall.copy(
                        color = MusxTheme.colors.textTertiary,
                        letterSpacing = 1.2.sp,
                    ),
                )
                BasicText(
                    text = "— — — —",
                    style = MusxTheme.typography.headline.copy(
                        color = MusxTheme.colors.textTertiary,
                        fontSize = 34.sp,
                        letterSpacing = 6.sp,
                    ),
                )
                BasicText(
                    text = "Shared sessions aren't available yet.",
                    style = MusxTheme.typography.bodyMedium.copy(
                        color = MusxTheme.colors.textSecondary,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MusxButton(
                        text = "Copy code",
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        variant = MusxButtonVariant.CONTAINER,
                        enabled = false,
                    )
                    MusxButton(
                        text = "Invite",
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        variant = MusxButtonVariant.OUTLINED,
                        enabled = false,
                    )
                }
            }
        }

        // Members row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(
                    text = "MEMBERS · ${members.size}",
                    style = MusxTheme.typography.labelSmall.copy(
                        color = MusxTheme.colors.textTertiary,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val visibleMembers = members.take(6)
                    visibleMembers.forEachIndexed { index, member ->
                        Box(
                            modifier = Modifier
                                .offset(x = (-10 * index).dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (member.isYou) MusxTheme.colors.accentContainer
                                    else MusxTheme.colors.surfaceElevated
                                )
                                .border(2.dp, MusxTheme.colors.background, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = member.initial,
                                style = MusxTheme.typography.labelLarge.copy(
                                    color = if (member.isYou) MusxTheme.colors.accent
                                    else MusxTheme.colors.textSecondary,
                                ),
                            )
                        }
                    }
                    if (members.size > 6) {
                        BasicText(
                            text = "+${members.size - 6}",
                            style = MusxTheme.typography.labelLarge.copy(
                                color = MusxTheme.colors.textTertiary,
                            ),
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                }
            }
        }

        // Now playing summary
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousCornerShape(18.dp))
                    .background(MusxTheme.colors.surface)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(ContinuousCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MusxTheme.colors.auroraStart,
                                    MusxTheme.colors.auroraMid,
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = "NOW PLAYING",
                        style = MusxTheme.typography.labelSmall.copy(
                            color = MusxTheme.colors.textTertiary,
                            letterSpacing = 1.1.sp,
                        ),
                    )
                    BasicText(
                        text = nowPlayingTitle.ifBlank { "Nothing playing" },
                        style = MusxTheme.typography.bodyLarge.copy(
                            color = MusxTheme.colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = nowPlayingArtist,
                        style = MusxTheme.typography.bodyMedium.copy(
                            color = MusxTheme.colors.textSecondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Shared queue card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(
                    text = "YOUR QUEUE",
                    style = MusxTheme.typography.labelSmall.copy(
                        color = MusxTheme.colors.textTertiary,
                        letterSpacing = 1.2.sp,
                    ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousCornerShape(18.dp))
                        .background(MusxTheme.colors.surface)
                        .padding(vertical = 6.dp),
                ) {
                    val shownQueue = queue.take(5)
                    if (shownQueue.isEmpty()) {
                        BasicText(
                            text = "Nothing queued after the current track.",
                            style = MusxTheme.typography.bodyMedium.copy(
                                color = MusxTheme.colors.textSecondary,
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                    } else {
                        shownQueue.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "${index + 1}",
                                    style = MusxTheme.typography.labelLarge.copy(
                                        color = MusxTheme.colors.textTertiary,
                                    ),
                                    modifier = Modifier.width(16.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    BasicText(
                                        text = entry.title,
                                        style = MusxTheme.typography.bodyLarge.copy(
                                            color = MusxTheme.colors.textPrimary,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    BasicText(
                                        text = "Added by ${entry.addedBy}",
                                        style = MusxTheme.typography.bodyMedium.copy(
                                            color = MusxTheme.colors.textSecondary,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (index < shownQueue.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 44.dp),
                                    thickness = 0.5.dp,
                                    color = MusxTheme.colors.divider,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Footer close button & explanation
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MusxButton(
                    text = "Close",
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    variant = MusxButtonVariant.OUTLINED,
                )
                BasicText(
                    text = "Once rooms exist, playback stays on the host's device and everyone else hears it in sync.",
                    style = MusxTheme.typography.bodyMedium.copy(
                        color = MusxTheme.colors.textTertiary,
                    ),
                )
            }
        }
    }
}

data class PartyMemberUi(
    val name: String,
    val isYou: Boolean = false,
) {
    val initial: String
        get() = name.trim().firstOrNull()?.toString()?.uppercase(Locale.ROOT) ?: "?"
}

data class PartyQueueItemUi(
    val title: String,
    val addedBy: String,
)
