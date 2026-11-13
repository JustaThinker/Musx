package com.musx.player.ui.screen

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.musx.player.data.model.AccentColor
import com.musx.player.data.model.FontOption
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.model.ThemeMode
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.IosSwitch
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxCard
import com.musx.player.ui.component.MusxIconCheck
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.theme.MusxTheme
import com.musx.player.ui.theme.MusxTypography
import com.musx.player.ui.theme.fontFamilyFor
import androidx.compose.ui.graphics.SolidColor

private enum class SettingsSection(
    val title: String,
    val description: String,
    val keywords: String
) {
    APPEARANCE("Appearance", "Theme, color, fonts, and glass effects", "theme color font typeface blur appearance"),
    PLAYBACK("Audio Playback", "Headphones, interruptions, and audio focus", "audio playback headphones bluetooth pause focus"),
    DATA("Data & History", "Manage your saved search history", "data search history clear"),
    ABOUT("About Musx", "Version and playback engine information", "about version source engine musx")
}

@Composable
fun SettingsScreen(
    currentThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    currentAccentColor: AccentColor,
    onAccentColorChange: (AccentColor) -> Unit,
    currentFontOption: FontOption,
    onFontOptionChange: (FontOption) -> Unit,
    currentPlayerStyle: PlayerStyle,
    onPlayerStyleChange: (PlayerStyle) -> Unit,
    pauseOnHeadset: Boolean,
    onPauseOnHeadsetChange: (Boolean) -> Unit,
    handleAudioFocus: Boolean,
    onHandleAudioFocusChange: (Boolean) -> Unit,
    reduceBlur: Boolean,
    onReduceBlurChange: (Boolean) -> Unit,
    onClearSearchHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf<SettingsSection?>(null) }
    var settingsQuery by remember { mutableStateOf("") }
    BackHandler(enabled = selectedSection != null) { selectedSection = null }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 28.dp,
            bottom = 140.dp
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (selectedSection != null) {
                    BasicText(
                        text = "‹  Settings",
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent),
                        modifier = Modifier
                            .clip(ContinuousCornerShape(10.dp))
                            .clickable { selectedSection = null }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
                BasicText(
                    text = selectedSection?.title ?: "Settings",
                    style = MusxTheme.typography.headline.copy(color = MusxTheme.colors.textPrimary)
                )
                if (selectedSection == null) {
                    BasicText(
                        text = "Your listening experience",
                        style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                    )
                }
            }
        }

        if (selectedSection == null) {
            item {
                SettingsSearchField(
                    query = settingsQuery,
                    onQueryChange = { settingsQuery = it }
                )
            }
            item {
                SettingsLanding(
                    query = settingsQuery,
                    onOpenSection = { selectedSection = it }
                )
            }
        }

        // Section: Appearance
        if (selectedSection == SettingsSection.APPEARANCE) item {
            SettingsGroup(title = "Appearance & Theme") {
                // Theme Mode Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText(
                        text = "Theme",
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.values().forEach { mode ->
                            val isSelected = currentThemeMode == mode
                            val bg = if (isSelected) MusxTheme.colors.accentContainer else MusxTheme.colors.surfaceElevated
                            val textCol = if (isSelected) MusxTheme.colors.accent else MusxTheme.colors.textSecondary
                            val shape = ContinuousCornerShape(10.dp)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(bg)
                                    .border(
                                        0.75.dp,
                                        if (isSelected) MusxTheme.colors.accent else MusxTheme.colors.surfaceBorder,
                                        shape
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onThemeModeChange(mode) }
                                    )
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = mode.displayName,
                                    style = MusxTheme.typography.labelSmall.copy(color = textCol)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Accent Color Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText(
                        text = "Accent Color",
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccentColor.values().forEach { accent ->
                            val isSelected = currentAccentColor == accent
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary)
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = if (isSelected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onAccentColorChange(accent) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    MusxIconCheck(tint = accent.onPrimary, size = 18.dp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Font selector, adapted from Sonic Space's app-wide typography preference.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BasicText(
                        text = "App Font",
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                    )

                    FontOption.values().forEachIndexed { index, option ->
                        val isSelected = currentFontOption == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ContinuousCornerShape(10.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onFontOptionChange(option) }
                                )
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = option.displayName,
                                    style = MusxTheme.typography.bodyLarge.copy(
                                        color = if (isSelected) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
                                    )
                                )
                                BasicText(
                                    text = "Aa  Music sounds better together",
                                    style = MusxTypography(fontFamily = fontFamilyFor(option)).bodyMedium.copy(
                                        color = MusxTheme.colors.textSecondary
                                    )
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(MusxTheme.colors.accent)
                                )
                            }
                        }
                        if (index < FontOption.values().lastIndex) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(0.5.dp)
                                    .background(MusxTheme.colors.divider.copy(alpha = 0.55f))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(
                        text = "Now Playing Style",
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                    )
                    PlayerStyle.values().forEachIndexed { index, style ->
                        val selected = currentPlayerStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ContinuousCornerShape(10.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onPlayerStyleChange(style) }
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                BasicText(
                                    text = style.displayName,
                                    style = MusxTheme.typography.bodyLarge.copy(
                                        color = if (selected) MusxTheme.colors.accent else MusxTheme.colors.textPrimary
                                    )
                                )
                                BasicText(
                                    text = style.description,
                                    style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                                )
                            }
                            if (selected) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(MusxTheme.colors.accent))
                            }
                        }
                        if (index < PlayerStyle.values().lastIndex) {
                            Box(Modifier.fillMaxWidth().height(0.5.dp).background(MusxTheme.colors.divider.copy(alpha = 0.55f)))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Reduce Blur Toggle (BitChord performance feature)
                SettingsRow(
                    title = "Reduce Dynamic Blur",
                    subtitle = "Use solid glass tones for higher battery life and performance"
                ) {
                    IosSwitch(
                        checked = reduceBlur,
                        onCheckedChange = onReduceBlurChange
                    )
                }
            }
        }

        // Section: Audio Playback
        if (selectedSection == SettingsSection.PLAYBACK) item {
            SettingsGroup(title = "Audio Playback") {
                SettingsRow(
                    title = "Pause on Disconnect",
                    subtitle = "Pause playback when headphones or Bluetooth disconnect"
                ) {
                    IosSwitch(
                        checked = pauseOnHeadset,
                        onCheckedChange = onPauseOnHeadsetChange
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                SettingsRow(
                    title = "Handle Audio Focus",
                    subtitle = "Manage audio interruptions from phone calls and other apps"
                ) {
                    IosSwitch(
                        checked = handleAudioFocus,
                        onCheckedChange = onHandleAudioFocusChange
                    )
                }
            }
        }

        // Section: Search History & Cache
        if (selectedSection == SettingsSection.DATA) item {
            SettingsGroup(title = "Data & History") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BasicText(
                            text = "Search History",
                            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary)
                        )
                        BasicText(
                            text = "Clear saved YouTube search queries",
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                        )
                    }

                    MusxButton(
                        text = "Clear",
                        onClick = onClearSearchHistory,
                        variant = MusxButtonVariant.CONTAINER
                    )
                }
            }
        }

        // Section: About
        if (selectedSection == SettingsSection.ABOUT) item {
            SettingsGroup(title = "About Musx") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AboutInfoRow("Version", "1.1.0 (BitChord Edition)")
                    AboutInfoRow("Audio Source", "YouTube Music API")
                    AboutInfoRow("Stream Engine", "NewPipeExtractor v0.26")
                    AboutInfoRow("Playback Engine", "AndroidX Media3 ExoPlayer")
                    AboutInfoRow("Glass UI", "Haze + Continuous Corner Squircle")
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val groupShape = ContinuousCornerShape(16.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicText(
            text = title.uppercase(),
            style = MusxTheme.typography.labelSmall.copy(
                color = MusxTheme.colors.accent,
                letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp)
            ),
            modifier = Modifier.padding(start = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape)
                .background(MusxTheme.colors.surface)
                .border(0.75.dp, MusxTheme.colors.surfaceBorder, groupShape)
                .padding(16.dp)
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BasicText(
                text = title,
                style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary)
            )
            BasicText(
                text = subtitle,
                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
            )
        }

        control()
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(
            text = label,
            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
        )
        BasicText(
            text = value,
            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary)
        )
    }
}

