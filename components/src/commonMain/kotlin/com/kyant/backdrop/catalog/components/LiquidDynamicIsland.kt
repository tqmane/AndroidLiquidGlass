package com.kyant.backdrop.catalog.components

import com.kyant.backdrop.catalog.utils.SystemBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** How the Dynamic Island presents its activity, as in ActivityKit's `DynamicIsland` presentations. */
enum class DynamicIslandPresentation {
    /** No activity: the bare camera/sensor pill. */
    Idle,

    /** Leading and trailing views beside the sensors. */
    Compact,

    /** Two activities: this one shrinks to a circle detached from the island (see [LiquidDynamicIsland] `minimal`). */
    Minimal,

    /** Long-press: the island grows into a rounded card with leading/trailing/center/bottom regions. */
    Expanded,
}

/** iPhone 17 Pro island geometry in points (= dp), measured from the iOS 26.5 Simulator. */
@Immutable
object LiquidDynamicIslandDefaults {
    val IdleWidth: Dp = 125.dp
    val Height: Dp = 37.dp
    val Top: Dp = 14.dp

    /** Space between a compact view and the island's outer edge; each side is as wide as its widest view plus this. */
    val CompactSidePadding: Dp = 8.dp

    /** With two activities the attached one keeps only its leading view, growing the island leftward by this much. */
    val MinimalLeadingWidth: Dp = 34.dp
    val MinimalGap: Dp = 10.dp
    val ExpandedInset: Dp = 14.dp
    val ExpandedCornerRadius: Dp = 44.dp
    val ExpandedPadding: Dp = 24.dp
}

/**
 * iOS 26 Dynamic Island: a black pill around the sensors that morphs between [DynamicIslandPresentation]s with the
 * system's spring. Tap calls [onClick] ([onMinimalClick] on the detached circle, when given); long-press expands; a horizontal swipe on a compact activity hides it, a swipe up on the expanded card collapses it
 * ([DynamicIslandPresentation.Idle]; iOS keeps the activity running); tapping outside an expanded island collapses it
 * (place it in a full-screen [BoxScope] for that).
 *
 * The content slots get white-on-black styling. [compactLeading]/[compactTrailing] sit beside the sensors and size the
 * compact island to the wider of the two unless [compactSideWidth] is set. In [DynamicIslandPresentation.Minimal]
 * the island keeps [compactLeading] and a second activity shows as the detached [minimal] circle. The expanded
 * regions follow ActivityKit (`leading`, `trailing`, `center`, `bottom`). Content blurs in and out while the island
 * morphs, as on iOS.
 */
