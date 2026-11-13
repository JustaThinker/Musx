package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.musx.player.ui.theme.MusxTheme

@Composable
fun MusxArtworkImage(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    shape: Shape = ContinuousCornerShape(12.dp)
) {
    val borderColor = MusxTheme.colors.surfaceBorder

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = 0.5.dp, color = borderColor, shape = shape)
            .background(MusxTheme.colors.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = "Album Artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CoverPlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}
