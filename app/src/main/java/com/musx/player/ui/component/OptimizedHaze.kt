package com.musx.player.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import com.musx.player.ui.theme.MusxTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.navigationGlassBackground
import io.github.neoruaa.glasmio.glass.rememberNavigationInnerShadows
import io.github.neoruaa.glasmio.glass.render.Backdrop
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

val LocalLiquidBackdrop = staticCompositionLocalOf<Backdrop?> { null }
val LocalLiquidGlass = staticCompositionLocalOf { false }
val LocalAmbientWashTint = staticCompositionLocalOf { Color.Transparent }
val LocalWashHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Draws the subtle top ambient color wash shared by Home, Library, Stats, History,
 * Listen Together, and Search — fading gently with scroll and covering the upper screen.
 */
fun Modifier.musxTopAmbientWash(
    washColor: Color,
    listState: LazyListState,
    isDark: Boolean,
    heightDp: Dp = 460.dp,
): Modifier = drawBehind {
    if (washColor.alpha <= 0f) return@drawBehind
    val fadePx = 240.dp.toPx()
    val scrollFade = if (listState.firstVisibleItemIndex > 0) {
        0f
    } else {
        (1f - listState.firstVisibleItemScrollOffset / fadePx).coerceIn(0f, 1f)
    }
    val peakAlpha = (if (isDark) 0.065f else 0.03f) * scrollFade
    if (peakAlpha <= 0.004f) return@drawBehind
    val washHeight = heightDp.toPx().coerceAtMost(size.height)
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to washColor.copy(alpha = peakAlpha),
            0.35f to washColor.copy(alpha = peakAlpha * 0.45f),
            0.68f to washColor.copy(alpha = peakAlpha * 0.15f),
            1.00f to Color.Transparent,
            startY = 0f,
            endY = washHeight,
        ),
        size = Size(size.width, washHeight),
    )
}

/**
 * Renders a screen's background + optional ambient wash into a separate `layerBackdrop` underlay
 * when Liquid Glass is active, providing [LocalLiquidBackdrop] to foreground chips, pills, and buttons.
 */
@Composable
fun MusxLiquidWashLayer(
    washColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    heightDp: Dp = 460.dp,
    content: @Composable () -> Unit,
) {
    val liquidGlass = LocalLiquidGlass.current
    val washBackdrop = if (liquidGlass) rememberLayerBackdrop() else null
    val washHaze = if (!liquidGlass) remember { HazeState() } else null
    val bgColor = MusxTheme.colors.background
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(bgColor)
                .then(
                    if (listState != null) {
                        Modifier.musxTopAmbientWash(
                            washColor = washColor,
                            listState = listState,
                            isDark = isDark,
                            heightDp = heightDp,
                        )
                    } else if (washColor.alpha > 0f) {
                        Modifier.drawBehind {
                            val peakAlpha = if (isDark) 0.055f else 0.028f
                            val washHeight = heightDp.toPx().coerceAtMost(size.height)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to washColor.copy(alpha = peakAlpha),
                                    0.40f to washColor.copy(alpha = peakAlpha * 0.38f),
                                    1.00f to Color.Transparent,
                                    startY = 0f,
                                    endY = washHeight,
                                ),
                                size = Size(size.width, washHeight),
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (washBackdrop != null) {
                        Modifier
                            .layerBackdrop(washBackdrop)
                            .trackBackdropPosition(washBackdrop)
                    } else if (washHaze != null) {
                        Modifier.hazeSource(washHaze)
                    } else {
                        Modifier
                    }
                ),
        )
        CompositionLocalProvider(
            LocalLiquidBackdrop provides washBackdrop,
            LocalWashHazeState provides washHaze,
        ) {
            content()
        }
    }
}

/** Unified 1dp hairline card border thickness across elevated and glass cards. */
val MusxCardBorderWidth = 1.dp

/**
 * Applies the shared card surface + subtle 1dp [MusxColors.cardBorder] across
 * Settings, About, Home, History, and Your Replay cards.
 */
fun Modifier.musxCardSurface(
    shape: Shape,
    backgroundColor: Color = Color.Unspecified,
): Modifier = composed {
    val bg = if (backgroundColor != Color.Unspecified) backgroundColor else MusxTheme.colors.surface
    this
        .clip(shape)
        .background(bg, shape)
        .border(MusxCardBorderWidth, MusxTheme.colors.cardBorder, shape)
}

