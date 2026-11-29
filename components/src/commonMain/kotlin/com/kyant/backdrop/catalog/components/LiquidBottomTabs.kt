package com.kyant.backdrop.catalog.components

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.DampedDragAnimation
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop?,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = GlassColors.accent(),
    height: Dp = 64f.dp,
    pillHeight: Dp = 56f.dp,
    leadingWidth: Dp = 0f.dp,
    leading: @Composable () -> Unit = {},
    tabWidths: List<Dp>? = null,
    highlight: Highlight? = glassHighlight(),
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalLiquidGlassStyle.current
    val isLightTheme = !isGlassDark()
    val containerColor =
        if (isLightTheme) Color(0xFFFAFAFA).copy(0.4f)
        else Color(0xFF121212).copy(0.4f)

    val tabsBackdrop = rememberLayerBackdrop()
    // No backdrop: opaque bar and pill without lenses, like iOS with Reduce Transparency on.
    val solidBar = if (isLightTheme) Color(0xFFF9F9F9) else Color(0xFF1C1C1E)
    val solidPill = if (isLightTheme) Color(0xFFE3E3E8) else Color(0xFF3A3A3C)

    BoxWithConstraints(
        modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        // Tabs share the bar equally unless [tabWidths] gives each its own width; the pill follows the widths.
        val widths = with(density) {
            val equal = (constraints.maxWidth.toFloat() - 8f.dp.toPx() - leadingWidth.toPx()) / tabsCount
            List(tabsCount) { tabWidths?.getOrNull(it)?.toPx() ?: equal }
        }
        val widthsState = rememberUpdatedState(widths)
        fun widthAt(value: Float): Float {
            val w = widthsState.value
            val i = value.toInt().fastCoerceIn(0, tabsCount - 1)
            return lerp(w[i], w[(i + 1).coerceAtMost(tabsCount - 1)], value - i)
        }
        fun startAt(value: Float): Float {
            val w = widthsState.value
            val i = value.toInt().fastCoerceIn(0, tabsCount - 1)
            val start = (0 until i).sumOf { w[it].toDouble() }.toFloat()
            return start + w[i] * (value - i)
        }
        // Inverse of startAt, so a drag maps the pill's position to a value independently of how the moves are split.
        fun valueAt(start: Float): Float {
            val w = widthsState.value
            var left = 0f
            for (i in 0 until tabsCount - 1) {
                if (start < left + w[i]) return (i + (start - left) / w[i]).fastCoerceIn(0f, (tabsCount - 1).toFloat())
                left += w[i]
            }
            return (tabsCount - 1).toFloat()
        }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, constraints.maxWidth) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) {
                    4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember(selectedTabIndex) {
            mutableIntStateOf(selectedTabIndex())
        }
        // Pill position in px, accumulated synchronously: targetValue only advances once updateValue's coroutine
        // runs, so moves delivered within one frame would otherwise all start from the same stale value.
        val dragPosition = remember { floatArrayOf(0f) }
        val dampedDragAnimation = remember(animationScope, widths) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                // 56 -> 78 dp on the bottom bar: the held pill overhangs the bar by 7 dp above and below.
                pressedScale = (pillHeight.value + 22f) / pillHeight.value,
                onDragStarted = { dragPosition[0] = startAt(targetValue) },
                onDragStopped = {
                    val targetIndex = valueAt(dragPosition[0]).fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(
                            0f,
                            spring(1f, 300f, 0.5f)
                        )
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        valueAt(
                            // Clamped to the bar, as the pill is, so overshooting an end does not eat the drag back.
                            (dragPosition[0] + dragAmount.x * if (isLtr) 1f else -1f)
                                .fastCoerceIn(0f, startAt((tabsCount - 1).toFloat()))
                                .also { dragPosition[0] = it }
                        )
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }
        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }
                .collectLatest { index ->
                    currentIndex = index
                }
        }
        // Read through a State: this effect outlives recompositions, and a captured lambda would report stale selections.
        val currentOnTabSelected by rememberUpdatedState(onTabSelected)
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    // Report before animating: a drag that starts while the pill settles cancels this block, and one
                    // that ends on the same tab leaves currentIndex unchanged, so a deferred report would be lost.
                    currentOnTabSelected(index)
                    dampedDragAnimation.animateToValue(index.toFloat())
                }
        }

        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, offset ->
                    val lead = with(density) { leadingWidth.toPx() }
                    Offset(
                        if (isLtr) lead + startAt(dampedDragAnimation.value) + widthAt(dampedDragAnimation.value) / 2f + panelOffset
                        else size.width - lead - startAt(dampedDragAnimation.value) - widthAt(dampedDragAnimation.value) / 2f + panelOffset,
                        size.height / 2f
                    )
                }
            )
        }

        Row(
            Modifier
                .graphicsLayer {
                    translationX = panelOffset
                }
                .then(if (backdrop == null) Modifier.graphicsLayer {
                    val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, dampedDragAnimation.pressProgress)
                    scaleX = scale
                    scaleY = scale
                }.background(solidBar, Capsule()) else Modifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur((8f.dp.toPx()) * glass.blur)
                        lens((24f.dp.toPx()) * glass.refraction, (24f.dp.toPx()) * glass.refraction)
                    },
                    highlight = highlight?.let { { it } },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { if (isLightTheme) drawRect(containerColor) else drawDarkGlass(1f) }
                ))
                .then(if (backdrop == null) Modifier else interactiveHighlight.modifier)
                .height(height)
                .fillMaxWidth()
                .padding(4f.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingWidth > 0f.dp) {
                Box(Modifier.width(leadingWidth).fillMaxHeight(), contentAlignment = Alignment.Center) { leading() }
            }
            content()
        }

        CompositionLocalProvider(
            LocalLiquidBottomTabScale provides {
                lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
            }
        ) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer {
                        translationX = panelOffset
                    }
                    .then(if (backdrop == null) Modifier else Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            vibrancy()
                            blur((8f.dp.toPx()) * glass.blur)
                            lens(
                                (24f.dp.toPx() * progress) * glass.refraction,
                                (24f.dp.toPx() * progress) * glass.refraction
                            )
                        },
                        highlight = highlight?.let { h ->
                            {
                                val progress = dampedDragAnimation.pressProgress
                                h.copy(alpha = h.alpha * progress)
                            }
                        },
                        onDrawSurface = { if (isLightTheme) drawRect(containerColor) else drawDarkGlass(1f) }
                    ))
                    .then(if (backdrop == null) Modifier else interactiveHighlight.modifier)
                    .height(pillHeight)
                    .fillMaxWidth()
                    .padding(horizontal = 4f.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingWidth > 0f.dp) Spacer(Modifier.width(leadingWidth))
                content()
            }
        }

        Box(
            Modifier
                .padding(start = 4f.dp + leadingWidth, end = 4f.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) startAt(dampedDragAnimation.value) + panelOffset
                        else -startAt(dampedDragAnimation.value) + panelOffset
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .then(if (backdrop == null) Modifier.graphicsLayer {
                    scaleX = dampedDragAnimation.scaleX
                    scaleY = dampedDragAnimation.scaleY
                }.background(solidPill, Capsule()).drawBackdrop(
                    backdrop = tabsBackdrop,
                    shape = { Capsule() },
                    effects = {},
                    onDrawSurface = {}
                ) else Modifier.drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        lens(
                            (10f.dp.toPx() * progress) * glass.refraction,
                            (14f.dp.toPx() * progress) * glass.refraction,
                            chromaticAberration = true
                        )
                    },
                    highlight = highlight?.let { h ->
                        {
                            val progress = dampedDragAnimation.pressProgress
                            h.copy(alpha = h.alpha * progress)
                        }
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = progress)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 8f.dp * progress,
                            alpha = progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(
                            if (isLightTheme) Color.Black.copy(0.1f)
                            else Color.White.copy(0.1f),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                ))
                .height(pillHeight)
                .layout { measurable, constraints ->
                    val w = widthAt(dampedDragAnimation.value).fastRoundToInt()
                    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
        )
    }
}
