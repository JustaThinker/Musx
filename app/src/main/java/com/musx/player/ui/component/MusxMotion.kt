package com.musx.player.ui.component

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * BitChord / Apple Music sheet curve: leaves briskly and settles long and smooth
 * without bounce or harsh Linear snapping.
 */
val MusxSheetEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Motion and gesture physics aligned with Glasmio (`DampedDragAnimation`, `InteractiveHighlight`,
 * `IosSheetMotion`, `IosAlertMotion`, `NavigationTabMotion`, `HorizontalControlGesture`).
 */
object GlasmioControlMotion {
    // UIKit SmallVariant lift/unlift springs (Switch & Slider thumbs)
    val ControlLiftSpring = spring<Float>(dampingRatio = 0.625f, stiffness = 541.54208f, visibilityThreshold = 0.001f)
    val ControlUnliftSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 157.91367f, visibilityThreshold = 0.001f)
    const val MinimumLiftMillis = 220L

    // Navigation & segmented indicator springs (NavigationTabMotion)
    val TabTrackingCenterSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 986.9604f, visibilityThreshold = 0.001f)
    val TabRestingCenterSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 246.7401f, visibilityThreshold = 0.001f)
    val TabLensLiftSpring = spring<Float>(dampingRatio = 1f, stiffness = 631.65468f, visibilityThreshold = 0.001f)

    // UIKit sheet presentation & detent settling physics (IosSheetMotion)
    const val SheetResponseSeconds = 0.3441442326
    private val SheetAngularFrequency = 2.0 * PI / SheetResponseSeconds
    val SheetStiffness = (SheetAngularFrequency * SheetAngularFrequency).toFloat()
    const val SheetNormalDamping = 1f
    const val SheetHighSpeedDamping = 0.8f
    const val SheetDecelerationRate = 0.99
    const val SheetMinProjectionSpeedDp = 250f
    const val SheetHighSpeedThresholdDp = 1000f
    const val SheetRubberBandCoefficient = 0.55f

    fun sheetSpring(highSpeed: Boolean = false) = spring<Float>(
        dampingRatio = if (highSpeed) SheetHighSpeedDamping else SheetNormalDamping,
        stiffness = SheetStiffness,
        visibilityThreshold = 0.001f,
    )

    fun effectiveVelocity(velocityPxPerSec: Float, density: Float): Float =
        if (abs(velocityPxPerSec) < SheetMinProjectionSpeedDp * density) 0f else velocityPxPerSec

    fun projectedOffset(offsetPx: Float, velocityPxPerSec: Float, density: Float): Float =
        (offsetPx.toDouble() + effectiveVelocity(velocityPxPerSec, density) *
            SheetDecelerationRate / (1.0 - SheetDecelerationRate) / 1000.0).toFloat()

    /** UIKit `_UIHyperInteractor` bounded touch rubber-band function. */
    fun rubberBand(excess: Float, extent: Float): Float = when {
        excess == 0f || extent <= 0f -> 0f
        else -> sign(excess) * extent *
            (1f - 1f / (abs(excess) / extent * SheetRubberBandCoefficient + 1f))
    }

    // UIAlertController critical settling curve (IosAlertMotion)
    const val AlertDurationMillis = 404
    const val AlertInitialScale = 1.12f
    private const val AlertAngularFrequency = 22.854984466344746
    val AlertTiming = Easing { fraction ->
        when {
            fraction <= 0f -> 0f
            fraction >= 1f -> 1f
            else -> {
                val position = AlertAngularFrequency * (AlertDurationMillis / 1000.0) * fraction
                (1.0 - (1.0 + position) * exp(-position)).toFloat()
            }
        }
    }

    fun buttonFlexSpec(pressed: Boolean, longDimensionDp: Float) = run {
        val progress = if (longDimensionDp < 120f) 0.0
        else ((longDimensionDp.toDouble() - 44.0) / 116.0).coerceIn(0.0, 1.0)
        val response = if (pressed) 0.262 + (0.314 - 0.262) * progress
        else 0.4 + (0.36 - 0.4) * progress
        val damping = if (pressed) 0.625f else (0.45 + (0.6 - 0.45) * progress).toFloat()
        spring<Float>(damping, (4.0 * PI * PI / (response * response)).toFloat(), 0.001f)
    }
}

