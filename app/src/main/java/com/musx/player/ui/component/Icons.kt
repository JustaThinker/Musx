package com.musx.player.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun MusxIconPlay(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.32f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.50f)
            lineTo(w * 0.32f, h * 0.78f)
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
        val barW = w * 0.16f
        val barH = h * 0.56f
        val top = h * 0.22f
        val corner = 4.dp.toPx()

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.28f, top),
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
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        // Top line crossing down
        val path1 = Path().apply {
            moveTo(w * 0.20f, h * 0.32f)
            lineTo(w * 0.45f, h * 0.32f)
            lineTo(w * 0.62f, h * 0.68f)
            lineTo(w * 0.76f, h * 0.68f)
        }
        drawPath(path1, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Bottom line crossing up
        val path2 = Path().apply {
            moveTo(w * 0.20f, h * 0.68f)
            lineTo(w * 0.45f, h * 0.68f)
            lineTo(w * 0.62f, h * 0.32f)
            lineTo(w * 0.76f, h * 0.32f)
        }
        drawPath(path2, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Arrows
        val arrowTop = Path().apply {
            moveTo(w * 0.68f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.32f)
            lineTo(w * 0.68f, h * 0.40f)
        }
        drawPath(arrowTop, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val arrowBottom = Path().apply {
            moveTo(w * 0.68f, h * 0.60f)
            lineTo(w * 0.80f, h * 0.68f)
            lineTo(w * 0.68f, h * 0.76f)
        }
        drawPath(arrowBottom, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconRepeat(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        // Loop box path
        val path = Path().apply {
            moveTo(w * 0.30f, h * 0.40f)
            lineTo(w * 0.30f, h * 0.32f)
            lineTo(w * 0.70f, h * 0.32f)
            lineTo(w * 0.70f, h * 0.50f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))

        val path2 = Path().apply {
            moveTo(w * 0.70f, h * 0.60f)
            lineTo(w * 0.70f, h * 0.68f)
            lineTo(w * 0.30f, h * 0.68f)
            lineTo(w * 0.30f, h * 0.50f)
        }
        drawPath(path2, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))

        // Arrows
        val arrow1 = Path().apply {
            moveTo(w * 0.64f, h * 0.44f)
            lineTo(w * 0.70f, h * 0.52f)
            lineTo(w * 0.76f, h * 0.44f)
        }
        drawPath(arrow1, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val arrow2 = Path().apply {
            moveTo(w * 0.36f, h * 0.56f)
            lineTo(w * 0.30f, h * 0.48f)
            lineTo(w * 0.24f, h * 0.56f)
        }
        drawPath(arrow2, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun MusxIconHome(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        val roof = Path().apply {
            moveTo(w * 0.20f, h * 0.45f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.80f, h * 0.45f)
        }
        drawPath(roof, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val base = Path().apply {
            moveTo(w * 0.26f, h * 0.42f)
            lineTo(w * 0.26f, h * 0.80f)
            lineTo(w * 0.74f, h * 0.80f)
            lineTo(w * 0.74f, h * 0.42f)
        }
        drawPath(base, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.42f, h * 0.58f),
            size = Size(w * 0.16f, h * 0.22f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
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
fun MusxIconSettings(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()

        // Sleek slider sliders settings icon
        // Row 1
        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.30f), end = Offset(w * 0.80f, h * 0.30f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(color = tint, radius = 3.5.dp.toPx(), center = Offset(w * 0.40f, h * 0.30f))

        // Row 2
        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.50f), end = Offset(w * 0.80f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(color = tint, radius = 3.5.dp.toPx(), center = Offset(w * 0.65f, h * 0.50f))

        // Row 3
        drawLine(color = tint, start = Offset(w * 0.20f, h * 0.70f), end = Offset(w * 0.80f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(color = tint, radius = 3.5.dp.toPx(), center = Offset(w * 0.32f, h * 0.70f))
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
