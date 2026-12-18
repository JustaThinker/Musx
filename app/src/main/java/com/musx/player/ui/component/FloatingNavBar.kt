@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalHazeMaterialsApi::class)

package com.musx.player.ui.component

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.data.model.Song
import com.musx.player.R
import com.musx.player.ui.component.floatingtabbar.FloatingTabBar
import com.musx.player.ui.component.floatingtabbar.FloatingTabBarDefaults
import com.musx.player.ui.component.floatingtabbar.FloatingTabBarScrollConnection
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import io.github.neoruaa.glasmio.glass.render.Backdrop

internal val NAV_BAR_LIFT = 3.dp
internal val NAV_BAR_GUTTER = 12.dp
private val GESTURE_BAR_FLOOR = 15.dp
private val STANDALONE_DOCK_HEIGHT = 46.dp
private val EXPANDED_MINI_PLAYER_HEIGHT = 52.dp
private val EXPANDED_TAB_BAR_HEIGHT = 62.dp

/**
 * How far the floating bar stands off the bottom edge: the system navigation
 * bar's inset, but never less than a gesture bar's floor (BitChord standard).
 */
internal val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

/**
 * Dynamic bottom scroll clearance: miniPlayerHeight + bottomBarHeight + navigationBarInset + 16dp.
 */
@Composable
fun rememberBottomDockContentPadding(
    showNavBar: Boolean,
    hasSong: Boolean,
): androidx.compose.ui.unit.Dp {
    val navBarInset = floatingBarInsets.asPaddingValues().calculateBottomPadding()
    val miniPlayerHeight = when {
        !hasSong -> 0.dp
        showNavBar -> EXPANDED_MINI_PLAYER_HEIGHT + 4.dp
        else -> STANDALONE_DOCK_HEIGHT
    }
    val bottomBarHeight = if (showNavBar) EXPANDED_TAB_BAR_HEIGHT + NAV_BAR_LIFT else if (hasSong) NAV_BAR_LIFT else 0.dp
    return miniPlayerHeight + bottomBarHeight + navBarInset + 16.dp
}

/** Total height covered by the bottom scrim behind the floating controls. */
@Composable
fun rememberBottomDockScrimHeight(
    showNavBar: Boolean,
    hasSong: Boolean,
): androidx.compose.ui.unit.Dp {
    val navBarInset = floatingBarInsets.asPaddingValues().calculateBottomPadding()
    val dockHeight = when {
        showNavBar && hasSong -> EXPANDED_MINI_PLAYER_HEIGHT + 4.dp + EXPANDED_TAB_BAR_HEIGHT + NAV_BAR_LIFT
        showNavBar -> EXPANDED_TAB_BAR_HEIGHT + NAV_BAR_LIFT
        hasSong -> STANDALONE_DOCK_HEIGHT + NAV_BAR_LIFT
        else -> 0.dp
    }
    return if (dockHeight > 0.dp) dockHeight + navBarInset + 28.dp else 0.dp
}

private class FloatingBarSurfaceStyle(
    val isDark: Boolean,
    val selectedContentColor: Color,
    val unselectedContentColor: Color,
    val indicatorColor: Color,
    val pillShape: RoundedCornerShape,
    val glassModifierFactory: @Composable () -> Modifier,
)

@Composable
private fun rememberFloatingBarSurfaceStyle(
    hazeState: HazeState?,
    liquidBackdrop: Backdrop?,
    liquidGlass: Boolean,
    shape: RoundedCornerShape? = null,
): FloatingBarSurfaceStyle {
    val resolvedShape = shape ?: remember { RoundedCornerShape(percent = 50) }
    val isDark = MusxTheme.colors.isDark
    val container = MusxTheme.colors.surface
    // BitChord-matched dark liquid glass: translucent 0xFF121212 @ 40% alpha over
    // vibrancy + 8dp crisp optical blur + 20/24dp lens refraction, no white wash.
    val glassContainer = if (isDark) Color(0xFF121212).copy(alpha = 0.40f) else Color(0xFFFAFAFA).copy(alpha = 0.44f)
    val glassOverlay = Color.Transparent
    val selectedContentColor = if (isDark) Color.White else Color.Black
    val unselectedContentColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.65f)
    val indicatorColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.50f)
    }
    val glassModifierFactory: @Composable () -> Modifier = remember(
        liquidGlass,
        liquidBackdrop,
        hazeState,
        container,
        glassContainer,
        glassOverlay,
        isDark,
        resolvedShape,
    ) {
        {
            if (liquidGlass && liquidBackdrop != null) {
                Modifier.musxLiquidGlassSurface(
                    backdrop = liquidBackdrop,
                    shape = { resolvedShape },
                    containerColor = glassContainer,
                    overlayColor = glassOverlay,
                    isDark = isDark,
                    blurRadius = 8.dp,
                    refractionHeight = 20.dp,
                    refractionAmount = 24.dp,
                    highlightAlpha = if (isDark) 0.85f else 1f,
                    shadowElevation = 10.dp,
                )
            } else if (hazeState != null) {
                Modifier.optimizedHazeEffect(
                    state = hazeState,
                    style = HazeMaterials.regular(container),
                )
            } else {
                Modifier.background(container)
            }
        }
    }
    return FloatingBarSurfaceStyle(
        isDark = isDark,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        indicatorColor = indicatorColor,
        pillShape = resolvedShape,
        glassModifierFactory = glassModifierFactory,
    )
}