/**
 * Lightweight Compose implementation of Glasmio's `InteractiveHighlight` + `applyGlassDragScale`:
 * tracks finger-local press progress, radial specular glow + dissipation, and subtle magnetic drag flex.
 */
@Stable
class GlasmioPressState(
    private val scope: CoroutineScope,
    private val maxDimensionDp: () -> Float = { 48f },
) {
    private val pressAnim = Animatable(0f, 0.001f)
    private val glowAnim = Animatable(0f, 0.001f)
    private val dissipationAnim = Animatable(0f, 0.001f)
    private val positionAnim = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var cancelled by mutableStateOf(false)
    var isPressed by mutableStateOf(false)
        private set

    val pressProgress: Float get() = if (cancelled) 0f else pressAnim.value
    val glowProgress: Float get() = if (cancelled) 0f else glowAnim.value
    val dissipationProgress: Float get() = if (cancelled) 0f else dissipationAnim.value
    val dragOffset: Offset get() = if (cancelled) Offset.Zero else positionAnim.value - startPosition
    val highlightPosition: Offset get() = positionAnim.value

    fun startPress(position: Offset) {
        isPressed = true
        cancelled = false
        startPosition = position
        val dimDp = maxDimensionDp()
        scope.launch {
            launch { pressAnim.animateTo(1f, GlasmioControlMotion.buttonFlexSpec(pressed = true, dimDp)) }
            launch { glowAnim.animateTo(1f, spring(1f, 3947.8418f, 0.001f)) }
            launch { dissipationAnim.snapTo(0f) }
            launch { positionAnim.snapTo(position) }
        }
    }

    fun updatePosition(position: Offset) {
        if (!isPressed || cancelled) return
        scope.launch { positionAnim.snapTo(position) }
    }

    fun endPress() {
        if (!isPressed) return
        isPressed = false
        if (!cancelled) {
            val dimDp = maxDimensionDp()
            scope.launch {
                launch { pressAnim.animateTo(0f, GlasmioControlMotion.buttonFlexSpec(pressed = false, dimDp)) }
                launch { glowAnim.animateTo(0f, spring(1f, 157.91367f, 0.001f)) }
                launch { dissipationAnim.animateTo(1f, spring(1f, 157.91367f, 0.001f)) }
                launch { positionAnim.animateTo(startPosition, spring(0.5f, 300f, Offset.VisibilityThreshold)) }
            }
        }
    }

    fun cancelPress() {
        isPressed = false
        cancelled = true
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            pressAnim.snapTo(0f)
            glowAnim.snapTo(0f)
            dissipationAnim.snapTo(0f)
            positionAnim.snapTo(startPosition)
        }
    }
}

@Composable
fun rememberGlasmioPressState(maxDimensionDp: () -> Float = { 48f }): GlasmioPressState {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlasmioPressState(scope, maxDimensionDp) }
}

/** Glasmio's `applyGlassDragScale`: subtle lift + magnetic tanh offset + directional drag flex. */
fun GraphicsLayerScope.applyGlasmioPressScale(
    pressProgress: Float,
    offset: Offset,
    liftDp: Float = 4f,
) {
    val progress = pressProgress.coerceIn(0f, 1f)
    val controlHeight = size.height.coerceAtLeast(1f)
    val lift = (liftDp * density) / size.maxDimension.coerceAtLeast(1f)
    val baseScale = lerp(1f, 1f + lift, progress)
    val maxOffset = size.minDimension.coerceAtLeast(1f)
    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
    val maxDragScale = (4f * density) / controlHeight
    val angle = atan2(offset.y, offset.x)
    val widthRatio = (size.width / controlHeight).fastCoerceAtMost(1f)
    val heightRatio = (controlHeight / size.width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
    scaleX = baseScale + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * widthRatio
    scaleY = baseScale + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * heightRatio
}

fun Modifier.glasmioPressFeedback(
    state: GlasmioPressState,
    enabled: Boolean = true,
    liftDp: Float = 4f,
    glowColor: Color = Color.White,
    glowMaxAlpha: Float = 0.22f,
    shape: Shape? = null,
): Modifier = this
    .pointerInput(state, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            state.startPress(down.position)
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed && !state.isPressed) break
                    if (!change.pressed) break
                    if (change.position != change.previousPosition) {
                        if (change.isConsumed) {
                            state.cancelPress()
                            return@awaitEachGesture
                        }
                        state.updatePosition(change.position)
                    }
                }
            } finally {
                state.endPress()
            }
        }
    }
    .graphicsLayer {
        applyGlasmioPressScale(
            pressProgress = state.pressProgress,
            offset = state.dragOffset,
            liftDp = liftDp,
        )
    }
    .drawWithContent {
        drawContent()
        val glow = state.glowProgress
        if (glow > 0.002f) {
            val radius = (size.maxDimension * (0.75f + 0.35f * state.dissipationProgress)).coerceAtLeast(1f)
            val center = state.highlightPosition
            val alpha = (glow * glowMaxAlpha * (1f - state.dissipationProgress * 0.45f)).coerceIn(0f, 1f)
            val brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = alpha), Color.Transparent),
                center = center,
                radius = radius,
            )
            if (shape != null) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val path = androidx.compose.ui.graphics.Path().apply {
                    when (outline) {
                        is androidx.compose.ui.graphics.Outline.Rectangle -> addRect(outline.rect)
                        is androidx.compose.ui.graphics.Outline.Rounded -> addRoundRect(outline.roundRect)
                        is androidx.compose.ui.graphics.Outline.Generic -> addPath(outline.path)
                    }
                }
                clipPath(path) { drawRect(brush) }
            } else {
                drawRect(brush)
            }
        }
    }

