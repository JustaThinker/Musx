@file:OptIn(ExperimentalSharedTransitionApi::class)

/*
 * FloatingTabBar v1.0.1 by Elyes Mansour
 * https://github.com/elyesmansour/compose-floating-tab-bar
 * Licensed under the Apache License, Version 2.0
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Vendored from the v1.0.1 tag: the published AAR is compiled against
 * Compose 1.8 and crashes with NoSuchMethodError on
 * SharedTransitionScope.sharedElement under the Compose version this app uses.
 * Compiling the source here keeps it binary-compatible.
 *
 * Local modifications on top of v1.0.1:
 * - Package renamed.
 * - InlineBar/ExpandedBar use Row/Column instead of ConstraintLayout, and the
 *   tab pill + standalone tab cluster is centered (iOS 26 style) instead of
 *   being pinned to opposite screen edges.
 * - The inline/expanded AnimatedContent is center-aligned so the collapse
 *   animation morphs around the center instead of the start edge.
 */

package com.musx.player.ui.component.floatingtabbar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.musx.player.ui.component.MusxSheetEasing
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.neoruaa.glasmio.glass.render.drawBackdrop
import io.github.neoruaa.glasmio.glass.render.effects.lens
import io.github.neoruaa.glasmio.glass.render.effects.vibrancy
import io.github.neoruaa.glasmio.glass.render.highlight.Highlight
import com.musx.player.ui.component.GlasmioControlMotion
import com.musx.player.ui.component.LocalLiquidBackdrop
import com.musx.player.ui.component.LocalLiquidGlass
import com.musx.player.ui.component.awaitHorizontalControlGesture
import com.musx.player.ui.component.glasmioPressFeedback
import com.musx.player.ui.component.rememberGlasmioPressState
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset

import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.BoundsTransform
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DefaultTabBarContentModifier: @Composable () -> Modifier = { Modifier }

private val TabBarBoundsTransform = BoundsTransform { _, _ ->
  spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 340f,
    visibilityThreshold = Rect.VisibilityThreshold,
  )
}

/**
 * A floating tab bar that can transition between inline and expanded states.
 *
 * @param isInline controls the FloatingTabBar's inline state
 * @param selectedTabKey the key of the currently selected tab
 * @param modifier the modifier to be applied to the tab bar
 * @param colors the colors used by the tab bar components
 * @param shapes the shapes used by the tab bar components
 * @param sizes the sizes and spacing used by the tab bar components
 * @param elevations the elevation values used by the tab bar components
 * @param tabBarContentModifier modifier applied to the tab bar sections containing the grouped tabs
 *   and standalone tab. It is applied after the default styling (background, shadow, clip) but
 *   before any content padding.
 * @param inlineAccessory the accessory composable that appears in inline state (e.g., compact media
 *   player)
 * @param expandedAccessory the accessory composable that appears in expanded state (e.g., full
 *   media player)
 * @param contentKey optional key that when changed retriggers the content lambda
 * @param content the content defining the tabs
 */
@Composable
fun FloatingTabBar(
  isInline: Boolean,
  selectedTabKey: Any?,
  modifier: Modifier = Modifier,
  tabBarContentModifier: @Composable () -> Modifier = DefaultTabBarContentModifier,
  inlineAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    null,
  expandedAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    null,
  colors: FloatingTabBarColors = FloatingTabBarDefaults.colors(),
  shapes: FloatingTabBarShapes = FloatingTabBarDefaults.shapes(),
  sizes: FloatingTabBarSizes = FloatingTabBarDefaults.sizes(),
  elevations: FloatingTabBarElevations = FloatingTabBarDefaults.elevations(),
  contentKey: Any? = null,
  content: FloatingTabBarScope.() -> Unit
) {
  val scrollConnection =
    rememberFloatingTabBarScrollConnection(
      initialIsInline = isInline,
      inlineBehavior = FloatingTabBarInlineBehavior.Never
    )

  LaunchedEffect(isInline) {
    if (isInline) scrollConnection.inline() else scrollConnection.expand()
  }

  FloatingTabBar(
    selectedTabKey = selectedTabKey,
    scrollConnection = scrollConnection,
    modifier = modifier,
    tabBarContentModifier = tabBarContentModifier,
    inlineAccessory = inlineAccessory,
    expandedAccessory = expandedAccessory,
    colors = colors,
    shapes = shapes,
    sizes = sizes,
    elevations = elevations,
    contentKey = contentKey,
    content = content
  )
}

/**
 * A floating tab bar that transitions between inline and expanded states based on scroll behavior.
 *
 * @param selectedTabKey the key of the currently selected tab
 * @param scrollConnection the scroll connection that handles state transitions
 * @param modifier the modifier to be applied to the tab bar
 * @param colors the colors used by the tab bar components
 * @param shapes the shapes used by the tab bar components
 * @param sizes the sizes and spacing used by the tab bar components
 * @param elevations the elevation values used by the tab bar components
 * @param tabBarContentModifier factory for the modifier applied to each tab bar surface.
 * @param inlineAccessory the accessory composable that appears in inline state (e.g., compact media
 *   player)
 * @param expandedAccessory the accessory composable that appears in expanded state (e.g., full
 *   media player)
 * @param contentKey optional key that when changed retriggers the content lambda
 * @param content the content defining the tabs
 */