/**
 * Standalone floating glass mini-player pill shown without the bottom tab bar
 * on focused screens like Search, Settings, History, and content details.
 */
@Composable
fun FloatingStandaloneMiniPlayer(
    currentSong: Song,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPreviousClick: () -> Unit,
    onClick: () -> Unit,
    hazeState: HazeState?,
    liquidBackdrop: Backdrop? = null,
    liquidGlass: Boolean = false,
    onHomeClick: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val miniShape = remember { RoundedCornerShape(24.dp) }
    val surface = rememberFloatingBarSurfaceStyle(
        hazeState = hazeState,
        liquidBackdrop = liquidBackdrop,
        liquidGlass = liquidGlass,
        shape = miniShape,
    )
    val circleShape = remember { CircleShape }
    val circleSurface = rememberFloatingBarSurfaceStyle(
        hazeState = hazeState,
        liquidBackdrop = liquidBackdrop,
        liquidGlass = liquidGlass,
        shape = circleShape,
    )

    Row(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth()
            .height(STANDALONE_DOCK_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onHomeClick != null) {
            val homePressState = rememberGlasmioPressState { 46f }
            Box(
                modifier = Modifier
                    .size(STANDALONE_DOCK_HEIGHT)
                    .then(if (!liquidGlass) Modifier.shadow(elevation = 6.dp, shape = CircleShape) else Modifier)
                    .glasmioPressFeedback(
                        state = homePressState,
                        liftDp = 4f,
                        glowColor = if (surface.isDark) Color.White else Color.Black,
                        glowMaxAlpha = if (liquidGlass) 0.28f else 0.14f,
                        shape = CircleShape,
                    )
                    .then(if (!liquidGlass) Modifier.clip(CircleShape) else Modifier)
                    .then(circleSurface.glassModifierFactory())
                    .clickable(onClick = onHomeClick),
                contentAlignment = Alignment.Center,
            ) {
                MusxIconFigmaHome(
                    tint = surface.selectedContentColor,
                    size = 21.dp,
                )
            }
        }

        FloatingMiniPlayer(
            song = currentSong,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            progress = progress,
            isInline = false,
            compactChrome = true,
            contentColor = surface.selectedContentColor,
            onPlayPauseClick = onPlayPauseClick,
            onSkipNextClick = onSkipNextClick,
            onSkipPreviousClick = onSkipPreviousClick,
            onClick = onClick,
            modifier = Modifier
                .weight(1f)
                .height(STANDALONE_DOCK_HEIGHT)
                .then(
                    if (!liquidGlass) {
                        Modifier.shadow(elevation = 8.dp, shape = surface.pillShape).clip(surface.pillShape)
                    } else Modifier
                )
                .then(surface.glassModifierFactory()),
        )

        if (onSearchClick != null) {
            val searchPressState = rememberGlasmioPressState { 46f }
            Box(
                modifier = Modifier
                    .size(STANDALONE_DOCK_HEIGHT)
                    .then(if (!liquidGlass) Modifier.shadow(elevation = 6.dp, shape = CircleShape) else Modifier)
                    .glasmioPressFeedback(
                        state = searchPressState,
                        liftDp = 4f,
                        glowColor = if (surface.isDark) Color.White else Color.Black,
                        glowMaxAlpha = if (liquidGlass) 0.28f else 0.14f,
                        shape = CircleShape,
                    )
                    .then(if (!liquidGlass) Modifier.clip(CircleShape) else Modifier)
                    .then(circleSurface.glassModifierFactory())
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_search),
                    contentDescription = stringResource(BottomTab.SEARCH.labelRes),
                    tint = surface.selectedContentColor,
                    modifier = Modifier.size(21.dp),
                )
            }
        } else if (onHomeClick != null) {
            Box(modifier = Modifier.size(STANDALONE_DOCK_HEIGHT))
        }
    }
}