/**
 * Port of Glasmio's `awaitHorizontalControlGesture`:
 * waits for tap or horizontal drag from an unconsumed [down], yields vertical intent immediately
 * to ancestor scrollables, supports seamless multi-finger handoff, and cancels cleanly if claimed.
 */
suspend fun AwaitPointerEventScope.awaitHorizontalControlGesture(
    down: PointerInputChange,
    allowPointerHandoff: Boolean = true,
    onTap: ((up: PointerInputChange) -> Unit)? = null,
    onDrag: ((change: PointerInputChange, position: Offset, delta: Offset) -> Unit)? = null,
    onDragEnd: (up: PointerInputChange, position: Offset) -> Unit = { _, _ -> },
) {
    if (down.isConsumed) return
    val slop = if (down.type == PointerType.Mouse) viewConfiguration.touchSlop / 144f else viewConfiguration.touchSlop
    var pointerId = down.id
    var tapCandidate = true
    var dragging = false
    var travel = Offset.Zero
    var handoffOffset = Offset.Zero
    while (true) {
        val event = awaitPointerEvent()
        val pointer = event.changes.firstOrNull { it.id == pointerId } ?: return
        if (pointer.isConsumed) return
        if (event.changes.size > 1) tapCandidate = false
        val position = pointer.position + handoffOffset
        val delta = pointer.position - pointer.previousPosition
        travel += delta
        if (!dragging && travel.getDistance() >= slop) {
            if (onDrag == null || abs(travel.x) <= abs(travel.y)) return
            dragging = true
            onDrag(pointer, position, Offset(travel.x, 0f))
        } else if (dragging && delta.x != 0f) {
            onDrag?.invoke(pointer, position, Offset(delta.x, 0f))
        }
        if (dragging) pointer.consume()
        val next = if (!pointer.pressed && allowPointerHandoff) {
            event.changes.firstOrNull { it.pressed && !it.isConsumed }
        } else null
        if (!pointer.pressed && next == null) {
            if (dragging) onDragEnd(pointer, position)
            else if (tapCandidate && onTap != null) {
                pointer.consume()
                onTap(pointer)
            }
            return
        }
        if (!dragging || next != null) {
            val final = awaitPointerEvent(PointerEventPass.Final)
            val claimed = final.changes.any {
                it.isConsumed && (it.id == next?.id || (!dragging && it.id == pointerId))
            }
            if (claimed) {
                if (dragging) onDragEnd(pointer, position)
                return
            }
        }
        if (next != null) {
            pointerId = next.id
            handoffOffset = position - next.position
        }
    }
}

/** Soft crossfade matching BitChord overlay push/pop transitions. */
fun musxPageCrossfade(
    enterMs: Int = 220,
    exitMs: Int = 180,
): ContentTransform =
    fadeIn(tween(durationMillis = enterMs, easing = MusxSheetEasing)) togetherWith
        fadeOut(tween(durationMillis = exitMs, easing = MusxSheetEasing))

