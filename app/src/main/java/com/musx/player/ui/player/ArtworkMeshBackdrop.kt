package com.musx.player.ui.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The artwork's own colours, upside down and reduced to a mesh, for the player
 * to stand on.
 *
 * Ported from BitChord's backdrop ("no quantiser at all"): the sleeve is
 * averaged into a [MESH_GRID] square of means; the row against the seam is kept
 * in place, everything below it is flipped and rotated sideways, and the result
 * is one bilinear image draw. What the backdrop holds is therefore the cover's
 * own colours roughly in the cover's own proportions — a sleeve that is
 * nine-tenths black stays nine-tenths black — but no longer lined up in the
 * cover's own position, so it never reads as a reflection of what is above it.
 *
 * The alternative, and what this file used to do, is a plain cropped copy of the
 * cover. That is the cover again, not a colour field: recognisable, and always
 * in the way of the artwork sitting on top of it.
 */
private const val MESH_GRID = 6

/** How many blur passes are run over the mesh, so nothing has a hard edge. */
private const val MESH_BLUR_PASSES = 2

/** The size the sleeve is decoded at: resolution buys nothing once averaged. */
private const val MESH_SOURCE_PX = 96

/** What the player stands on before any artwork has been read. */
val FallbackBackdrop = Color(0xFF141416)

/**
 * The scrim over the mesh. Everything drawn on this is white, so the cover's
 * colour and layout are kept while a bright sleeve cannot wash the controls out.
 */
private val FullArtworkScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.28f),
    0.42f to Color.Black.copy(alpha = 0.55f),
    1f to Color.Black.copy(alpha = 0.82f),
)

private val meshCache = object : LinkedHashMap<String, ImageBitmap>(16, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 24
}

/**
 * The mesh for [artworkUrl], or null until one has been read.
 *
 * The previous cover's mesh is held while the next one decodes, so a skip never
 * drops the player to its fallback grey for the beat the decode takes.
 */
@Composable
fun rememberArtworkMesh(artworkUrl: String?): ImageBitmap? {
    var mesh by remember(artworkUrl) {
        mutableStateOf(artworkUrl?.let { synchronized(meshCache) { meshCache[it] } })
    }
    LaunchedEffect(artworkUrl) {
        val url = artworkUrl ?: return@LaunchedEffect
        if (mesh != null) return@LaunchedEffect
        val built = withContext(Dispatchers.IO) {
            runCatching {
                decodeSmall(url)?.let { meshOf(it) }
            }.getOrNull()
        }
        if (built != null) {
            synchronized(meshCache) { meshCache[url] = built }
            mesh = built
        }
    }
    return mesh
}

/**
 * The player's backdrop: [mesh] stretched over the whole surface, with the
 * colour immediately under the artwork continuing the artwork's own bottom edge
 * (the mesh's first row is that edge), so there is no join to hide.
 *
 * One bilinear draw of a [MESH_GRID]² texture, and no `RenderEffect`: the
 * softness is baked into the tiny bitmap, so nothing here is re-blurred while
 * the player moves.
 */