@Composable
private fun SettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val shape = ContinuousCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MusxTheme.colors.surfaceElevated)
            .border(0.75.dp, MusxTheme.colors.surfaceBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 18.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                BasicText(
                    text = "Search settings",
                    style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary)
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                cursorBrush = SolidColor(MusxTheme.colors.accent),
                textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier.size(28.dp).clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                MusxIconClose(tint = MusxTheme.colors.textSecondary, size = 16.dp)
            }
        }
    }
}

@Composable
private fun SettingsLanding(
    query: String,
    onOpenSection: (SettingsSection) -> Unit
) {
    val visibleSections = SettingsSection.values().filter { section ->
        query.isBlank() || (section.title + " " + section.description + " " + section.keywords)
            .contains(query.trim(), ignoreCase = true)
    }

    if (visibleSections.isEmpty()) {
        BasicText(
            text = "No settings found for ‘$query’",
            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textSecondary),
            modifier = Modifier.padding(vertical = 20.dp)
        )
        return
    }

    SettingsGroup(title = "Settings") {
        visibleSections.forEachIndexed { index, section ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ContinuousCornerShape(10.dp))
                    .clickable { onOpenSection(section) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconLabel = when (section) {
                    SettingsSection.APPEARANCE -> "Aa"
                    SettingsSection.PLAYBACK -> "♫"
                    SettingsSection.DATA -> "↻"
                    SettingsSection.ABOUT -> "i"
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(ContinuousCornerShape(11.dp))
                        .background(MusxTheme.colors.accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = iconLabel,
                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent)
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = section.title,
                        style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary)
                    )
                    BasicText(
                        text = section.description,
                        style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary)
                    )
                }
                BasicText(
                    text = "›",
                    style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textTertiary),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (index < visibleSections.lastIndex) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(start = 50.dp).height(0.5.dp)
                        .background(MusxTheme.colors.divider)
                )
            }
        }
    }
}