@Composable
fun FloatingTabBar(
  selectedTabKey: Any?,
  scrollConnection: FloatingTabBarScrollConnection,
  modifier: Modifier = Modifier,
  inlineLeadingTabKey: Any? = null,
  onInlineLeadingClick: (() -> Unit)? = null,
  tabBarContentModifier: @Composable () -> Modifier = DefaultTabBarContentModifier,
  inlineAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    null,
  expandedAccessory:
    (@Composable
    SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
    null,
  colors: FloatingTabBarColors = FloatingTabBarDefaults.colors(),
  shapes: FloatingTabBarShapes = FloatingTabBarDefaults.shapes(),
  sizes: FloatingTabBarSizes = FloatingTabBarDefaults.sizes(),
  elevations: FloatingTabBarElevations = FloatingTabBarDefaults.elevations(),
  contentKey: Any? = null,
  content: FloatingTabBarScope.() -> Unit
) {
  val scope = remember(contentKey) { FloatingTabBarScopeImpl().apply { content() } }

  val isAccessoryShared = inlineAccessory != null && expandedAccessory != null

  SharedTransitionLayout(modifier = modifier) {
    AnimatedContent(
      targetState = scrollConnection.isInline,
      transitionSpec = {
        fadeIn(tween(durationMillis = 200, easing = MusxSheetEasing)) togetherWith
          fadeOut(tween(durationMillis = 160, easing = MusxSheetEasing))
      },
      contentAlignment = Alignment.BottomCenter,
      label = "floatingTabBarState",
    ) { isInline ->
      if (isInline) {
        InlineBar(
          scope = scope,
          selectedTabKey = selectedTabKey,
          inlineLeadingTabKey = inlineLeadingTabKey,
          onInlineLeadingClick = onInlineLeadingClick,
          accessory = inlineAccessory,
          isAccessoryShared = isAccessoryShared,
          onInlineTabClick = { scrollConnection.expand() },
          colors = colors,
          shapes = shapes,
          sizes = sizes,
          elevations = elevations,
          tabBarContentModifier = tabBarContentModifier,
          animatedVisibilityScope = this@AnimatedContent
        )
      } else {
        ExpandedBar(
          scope = scope,
          selectedTabKey = selectedTabKey,
          accessory = expandedAccessory,
          isAccessoryShared = isAccessoryShared,
          colors = colors,
          shapes = shapes,
          sizes = sizes,
          elevations = elevations,
          tabBarContentModifier = tabBarContentModifier,
          animatedVisibilityScope = this@AnimatedContent
        )
      }
    }
  }
}

/**
 * A [NestedScrollConnection] that handles scroll events to transition between inline and expanded
 * states.
 *
 * @param initialIsInline Initial state of the tab bar (inline or expanded).
 * @param scrollThresholdPx The minimum scroll distance in pixels required to trigger a state
 *   change.
 * @param inlineBehavior Defines when the tab bar should transition to inline state.
 */
class FloatingTabBarScrollConnection(
  initialIsInline: Boolean = false,
  private val scrollThresholdPx: Float,
  private val inlineBehavior: FloatingTabBarInlineBehavior =
    FloatingTabBarInlineBehavior.OnScrollDown
) : NestedScrollConnection {
  var isInline by mutableStateOf(initialIsInline)
    private set

  private var accumulatedScroll = 0f

  fun expand() {
    isInline = false
    accumulatedScroll = 0f
  }

  fun inline() {
    isInline = true
    accumulatedScroll = 0f
  }

  override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
    // If behavior is Never, don't change state
    if (inlineBehavior == FloatingTabBarInlineBehavior.Never) {
      return Offset.Zero
    }

    val scrollDelta = available.y

    // Reset accumulated scroll if changing direction
    if ((accumulatedScroll > 0 && scrollDelta < 0) || (accumulatedScroll < 0 && scrollDelta > 0)) {
      accumulatedScroll = 0f
    }

    // Accumulate scroll
    accumulatedScroll += scrollDelta

    when (inlineBehavior) {
      FloatingTabBarInlineBehavior.OnScrollDown -> {
        // Check if we've scrolled enough to trigger state change
        if (accumulatedScroll <= -scrollThresholdPx && !isInline) {
          // Scrolling down enough - transition to inline mode
          isInline = true
          accumulatedScroll = 0f // Reset after state change
        } else if (accumulatedScroll >= scrollThresholdPx * 0.75f && isInline) {
          // Expanding back on upward scroll responds promptly without leaving user stuck.
          isInline = false
          accumulatedScroll = 0f // Reset after state change
        }
      }
      FloatingTabBarInlineBehavior.OnScrollUp -> {
        // Check if we've scrolled enough to trigger state change
        if (accumulatedScroll >= scrollThresholdPx * 0.75f && !isInline) {
          // Scrolling up enough - transition to inline mode
          isInline = true
          accumulatedScroll = 0f // Reset after state change
        } else if (accumulatedScroll <= -scrollThresholdPx && isInline) {
          // Scrolling down enough - transition to expanded mode
          isInline = false
          accumulatedScroll = 0f // Reset after state change
        }
      }
      FloatingTabBarInlineBehavior.Never -> {
        // Already handled above, but included for completeness
      }
    }

    return Offset.Zero // Don't consume the scroll, let it pass through
  }
}

/**
 * Creates and remembers a [FloatingTabBarScrollConnection] instance.
 *
 * @param initialIsInline Initial state of the tab bar (inline or expanded). Default is false.
 * @param scrollThreshold The minimum scroll distance required to trigger a state change. Default is
 *   52.dp.
 * @param inlineBehavior Defines when the tab bar should transition to inline state. Default is
 *   [FloatingTabBarInlineBehavior.OnScrollDown].
 * @return A remembered [FloatingTabBarScrollConnection] instance.
 */