/**
 * Applies either Glasmio optical Liquid Glass (when Liquid Glass is enabled) or frosted Haze
 * blur (when Haze mode is active) over the screen's ambient wash backdrop on cards/tiles,
 * unified with the shared 1dp [MusxColors.cardBorder] token.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
fun Modifier.musxGlassCardSurface(
    shape: Shape,
    fallbackColor: Color = Color.Unspecified,
    blurRadius: Dp = 10.dp,
): Modifier = composed {
    val isDark = MusxTheme.colors.isDark
    val resolvedFallback = if (fallbackColor != Color.Unspecified) fallbackColor else MusxTheme.colors.surfaceElevated
    val liquidGlass = LocalLiquidGlass.current
    val backdrop = if (liquidGlass) LocalLiquidBackdrop.current else null
    val washHaze = if (!liquidGlass) LocalWashHazeState.current else null
    val reduceBlur = LocalGlassAppearance.current.reduceTransparency
    val cardBorder = MusxTheme.colors.cardBorder

    when {
        liquidGlass && backdrop != null -> this
            .musxLiquidGlassSurface(
                backdrop = backdrop,
                shape = { shape },
                containerColor = if (isDark) Color(0xFF121212).copy(alpha = 0.44f) else Color(0xFFFAFAFA).copy(alpha = 0.62f),
                overlayColor = Color.Transparent,
                isDark = isDark,
                blurRadius = blurRadius,
                refractionHeight = 16.dp,
                refractionAmount = 20.dp,
                shadowElevation = 10.dp,
            )
            .border(MusxCardBorderWidth, cardBorder, shape)
        liquidGlass -> this
            .musxGlasmioChipSurface(
                shape = shape,
                backgroundColor = if (isDark) Color(0xFF121212).copy(alpha = 0.48f) else Color(0xFFFAFAFA).copy(alpha = 0.66f),
                isDark = isDark,
                liquidGlass = true,
            )
            .border(MusxCardBorderWidth, cardBorder, shape)
        !reduceBlur && washHaze != null -> this
            .clip(shape)
            .optimizedHazeEffect(
                state = washHaze,
                style = HazeMaterials.regular(resolvedFallback),
            )
            .border(
                width = MusxCardBorderWidth,
                color = cardBorder,
                shape = shape,
            )
        else -> this
            .clip(shape)
            .background(resolvedFallback, shape)
            .border(MusxCardBorderWidth, cardBorder, shape)
    }
}

/**
 * Applies Glasmio liquid glass (blur + optical lens refraction + specular highlight) when
 * a backdrop is available, or calibrated BitChord-dark sheen fallback without flat white wash.
 */
fun Modifier.musxGlasmioChipSurface(
    shape: Shape,
    backgroundColor: Color,
    isDark: Boolean,
    liquidGlass: Boolean,
): Modifier = composed {
    if (!liquidGlass) {
        return@composed this.clip(shape).background(backgroundColor, shape)
    }
    val isTranslucentNeutral = isDark &&
        backgroundColor.red > 0.85f &&
        backgroundColor.green > 0.85f &&
        backgroundColor.blue > 0.85f &&
        backgroundColor.alpha < 0.5f
    val backdrop = LocalLiquidBackdrop.current
    if (backdrop != null) {
        val resolvedBg = when {
            backgroundColor == Color.Unspecified || backgroundColor == Color.Transparent || isTranslucentNeutral ->
                Color.Unspecified
            else -> backgroundColor
        }
        return@composed this.musxLiquidGlassSurface(
            backdrop = backdrop,
            shape = { shape },
            containerColor = resolvedBg,
            overlayColor = Color.Transparent,
            isDark = isDark,
            blurRadius = 8.dp,
            refractionHeight = 12.dp,
            refractionAmount = 16.dp,
            highlightAlpha = if (isDark) 0.80f else 0.95f,
            innerShadowAlpha = if (isDark) 0.70f else 0.90f,
            shadowElevation = if (isDark) 8.dp else 10.dp,
        )
    }
    val fallbackFill = if (isTranslucentNeutral) Color(0xFF121212).copy(alpha = 0.44f) else backgroundColor
    val specularBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (isDark) 0.24f else 0.72f),
            Color.White.copy(alpha = 0.04f),
            Color.White.copy(alpha = if (isDark) 0.12f else 0.42f),
        )
    )
    this
        .shadow(
            elevation = if (isDark) 8.dp else 10.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.16f),
        )
        .clip(shape)
        .background(fallbackFill, shape)
        .drawWithContent {
            drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                brush = specularBrush,
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }
}