/** Soft upward lift + fade for opening the focused Search input/history screen. */
fun musxSearchInputTransition(entering: Boolean): ContentTransform =
    if (entering) {
        (fadeIn(tween(durationMillis = 220, easing = MusxSheetEasing)) +
            slideInVertically(tween(durationMillis = 260, easing = MusxSheetEasing)) { it / 24 }) togetherWith
            fadeOut(tween(durationMillis = 170, easing = MusxSheetEasing))
    } else {
        fadeIn(tween(durationMillis = 200, easing = MusxSheetEasing)) togetherWith
            (fadeOut(tween(durationMillis = 170, easing = MusxSheetEasing)) +
                slideOutVertically(tween(durationMillis = 200, easing = MusxSheetEasing)) { it / 28 })
    }

/** Directional slide + crossfade for hierarchical screens such as Settings sections. */
fun musxDrillInTransition(forward: Boolean): ContentTransform =
    if (forward) {
        (fadeIn(tween(durationMillis = 220, easing = MusxSheetEasing)) +
            slideInHorizontally(tween(durationMillis = 260, easing = MusxSheetEasing)) { it / 12 }) togetherWith
            (fadeOut(tween(durationMillis = 180, easing = MusxSheetEasing)) +
                slideOutHorizontally(tween(durationMillis = 240, easing = MusxSheetEasing)) { -it / 16 })
    } else {
        (fadeIn(tween(durationMillis = 220, easing = MusxSheetEasing)) +
            slideInHorizontally(tween(durationMillis = 260, easing = MusxSheetEasing)) { -it / 12 }) togetherWith
            (fadeOut(tween(durationMillis = 180, easing = MusxSheetEasing)) +
                slideOutHorizontally(tween(durationMillis = 240, easing = MusxSheetEasing)) { it / 12 })
    }

/** Subtle scale + fade for switching inner player views (artwork, queue, lyrics). */
fun musxPaneSwapTransition(): ContentTransform =
    (fadeIn(tween(durationMillis = 220, easing = MusxSheetEasing)) +
        scaleIn(initialScale = 0.96f, animationSpec = tween(durationMillis = 240, easing = MusxSheetEasing))) togetherWith
        fadeOut(tween(durationMillis = 160, easing = MusxSheetEasing))

/**
 * Smoothly scrolls a [LazyListState] all the way back to the top using
 * pixel animation first so Compose doesn't teleport-jump when item > 2.
 */
suspend fun LazyListState.smoothScrollToTop() {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    if (firstVisibleItemIndex > 12) {
        scrollToItem(8, 0)
    }
    if (firstVisibleItemIndex >= 2) {
        val visible = layoutInfo.visibleItemsInfo
        val avgItemPx = if (visible.isNotEmpty()) {
            visible.sumOf { it.size }.toFloat() / visible.size
        } else {
            420f
        }
        val estimatedDistance = (firstVisibleItemIndex * avgItemPx + firstVisibleItemScrollOffset)
            .coerceAtLeast(1f)
        animateScrollBy(
            value = -estimatedDistance,
            animationSpec = tween(
                durationMillis = 360,
                easing = MusxSheetEasing,
            ),
        )
    }
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        animateScrollToItem(0)
    }
}

/**
 * Single-line marquee text with a horizontal alpha edge-fade mask (12-16dp) applied when
 * the text overflows its container, after an initial pause (~1.5s), preventing hard letter clipping.
 */
@Composable
fun MusxMarqueeText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    edgeFade: Dp = 14.dp,
    initialDelayMillis: Int = 1500,
    velocity: Dp = 30.dp,
    contentAlignment: Alignment = Alignment.CenterStart,
) {
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = contentAlignment,
    ) {
        val textWidthPx = remember(text, style, textMeasurer) {
            textMeasurer.measure(text = text, style = style, maxLines = 1).size.width
        }
        val needsMarquee = textWidthPx > constraints.maxWidth && constraints.maxWidth > 0
        val marqueeModifier = if (needsMarquee) {
            Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val fadePx = edgeFade.toPx().coerceAtMost(size.width * 0.25f)
                    if (fadePx > 0f && size.width > fadePx * 2f) {
                        val edgeFraction = (fadePx / size.width).coerceIn(0.001f, 0.49f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent,
                                edgeFraction to Color.Black,
                                1f - edgeFraction to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                }
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = initialDelayMillis,
                    repeatDelayMillis = initialDelayMillis,
                    spacing = MarqueeSpacing(28.dp),
                    velocity = velocity,
                )
        } else {
            Modifier
        }
        BasicText(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = marqueeModifier,
        )
    }
}