@Composable
fun rememberFloatingTabBarScrollConnection(
  initialIsInline: Boolean = false,
  scrollThreshold: Dp = 52.dp,
  inlineBehavior: FloatingTabBarInlineBehavior = FloatingTabBarInlineBehavior.OnScrollDown
): FloatingTabBarScrollConnection =
  with(LocalDensity.current) {
    val scrollThresholdPx = scrollThreshold.toPx()
    remember(scrollThresholdPx, inlineBehavior, initialIsInline) {
      FloatingTabBarScrollConnection(initialIsInline, scrollThresholdPx, inlineBehavior)
    }
  }

/** Defines when the floating tab bar should transition to inline state. */
enum class FloatingTabBarInlineBehavior {
  /** Never transition to inline - it stays in expanded state */
  Never,

  /** Transition to inline when scrolling down */
  OnScrollDown,

  /** Transition to inline when scrolling up */
  OnScrollUp
}

interface FloatingTabBarScope {
  /**
   * Adds a regular tab to the floating tab bar.
   *
   * @param key Unique identifier for the tab
   * @param title Composable content for the tab title
   * @param icon Composable content for the tab icon
   * @param onClick Callback invoked when the tab is clicked
   * @param indication Optional indication provider for touch feedback, defaults to
   *   LocalIndication.current
   */
  fun tab(
    key: Any,
    title: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    indication: (@Composable () -> Indication)? = { LocalIndication.current }
  )

  /**
   * Adds a standalone tab to the floating tab bar.
   *
   * Note: Calling this method more than once will override the previous standalone tab value.
   *
   * @param key Unique identifier for the standalone tab
   * @param icon Composable content for the tab icon
   * @param onClick Callback invoked when the tab is clicked
   * @param indication Optional indication provider for touch feedback, defaults to
   *   LocalIndication.current
   */
  fun standaloneTab(
    key: Any,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    indication: (@Composable () -> Indication)? = { LocalIndication.current }
  )
}

@Composable
private fun SharedTransitionScope.InlineBar(
  scope: FloatingTabBarScopeImpl,
  selectedTabKey: Any?,
  inlineLeadingTabKey: Any? = null,
  onInlineLeadingClick: (() -> Unit)? = null,
  accessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)?,
  isAccessoryShared: Boolean,
  onInlineTabClick: () -> Unit,
  colors: FloatingTabBarColors,
  shapes: FloatingTabBarShapes,
  sizes: FloatingTabBarSizes,
  elevations: FloatingTabBarElevations,
  tabBarContentModifier: @Composable () -> Modifier,
  animatedVisibilityScope: AnimatedVisibilityScope
) {
  val inlineTab = scope.getInlineTab(inlineLeadingTabKey ?: selectedTabKey)
  val standaloneTab = scope.standaloneTab
  val hasInlineTab = inlineTab != null

  // With an accessory the row spans the full width ([tab][accessory][standalone],
  // iOS 26 Apple Music style); without one, the cluster is packed and centered.
  Row(
    horizontalArrangement = Arrangement.spacedBy(sizes.componentSpacing),
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .then(if (accessory == null) Modifier.wrapContentWidth() else Modifier)
        .then(if (accessory != null) Modifier.height(46.dp) else Modifier.height(IntrinsicSize.Max))
  ) {
    if (hasInlineTab) {
      InlineTab(
        inlineTab = inlineTab,
        onInlineTabClick = {
          if (onInlineLeadingClick != null) {
            onInlineLeadingClick()
          } else {
            onInlineTabClick()
            inlineTab.onClick()
          }
        },
        shapes = shapes,
        sizes = sizes,
        colors = colors,
        elevations = elevations,
        animatedVisibilityScope = animatedVisibilityScope,
        tabBarContentModifier = tabBarContentModifier,
        modifier = Modifier.fillMaxHeight().aspectRatio(1f)
      )
    }

    if (accessory != null) {
      InlineAccessory(
        accessory = accessory,
        isAccessoryShared = isAccessoryShared,
        shapes = shapes,
        colors = colors,
        elevations = elevations,
        animatedVisibilityScope = animatedVisibilityScope,
        modifier = Modifier.weight(1f).fillMaxHeight()
      )
    }

    if (standaloneTab != null) {
      InlineStandaloneTab(
        standaloneTab = standaloneTab,
        shapes = shapes,
        colors = colors,
        elevations = elevations,
        animatedVisibilityScope = animatedVisibilityScope,
        tabBarContentModifier = tabBarContentModifier,
        modifier = Modifier.fillMaxHeight().aspectRatio(1f)
      )
    }
  }
}

@Composable
private fun SharedTransitionScope.InlineTab(
  inlineTab: FloatingTabBarTab,
  onInlineTabClick: () -> Unit,
  shapes: FloatingTabBarShapes,
  sizes: FloatingTabBarSizes,
  colors: FloatingTabBarColors,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier,
  tabBarContentModifier: @Composable () -> Modifier
) {
  val pressState = rememberGlasmioPressState { 48f }
  val liquidGlass = LocalLiquidGlass.current
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .sharedElement(
          sharedContentState = rememberSharedContentState("tabGroup"),
          animatedVisibilityScope = animatedVisibilityScope,
          boundsTransform = TabBarBoundsTransform,
          zIndexInOverlay = 1f
        )
        .glasmioPressFeedback(
          state = pressState,
          liftDp = 4f,
          glowMaxAlpha = 0.22f,
          shape = shapes.tabBarShape,
        )
        .then(
          if (!liquidGlass) {
            Modifier
              .shadow(shape = shapes.tabBarShape, elevation = elevations.inlineElevation)
              .background(color = colors.backgroundColor, shape = shapes.tabBarShape)
              .clip(shapes.tabBarShape)
          } else Modifier
        )
        .then(tabBarContentModifier())
        .clickable(
          onClick = {
            onInlineTabClick()
          },
          indication = inlineTab.indication?.invoke(),
          interactionSource = remember { MutableInteractionSource() }
        )
        .padding(sizes.tabInlineContentPadding)
  ) {
    Tab(
      icon = {
        Box(
          Modifier.sharedElement(
            sharedContentState = rememberSharedContentState("tab#${inlineTab.key}-icon"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = TabBarBoundsTransform,
            zIndexInOverlay = 1f
          )
        ) {
          inlineTab.icon()
        }
      },
      title = { inlineTab.title() },
      isInline = true
    )
  }
}

