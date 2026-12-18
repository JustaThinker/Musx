package com.musx.player.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val DefaultArtworkTint = Color(0xFF2B2B33)

private val artworkTintCache = object : LinkedHashMap<String, Color>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color>?) = size > 48
}

/**
 * Extracts a contrast-safe ambient surface tint from [artworkUrl], clamped to `[minValue, maxValue]`
 * HSV brightness so foreground white text remains legible.
 */
@Composable
internal fun rememberArtworkTint(
    artworkUrl: String?,
    fallback: Color = DefaultArtworkTint,
    minSaturation: Float = 0.32f,
    maxSaturation: Float = 0.72f,
    minValue: Float = 0.32f,
    maxValue: Float = 0.56f,
): Color {
    val fallbackArgb = fallback.toArgb()
    val cacheKey = artworkUrl?.let { "$it|$fallbackArgb|$minSaturation|$maxSaturation|$minValue|$maxValue" }
    var tint by remember(cacheKey, fallbackArgb) {
        mutableStateOf(
            cacheKey?.let { synchronized(artworkTintCache) { artworkTintCache[it] } } ?: fallback
        )
    }

    LaunchedEffect(cacheKey, artworkUrl, fallbackArgb) {
        val url = artworkUrl ?: run {
            tint = fallback
            return@LaunchedEffect
        }
        val key = cacheKey ?: return@LaunchedEffect
        synchronized(artworkTintCache) { artworkTintCache[key] }?.let { cached ->
            tint = cached
            return@LaunchedEffect
        }
        val computed = withContext(Dispatchers.Default) {
            runCatching {
                val bmp = decodeArtworkThumb(url) ?: return@runCatching null
                val palette = Palette.from(bmp).generate()
                val rawInt = palette.getVibrantColor(
                    palette.getDarkVibrantColor(
                        palette.getDominantColor(
                            palette.getMutedColor(fallbackArgb)
                        )
                    )
                )
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(rawInt, hsv)
                if (hsv[1] < 0.08f) return@runCatching fallback
                hsv[1] = hsv[1].coerceIn(minSaturation, maxSaturation)
                hsv[2] = hsv[2].coerceIn(minValue, maxValue)
                Color(android.graphics.Color.HSVToColor(hsv))
            }.getOrNull()
        }
        if (computed != null) {
            synchronized(artworkTintCache) { artworkTintCache[key] = computed }
            tint = computed
        } else {
            tint = fallback
        }
    }

    return tint
}
