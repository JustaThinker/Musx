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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.data.model.Song
import com.musx.player.ui.theme.MusxTheme

@Composable
fun SongActionsDialog(
    song: Song,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onStartRadio: (() -> Unit)? = null,
    onGoToAlbum: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    pinActionLabel: String? = null,
    onTogglePin: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
) {
    MusxDialogContainer(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MusxDialogDefaults.PaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Song artwork, title, artist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MusxArtworkImage(
                    artworkUrl = song.artworkUrl,
                    modifier = Modifier.size(48.dp),
                    shape = MusxDialogDefaults.ItemShape,
                )
                Column(Modifier.weight(1f)) {
                    BasicText(
                        text = song.title,
                        style = MusxTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MusxTheme.colors.textPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = song.artist,
                        style = MusxTheme.typography.bodySmall.copy(
                            color = MusxTheme.colors.textSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            MusxDialogDivider()

            // Actions List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SongActionRow(
                    title = stringResource(R.string.action_play_now),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = {
                        onDismiss()
                        onPlayNow()
                    },
                )

                SongActionRow(
                    title = stringResource(R.string.action_play_next),
                    icon = Icons.Rounded.QueuePlayNext,
                    onClick = {
                        onDismiss()
                        onPlayNext()
                    },
                )

                SongActionRow(
                    title = stringResource(R.string.action_add_to_queue),
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    onClick = {
                        onDismiss()
                        onAddToQueue()
                    },
                )

                if (onAddToPlaylist != null) {
                    SongActionRow(
                        title = "Add to playlist",
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        onClick = {
                            onDismiss()
                            onAddToPlaylist()
                        },
                    )
                }

                if (onStartRadio != null) {
                    SongActionRow(
                        title = stringResource(R.string.action_start_radio),
                        icon = Icons.Rounded.AllInclusive,
                        onClick = {
                            onDismiss()
                            onStartRadio()
                        },
                    )
                }

                if (onToggleFavorite != null) {
                    SongActionRow(
                        title = stringResource(if (isFavorite) R.string.action_remove_from_favorites else R.string.action_add_to_favorites),
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        tint = if (isFavorite) MusxTheme.colors.accent else MusxTheme.colors.textPrimary,
                        onClick = {
                            onToggleFavorite()
                            onDismiss()
                        },
                    )
                }

                if (onGoToAlbum != null) {
                    SongActionRow(
                        title = stringResource(R.string.action_go_to_album),
                        icon = Icons.Rounded.Album,
                        onClick = {
                            onDismiss()
                            onGoToAlbum()
                        },
                    )
                }

                if (onGoToArtist != null) {
                    SongActionRow(
                        title = stringResource(R.string.action_go_to_artist),
                        icon = Icons.Rounded.Person,
                        onClick = {
                            onDismiss()
                            onGoToArtist()
                        },
                    )
                }

                if (onTogglePin != null && pinActionLabel != null) {
                    SongActionRow(
                        title = pinActionLabel,
                        icon = Icons.Rounded.PushPin,
                        onClick = {
                            onTogglePin()
                            onDismiss()
                        },
                    )
                }

                if (onShare != null) {
                    SongActionRow(
                        title = stringResource(R.string.action_share),
                        icon = Icons.Rounded.Share,
                        onClick = {
                            onDismiss()
                            onShare()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SongActionRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MusxTheme.colors.textPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MusxDialogDefaults.ItemShape)
            .clickable(onClick = onClick)
            .padding(
                horizontal = MusxDialogDefaults.ItemPaddingHorizontal,
                vertical = MusxDialogDefaults.ItemPaddingVertical
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MusxTheme.colors.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (tint != MusxTheme.colors.textPrimary) tint else MusxTheme.colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        BasicText(
            text = title,
            style = MusxTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = tint
            ),
        )
    }
}
