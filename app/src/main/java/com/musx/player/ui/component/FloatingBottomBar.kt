package com.musx.player.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

enum class BottomTab(val label: String) {
    EXPLORE("Explore"),
    SEARCH("Search"),
    LIBRARY("Library"),
    SETTINGS("Settings")
}

/**
 * BitChord / Apple Music inspired frosted glass floating tab bar with spring physics.
 */
@Composable
fun FloatingBottomBar(
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val isDark = MusxTheme.colors.isDark
    val tabs = BottomTab.values()

    val glassBackground = if (isDark) {
        Color(0xCC121318)
    } else {
        Color(0xE6F7F7F9)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
    ) {
        val glassShape = ContinuousCornerShape(26.dp)
        val hazeModifier = if (hazeState != null) {
            Modifier.hazeChild(state = hazeState, style = HazeStyle(backgroundColor = glassBackground, tint = null))
        } else {
            Modifier
        }

        val glassBorder = if (isDark) {
            Color.White.copy(alpha = 0.12f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(glassShape)
                .then(hazeModifier)
                .background(glassBackground)
                .border(0.75.dp, glassBorder, glassShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = selectedTab == tab

                val tabScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                    label = "tab_scale"
                )

                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) MusxTheme.colors.accentContainer else Color.Transparent,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
                    label = "tab_bg"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) MusxTheme.colors.accent else MusxTheme.colors.textSecondary,
                    label = "tab_color"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .scale(tabScale)
                        .clip(ContinuousCornerShape(18.dp))
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        when (tab) {
                            BottomTab.EXPLORE -> MusxIconHome(tint = contentColor, size = 20.dp)
                            BottomTab.SEARCH -> MusxIconSearch(tint = contentColor, size = 20.dp)
                            BottomTab.LIBRARY -> MusxIconLibrary(tint = contentColor, size = 20.dp)
                            BottomTab.SETTINGS -> MusxIconSettings(tint = contentColor, size = 20.dp)
                        }
                        BasicText(
                            text = tab.label,
                            style = MusxTheme.typography.labelSmall.copy(color = contentColor)
                        )
                    }
                }
            }
        }
    }
}