@Composable
private fun SharedTransitionScope.InlineStandaloneTab(
  standaloneTab: FloatingTabBarTab,
  shapes: FloatingTabBarShapes,
  colors: FloatingTabBarColors,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier,
  tabBarContentModifier: @Composable () -> Modifier
) {
  val pressState = rememberGlasmioPressState { 48f }
  val liquidGlass = LocalLiquidGlass.current
  Tab(
    icon = standaloneTab.icon,
    title = standaloneTab.title,
    isInline = true,
    isStandalone = true,
    modifier =
      modifier
        .sharedElement(
          sharedContentState = rememberSharedContentState("standaloneTab"),
          animatedVisibilityScope = animatedVisibilityScope,
          boundsTransform = TabBarBoundsTransform,
          zIndexInOverlay = 1f
        )
        .glasmioPressFeedback(
          state = pressState,
          liftDp = 4f,
          glowMaxAlpha = 0.22f,
          shape = shapes.standaloneTabShape,
        )
        .then(
          if (!liquidGlass) {
            Modifier
              .shadow(shape = shapes.standaloneTabShape, elevation = elevations.inlineElevation)
              .background(color = colors.backgroundColor, shape = shapes.standaloneTabShape)
              .clip(shapes.standaloneTabShape)
          } else Modifier
        )
        .then(tabBarContentModifier())
        .clickable(
          onClick = standaloneTab.onClick,
          indication = standaloneTab.indication?.invoke(),
          interactionSource = remember { MutableInteractionSource() }
        )
  )
}

@Composable
private fun SharedTransitionScope.InlineAccessory(
  accessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)?,
  isAccessoryShared: Boolean,
  colors: FloatingTabBarColors,
  shapes: FloatingTabBarShapes,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier
) {
  accessory?.let { accessory ->
    Box(
      modifier =
        modifier.then(
          if (isAccessoryShared) {
            Modifier.sharedElement(
              sharedContentState = rememberSharedContentState("accessory"),
              animatedVisibilityScope = animatedVisibilityScope,
              boundsTransform = TabBarBoundsTransform,
            )
          } else {
            Modifier.animateEnterExitAccessory(
              sharedTransitionScope = this,
              animatedVisibilityScope = animatedVisibilityScope
            )
          }
        )
    ) {
      val liquidGlass = LocalLiquidGlass.current
      accessory(
        Modifier.fillMaxSize()
          .then(
            if (!liquidGlass) {
              Modifier
                .shadow(shape = shapes.accessoryShape, elevation = elevations.inlineElevation)
                .background(color = colors.accessoryBackgroundColor, shapes.accessoryShape)
                .clip(shapes.accessoryShape)
            } else Modifier
          ),
        animatedVisibilityScope
      )
    }
  }
}

@Composable
private fun SharedTransitionScope.ExpandedBar(
  scope: FloatingTabBarScopeImpl,
  selectedTabKey: Any?,
  accessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)?,
  isAccessoryShared: Boolean,
  colors: FloatingTabBarColors,
  shapes: FloatingTabBarShapes,
  sizes: FloatingTabBarSizes,
  elevations: FloatingTabBarElevations,
  tabBarContentModifier: @Composable () -> Modifier,
  animatedVisibilityScope: AnimatedVisibilityScope
) {
  val standaloneTab = scope.standaloneTab
  val hasTabGroup = scope.tabs.isNotEmpty()

  // The accessory spans the full width above the tab row; the tab pill and the
  // standalone tab are packed together and centered (iOS 26 style).
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    if (accessory != null) {
      ExpandedAccessory(
        accessory = accessory,
        isAccessoryShared = isAccessoryShared,
        shapes = shapes,
        colors = colors,
        elevations = elevations,
        animatedVisibilityScope = animatedVisibilityScope,
        modifier = Modifier.fillMaxWidth().height(52.dp)
      )
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(sizes.componentSpacing),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Max)
    ) {
      if (hasTabGroup) {
        ExpandedTabs(
          scope = scope,
          selectedTabKey = selectedTabKey,
          shapes = shapes,
          sizes = sizes,
          colors = colors,
          elevations = elevations,
          animatedVisibilityScope = animatedVisibilityScope,
          tabBarContentModifier = tabBarContentModifier,
          modifier = Modifier.weight(1f)
        )
      }

      if (standaloneTab != null) {
        ExpandedStandaloneTab(
          standaloneTab = standaloneTab,
          shapes = shapes,
          colors = colors,
          elevations = elevations,
          animatedVisibilityScope = animatedVisibilityScope,
          tabBarContentModifier = tabBarContentModifier,
          modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(1f)
        )
      }
    }
  }
}