@Composable
fun BoxScope.LiquidDynamicIsland(
    presentation: DynamicIslandPresentation,
    onPresentationChange: (DynamicIslandPresentation) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onMinimalClick: (() -> Unit)? = null,
    contentDescription: String = "Dynamic Island",
    compactSideWidth: Dp? = null,
    expandedHeight: Dp = 160.dp,
    expandedWidth: Dp? = null,
    expandedCornerRadius: Dp = LiquidDynamicIslandDefaults.ExpandedCornerRadius,
    expandedCenterWidth: Dp = LiquidDynamicIslandDefaults.IdleWidth - 12.dp,
    compactLeading: @Composable BoxScope.() -> Unit = {},
    compactTrailing: @Composable BoxScope.() -> Unit = {},
    minimal: @Composable BoxScope.() -> Unit = {},
    expandedLeading: @Composable BoxScope.() -> Unit = {},
    expandedTrailing: @Composable BoxScope.() -> Unit = {},
    expandedCenter: @Composable BoxScope.() -> Unit = {},
    expandedBottom: @Composable ColumnScope.() -> Unit = {},
) {
    val d = LiquidDynamicIslandDefaults
    val dark = isGlassDark()
    val currentPresentation by rememberUpdatedState(presentation)
    val currentChange by rememberUpdatedState(onPresentationChange)
    val currentClick by rememberUpdatedState(onClick)
    val currentMinimalClick by rememberUpdatedState(onMinimalClick ?: onClick)

    var leadingPx by remember { mutableIntStateOf(0) }
    var trailingPx by remember { mutableIntStateOf(0) }

    val compact = remember { Animatable(0f) }
    val expand = remember { Animatable(0f) }
    val mini = remember { Animatable(0f) }
    val squeeze = remember { Animatable(0f) }
    var previous by remember { mutableStateOf(presentation) }
    LaunchedEffect(presentation) {
        val from = previous
        previous = presentation
        val attached = presentation != DynamicIslandPresentation.Idle
        coroutineScope {
            launch {
                // A swipe-away first blurs the views out, then the pill shrinks back around the sensors.
                if (!attached && from == DynamicIslandPresentation.Compact) delay(110)
                // iOS 26.5 collapses an expanded activity almost back around the sensors, then the compact pill springs out again.
                if (from == DynamicIslandPresentation.Expanded && presentation == DynamicIslandPresentation.Compact) {
                    compact.animateTo(0.17f, tween(270, easing = FastOutSlowInEasing))
                }
                compact.animateTo(if (presentation == DynamicIslandPresentation.Compact || presentation == DynamicIslandPresentation.Expanded) 1f else 0f, spring(0.8f, 420f))
            }
            launch { expand.animateTo(if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f, spring(0.82f, 380f)) }
            launch { mini.animateTo(if (presentation == DynamicIslandPresentation.Minimal) 1f else 0f, spring(0.75f, 380f)) }
        }
    }

    SystemBackHandler(presentation == DynamicIslandPresentation.Expanded) { currentChange(DynamicIslandPresentation.Compact) }

    if (presentation == DynamicIslandPresentation.Expanded) {
        Box(
            Modifier.matchParentSize().pointerInput(Unit) {
                detectTapGestures { currentChange(DynamicIslandPresentation.Compact) }
            }
        )
    }

    Box(
        modifier
            .align(Alignment.TopCenter)
            .padding(top = d.Top)
            .layout { measurable, constraints ->
                val e = expand.value
                val c = compact.value
                val m = mini.value
                val idleW = d.IdleWidth.toPx()
                // iOS sizes each side to its own content, so the compact island is off-centre when they differ.
                val pad = d.CompactSidePadding.toPx()
                val leftSide = compactSideWidth?.toPx() ?: (leadingPx + pad)
                val rightSide = compactSideWidth?.toPx() ?: (trailingPx + pad)
                val compactW = idleW + leftSide + rightSide
                val shift = (rightSide - leftSide) / 2f * c * (1f - e)
                val fullW = constraints.maxWidth - 2 * d.ExpandedInset.toPx()
                val expandedW = (expandedWidth?.toPx()?.coerceAtMost(fullW) ?: fullW).coerceAtLeast(compactW)
                val miniExtra = d.MinimalLeadingWidth.toPx() * m
                val w = lerp(lerp(idleW, compactW, c), expandedW, e) + miniExtra
                val h = lerp(d.Height.toPx(), expandedHeight.toPx(), e)
                val wi = w.roundToInt().coerceAtLeast(0)
                val hi = h.roundToInt().coerceAtLeast(0)
                val p = measurable.measure(constraints.copy(minWidth = wi, maxWidth = wi, minHeight = hi, maxHeight = hi))
                // Minimal grows leftward only, so the right edge stays at the sensor housing.
                layout(p.width, p.height) { p.place((shift - miniExtra / 2).roundToInt(), 0) }
            }
            .drawBehind {
                // iOS rims the island with a faint light halo over dark wallpapers.
                if (dark) {
                    val r = lerp(d.Height.toPx() / 2f, expandedCornerRadius.toPx(), expand.value)
                    val sw = 1.5.dp.toPx()
                    drawRoundRect(
                        Color.White.copy(alpha = 0.05f),
                        Offset(-sw / 2, -sw / 2),
                        Size(size.width + sw, size.height + sw),
                        CornerRadius(r + sw / 2),
                        style = Stroke(sw)
                    )
                }
            }
            .graphicsLayer {
                // Press squish before the long-press expands.
                // iOS 26.5: a press swells the pill about 9% in both directions.
                val s = 1f + 0.09f * squeeze.value
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
                val r = lerp(d.Height.toPx() / 2f, expandedCornerRadius.toPx(), expand.value)
                shape = RoundedRectangle(r.toDp())
                clip = true
                // The expanded card floats over the wallpaper with a soft shadow.
                shadowElevation = if (dark) 0f else 18.dp.toPx() * expand.value
            }
            .background(Color.Black)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
                onClick { currentClick(); true }
                onLongClick {
                    if (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal) currentChange(DynamicIslandPresentation.Expanded)
                    true
                }
            }
            .pointerInput(Unit) {
                coroutineScope {
                    detectTapGestures(
                        onPress = {
                            launch { squeeze.animateTo(1f, spring(0.6f, 600f)) }
                            tryAwaitRelease()
                            launch { squeeze.animateTo(0f, spring(0.5f, 500f)) }
                        },
                        onLongPress = {
                            if (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal) {
                                // The swell gives way to the expansion instead of scaling the expanded card while the finger stays down.
                                launch { squeeze.animateTo(0f, spring(1f, 500f)) }
                                currentChange(DynamicIslandPresentation.Expanded)
                            }
                        },
                        onTap = { currentClick() }
                    )
                }
            }
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onHorizontalDrag = { _, dx ->
                        total += dx
                        // iOS hides the activity mid-swipe, about 24dp in (total starts after the ~8dp touch slop).
                        if (abs(total) > 16.dp.toPx() && currentPresentation == DynamicIslandPresentation.Compact) {
                            currentChange(DynamicIslandPresentation.Idle)
                        }
                    }
                )
            }
            .pointerInput(presentation == DynamicIslandPresentation.Expanded) {
                // iOS 26.5: swiping up on the expanded card collapses it mid-swipe; swiping down on a compact activity does nothing.
                // Only listen while expanded so a diagonal swipe on a compact activity still reaches the horizontal hide.
                if (currentPresentation != DynamicIslandPresentation.Expanded) return@pointerInput
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onVerticalDrag = { _, dy ->
                        total += dy
                        if (total < -16.dp.toPx() && currentPresentation == DynamicIslandPresentation.Expanded) {
                            currentChange(DynamicIslandPresentation.Compact)
                        }
                    }
                )
            }
    ) {
        val showCompact = presentation == DynamicIslandPresentation.Compact
        val showMinimal = presentation == DynamicIslandPresentation.Minimal
        // Views blur out quickly; incoming ones blur in once the pill has mostly settled.
        val compactAlpha by animateFloatAsState(if (showCompact) 1f else 0f, tween(if (showCompact) 220 else 110, if (showCompact) 200 else 0))
        val leadingAlpha by animateFloatAsState(if (showCompact || showMinimal) 1f else 0f, tween(if (showCompact || showMinimal) 220 else 110, if (showCompact || showMinimal) 200 else 0))
        val expandedAlpha by animateFloatAsState(
            if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f,
            tween(if (presentation == DynamicIslandPresentation.Expanded) 240 else 110, if (presentation == DynamicIslandPresentation.Expanded) 120 else 0)
        )
        val sidePadding = d.CompactSidePadding
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = leadingAlpha }.blur(10.dp * (1f - leadingAlpha)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier.padding(start = sidePadding).wrapContentWidth().height(d.Height).onSizeChanged { leadingPx = it.width },
                contentAlignment = Alignment.Center,
                content = compactLeading
            )
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = compactAlpha }.blur(10.dp * (1f - compactAlpha)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                Modifier.padding(end = sidePadding).wrapContentWidth().height(d.Height).onSizeChanged { trailingPx = it.width },
                contentAlignment = Alignment.Center,
                content = compactTrailing
            )
        }
        if (expandedAlpha > 0f) {
            Column(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = expandedAlpha
                    val s = lerp(0.9f, 1f, expandedAlpha)
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }.blur(12.dp * (1f - expandedAlpha)).padding(start = d.ExpandedPadding, end = d.ExpandedPadding, top = 17.dp, bottom = 14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart, content = expandedLeading)
                    Box(Modifier.width(expandedCenterWidth), contentAlignment = Alignment.Center, content = expandedCenter)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd, content = expandedTrailing)
                }
                Spacer(Modifier.height(8.dp))
                expandedBottom()
            }
        }
    }

    // Second activity: a detached circle that buds off the sensor housing's trailing edge.
    val m = mini.value
    if (m > 0.001f) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = d.Top)
                .graphicsLayer {
                    val gap = d.MinimalGap.toPx()
                    val h = d.Height.toPx()
                    translationX = (d.IdleWidth.toPx() + h) / 2f + gap * m - h * (1f - m) / 2f
                    val s = lerp(0.4f, 1f, m)
                    scaleX = s
                    scaleY = s
                    alpha = m.coerceIn(0f, 1f)
                    shape = RoundedRectangle(h.toDp() / 2)
                    clip = true
                }
                .size(d.Height)
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { currentMinimalClick() } }
                .semantics { onClick { currentMinimalClick(); true } },
            contentAlignment = Alignment.Center,
            content = minimal
        )
    }
}
