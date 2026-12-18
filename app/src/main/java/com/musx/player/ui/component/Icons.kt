package com.musx.player.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musx.player.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MusxIconPlay(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Same height as Pause's bars, and nudged right by a few percent
        // because a triangle's mass sits at its base: geometrically centred it
        // reads as sliding left of the circle it is drawn in.
        val path = Path().apply {
            moveTo(w * 0.30f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.80f)
            close()
        }
        drawPath(path, color = tint, style = Fill)
    }
}

@Composable
fun MusxIconPause(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Matched to MusxIconPlay: same 60% height, and the two bars together
        // occupy the same optical width as the play triangle.
        val barW = w * 0.15f
        val barH = h * 0.60f
        val top = h * 0.20f
        val corner = barW * 0.35f

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.29f, top),
            size = Size(barW, barH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.56f, top),
            size = Size(barW, barH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
        )
    }
}

@Composable
fun MusxIconSkipNext(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val triangle = Path().apply {
            moveTo(w * 0.25f, h * 0.24f)
            lineTo(w * 0.65f, h * 0.50f)
            lineTo(w * 0.25f, h * 0.76f)
            close()
        }
        drawPath(triangle, color = tint, style = Fill)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.70f, h * 0.25f),
            size = Size(w * 0.12f, h * 0.50f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

@Composable
fun MusxIconSkipPrevious(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val triangle = Path().apply {
            moveTo(w * 0.75f, h * 0.24f)
            lineTo(w * 0.35f, h * 0.50f)
            lineTo(w * 0.75f, h * 0.76f)
            close()
        }
        drawPath(triangle, color = tint, style = Fill)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.25f),
            size = Size(w * 0.12f, h * 0.50f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}

@Composable
fun MusxIconShuffle(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Icon(
        painter = painterResource(R.drawable.ic_spotify_shuffle),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun MusxIconRepeat(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Icon(
        painter = painterResource(R.drawable.ic_spotify_repeat),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun MusxIconLibrary(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        // 3 musical stacked lines
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.30f),
            end = Offset(w * 0.60f, h * 0.30f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.48f),
            end = Offset(w * 0.80f, h * 0.48f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.66f),
            end = Offset(w * 0.50f, h * 0.66f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Musical note on the right
        drawCircle(
            color = tint,
            radius = w * 0.10f,
            center = Offset(w * 0.72f, h * 0.72f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.82f, h * 0.72f),
            end = Offset(w * 0.82f, h * 0.26f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.82f, h * 0.26f),
            end = Offset(w * 0.92f, h * 0.34f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MusxIconSearch(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        val r = w * 0.26f
        val center = Offset(w * 0.42f, h * 0.42f)
        drawCircle(color = tint, radius = r, center = center, style = Stroke(width = stroke))

        drawLine(
            color = tint,
            start = Offset(center.x + r * 0.707f, center.y + r * 0.707f),
            end = Offset(w * 0.82f, h * 0.82f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun MusxIconClose(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        drawLine(color = tint, start = Offset(w * 0.28f, h * 0.28f), end = Offset(w * 0.72f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.72f, h * 0.28f), end = Offset(w * 0.28f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun MusxIconChevronDown(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.63f)
            lineTo(w * 0.75f, h * 0.38f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconSort(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.28f), end = Offset(w * 0.80f, h * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.50f), end = Offset(w * 0.60f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.72f), end = Offset(w * 0.40f, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun MusxIconCheck(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.5.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconApplePlay(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.play_applemusic),
        contentDescription = stringResource(R.string.action_play),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconApplePause(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.pause_applemusic),
        contentDescription = stringResource(R.string.action_pause),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconAppleSkipNext(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.apple_skip_next),
        contentDescription = stringResource(R.string.action_next),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconFavorite(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.favorite),
        contentDescription = stringResource(R.string.accessibility_favorite),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconFavoriteBorder(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.favorite_border),
        contentDescription = stringResource(R.string.accessibility_favorite_border),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconMoreHoriz(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.more_horiz),
        contentDescription = stringResource(R.string.accessibility_more),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconSpeaker(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    androidx.compose.material3.Icon(
        painter = androidx.compose.ui.res.painterResource(id = com.musx.player.R.drawable.speaker_apple),
        contentDescription = stringResource(R.string.accessibility_speaker),
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun MusxIconChevronBack(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.105f
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.20f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.80f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconChevronRight(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.105f
        val path = Path().apply {
            moveTo(w * 0.38f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.38f, h * 0.78f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconBookmark(
    filled: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val left = w * 0.27f
        val right = w * 0.73f
        val top = h * 0.16f
        val bottom = h * 0.84f
        val notchY = h * 0.67f
        val r = w * 0.08f
        val path = Path().apply {
            moveTo(left + r, top)
            lineTo(right - r, top)
            quadraticTo(right, top, right, top + r)
            lineTo(right, bottom)
            lineTo(w * 0.50f, notchY)
            lineTo(left, bottom)
            lineTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            close()
        }
        if (filled) {
            drawPath(path, color = tint, style = Fill)
            drawPath(path, color = tint, style = Stroke(width = w * 0.04f, join = StrokeJoin.Round))
        } else {
            drawPath(path, color = tint, style = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun MusxIconStar(
    filled: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.51f
        val outerR = w * 0.38f
        val innerR = w * 0.17f
        val path = Path().apply {
            for (i in 0 until 10) {
                val radius = if (i % 2 == 0) outerR else innerR
                val angleRad = (-90.0 + i * 36.0) * (PI / 180.0)
                val x = cx + (radius * cos(angleRad)).toFloat()
                val y = cy + (radius * sin(angleRad)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) {
            drawPath(path, color = tint, style = Fill)
            drawPath(path, color = tint, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))
        } else {
            drawPath(path, color = tint, style = Stroke(width = w * 0.086f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun MusxIconShare(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.088f
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // SF square.and.arrow.up tray
        val left = w * 0.22f
        val right = w * 0.78f
        val top = h * 0.39f
        val bottom = h * 0.84f
        val r = w * 0.09f
        val tray = Path().apply {
            moveTo(w * 0.38f, top)
            lineTo(left + r, top)
            quadraticTo(left, top, left, top + r)
            lineTo(left, bottom - r)
            quadraticTo(left, bottom, left + r, bottom)
            lineTo(right - r, bottom)
            quadraticTo(right, bottom, right, bottom - r)
            lineTo(right, top + r)
            quadraticTo(right, top, right - r, top)
            lineTo(w * 0.62f, top)
        }
        drawPath(tray, color = tint, style = style)

        // Upward stem & chevron
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.57f),
            end = Offset(w * 0.50f, h * 0.16f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val head = Path().apply {
            moveTo(w * 0.34f, h * 0.30f)
            lineTo(w * 0.50f, h * 0.15f)
            lineTo(w * 0.66f, h * 0.30f)
        }
        drawPath(head, color = tint, style = style)
    }
}

@Composable
fun MusxIconQueueAdd(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.088f

        drawLine(tint, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.52f, h * 0.30f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.52f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.70f), Offset(w * 0.80f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)

        drawLine(tint, Offset(w * 0.64f, h * 0.36f), Offset(w * 0.86f, h * 0.36f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.75f, h * 0.25f), Offset(w * 0.75f, h * 0.47f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun MusxIconPlayNext(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.088f

        val tri = Path().apply {
            moveTo(w * 0.19f, h * 0.22f)
            lineTo(w * 0.37f, h * 0.33f)
            lineTo(w * 0.19f, h * 0.44f)
            close()
        }
        drawPath(tri, color = tint, style = Fill)

        drawLine(tint, Offset(w * 0.46f, h * 0.33f), Offset(w * 0.82f, h * 0.33f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.19f, h * 0.54f), Offset(w * 0.82f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.19f, h * 0.74f), Offset(w * 0.66f, h * 0.74f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun MusxIconInfo(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        drawCircle(
            color = tint,
            radius = w * 0.37f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = tint,
            radius = w * 0.052f,
            center = Offset(w * 0.50f, h * 0.34f),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.46f),
            end = Offset(w * 0.50f, h * 0.68f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun MusxIconEdit(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.086f
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pen = Path().apply {
            moveTo(w * 0.24f, h * 0.76f)
            lineTo(w * 0.28f, h * 0.60f)
            lineTo(w * 0.69f, h * 0.19f)
            lineTo(w * 0.81f, h * 0.31f)
            lineTo(w * 0.40f, h * 0.72f)
            close()
        }
        drawPath(pen, color = tint, style = style)
    }
}

@Composable
fun MusxIconTrash(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.086f
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        drawLine(tint, Offset(w * 0.20f, h * 0.28f), Offset(w * 0.80f, h * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.40f, h * 0.19f), Offset(w * 0.60f, h * 0.19f), strokeWidth = stroke, cap = StrokeCap.Round)

        val bin = Path().apply {
            moveTo(w * 0.28f, h * 0.28f)
            lineTo(w * 0.33f, h * 0.76f)
            quadraticTo(w * 0.34f, h * 0.82f, w * 0.40f, h * 0.82f)
            lineTo(w * 0.60f, h * 0.82f)
            quadraticTo(w * 0.66f, h * 0.82f, w * 0.67f, h * 0.76f)
            lineTo(w * 0.72f, h * 0.28f)
        }
        drawPath(bin, color = tint, style = style)
        drawLine(tint, Offset(w * 0.43f, h * 0.44f), Offset(w * 0.44f, h * 0.68f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.57f, h * 0.44f), Offset(w * 0.56f, h * 0.68f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
fun MusxIconFigmaLyrics(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    width: Dp = 22.dp,
    height: Dp = 20.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_ic_lyrics),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(width = width, height = height),
    )
}

@Composable
fun MusxIconFigmaLossless(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    width: Dp = 15.dp,
    height: Dp = 8.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_ic_lossless),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(width = width, height = height),
    )
}

@Composable
fun MusxIconFigmaLosslessText(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    width: Dp = 45.dp,
    height: Dp = 9.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_ic_lossless_text),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(width = width, height = height),
    )
}

@Composable
fun MusxIconFigmaDolbyAtmos(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    width: Dp = 74.dp,
    height: Dp = 10.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_ic_dolby_atmos),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(width = width, height = height),
    )
}

@Composable
fun MusxIconFigmaHome(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_ic_home),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun MusxIconFigmaGrabHandle(
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.28f),
    width: Dp = 54.dp,
    height: Dp = 5.dp,
) {
    Icon(
        painter = painterResource(R.drawable.figma_grab_handle),
        contentDescription = null,
        tint = tint,
        modifier = modifier.width(width).height(height),
    )
}

@Composable
fun MusxIconFigmaSkipPrevious(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 32.dp,
) {
    Icon(
        painter = painterResource(R.drawable.echo_apple_skip_previous),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun MusxIconFigmaQueue(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 22.dp,
) {
    Icon(
        painter = painterResource(R.drawable.apple_queue),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size),
    )
}