@Composable
private fun SharedTransitionScope.ExpandedAccessory(
  accessory: @Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit,
  isAccessoryShared: Boolean,
  colors: FloatingTabBarColors,
  shapes: FloatingTabBarShapes,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier
) {
  Box(
    modifier =
      modifier.then(
        if (isAccessoryShared) {
          Modifier.sharedElement(
            sharedContentState = rememberSharedContentState("accessory"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = TabBarBoundsTransform,
          )
        } else {
          Modifier.animateEnterExitAccessory(
            sharedTransitionScope = this,
            animatedVisibilityScope = animatedVisibilityScope
          )
        }
      )
  ) {
    val liquidGlass = LocalLiquidGlass.current
    accessory(
      Modifier.fillMaxSize()
        .then(
          if (!liquidGlass) {
            Modifier
              .shadow(shape = shapes.accessoryShape, elevation = elevations.expandedElevation)
              .background(color = colors.accessoryBackgroundColor, shapes.accessoryShape)
              .clip(shapes.accessoryShape)
          } else Modifier
        ),
      animatedVisibilityScope
    )
  }
}

@Composable
private fun SharedTransitionScope.ExpandedTabs(
  scope: FloatingTabBarScopeImpl,
  selectedTabKey: Any?,
  shapes: FloatingTabBarShapes,
  sizes: FloatingTabBarSizes,
  colors: FloatingTabBarColors,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier,
  tabBarContentModifier: @Composable () -> Modifier
) {
  val inlineTab = scope.getInlineTab(selectedTabKey)
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
  val coroutineScope = rememberCoroutineScope()
  val tabCount = scope.tabs.size.coerceAtLeast(1)

  val selectedIndex = scope.tabs.indexOfFirst { it.key == selectedTabKey }
  val hasSelectedTab = selectedIndex >= 0
  val safeIndex = if (hasSelectedTab) selectedIndex else 0

  var rowSize by remember { mutableStateOf(IntSize.Zero) }
  val tabWidthPx = if (rowSize.width > 0) rowSize.width.toFloat() / tabCount else 0f
  val animatedStep = remember { Animatable(safeIndex.toFloat(), 0.001f) }
  val liftAnim = remember { Animatable(0f, 0.001f) }
  var hasAnimatedOnce by remember { mutableStateOf(false) }
  var isDragging by remember { mutableStateOf(false) }
  var liftStarted by remember { mutableStateOf<TimeMark?>(null) }
  var releaseJob by remember { mutableStateOf<Job?>(null) }

  val currentTabs by rememberUpdatedState(scope.tabs.toList())
  val currentSafeIndex by rememberUpdatedState(safeIndex)

  fun pressIndicator() {
    releaseJob?.cancel()
    releaseJob = null
    if (liftStarted == null) liftStarted = TimeSource.Monotonic.markNow()
    coroutineScope.launch { liftAnim.animateTo(1f, GlasmioControlMotion.TabLensLiftSpring) }
  }

  fun releaseIndicator() {
    val started = liftStarted
    liftStarted = null
    releaseJob?.cancel()
    releaseJob = coroutineScope.launch {
      while (started != null && started.elapsedNow() < GlasmioControlMotion.MinimumLiftMillis.milliseconds) {
        withFrameNanos { }
      }
      liftAnim.animateTo(0f, GlasmioControlMotion.TabLensLiftSpring)
    }
  }

  LaunchedEffect(safeIndex, hasSelectedTab, isDragging) {
    if (!hasSelectedTab || isDragging) return@LaunchedEffect
    if (!hasAnimatedOnce) {
      animatedStep.snapTo(safeIndex.toFloat())
      hasAnimatedOnce = true
    } else {
      animatedStep.animateTo(safeIndex.toFloat(), GlasmioControlMotion.TabRestingCenterSpring)
    }
  }

  // Glasmio NavigationTabMotion liquid stretch & lift deformation:
  val lag = abs(safeIndex - animatedStep.value).coerceIn(0f, 1f)
  val currentOffsetPx = if (isLtr) {
    animatedStep.value * tabWidthPx
  } else {
    (rowSize.width.toFloat() - tabWidthPx) - animatedStep.value * tabWidthPx
  }

  val pillShape = remember { RoundedCornerShape(percent = 50) }
  val liquidGlass = LocalLiquidGlass.current
  val isDarkGlass = io.github.neoruaa.glasmio.core.LocalGlassColors.current.isDark
  val screenBackdrop = if (liquidGlass) LocalLiquidBackdrop.current else null
  val lift = liftAnim.value.coerceIn(0f, 1.15f)
  val useActiveLens = liquidGlass && screenBackdrop != null && (lift > 0.02f || lag > 0.02f)

  Box(
    contentAlignment = Alignment.CenterStart,
    modifier =
      modifier
        .sharedElement(
          sharedContentState = rememberSharedContentState("tabGroup"),
          animatedVisibilityScope = animatedVisibilityScope,
          boundsTransform = TabBarBoundsTransform,
          zIndexInOverlay = 1f
        )
        .then(
          if (!liquidGlass) {
            Modifier
              .shadow(shape = shapes.tabBarShape, elevation = elevations.expandedElevation)
              .background(color = colors.backgroundColor, shape = shapes.tabBarShape)
              .clip(shapes.tabBarShape)
          } else Modifier
        )
        .then(tabBarContentModifier())
        .padding(sizes.tabBarContentPadding)
        .fillMaxWidth()
  ) {
    if (hasSelectedTab && tabWidthPx > 1f) {
      val resolvedIndicatorColor = if (colors.indicatorColor.isSpecified) {
        colors.indicatorColor
      } else {
        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)
      }
      Box(
        Modifier
          .offset(x = with(density) { currentOffsetPx.toDp() })
          .width(with(density) { tabWidthPx.toDp() })
          .fillMaxHeight()
          .then(
            if (useActiveLens && screenBackdrop != null) {
              val activeTintAlpha = if (isDarkGlass) {
                (resolvedIndicatorColor.alpha + 0.04f).coerceAtMost(0.20f)
              } else {
                (resolvedIndicatorColor.alpha + 0.08f).coerceAtMost(0.62f)
              }
              Modifier.drawBackdrop(
                backdrop = screenBackdrop,
                shape = { pillShape },
                effects = {
                  vibrancy()
                  lens(
                    refractionHeight = 14.dp.toPx(),
                    refractionAmount = 22.dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = true,
                  )
                },
                highlight = { Highlight.Default.copy(alpha = if (isDarkGlass) 0.72f else 0.90f) },
                layerBlock = {
                  scaleX = (1f + 0.05f * lift) * (1f + lag * 0.16f)
                  scaleY = (1f + 0.08f * lift) * (1f - lag * 0.08f)
                },
                onDrawSurface = {
                  drawRect(resolvedIndicatorColor.copy(alpha = activeTintAlpha))
                },
              )
            } else {
              Modifier
                .graphicsLayer {
                  scaleX = (1f + 0.05f * lift) * (1f + lag * 0.16f)
                  scaleY = (1f + 0.08f * lift) * (1f - lag * 0.08f)
                }
                .clip(pillShape)
                .background(resolvedIndicatorColor)
            }
          )
      )
    }

    Row(
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .onSizeChanged { rowSize = it }
        .pointerInput(tabCount, isLtr) {
          fun logicalX(rawX: Float): Float =
            if (isLtr) rawX else size.width.toFloat() - rawX

          fun indexAt(lx: Float): Int {
            val count = currentTabs.size.coerceAtLeast(1)
            val width = (size.width.toFloat() / count).coerceAtLeast(1f)
            return (lx / width).toInt().coerceIn(0, count - 1)
          }

          awaitEachGesture {
            val down = awaitFirstDown()
            val tabs = currentTabs
            if (tabs.isEmpty()) return@awaitEachGesture
            val count = tabs.size
            val cellWidth = (size.width.toFloat() / count).coerceAtLeast(1f)
            val downLx = logicalX(down.position.x)
            val downIdx = indexAt(downLx)
            val tracksDrag = downIdx == currentSafeIndex
            var touchAnchor = 0f
            if (tracksDrag) {
              touchAnchor = (downLx - (animatedStep.value + 0.5f) * cellWidth)
                .coerceIn(-cellWidth / 2f, cellWidth / 2f)
              pressIndicator()
            }

            try {
              awaitHorizontalControlGesture(
                down = down,
                allowPointerHandoff = false,
                onTap = { up ->
                  val targetIdx = indexAt(logicalX(up.position.x))
                  if (!tracksDrag) pressIndicator()
                  val targetTab = currentTabs.getOrNull(targetIdx) ?: return@awaitHorizontalControlGesture
                  if (targetIdx != currentSafeIndex) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                  targetTab.onClick()
                },
                onDrag = if (tracksDrag) {
                  { _, position, _ ->
                    isDragging = true
                    val step = ((logicalX(position.x) - touchAnchor) / cellWidth - 0.5f)
                      .coerceIn(0f, (count - 1).toFloat())
                    coroutineScope.launch {
                      animatedStep.animateTo(step, GlasmioControlMotion.TabTrackingCenterSpring)
                    }
                  }
                } else {
                  null
                },
                onDragEnd = { _, position ->
                  isDragging = false
                  val targetIdx = indexAt(logicalX(position.x))
                  coroutineScope.launch {
                    animatedStep.animateTo(targetIdx.toFloat(), GlasmioControlMotion.TabRestingCenterSpring)
                  }
                  val targetTab = currentTabs.getOrNull(targetIdx)
                  if (targetTab != null && targetIdx != currentSafeIndex) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    targetTab.onClick()
                  }
                },
              )
            } finally {
              isDragging = false
              if (tracksDrag) {
                coroutineScope.launch {
                  animatedStep.animateTo(currentSafeIndex.toFloat(), GlasmioControlMotion.TabRestingCenterSpring)
                }
                releaseIndicator()
              } else if (liftStarted != null) {
                releaseIndicator()
              }
            }
          }
        }
    ) {
      scope.tabs.forEach { tab ->
        val isSelected = (tab.key == selectedTabKey)
        val iconScale = remember { Animatable(if (isSelected) 1.08f else 1f) }
        LaunchedEffect(isSelected) {
          iconScale.animateTo(if (isSelected) 1.08f else 1f, GlasmioControlMotion.TabRestingCenterSpring)
        }
        Tab(
          isSelected = isSelected,
          icon = {
            Box(
              modifier =
                (if (tab.key == inlineTab?.key) {
                  Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState("tab#${tab.key}-icon"),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = TabBarBoundsTransform,
                    zIndexInOverlay = 1f
                  )
                } else {
                  Modifier.animateEnterExitTab(
                    sharedTransitionScope = this@ExpandedTabs,
                    animatedVisibilityScope = animatedVisibilityScope
                  )
                }).graphicsLayer {
                  scaleX = iconScale.value
                  scaleY = iconScale.value
                }
            ) {
              tab.icon()
            }
          },
          title = {
            Box(
              Modifier.animateEnterExitTab(
                sharedTransitionScope = this@ExpandedTabs,
                animatedVisibilityScope = animatedVisibilityScope
              )
            ) {
              tab.title()
            }
          },
          isInline = false,
          modifier =
            Modifier
              .weight(1f)
              .skipToLookaheadSize()
              .clip(pillShape)
              .semantics {
                role = Role.Tab
                selected = isSelected
                onClick {
                  tab.onClick()
                  true
                }
              }
              .padding(sizes.tabExpandedContentPadding)
        )
      }
    }
  }
}

