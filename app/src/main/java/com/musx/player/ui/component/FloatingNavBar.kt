@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.musx.player.ui.component

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.data.model.Song
import com.musx.player.ui.component.floatingtabbar.FloatingTabBar
import com.musx.player.ui.component.floatingtabbar.FloatingTabBarDefaults
import com.musx.player.ui.component.floatingtabbar.FloatingTabBarScrollConnection
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

/**
 * SonicSpace iOS 26 style floating navigation bar with liquid physics & docked player accessory.
 *
 * Collapses to an inline pill while scrolling down (driven by [scrollConnection]) and expands back
 * on scroll up. The search destination is rendered as the standalone circular tab.
 *
 * When [showPlayerAccessory] is true, the now playing controls dock into the bar as an accessory:
 * - A wide pill above the tabs when expanded
 * - Inline between the tab pill and the search tab when collapsed
 * Tapping the accessory opens the full Now Playing screen.
 */
@Composable
fun AppFloatingNavBar(
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    scrollConnection: FloatingTabBarScrollConnection,
    showPlayerAccessory: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPreviousClick: () -> Unit,
    onAccessoryClick: () -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
) {
    val isDark = MusxTheme.colors.isDark

    val backgroundColor = if (isDark) {
        Color(0xCC14151C)
    } else {
        Color(0xE6FFFFFF)
    }

    val selectedContentColor = if (isDark) Color.White else Color.Black
    val unselectedContentColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.65f)

    val indicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val pillShape = remember { RoundedCornerShape(percent = 50) }

    val tabBarContentModifier = if (hazeState != null) {
        Modifier.hazeChild(state = hazeState, style = HazeStyle(backgroundColor = backgroundColor, tint = null))
    } else {
        Modifier
    }

    val tabScreens = remember {
        listOf(BottomTab.EXPLORE, BottomTab.LIBRARY, BottomTab.SETTINGS)
    }
    val searchTab = BottomTab.SEARCH

    val hasDockedSong = showPlayerAccessory && currentSong != null

    val inlineAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        if (hasDockedSong) {
            { accessoryModifier, _ ->
                FloatingMiniPlayer(
                    song = currentSong!!,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    progress = progress,
                    isInline = true,
                    contentColor = selectedContentColor,
                    onPlayPauseClick = onPlayPauseClick,
                    onSkipNextClick = onSkipNextClick,
                    onSkipPreviousClick = onSkipPreviousClick,
                    onClick = onAccessoryClick,
                    modifier = accessoryModifier.then(tabBarContentModifier),
                )
            }
        } else {
            null
        }

    val expandedAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        if (hasDockedSong) {
            { accessoryModifier, _ ->
                FloatingMiniPlayer(
                    song = currentSong!!,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    progress = progress,
                    isInline = false,
                    contentColor = selectedContentColor,
                    onPlayPauseClick = onPlayPauseClick,
                    onSkipNextClick = onSkipNextClick,
                    onSkipPreviousClick = onSkipPreviousClick,
                    onClick = onAccessoryClick,
                    modifier = accessoryModifier.fillMaxWidth().then(tabBarContentModifier),
                )
            }
        } else {
            null
        }

    FloatingTabBar(
        selectedTabKey = selectedTab,
        scrollConnection = scrollConnection,
        modifier = modifier,
        tabBarContentModifier = tabBarContentModifier,
        inlineAccessory = inlineAccessory,
        expandedAccessory = expandedAccessory,
        colors = FloatingTabBarDefaults.colors(
            backgroundColor = backgroundColor,
            accessoryBackgroundColor = backgroundColor,
            indicatorColor = indicatorColor,
        ),
        elevations = FloatingTabBarDefaults.elevations(
            inlineElevation = 6.dp,
            expandedElevation = 10.dp,
        ),
        sizes = FloatingTabBarDefaults.sizes(
            tabBarContentPadding = PaddingValues(6.dp),
            tabExpandedContentPadding = PaddingValues(vertical = 9.dp, horizontal = 14.dp),
            componentSpacing = 8.dp,
        ),
        contentKey = listOf(
            selectedTab,
            selectedContentColor,
            unselectedContentColor,
            hasDockedSong,
            isPlaying
        ),
    ) {
        tabScreens.forEach { tab ->
            val isSelected = (tab == selectedTab)
            tab(
                key = tab,
                title = {
                    val animatedTextColor by animateColorAsState(
                        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tabText_${tab.name}"
                    )
                    BasicText(
                        text = tab.label,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = animatedTextColor
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = {
                    val animatedIconColor by animateColorAsState(
                        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tabIcon_${tab.name}"
                    )
                    when (tab) {
                        BottomTab.EXPLORE -> MusxIconHome(
                            size = 22.dp,
                            tint = animatedIconColor
                        )
                        BottomTab.LIBRARY -> MusxIconLibrary(
                            size = 22.dp,
                            tint = animatedIconColor
                        )
                        BottomTab.SETTINGS -> MusxIconSettings(
                            size = 22.dp,
                            tint = animatedIconColor
                        )
                        else -> Unit
                    }
                },
                onClick = { onTabSelected(tab) }
            )
        }

        val isSearchSelected = (searchTab == selectedTab)
        standaloneTab(
            key = searchTab,
            icon = {
                val animatedSearchColor by animateColorAsState(
                    targetValue = if (isSearchSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "searchTabIcon"
                )
                MusxIconSearch(
                    size = 22.dp,
                    tint = animatedSearchColor
                )
            },
            onClick = { onTabSelected(searchTab) }
        )
    }
}