/**
 * Glasmio Liquid Glass surface using `:glasmio-glass`'s native `navigationGlassBackground`:
 * combines adaptive backdrop luminance sampling, mip-pyramid blur, AGSL optical lens refraction,
 * `NavigationInnerShadowRenderer` key/fill specular edge highlights, and calibrated Glasmio drop shadows.
 */
fun Modifier.musxLiquidGlassSurface(
    backdrop: Backdrop,
    shape: () -> Shape,
    containerColor: Color = Color.Unspecified,
    overlayColor: Color = Color.Unspecified,
    isDark: Boolean,
    blurRadius: Dp = 8.dp,
    refractionHeight: Dp = 20.dp,
    refractionAmount: Dp = 24.dp,
    surfaceAlpha: Float = Float.NaN,
    highlightAlpha: Float = if (isDark) 0.85f else 1f,
    innerShadowAlpha: Float = if (isDark) 0.75f else 1f,
    shadowElevation: Dp = 10.dp,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
): Modifier = composed {
    val appearance = LocalGlassAppearance.current
    val glassColors = LocalGlassColors.current
    val baseContainer = when {
        containerColor != Color.Unspecified -> containerColor
        isDark -> Color(0xFF121212).copy(alpha = 0.40f)
        else -> Color(0xFFFAFAFA).copy(alpha = 0.44f)
    }
    val resolvedContainer = if (surfaceAlpha.isFinite()) {
        baseContainer.copy(alpha = surfaceAlpha.coerceIn(0f, 1f))
    } else {
        baseContainer
    }
    val resolvedOverlay = when {
        overlayColor != Color.Unspecified -> overlayColor
        else -> Color.Transparent
    }
    navigationGlassBackground(
        backdrop = backdrop,
        shape = shape,
        containerColor = resolvedContainer,
        overlayColor = resolvedOverlay,
        navigationMaterial = false,
        innerShadows = null,
        isDark = isDark,
        containerAlphaMultiplier = 1f,
        layerBlock = layerBlock,
        appearance = appearance,
        blurRadius = blurRadius,
        highlightAlphaMultiplier = highlightAlpha.coerceIn(0f, 1f),
        shadowAlpha = (shadowElevation.value / 12f).coerceIn(0f, 1f),
        dropShadow = null,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        innerShadowAlpha = innerShadowAlpha.coerceIn(0f, 1f),
    )
}

/**
 * Keeps Haze's visual style while allowing it to reduce its sampling resolution.
 * Haze 1.x otherwise processes every effect at full resolution, even when a
 * large blur makes those extra source pixels invisible.
 *
 * A third rather than [HazeInputScale.Auto]. A third is nine times fewer pixels
 * than full resolution, keeping the floating bars and mini player running at 120fps.
 */
@OptIn(ExperimentalHazeApi::class)
fun Modifier.optimizedHazeEffect(
    state: HazeState,
    style: HazeStyle = HazeStyle.Unspecified,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier = hazeEffect(state, style) {
    inputScale = HazeInputScale.Fixed(0.33f)
    block?.invoke(this)
}

/**
 * The frost of the iOS menu panel: what is behind blurred well past legibility,
 * under [fill] at the alpha the panel's slab takes — so a page or the player
 * shows through as colour, not as a page seen through tinted glass.
 */
fun menuFrost(fill: Color, alpha: Float = MENU_FROST_ALPHA): HazeStyle = HazeStyle(
    backgroundColor = fill,
    tints = listOf(HazeTint(fill.copy(alpha = alpha))),
    blurRadius = 26.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(fill),
)

fun Modifier.liveMenuFrost(state: HazeState, fill: Color): Modifier =
    optimizedHazeEffect(state = state, style = menuFrost(fill)) {
        inputScale = HazeInputScale.Fixed(LIVE_FROST_INPUT_SCALE)
    }

private const val LIVE_FROST_INPUT_SCALE = 0.10f

const val MENU_FROST_ALPHA = 0.72f

val MenuFrostDark = Color(0xFF141416)
