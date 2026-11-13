package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.theme.MusxTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    recentSearches: List<String>,
    onRecentSearchClick: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val quickGenres = listOf("Top Hits", "Hip-Hop", "Pop", "Rock", "R&B", "Chill", "Electronic", "Bollywood", "Lo-Fi", "Acoustic")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 28.dp)
    ) {
        // Search Header
        BasicText(
            text = "Search",
            style = MusxTheme.typography.headline.copy(color = MusxTheme.colors.textPrimary),
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Search Input Field with Continuous Corners
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            val searchShape = ContinuousCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(searchShape)
                    .border(0.75.dp, MusxTheme.colors.surfaceBorder, searchShape)
                    .background(MusxTheme.colors.surfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 18.dp)

                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        BasicText(
                            text = "Artists, songs, or albums",
                            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboardController?.hide()
                            onSearchSubmit(query)
                        }),
                        cursorBrush = SolidColor(MusxTheme.colors.accent),
                        textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (query.isNotEmpty()) {
                    MusxIconButton(
                        onClick = { onQueryChange("") },
                        size = 28.dp
                    ) {
                        MusxIconClose(tint = MusxTheme.colors.textSecondary, size = 16.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search entry and discovery content. Results open on a dedicated screen after submit.
        LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (recentSearches.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = "Recent Searches",
                                    style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary)
                                )
                                BasicText(
                                    text = "Clear",
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.accent),
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onClearRecents
                                    )
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recentSearches.forEach { search ->
                                    val chipShape = ContinuousCornerShape(12.dp)
                                    Box(
                                        modifier = Modifier
                                            .clip(chipShape)
                                            .background(MusxTheme.colors.surfaceElevated)
                                            .border(0.5.dp, MusxTheme.colors.surfaceBorder, chipShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onRecentSearchClick(search) }
                                            )
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        BasicText(
                                            text = search,
                                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BasicText(
                            text = "Browse Categories",
                            style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickGenres.forEach { genre ->
                                val pillShape = ContinuousCornerShape(14.dp)
                                Box(
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(MusxTheme.colors.accentContainer)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onRecentSearchClick(genre) }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    BasicText(
                                        text = genre,
                                        style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.accent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }
}
