package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.data.model.SearchSource
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxIconButton
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.MusxSearchField
import com.musx.player.ui.component.TopBarBackButton
import com.musx.player.ui.theme.MusxTheme

/**
 * What tapping the search bar opens: one place for the history and the live
 * suggestions.
 *
 * Both used to live inline on the search tab, underneath the field that was
 * being typed into, so the list moved down as the keyboard came up and the
 * history scrolled out of view. As its own page the field is pinned at the top,
 * the keyboard never hides what is being suggested, and an old query can be
 * removed in place instead of only being bulk-cleared.
 */
@Composable
fun SearchHistoryScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<String>,
    recentSearches: List<String>,
    source: SearchSource,
    onSourceChange: (SearchSource) -> Unit,
    onSubmit: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 90.dp),
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    // The page exists to be typed into, so it opens ready to type. The request
    // waits one frame, because asking for focus before the field is attached
    // throws "FocusRequester is not initialized" — this page is pushed from a
    // tap, so the first composition frame is exactly when that could happen.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
    }

    val submit: (String) -> Unit = { value ->
        val clean = value.trim()
        if (clean.isNotEmpty()) {
            keyboardController?.hide()
            onSubmit(clean)
        }
    }

    MusxLiquidWashLayer(
        washColor = Color.Transparent,
        isDark = MusxTheme.colors.isDark,
        modifier = modifier,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MusxScreenInset, end = MusxScreenInset, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopBarBackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            MusxSearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = source.placeholder,
                onSubmit = { submit(query) },
                focusRequester = focusRequester,
                modifier = Modifier.weight(1f),
            )
        }

        val matchingRecents = remember(query, recentSearches) {
            val needle = query.trim().lowercase()
            if (needle.isEmpty()) emptyList()
            else recentSearches.filter {
                it.lowercase().contains(needle) && !it.equals(needle, ignoreCase = true)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding
        ) {
            if (query.isBlank()) {
                if (recentSearches.isEmpty()) {
                    item(key = "history_empty") {
                        BasicText(
                            text = stringResource(R.string.search_history_empty),
                            style = MusxTheme.typography.bodyMedium.copy(
                                color = MusxTheme.colors.textTertiary,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp, vertical = 32.dp)
                        )
                    }
                } else {
                    item(key = "history_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = MusxScreenInset, end = MusxScreenInset, top = 8.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                text = stringResource(R.string.search_recent_searches),
                                style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary)
                            )
                            BasicText(
                                text = stringResource(R.string.action_clear),
                                style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textSecondary),
                                modifier = Modifier
                                    .clip(ContinuousCornerShape(10.dp))
                                    .clickable(onClick = onClearRecents)
                                    .padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }
                    }
                    // No keys on purpose: a LazyColumn throws on a duplicate
                    // key, and a stored history can contain entries that only
                    // differ by case.
                    items(recentSearches) { entry ->
                        HistoryRow(
                            text = entry,
                            onClick = { submit(entry) },
                            onRemove = { onRemoveRecent(entry) }
                        )
                    }
                }
            } else {
                val activeSuggestions = if (source == SearchSource.YOUTUBE) {
                    suggestions.distinct()
                } else {
                    matchingRecents
                }

                item(key = "submit_typed_query") {
                    HistoryRow(
                        text = query.trim(),
                        onClick = { submit(query) },
                        onRemove = null
                    )
                }

                if (activeSuggestions.isNotEmpty()) {
                    item(key = "suggestions_header") {
                        BasicText(
                            text = stringResource(
                                if (source == SearchSource.YOUTUBE) R.string.search_suggestions_title
                                else R.string.search_recent_searches
                            ),
                            style = MusxTheme.typography.titleMedium.copy(color = MusxTheme.colors.textPrimary),
                            modifier = Modifier.padding(
                                start = MusxScreenInset,
                                end = MusxScreenInset,
                                top = 8.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    items(activeSuggestions.filterNot { it.equals(query.trim(), ignoreCase = true) }) { suggestion ->
                        HistoryRow(
                            text = suggestion,
                            onClick = { submit(suggestion) },
                            onRemove = null
                        )
                    }
                }
            }
        }
    }
    }
}

/** One query row. The remove control only exists for real history entries. */
@Composable
private fun HistoryRow(
    text: String,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MusxScreenInset - 8.dp)
            .clip(ContinuousCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MusxIconSearch(tint = MusxTheme.colors.textTertiary, size = 16.dp)
        BasicText(
            text = text,
            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        )
        if (onRemove != null) {
            MusxIconButton(
                onClick = onRemove,
                size = 30.dp,
                contentDescription = stringResource(R.string.search_history_remove),
            ) {
                MusxIconClose(tint = MusxTheme.colors.textTertiary, size = 14.dp)
            }
        }
    }
}
