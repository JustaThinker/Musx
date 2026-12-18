package com.musx.player.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Coordinates linking the docked [FloatingMiniPlayer] and the full Now Playing
 * sheet so opening and minimizing morph continuously between pill/cover and
 * full-screen artwork in root layout coordinates without per-frame recomposition.
 */
@Stable
class MusxPlayerDock {
    var rootCoords: LayoutCoordinates? = null
    var playerRootCoords: LayoutCoordinates? = null

    private var miniPillCoords: LayoutCoordinates? = null
    private var miniPillCornerDp: Dp = 28.dp
    private var miniArtCoords: LayoutCoordinates? = null
    private var miniArtCornerDp: Dp = 10.dp

    private var playerArtCoords: LayoutCoordinates? = null
    private var playerArtCornerDp: Dp = 28.dp
    var playerArtEdgeFade: Boolean by mutableStateOf(false)
        private set

    fun reportPlayerRoot(coordinates: LayoutCoordinates) {
        playerRootCoords = coordinates
    }

    fun releasePlayerRoot(coordinates: LayoutCoordinates) {
        if (playerRootCoords === coordinates) playerRootCoords = null
    }

    fun reportMiniPill(coordinates: LayoutCoordinates, corner: Dp) {
        miniPillCoords = coordinates
        miniPillCornerDp = corner
    }

    fun releaseMiniPill(coordinates: LayoutCoordinates) {
        if (miniPillCoords === coordinates) miniPillCoords = null
    }

    fun reportMiniArt(coordinates: LayoutCoordinates, corner: Dp) {
        miniArtCoords = coordinates
        miniArtCornerDp = corner
    }

    fun releaseMiniArt(coordinates: LayoutCoordinates) {
        if (miniArtCoords === coordinates) miniArtCoords = null
    }

    fun reportPlayerArt(coordinates: LayoutCoordinates, corner: Dp, edgeFade: Boolean = false) {
        playerArtCoords = coordinates
        playerArtCornerDp = corner
        playerArtEdgeFade = edgeFade
    }

    fun releasePlayerArt(coordinates: LayoutCoordinates) {
        if (playerArtCoords === coordinates) playerArtCoords = null
    }

    fun hasMiniArt(): Boolean = miniArtCoords?.isAttached == true
    fun hasPlayerArt(): Boolean = playerArtCoords?.isAttached == true
    fun miniPillCorner(): Dp = miniPillCornerDp
    fun miniArtCorner(): Dp = miniArtCornerDp
    fun playerArtCorner(): Dp = playerArtCornerDp

    fun miniPillRect(): Rect? = rectInParent(miniPillCoords, rootCoords)
    fun miniArtRect(): Rect? = rectInParent(miniArtCoords, rootCoords)
    fun playerArtRect(): Rect? = rectInParent(playerArtCoords, playerRootCoords ?: rootCoords)

    private fun rectInParent(target: LayoutCoordinates?, parent: LayoutCoordinates?): Rect? {
        val attached = target?.takeIf { it.isAttached } ?: return null
        val anchor = parent?.takeIf { it.isAttached }
        return if (anchor != null) {
            runCatching { anchor.localBoundingBoxOf(attached, clipBounds = false) }
                .getOrNull()
        } else {
            val topLeft = attached.boundsInRoot().topLeft
            Rect(topLeft, Size(attached.size.width.toFloat(), attached.size.height.toFloat()))
        }
    }
}

val LocalMusxPlayerDock = staticCompositionLocalOf<MusxPlayerDock?> { null }
val LocalMusxPlayerSheetMotion = staticCompositionLocalOf<MusxPlayerSheetMotion?> { null }

/**
 * Interactive & programmatic open/close driver for Now Playing.
 *
 * Drives [progress] in `0f..1f` (`0f` = docked inside mini-player, `1f` = fully expanded)
 * using Glasmio's `IosSheetMotion` physics (UIKit 0.344 s settling response, 1.0 normal /
 * 0.8 high-speed damping, deceleration projection) so tapping, dragging, or flicking morphs
 * continuously out of and back into the mini-player.
 */
