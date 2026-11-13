package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.musx.player.ui.theme.MusxTheme

/**
 * Apple Music / BitChord style soft diagonal gradient cover placeholder.
 */
@Composable
fun CoverPlaceholder(
    modifier: Modifier = Modifier,
    base: Color = MusxTheme.colors.surfaceElevated,
    tint: Color = MusxTheme.colors.textSecondary
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(lerp(base, tint, 0.16f), base))
        ),
        contentAlignment = Alignment.Center
    ) {
        MusxIconLibrary(
            tint = tint.copy(alpha = 0.5f),
            size = 28.dp
        )
    }
}
