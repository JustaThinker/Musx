package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.R
import com.musx.player.ui.theme.MusxTheme

/**
 * Shared inline search field used across Settings, History, Search Results, and Remote Browse.
 */
@Composable
fun MusxSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    cornerRadius: Dp = 16.dp,
    bordered: Boolean = false,
    containerColor: Color = MusxTheme.colors.surfaceElevated,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = ContinuousCornerShape(cornerRadius)
    val liquidGlass = LocalLiquidGlass.current
    val baseModifier = modifier
        .musxGlassCardSurface(
            shape = shape,
            fallbackColor = containerColor,
            blurRadius = 8.dp,
        )
        .let { if (!liquidGlass && bordered) it.border(0.75.dp, MusxTheme.colors.surfaceBorder, shape) else it }

    Row(
        modifier = baseModifier
            .height(44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MusxIconSearch(tint = MusxTheme.colors.textSecondary, size = 18.dp)
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary),
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                keyboardOptions = if (onSubmit != null) KeyboardOptions(imeAction = ImeAction.Search) else KeyboardOptions.Default,
                keyboardActions = if (onSubmit != null) KeyboardActions(onSearch = { onSubmit() }) else KeyboardActions.Default,
                cursorBrush = SolidColor(MusxTheme.colors.accent),
                textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .let { if (focusRequester != null) it.focusRequester(focusRequester) else it },
            )
        }
        if (query.isNotEmpty()) {
            MusxIconButton(
                onClick = { onQueryChange("") },
                size = 30.dp,
                contentDescription = stringResource(R.string.accessibility_search_clear),
            ) {
                MusxIconClose(tint = MusxTheme.colors.textSecondary, size = 16.dp)
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}
