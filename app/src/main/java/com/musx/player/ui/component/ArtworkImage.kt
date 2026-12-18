package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.musx.player.R
import com.musx.player.ui.theme.MusxTheme

@Composable
fun MusxArtworkImage(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    shape: Shape = ContinuousCornerShape(12.dp)
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(MusxTheme.colors.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                // The catalogue's own size. Asking for 1200px here made every
                // row of 44–128dp covers fetch and keep four times the bytes;
                // the player and the page headers ask for the large one.
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.artwork_description),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CoverPlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}