@Composable
private fun SharedTransitionScope.ExpandedStandaloneTab(
  standaloneTab: FloatingTabBarTab,
  shapes: FloatingTabBarShapes,
  colors: FloatingTabBarColors,
  elevations: FloatingTabBarElevations,
  animatedVisibilityScope: AnimatedVisibilityScope,
  modifier: Modifier,
  tabBarContentModifier: @Composable () -> Modifier
) {
  val pressState = rememberGlasmioPressState { 54f }
  val liquidGlass = LocalLiquidGlass.current
  Tab(
    icon = standaloneTab.icon,
    title = standaloneTab.title,
    isInline = false,
    isStandalone = true,
    modifier =
      modifier
        .sharedElement(
          sharedContentState = rememberSharedContentState("standaloneTab"),
          animatedVisibilityScope = animatedVisibilityScope,
          boundsTransform = TabBarBoundsTransform,
          zIndexInOverlay = 1f
        )
        .glasmioPressFeedback(
          state = pressState,
          liftDp = 4f,
          glowMaxAlpha = 0.22f,
          shape = shapes.standaloneTabShape,
        )
        .then(
          if (!liquidGlass) {
            Modifier
              .shadow(shape = shapes.standaloneTabShape, elevation = elevations.expandedElevation)
              .background(color = colors.backgroundColor, shape = shapes.standaloneTabShape)
              .clip(shapes.standaloneTabShape)
          } else Modifier
        )
        .then(tabBarContentModifier())
        .clickable(
          onClick = standaloneTab.onClick,
          indication = standaloneTab.indication?.invoke(),
          interactionSource = remember { MutableInteractionSource() }
        )
  )
}