@Stable
class MusxPlayerSheetMotion(
    private val scope: CoroutineScope,
    val dock: MusxPlayerDock = MusxPlayerDock(),
) {
    private val progressAnim = Animatable(0f, 0.001f)
    private var settleJob: Job? = null
    private var pullStartProgress = 0f
    private var pullStartNanos = 0L

    var isExpanded by mutableStateOf(false)
        private set

    var dragging by mutableStateOf(false)
        private set

    var isClosing by mutableStateOf(false)
        private set

    var dragTravelPx by mutableFloatStateOf(1600f)
    var density by mutableFloatStateOf(2.75f)

    val progress: Float
        get() = progressAnim.value

    val isVisible: Boolean by derivedStateOf {
        isExpanded || progressAnim.value > 0.002f || dragging
    }

    val isDockCovered: Boolean by derivedStateOf {
        isExpanded && !dragging && !isClosing && progressAnim.value >= 0.995f
    }

    val canFlyArtwork: Boolean
        get() = dock.hasMiniArt() && dock.hasPlayerArt()

    val isMiniArtHidden: Boolean by derivedStateOf {
        progressAnim.value > 0.015f && dock.hasMiniArt() && dock.hasPlayerArt()
    }

    val isPlayerArtHidden: Boolean by derivedStateOf {
        progressAnim.value > 0f && progressAnim.value < 0.992f && dock.hasMiniArt() && dock.hasPlayerArt()
    }

    val miniContentAlpha: Float
        get() = (1f - progressAnim.value * 4.5f).coerceIn(0f, 1f)

    fun open(velocityYPx: Float = 0f) {
        if (isExpanded && !isClosing && !dragging && progressAnim.value >= 0.999f) return
        settleJob?.cancel()
        dragging = false
        isClosing = false
        isExpanded = true
        val travel = dragTravelPx.coerceAtLeast(300f)
        val initialFractionVelocity = (-velocityYPx / travel).coerceIn(-12f, 12f)
        val highSpeed = abs(velocityYPx) >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density
        settleJob = scope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                initialVelocity = initialFractionVelocity,
                animationSpec = GlasmioControlMotion.sheetSpring(highSpeed = highSpeed),
            )
            progressAnim.snapTo(1f)
        }
    }

    fun close(velocityYPx: Float = 0f) {
        if (!isVisible && !isExpanded) return
        if (isClosing && velocityYPx == 0f && !dragging) return
        settleJob?.cancel()
        dragging = false
        isClosing = true
        isExpanded = false
        val travel = dragTravelPx.coerceAtLeast(300f)
        val initialFractionVelocity = (-velocityYPx / travel).coerceIn(-12f, 12f)
        val highSpeed = abs(velocityYPx) >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density
        settleJob = scope.launch {
            progressAnim.animateTo(
                targetValue = 0f,
                initialVelocity = initialFractionVelocity,
                animationSpec = GlasmioControlMotion.sheetSpring(highSpeed = highSpeed),
            )
            progressAnim.snapTo(0f)
            isClosing = false
        }
    }

    fun startDrag() {
        settleJob?.cancel()
        dragging = true
        isClosing = false
        if (!isExpanded) isExpanded = true
        pullStartProgress = progressAnim.value
        pullStartNanos = System.nanoTime()
    }

    fun dragBy(deltaY: Float) {
        if (!dragging) startDrag()
        val next = (progressAnim.value - deltaY / dragTravelPx.coerceAtLeast(300f)).coerceIn(0f, 1f)
        scope.launch { progressAnim.snapTo(next) }
    }

    fun releaseDrag(velocityYPx: Float) {
        if (!dragging) return
        val travel = dragTravelPx.coerceAtLeast(300f)
        val seconds = (System.nanoTime() - pullStartNanos) / 1e9f
        val avgVelocityY = if (seconds > 0.01f) {
            -(progressAnim.value - pullStartProgress) * travel / seconds
        } else {
            0f
        }
        val effectiveVelocityY = if (abs(avgVelocityY) > abs(velocityYPx)) avgVelocityY else velocityYPx
        // Glasmio IosSheetMotion: project release endpoint with 0.99 deceleration rate;
        // upward drag reduces top offset (negative velocity opens, positive velocity closes).
        val currentOffsetFromTop = (1f - progressAnim.value) * travel
        val projectedOffset = GlasmioControlMotion.projectedOffset(
            offsetPx = currentOffsetFromTop,
            velocityPxPerSec = effectiveVelocityY,
            density = density,
        )
        val highSpeedUp = effectiveVelocityY <= -GlasmioControlMotion.SheetHighSpeedThresholdDp * density
        val highSpeedDown = effectiveVelocityY >= GlasmioControlMotion.SheetHighSpeedThresholdDp * density
        val shouldOpen = when {
            highSpeedUp -> true
            highSpeedDown -> false
            else -> projectedOffset <= travel * 0.5f
        }
        if (shouldOpen) {
            open(velocityYPx = effectiveVelocityY)
        } else {
            close(velocityYPx = effectiveVelocityY)
        }
    }

    fun snapClosed() {
        settleJob?.cancel()
        dragging = false
        isClosing = false
        isExpanded = false
        scope.launch { progressAnim.snapTo(0f) }
    }
}

internal fun Rect.lerpTo(target: Rect, fraction: Float): Rect = Rect(
    left = left + (target.left - left) * fraction,
    top = top + (target.top - top) * fraction,
    right = right + (target.right - right) * fraction,
    bottom = bottom + (target.bottom - bottom) * fraction,
)

internal fun Offset.lerpTo(target: Offset, fraction: Float): Offset = Offset(
    x = x + (target.x - x) * fraction,
    y = y + (target.y - y) * fraction,
)
