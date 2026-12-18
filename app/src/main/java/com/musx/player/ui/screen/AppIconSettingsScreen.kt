package com.musx.player.ui.screen

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.musx.player.data.model.AppIconType
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxSettingsDivider
import com.musx.player.ui.component.MusxSettingsGroup
import com.musx.player.ui.component.MusxSettingsNote
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.util.IconUtils

/**
 * Launcher icon preview badge that safely renders adaptive-icon drawables to a bitmap.
 */
@Composable
fun AppIconPreview(
    iconType: AppIconType,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap = remember(iconType.iconRes, context) {
        ContextCompat.getDrawable(context, iconType.iconRes)
            ?.toBitmap(width = 192, height = 192)
            ?.asImageBitmap()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MusxTheme.colors.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = iconType.title,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (iconType.zoomOutPreview) Modifier.padding(4.dp) else Modifier)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
fun AppIconSettingsScreen(
    currentIcon: AppIconType,
    onSelectIcon: (AppIconType) -> Unit,
    onBack: () -> Unit,
    bottomPadding: Dp = 120.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingRestart by remember { mutableStateOf(false) }

    fun handleIconChange(option: AppIconType) {
        if (currentIcon == option) return
        onSelectIcon(option)
        IconUtils.setIcon(context, option)
        pendingRestart = true
        Toast.makeText(context, "Icon updated, restart to apply", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background)
    ) {
        MusxOverlayHeader(
            title = "App Icon",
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
                bottom = if (bottomPadding > 0.dp) bottomPadding else 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MusxSettingsGroup(title = "Launcher Icon") {
                    val options = AppIconType.entries
                    options.forEachIndexed { index, option ->
                        val isSelected = currentIcon == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ContinuousCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { handleIconChange(option) },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconPreview(iconType = option, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = option.title,
                                    style = MusxTheme.typography.rowTitle.copy(
                                        color = MusxTheme.colors.textPrimary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                BasicText(
                                    text = option.description,
                                    style = MusxTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        color = MusxTheme.colors.textSecondary,
                                    ),
                                )
                            }
                            if (isSelected) {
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
                        if (index < options.lastIndex) {
                            MusxSettingsDivider()
                        }
                    }
                }
            }

            if (pendingRestart) {
                item {
                    MusxSettingsGroup(title = "Apply Changes") {
                        MusxSettingsNote(
                            text = "Launcher icon updated. Some launchers refresh automatically; restart Musx if you want to apply immediately.",
                        )
                        Spacer(Modifier.height(12.dp))
                        MusxButton(
                            text = "Restart",
                            variant = MusxButtonVariant.FILLED,
                            onClick = {
                                val activity = context as? Activity
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                val componentName = launchIntent?.component
                                if (componentName != null) {
                                    val mainIntent = Intent.makeRestartActivityTask(componentName)
                                    context.startActivity(mainIntent)
                                    activity?.finish()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
