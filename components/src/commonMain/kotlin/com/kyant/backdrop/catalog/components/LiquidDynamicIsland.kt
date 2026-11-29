package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

/** iPhone 17 Pro island geometry in points (= dp), measured from the iOS 26 Simulator. */
@Immutable
object LiquidDynamicIslandDefaults {
    val IdleWidth: Dp = 126.dp
    val Height: Dp = 37.dp
    val Top: Dp = 11.dp
    val CompactSideWidth: Dp = 52.dp
    val MinimalGap: Dp = 8.dp
    val ExpandedInset: Dp = 11.dp
    val ExpandedCornerRadius: Dp = 48.dp
    val ExpandedPadding: Dp = 20.dp
}

/**
 * iOS 26 Dynamic Island: a black pill around the sensors that morphs between [DynamicIslandPresentation]s with the
 * system's bouncy spring. Tap calls [onClick]; long-press expands; a horizontal swipe on a compact activity collapses
 * it to [DynamicIslandPresentation.Idle] (iOS hides the activity until the next update); tapping outside an expanded
 * island collapses it (place it in a full-screen [BoxScope] for that).
 *
 * The content slots get white-on-black styling; [compactLeading]/[compactTrailing] sit beside the sensors,
 * [minimal] is the detached circle, and the expanded regions follow ActivityKit (`leading`, `trailing`, `center`,
 * `bottom`).
 */
@Composable
fun BoxScope.LiquidDynamicIsland(
    presentation: DynamicIslandPresentation,
    onPresentationChange: (DynamicIslandPresentation) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    contentDescription: String = "Dynamic Island",
    compactSideWidth: Dp = LiquidDynamicIslandDefaults.CompactSideWidth,
    expandedHeight: Dp = 160.dp,
    compactLeading: @Composable BoxScope.() -> Unit = {},
    compactTrailing: @Composable BoxScope.() -> Unit = {},
    minimal: @Composable BoxScope.() -> Unit = {},
    expandedLeading: @Composable BoxScope.() -> Unit = {},
    expandedTrailing: @Composable BoxScope.() -> Unit = {},
    expandedCenter: @Composable BoxScope.() -> Unit = {},
    expandedBottom: @Composable ColumnScope.() -> Unit = {},
) {
    val d = LiquidDynamicIslandDefaults
    val currentPresentation by rememberUpdatedState(presentation)
    val currentChange by rememberUpdatedState(onPresentationChange)
    val currentClick by rememberUpdatedState(onClick)

    // 0 idle .. 1 compact, and 0..1 expanded; separate springs so compact content survives an expand/collapse.
    val compact = remember { Animatable(0f) }
    val expand = remember { Animatable(0f) }
    val minimalShown = remember { Animatable(0f) }
    val squeeze = remember { Animatable(0f) }
    val bouncy = spring<Float>(dampingRatio = 0.72f, stiffness = 380f)
    LaunchedEffect(presentation) {
        coroutineScope {
            launch { compact.animateTo(if (presentation == DynamicIslandPresentation.Compact || presentation == DynamicIslandPresentation.Expanded) 1f else 0f, bouncy) }
            launch { expand.animateTo(if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f, spring(0.78f, 300f)) }
            launch { minimalShown.animateTo(if (presentation == DynamicIslandPresentation.Minimal) 1f else 0f, bouncy) }
        }
    }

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
                val idleW = d.IdleWidth.toPx()
                val compactW = idleW + 2 * compactSideWidth.toPx()
                val expandedW = (constraints.maxWidth - 2 * d.ExpandedInset.toPx()).coerceAtLeast(compactW)
                val w = lerp(lerp(idleW, compactW, c), expandedW, e)
                val h = lerp(d.Height.toPx(), expandedHeight.toPx(), e)
                val wi = w.roundToInt().coerceAtLeast(0)
                val hi = h.roundToInt().coerceAtLeast(0)
                val p = measurable.measure(constraints.copy(minWidth = wi, maxWidth = wi, minHeight = hi, maxHeight = hi))
                layout(p.width, p.height) { p.place(0, 0) }
            }
            .graphicsLayer {
                // Press squish before the long-press expands, and a slight swell while dragging sideways.
                val s = 1f + 0.06f * squeeze.value
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
                val r = lerp(d.Height.toPx() / 2f, d.ExpandedCornerRadius.toPx(), expand.value)
                shape = RoundedRectangle(r.toDp())
                clip = true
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
                            if (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal) currentChange(DynamicIslandPresentation.Expanded)
                        },
                        onTap = { currentClick() }
                    )
                }
            }
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (abs(total) > 24.dp.toPx() && currentPresentation == DynamicIslandPresentation.Compact) {
                            currentChange(DynamicIslandPresentation.Idle)
                        }
                    },
                    onHorizontalDrag = { _, dx -> total += dx }
                )
            }
    ) {
        val compactAlpha by animateFloatAsState(
            if (presentation == DynamicIslandPresentation.Compact) 1f else 0f,
            tween(if (presentation == DynamicIslandPresentation.Compact) 220 else 120, if (presentation == DynamicIslandPresentation.Compact) 120 else 0)
        )
        val expandedAlpha by animateFloatAsState(
            if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f,
            tween(if (presentation == DynamicIslandPresentation.Expanded) 240 else 100, if (presentation == DynamicIslandPresentation.Expanded) 140 else 0)
        )
        if (compactAlpha > 0f) {
            Row(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = compactAlpha
                    val s = lerp(0.6f, 1f, compactAlpha)
                    scaleX = s
                    scaleY = s
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(compactSideWidth).fillMaxHeight37(), contentAlignment = Alignment.Center, content = compactLeading)
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(compactSideWidth).fillMaxHeight37(), contentAlignment = Alignment.Center, content = compactTrailing)
            }
        }
        if (expandedAlpha > 0f) {
            Column(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = expandedAlpha
                    val s = lerp(0.85f, 1f, expandedAlpha)
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }.padding(horizontal = d.ExpandedPadding, vertical = 14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart, content = expandedLeading)
                    Box(Modifier.width(d.IdleWidth - 12.dp), contentAlignment = Alignment.Center, content = expandedCenter)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd, content = expandedTrailing)
                }
                Spacer(Modifier.height(8.dp))
                expandedBottom()
            }
        }
    }

    // Second activity: a detached circle that buds off the island's trailing edge.
    val m = minimalShown.value
    if (m > 0.001f) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = d.Top)
                .graphicsLayer {
                    val gap = d.MinimalGap.toPx()
                    translationX = (d.IdleWidth.toPx() + d.Height.toPx()) / 2f + gap * m - d.Height.toPx() * (1f - m) / 2f
                    val s = lerp(0.4f, 1f, m)
                    scaleX = s
                    scaleY = s
                    alpha = m.coerceIn(0f, 1f)
                    shape = RoundedRectangle(d.Height.toPx().toDp() / 2)
                    clip = true
                }
                .size(d.Height)
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { currentClick() } },
            contentAlignment = Alignment.Center,
            content = minimal
        )
    }
}

private fun Modifier.fillMaxHeight37() = this.height(LiquidDynamicIslandDefaults.Height)