@Composable
private fun Tab(
  icon: @Composable () -> Unit,
  title: @Composable () -> Unit,
  isInline: Boolean,
  modifier: Modifier = Modifier,
  isStandalone: Boolean = false,
  isSelected: Boolean = false
) {
  if (isInline || isStandalone) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = modifier
    ) {
      icon()
    }
  } else {
    Column(
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = modifier
    ) {
      icon()
      Spacer(Modifier.height(1.dp))
      title()
    }
  }
}

/**
 * A custom modifier that provides smooth enter/exit animations without clipping shadows or other
 * content. This is an alternative to animateEnterExit that uses
 * renderInSharedTransitionScopeOverlay to prevent clipping.
 */
@Composable
private fun Modifier.animateEnterExitAccessory(
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope
): Modifier =
  with(sharedTransitionScope) {
    with(animatedVisibilityScope) {
      val animatedAlpha by
        transition.animateFloat { targetState ->
          when (targetState) {
            EnterExitState.Visible -> 1f
            else -> 0f
          }
        }

      this@animateEnterExitAccessory.renderInSharedTransitionScopeOverlay()
        .graphicsLayer(
          compositingStrategy = CompositingStrategy.ModulateAlpha,
          alpha = animatedAlpha
        )
    }
  }

/** A custom modifier that provides smooth enter/exit animations with fade and blur effects. */
@Composable
private fun Modifier.animateEnterExitTab(
  sharedTransitionScope: SharedTransitionScope,
  animatedVisibilityScope: AnimatedVisibilityScope
): Modifier =
  with(sharedTransitionScope) {
    with(animatedVisibilityScope) {
      val enterStartFraction = 0.5f
      val enterEndFraction = 0.8f
      val durationMs = 150

      val animatedAlpha by
        transition.animateFloat(
          transitionSpec = {
            keyframes {
              durationMillis = durationMs
              if (targetState == EnterExitState.Visible) {
                0f atFraction enterStartFraction using FastOutSlowInEasing
                1f atFraction enterEndFraction
              }
            }
          }
        ) { targetState ->
          when (targetState) {
            EnterExitState.Visible -> 1f
            else -> 0f
          }
        }

      val blurRadius = with(LocalDensity.current) { 10.dp.toPx() }
      val animatedBlur by
        transition.animateFloat(
          transitionSpec = {
            keyframes {
              durationMillis = durationMs
              if (targetState == EnterExitState.Visible) {
                blurRadius atFraction enterStartFraction using FastOutSlowInEasing
                0f atFraction enterEndFraction
              }
            }
          }
        ) { targetState ->
          when (targetState) {
            EnterExitState.Visible -> 0f
            else -> blurRadius
          }
        }

      graphicsLayer {
        alpha = animatedAlpha
        renderEffect =
          if (animatedBlur > 0.5f) BlurEffect(radiusX = animatedBlur, radiusY = animatedBlur) else null
      }
    }
  }

private class FloatingTabBarScopeImpl : FloatingTabBarScope {
  val tabs = mutableStateListOf<FloatingTabBarTab>()
  var standaloneTab: FloatingTabBarTab? by mutableStateOf(null)
    private set

  private var inlineTab: FloatingTabBarTab? = null