@Composable
fun ArtworkMeshBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    /** Kept for callers that anchor the mesh to the sleeve; the mesh is full-bleed. */
    seam: () -> Dp = { 0.dp },
) {
    val mesh = rememberArtworkMesh(artworkUrl)

    // Two meshes, not one animated colour: the outgoing bitmap has to stay
    // drawable until the fade has finished with it.
    var shown by remember { mutableStateOf(mesh) }
    var incoming by remember { mutableStateOf<ImageBitmap?>(null) }
    val fade = remember { Animatable(0f) }

    LaunchedEffect(mesh) {
        val next = mesh ?: return@LaunchedEffect
        if (next === shown) return@LaunchedEffect
        incoming = next
        fade.snapTo(0f)
        fade.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        shown = next
        incoming = null
        fade.snapTo(0f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(FallbackBackdrop)
        val width = size.width.toInt()
        val height = size.height.toInt()
        val bounds = IntSize(width, height)
        // Read so a moving seam still costs no composition, as in BitChord.
        seam()
        shown?.let {
            drawImage(
                image = it,
                dstOffset = IntOffset.Zero,
                dstSize = bounds,
                filterQuality = FilterQuality.Low,
            )
        }
        incoming?.let {
            drawImage(
                image = it,
                dstOffset = IntOffset.Zero,
                dstSize = bounds,
                alpha = fade.value,
                filterQuality = FilterQuality.Low,
            )
        }
        drawRect(brush = FullArtworkScrim)
    }
}

/** A tiny decode, straight off the wire or the disk, on the caller's worker. */
internal fun decodeArtworkThumb(url: String, px: Int = MESH_SOURCE_PX): Bitmap? = decodeSmall(url, px)

/**
 * Extracts a cohesive, luminance-clamped dominant backdrop color from a small artwork [ImageBitmap]
 * (like the 6x6 mesh), biasing toward chromatic cells so dark cover margins do not wash the whole
 * screen into neutral grey/black.
 */
internal fun computeMeshTintColor(mesh: ImageBitmap, isDark: Boolean): Color {
    val map = mesh.toPixelMap()
    if (map.width <= 0 || map.height <= 0) {
        return if (isDark) FallbackBackdrop else Color(0xFFF2F2F7)
    }
    var sumR = 0f
    var sumG = 0f
    var sumB = 0f
    var sumW = 0f
    val hsv = FloatArray(3)
    for (y in 0 until map.height) {
        for (x in 0 until map.width) {
            val c = map[x, y]
            android.graphics.Color.RGBToHSV(
                (c.red * 255f).toInt().coerceIn(0, 255),
                (c.green * 255f).toInt().coerceIn(0, 255),
                (c.blue * 255f).toInt().coerceIn(0, 255),
                hsv,
            )
            // Prefer chromatic pixels while still honoring genuinely greyscale sleeves.
            val weight = (hsv[1] * 2.2f + 0.15f) * (hsv[2] * 0.6f + 0.4f)
            sumR += c.red * weight
            sumG += c.green * weight
            sumB += c.blue * weight
            sumW += weight
        }
    }
    if (sumW <= 0f) return if (isDark) FallbackBackdrop else Color(0xFFF2F2F7)
    val r = ((sumR / sumW) * 255f).toInt().coerceIn(0, 255)
    val g = ((sumG / sumW) * 255f).toInt().coerceIn(0, 255)
    val b = ((sumB / sumW) * 255f).toInt().coerceIn(0, 255)
    android.graphics.Color.RGBToHSV(r, g, b, hsv)
    if (isDark) {
        if (hsv[1] > 0.08f) hsv[1] = hsv[1].coerceIn(0.16f, 0.38f)
        hsv[2] = hsv[2].coerceIn(0.08f, 0.14f)
    } else {
        if (hsv[1] > 0.08f) hsv[1] = hsv[1].coerceIn(0.08f, 0.18f)
        hsv[2] = hsv[2].coerceIn(0.94f, 0.98f)
    }
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun decodeSmall(url: String, targetPx: Int = MESH_SOURCE_PX): Bitmap? {
    val bytesOrStream = when {
        url.startsWith("http", ignoreCase = true) -> {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
            }
            connection.inputStream
        }
        else -> {
            val file = File(url.removePrefix("file://"))
            if (!file.isFile) return null
            file.inputStream()
        }
    }
    return bytesOrStream.use { stream ->
        val options = BitmapFactory.Options().apply {
            // A quarter of the encoded size is a few hundred pixels for sleeve
            // art — plenty for a six-cell average or a palette.
            inSampleSize = 4
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeStream(stream, null, options)
    }
}

/**
 * The sleeve averaged into [MESH_GRID]² cells, flipped and rotated below the
 * seam, then blurred — BitChord's [rotatedBelowSeam] and [boxBlurred].
 */
private fun meshOf(bitmap: Bitmap): ImageBitmap? {
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    // Bilinear downscale is the averaging: each of the thirty-six cells comes
    // out as the mean of its patch of the cover.
    val cells = Bitmap.createScaledBitmap(bitmap, MESH_GRID, MESH_GRID, true)
    val source = IntArray(MESH_GRID * MESH_GRID)
    cells.getPixels(source, 0, MESH_GRID, 0, 0, MESH_GRID, MESH_GRID)
    if (cells !== bitmap) cells.recycle()

    val seam = MESH_GRID / 2
    val turned = IntArray(source.size)
    for (row in 0 until MESH_GRID) {
        for (column in 0 until MESH_GRID) {
            // Above the seam the cover is kept; below it the rows are mirrored
            // and each one slid sideways by its distance from the seam, which is
            // what breaks the column-for-column match with the sleeve.
            val sourceRow = if (row <= seam) row else MESH_GRID - 1 - row
            val shift = if (row <= seam) 0 else (row - seam)
            val sourceColumn = (column + shift) % MESH_GRID
            turned[row * MESH_GRID + column] = source[sourceRow * MESH_GRID + sourceColumn]
        }
    }

    val blurred = turned.copyOf()
    repeat(MESH_BLUR_PASSES) {
        for (row in 0 until MESH_GRID) {
            for (column in 0 until MESH_GRID) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in -1..1) {
                    val y = row + dy
                    if (y !in 0 until MESH_GRID) continue
                    for (dx in -1..1) {
                        val x = column + dx
                        if (x !in 0 until MESH_GRID) continue
                        val colour = turned[y * MESH_GRID + x]
                        a += colour ushr 24 and 0xFF
                        r += colour shr 16 and 0xFF
                        g += colour shr 8 and 0xFF
                        b += colour and 0xFF
                        count++
                    }
                }
                blurred[row * MESH_GRID + column] =
                    (a / count shl 24) or (r / count shl 16) or (g / count shl 8) or (b / count)
            }
        }
    }

    val mesh = Bitmap.createBitmap(MESH_GRID, MESH_GRID, Bitmap.Config.ARGB_8888)
    mesh.setPixels(blurred, 0, MESH_GRID, 0, 0, MESH_GRID, MESH_GRID)
    return mesh.asImageBitmap()
}
