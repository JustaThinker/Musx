package com.musx.player.ui.screen

import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.musx.player.BuildConfig
import com.musx.player.R
import com.musx.player.data.model.AppIconType
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.IosSwitch
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxSettingsDivider
import com.musx.player.ui.component.MusxSettingsGroup
import com.musx.player.ui.component.MusxSettingsNote
import com.musx.player.ui.component.musxCardSurface
import com.musx.player.ui.theme.MusxTheme

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.about),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    updateStatusIsError: Boolean = false,
    hasAvailableUpdate: Boolean = false,
    autoUpdateCheck: Boolean = true,
    onAutoUpdateCheckChange: (Boolean) -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onOpenAvailableUpdate: () -> Unit = {},
    appIconType: AppIconType = AppIconType.DEFAULT,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
    ) {
        MusxOverlayHeader(
            title = title,
            onBack = onBack,
            nav = MusxHeaderNav.BACK,
            inset = 20.dp,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 6.dp, bottom = 4.dp),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp },
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AboutIdentityHeader(appIconType = appIconType) }

            item {
                AboutSettingsGroup(title = "Developer") {
                    AboutRow(
                        leading = {
                            Icon(
                                painter = painterResource(R.drawable.github),
                                contentDescription = null,
                                tint = MusxTheme.colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        title = "Shyam",
                        description = "@JustaThinker",
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MusxTheme.colors.textTertiary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = { uriHandler.openUri("https://github.com/JustaThinker") },
                    )
                }
            }

            item {
                AboutSettingsGroup(title = stringResource(R.string.update_section_title)) {
                    val statusTitle = when {
                        hasAvailableUpdate -> stringResource(R.string.update_available_title)
                        isCheckingUpdate -> stringResource(R.string.update_checking)
                        updateStatusIsError -> "Update check failed"
                        !updateStatusMessage.isNullOrBlank() -> "Musx is up to date"
                        else -> stringResource(R.string.update_check_action)
                    }
                    val statusDesc = when {
                        isCheckingUpdate -> "Connecting to GitHub Releases"
                        !updateStatusMessage.isNullOrBlank() -> updateStatusMessage
                        else -> "Version ${BuildConfig.VERSION_NAME}"
                    }

                    AboutVectorRow(
                        icon = Icons.Rounded.SystemUpdate,
                        iconTint = if (hasAvailableUpdate) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                        title = statusTitle,
                        description = statusDesc,
                        descriptionError = updateStatusIsError,
                        compact = true,
                        trailing = {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MusxTheme.colors.accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.update_check_action),
                                    tint = MusxTheme.colors.textTertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        onClick = {
                            if (hasAvailableUpdate) onOpenAvailableUpdate() else onCheckUpdate()
                        },
                    )

                    MusxSettingsDivider()

                    AboutVectorRow(
                        icon = Icons.Rounded.Update,
                        title = "Auto-check for updates",
                        description = "Automatically check GitHub Releases on launch",
                        compact = true,
                        trailing = {
                            IosSwitch(
                                checked = autoUpdateCheck,
                                onCheckedChange = onAutoUpdateCheckChange,
                            )
                        },
                        onClick = { onAutoUpdateCheckChange(!autoUpdateCheck) },
                    )
                }
            }

            item {
                AboutSettingsGroup(title = "System") {
                    AboutVectorRow(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.settings_system_notifications),
                        description = "Playback controls & background service alerts",
                        compact = true,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MusxTheme.colors.textTertiary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                }
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            }

            item { AcknowledgementsNote() }
        }
    }
}

@Composable
private fun AboutIdentityHeader(appIconType: AppIconType = AppIconType.DEFAULT) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .musxCardSurface(ContinuousCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = ContinuousCornerShape(16.dp),
            color = MusxTheme.colors.surfaceElevated,
            modifier = Modifier.size(56.dp),
        ) {
            val bitmap = androidx.compose.runtime.remember(appIconType.iconRes, context) {
                ContextCompat.getDrawable(context, appIconType.iconRes)
                    ?.toBitmap(width = 192, height = 192)
                    ?.asImageBitmap()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MusxTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}${if (BuildConfig.DEBUG) " · Debug" else ""}",
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    color = MusxTheme.colors.textSecondary,
                ),
            )
        }
    }
}

@Composable
private fun AboutSettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    MusxSettingsGroup(
        title = title,
        modifier = Modifier.animateContentSize(),
        content = content,
    )
}

@Composable
private fun AboutVectorRow(
    icon: ImageVector,
    title: String,
    description: String,
    iconTint: androidx.compose.ui.graphics.Color = MusxTheme.colors.textSecondary,
    descriptionError: Boolean = false,
    compact: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    AboutRow(
        leading = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        },
        title = title,
        description = description,
        descriptionError = descriptionError,
        compact = compact,
        trailing = trailing,
        onClick = onClick,
    )
}

@Composable
private fun AboutRow(
    leading: @Composable () -> Unit,
    title: String,
    description: String,
    descriptionError: Boolean = false,
    compact: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            leading()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MusxTheme.typography.rowTitle,
                color = MusxTheme.colors.textPrimary,
            )
            Text(
                text = description,
                style = MusxTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                ),
                color = if (descriptionError) MusxTheme.colors.error else MusxTheme.colors.textSecondary,
            )
        }
        trailing?.let {
            Spacer(modifier = Modifier.width(8.dp))
            it()
        }
    }
}

@Composable
private fun AcknowledgementsNote() {
    MusxSettingsGroup(title = "Acknowledgements") {
        MusxSettingsNote(
            text = "Built with and inspired by open-source projects, including SonicSpace, BitChord, and SpatialFlow.",
        )
    }
}