  fun getInlineTab(selectedTabKey: Any?): FloatingTabBarTab? {
    return if (selectedTabKey != standaloneTab?.key) {
      val selectedTab = tabs.find { it.key == selectedTabKey }
      if (selectedTab != null) {
        inlineTab = selectedTab
        selectedTab
      } else {
        inlineTab ?: tabs.firstOrNull()
      }
    } else {
      inlineTab ?: tabs.firstOrNull()
    }
  }

  override fun tab(
    key: Any,
    title: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    indication: (@Composable () -> Indication)?
  ) {
    tabs.add(
      FloatingTabBarTab(
        key = key,
        title = title,
        icon = icon,
        onClick = onClick,
        indication = indication
      )
    )
  }

  override fun standaloneTab(
    key: Any,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    indication: (@Composable () -> Indication)?
  ) {
    standaloneTab =
      FloatingTabBarTab(
        key = key,
        title = {},
        icon = icon,
        onClick = onClick,
        indication = indication
      )
  }
}

private data class FloatingTabBarTab(
  val key: Any,
  val title: @Composable () -> Unit,
  val icon: @Composable () -> Unit,
  val onClick: () -> Unit,
  val indication: (@Composable () -> Indication)?
)

/** Represents the colors used in [FloatingTabBar]. */
@Immutable
data class FloatingTabBarColors(
  val backgroundColor: Color,
  val accessoryBackgroundColor: Color,
  val indicatorColor: Color = Color.Unspecified,
)

/** Represents the shapes used in [FloatingTabBar]. */
@Immutable
data class FloatingTabBarShapes(
  val tabBarShape: Shape,
  val tabShape: Shape,
  val standaloneTabShape: Shape,
  val accessoryShape: Shape,
)

/** Represents the elevations used in [FloatingTabBar]. */
@Immutable
data class FloatingTabBarElevations(
  val inlineElevation: Dp,
  val expandedElevation: Dp,
)

/** Represents the sizes and spacing used in [FloatingTabBar]. */
@Immutable
data class FloatingTabBarSizes(
  val tabBarContentPadding: PaddingValues,
  val tabInlineContentPadding: PaddingValues,
  val tabExpandedContentPadding: PaddingValues,
  val componentSpacing: Dp,
  val tabSpacing: Dp,
)

/** Contains the default values used by [FloatingTabBar]. */
object FloatingTabBarDefaults {
  /**
   * Creates a [FloatingTabBarColors] that represents the default colors used in a [FloatingTabBar].
   *
   * @param backgroundColor the color used for the tab bar background
   * @param accessoryBackgroundColor the color used for the accessory background
   * @param indicatorColor the color used for the tab selection indicator pill
   */
  @Composable
  fun colors(
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    accessoryBackgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    indicatorColor: Color = Color.Unspecified,
  ): FloatingTabBarColors =
    FloatingTabBarColors(
      backgroundColor = backgroundColor,
      accessoryBackgroundColor = accessoryBackgroundColor,
      indicatorColor = indicatorColor,
    )

  /**
   * Creates a [FloatingTabBarShapes] that represents the default shapes used in a [FloatingTabBar].
   *
   * @param tabBarShape the shape used to clip the tab bar
   * @param tabShape the shape used to clip individual tabs. Can be useful for example to control
   *   the click ripple effect shape
   * @param standaloneTabShape the shape used to clip the standalone tab
   * @param accessoryShape the shape used to clip the accessory container
   */
  @Composable
  fun shapes(
    tabBarShape: Shape = RoundedCornerShape(100),
    tabShape: Shape = RoundedCornerShape(100),
    standaloneTabShape: Shape = CircleShape,
    accessoryShape: Shape = RoundedCornerShape(100),
  ): FloatingTabBarShapes =
    FloatingTabBarShapes(
      tabBarShape = tabBarShape,
      tabShape = tabShape,
      standaloneTabShape = standaloneTabShape,
      accessoryShape = accessoryShape,
    )

  /**
   * Creates a [FloatingTabBarSizes] that represents the default sizes used in a [FloatingTabBar].
   *
   * @param tabBarContentPadding the padding applied to the tab bar content. This also applies to
   *   the standalone tab content.
   * @param tabInlineContentPadding the padding applied to tabs in inline state
   * @param tabExpandedContentPadding the padding applied to tabs in expanded state
   * @param componentSpacing the spacing between components
   * @param tabSpacing the spacing between tabs in expanded state
   */
  @Composable
  fun sizes(
    tabBarContentPadding: PaddingValues = PaddingValues(6.dp),
    tabInlineContentPadding: PaddingValues = PaddingValues(10.dp),
    tabExpandedContentPadding: PaddingValues = PaddingValues(vertical = 9.dp, horizontal = 8.dp),
    componentSpacing: Dp = 8.dp,
    tabSpacing: Dp = 0.dp,
  ): FloatingTabBarSizes =
    FloatingTabBarSizes(
      tabBarContentPadding = tabBarContentPadding,
      tabInlineContentPadding = tabInlineContentPadding,
      tabExpandedContentPadding = tabExpandedContentPadding,
      componentSpacing = componentSpacing,
      tabSpacing = tabSpacing,
    )

  /**
   * Creates a [FloatingTabBarElevations] that represents the default elevations used in a
   * [FloatingTabBar].
   *
   * @param inlineElevation the elevation used for tabs in inline state
   * @param expandedElevation the elevation used for tabs in expanded state
   */
  @Composable
  fun elevations(
    inlineElevation: Dp = 6.dp,
    expandedElevation: Dp = 12.dp,
  ): FloatingTabBarElevations =
    FloatingTabBarElevations(
      inlineElevation = inlineElevation,
      expandedElevation = expandedElevation,
    )
}