/**
 * iOS 26 style floating navigation bar with BitChord HazeMaterials & bottom insets.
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
    liquidBackdrop: Backdrop? = null,
    liquidGlass: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val surface = rememberFloatingBarSurfaceStyle(
        hazeState = hazeState,
        liquidBackdrop = liquidBackdrop,
        liquidGlass = liquidGlass,
    )
    val isDark = surface.isDark
    val selectedContentColor = surface.selectedContentColor
    val unselectedContentColor = surface.unselectedContentColor
    val indicatorColor = surface.indicatorColor
    val tabBarContentModifier = surface.glassModifierFactory

    val tabScreens = remember {
        listOf(BottomTab.EXPLORE, BottomTab.LIBRARY, BottomTab.STATS)
    }
    val searchTab = BottomTab.SEARCH

    val dockedSong = if (showPlayerAccessory) currentSong else null
    val hasDockedSong = dockedSong != null
    val miniShape = remember { RoundedCornerShape(24.dp) }
    val miniSurface = rememberFloatingBarSurfaceStyle(
        hazeState = hazeState,
        liquidBackdrop = liquidBackdrop,
        liquidGlass = liquidGlass,
        shape = miniShape,
    )

    val inlineAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        dockedSong?.let { song ->
            { accessoryModifier, _ ->
                FloatingMiniPlayer(
                    song = song,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    progress = progress,
                    isInline = false,
                    compactChrome = true,
                    contentColor = selectedContentColor,
                    onPlayPauseClick = onPlayPauseClick,
                    onSkipNextClick = onSkipNextClick,
                    onSkipPreviousClick = onSkipPreviousClick,
                    onClick = onAccessoryClick,
                    // The pill's own glass, not the bar's: the bar's modifier
                    // carries the bar's shape, which rounded the docked player
                    // into the bar instead of leaving it a pill of its own.
                    modifier = accessoryModifier.then(miniSurface.glassModifierFactory()),
                )
            }
        }

    val expandedAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        dockedSong?.let { song ->
            { accessoryModifier, _ ->
                FloatingMiniPlayer(
                    song = song,
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    progress = progress,
                    isInline = false,
                    contentColor = miniSurface.selectedContentColor,
                    onPlayPauseClick = onPlayPauseClick,
                    onSkipNextClick = onSkipNextClick,
                    onSkipPreviousClick = onSkipPreviousClick,
                    onClick = onAccessoryClick,
                    modifier = accessoryModifier.fillMaxWidth().then(miniSurface.glassModifierFactory()),
                )
            }
        }

    FloatingTabBar(
        selectedTabKey = selectedTab,
        scrollConnection = scrollConnection,
        inlineLeadingTabKey = BottomTab.EXPLORE,
        onInlineLeadingClick = { onTabSelected(BottomTab.EXPLORE) },
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth(),
        tabBarContentModifier = tabBarContentModifier,
        inlineAccessory = inlineAccessory,
        expandedAccessory = expandedAccessory,
        shapes = FloatingTabBarDefaults.shapes(
            accessoryShape = miniShape,
        ),
        colors = FloatingTabBarDefaults.colors(
            backgroundColor = Color.Transparent,
            accessoryBackgroundColor = Color.Transparent,
            indicatorColor = indicatorColor,
        ),
        elevations = FloatingTabBarDefaults.elevations(
            inlineElevation = if (liquidGlass) 0.dp else 4.dp,
            expandedElevation = if (liquidGlass) 0.dp else 8.dp,
        ),
        sizes = FloatingTabBarDefaults.sizes(
            tabBarContentPadding = PaddingValues(3.dp),
            tabInlineContentPadding = PaddingValues(8.dp),
            tabExpandedContentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
            componentSpacing = 6.dp,
        ),
        contentKey = listOf(
            selectedTab,
            selectedContentColor,
            unselectedContentColor,
            hasDockedSong,
            isDark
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
                        text = stringResource(tab.labelRes),
                        style = MusxTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Normal,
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
                        BottomTab.EXPLORE -> Icon(
                            painter = painterResource(R.drawable.ic_nav_home),
                            contentDescription = null,
                            tint = animatedIconColor,
                            modifier = Modifier.size(24.dp)
                        )
                        BottomTab.LIBRARY -> Icon(
                            painter = painterResource(R.drawable.ic_nav_collections),
                            contentDescription = null,
                            tint = animatedIconColor,
                            modifier = Modifier.size(24.dp)
                        )
                        BottomTab.STATS -> Icon(
                            painter = painterResource(R.drawable.ic_nav_stats),
                            contentDescription = null,
                            tint = animatedIconColor,
                            modifier = Modifier.size(24.dp)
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
                Icon(
                    painter = painterResource(R.drawable.ic_nav_search),
                    contentDescription = null,
                    tint = animatedSearchColor,
                    modifier = Modifier.size(24.dp)
                )
            },
            onClick = { onTabSelected(searchTab) }
        )
    }
}
