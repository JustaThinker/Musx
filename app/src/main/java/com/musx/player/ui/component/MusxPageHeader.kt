package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.R
import com.musx.player.ui.theme.MusxTheme

/**
 * The app's one page header, in the two shapes a page can take.
 *
 * Before this existed every screen built its own title row, which is why the
 * same app shipped 28 sp, 32 sp and "whatever headline defaults to" titles, at
 * 16, 20 and 24 dp gutters, starting 6, 8 or 28 dp from the top. The sizes here
 * are not new: the large title is Listen Now's, which is the screen the rest were
 * always supposed to match.
 */

/** Side inset for page content. One number, every screen. */
val MusxScreenInset = 20.dp

/** Gap below a header before its first block. */
val MusxHeaderGap = 20.dp

/** Bottom scroll padding every page leaves for the player. */
val MusxBottomInset = 40.dp

private val NO_TOP_BAR_GAP = 26.dp

/** Top inset for screens without a top overlay bar (status bar height + breathing room). */
@Composable
fun topBarStatusInset(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + NO_TOP_BAR_GAP

private val BACK_CONTROL_SIZE = 36.dp
private val BACK_ICON_SIZE = 16.dp
private val BACK_TITLE_GAP = 14.dp

/**
 * The title of a root page — a tab, with nothing to go back to.
 *
 * Deliberately the same type as Listen Now: 28 sp on a 34 sp line, extra bold,
 * with the subtitle under it on the body scale.
 */
@Composable
fun MusxPageTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    inset: Dp = MusxScreenInset,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = inset, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MusxTheme.typography.headline.copy(
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MusxTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MusxTheme.colors.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Whether a pushed page exits with a close glyph or a back chevron. */
enum class MusxHeaderNav { CLOSE, BACK }

/**
 * Shared circular back/close button used across Settings, Search, History, and all sub-screens
 * so every pushed screen shares one consistent affordance instead of mixing chevrons and bare arrows.
 */
@Composable
fun TopBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    nav: MusxHeaderNav = MusxHeaderNav.BACK,
    size: Dp = BACK_CONTROL_SIZE,
    backgroundColor: Color = MusxTheme.colors.surfaceElevated,
    contentDescription: String = stringResource(R.string.action_back_accessibility),
) {
    val iconSize = if (size >= 42.dp) 19.dp else BACK_ICON_SIZE
    MusxIconButton(
        onClick = onClick,
        size = size,
        backgroundColor = backgroundColor,
        useLiquidGlass = true,
        contentDescription = contentDescription,
        modifier = modifier,
    ) {
        when (nav) {
            MusxHeaderNav.CLOSE -> MusxIconClose(
                tint = MusxTheme.colors.textPrimary,
                size = iconSize,
            )
            MusxHeaderNav.BACK -> MusxIconChevronBack(
                tint = MusxTheme.colors.textPrimary,
                size = iconSize + 2.dp,
            )
        }
    }
}

/**
 * The header of a pushed page — an overlay, a sub-settings screen, a folder.
 *
 * The circle on the left is always the way out, and is always tappable; a
 * decorative control that looks like a button is what this replaces.
 */
@Composable
fun MusxOverlayHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    nav: MusxHeaderNav = MusxHeaderNav.BACK,
    trailing: (@Composable () -> Unit)? = null,
    inset: Dp = MusxScreenInset,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = inset, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopBarBackButton(
            onClick = onBack,
            nav = nav,
        )
        Spacer(Modifier.width(BACK_TITLE_GAP))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MusxTheme.typography.headline.copy(
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MusxTheme.colors.textPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MusxTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MusxTheme.colors.textSecondary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/**
 * An uppercase eyebrow above a block — "YOUR QUEUE", "STORAGE".
 *
 * Replaces the same four lines of `copy(color = textTertiary, letterSpacing =
 * 1.2.sp)` typed out in every screen.
 */
@Composable
fun MusxSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MusxTheme.typography.labelSmall.copy(
            color = MusxTheme.colors.textTertiary,
            letterSpacing = 1.2.sp,
        ),
        modifier = modifier,
    )
}
