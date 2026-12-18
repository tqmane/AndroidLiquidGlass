package com.kyant.backdrop.catalog.components

import androidx.compose.ui.draw.drawWithContent
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

import com.kyant.backdrop.catalog.utils.BackHandler
import androidx.compose.ui.zIndex
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt

/**
 * Press state of a context-menu source, shared by [liquidContextMenuSource] and [LiquidContextMenu]:
 * the source swells while held, and the lifted preview settles back from that swollen size when the menu opens.
 */
@Stable
class LiquidContextMenuState {
    internal val scale = Animatable(1f)
    internal var previewDrawn by mutableStateOf(false)
    var bounds by mutableStateOf(Rect.Zero)
        internal set
}

internal suspend fun LiquidContextMenuState.awaitPreviewDrawn() {
    withTimeoutOrNull(500) { snapshotFlow { previewDrawn }.first { it } }
}

@Composable
fun rememberLiquidContextMenuState(): LiquidContextMenuState = remember { LiquidContextMenuState() }

/**
 * Background blur behind an open context menu. 0 (default) dims the live content without redrawing it, so the content
 * behind stays legible as on iOS 26. A radius > 0 redraws what the menu's backdrop records, blurred, over the screen:
 * record the content behind (not just a wallpaper) in that backdrop, or the content disappears.
 */
val ContextMenuBackgroundBlur: Dp = 0.dp

/** Black dim over the background behind an open context menu (iOS 26 light: #F2F2F7 -> #C4C4CC). */
const val ContextMenuBackgroundDim: Float = 0.18f

/** Scale the source swells to by the time the long press fires (measured on iOS 26: +3.8 % over ~0.55 s). */
internal const val ContextMenuPressedScale = 1.038f

/**
 * Long-press source for [LiquidContextMenu]: records its bounds, swells toward [ContextMenuPressedScale]
 * while the finger is held and calls [onLongPress] at the long-press timeout; a short press calls [onClick].
 */
fun Modifier.liquidContextMenuSource(
    state: LiquidContextMenuState,
    onLongPress: () -> Unit,
    onClick: (() -> Unit)? = null,
): Modifier = this
    .onGloballyPositioned { state.bounds = it.boundsInRoot() }
    .semantics(mergeDescendants = true) {
        onLongClick { onLongPress(); true }
        if (onClick != null) onClick { onClick(); true }
    }
    .graphicsLayer {
        scaleX = state.scale.value
        scaleY = state.scale.value
    }
    .pointerInput(state) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                state.previewDrawn = false
                val timeout = viewConfiguration.longPressTimeoutMillis
                val swell = launch {
                    delay(timeout / 5)
                    state.scale.animateTo(ContextMenuPressedScale, tween((timeout * 4 / 5).toInt(), easing = LinearOutSlowInEasing))
                }
                var ended = false
                val up = withTimeoutOrNull(timeout) { waitForUpOrCancellation().also { ended = true } }
                swell.cancel()
                if (!ended) {
                    onLongPress()
                    // The source is covered by the lifted preview; restore it underneath.
                    launch {
                        state.scale.snapTo(ContextMenuPressedScale)
                        // Keep the swell until the lifted preview has drawn over it, so no frame shows the rest size.
                        state.awaitPreviewDrawn()
                        state.scale.snapTo(1f)
                    }
                    waitForUpOrCancellation()
                } else {
                    launch { state.scale.animateTo(1f, spring(0.5f, 500f)) }
                    if (up != null && abs(up.position.x - down.position.x) < viewConfiguration.touchSlop) onClick?.invoke()
                }
            }
        }
    }

/** Records the root bounds of a long-press target for [LiquidContextMenu]. */
fun Modifier.contextMenuAnchor(onBounds: (Rect) -> Unit): Modifier =
    onGloballyPositioned { onBounds(it.boundsInRoot()) }

/**
 * iOS 26 context menu (`UIContextMenuInteraction`): the background blurs and dims, the
 * lifted [preview] is redrawn above it at [anchorBounds], and a Liquid Glass menu grows out
 * from under the preview.
 *
 * [previewSize] is the preview's own size (iOS `preferredContentSize`): when set, the preview is centered on
 * [anchorBounds] and kept 16 dp inside the container, and the menu is placed against it. When null, the preview
 * takes the source's size.
 */
@Composable
fun BoxScope.LiquidContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    anchorBounds: Rect,
    entries: List<MenuEntry>,
    state: LiquidContextMenuState? = null,
    previewSize: DpSize? = null,
    preview: @Composable () -> Unit,
) = LiquidContextMenu(expanded, onDismissRequest, backdrop, anchorBounds, entries, state, LiquidMenuIcons(), previewSize = previewSize, preview = preview)

@Composable
fun BoxScope.LiquidContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    anchorBounds: Rect,
    entries: List<MenuEntry>,
    state: LiquidContextMenuState? = null,
    icons: LiquidMenuIcons,
    checkmarkPlacement: CheckmarkPlacement = CheckmarkPlacement.Icon,
    previewSize: DpSize? = null,
    preview: @Composable () -> Unit,
) {
    val glass = LocalLiquidGlassStyle.current
    BackHandler(expanded) { onDismissRequest() }
    Box(Modifier.matchParentSize().zIndex(1f)) {
        val progress = rememberPresentation(expanded) ?: return
        val density = LocalDensity.current
        var origin by remember { mutableStateOf(Offset.Zero) }
        var container by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
        var menuHeight by remember { mutableStateOf(0) }
        val p = progress.value
        // The preview takes over at the swollen press size and settles back to its own size as the menu grows (iOS 26: ~0.17 s, no overshoot).
        val lift = remember(expanded) { Animatable(if (expanded && state != null) ContextMenuPressedScale else 1f) }
        val placed = container != androidx.compose.ui.unit.IntSize.Zero
        LaunchedEffect(expanded, placed) {
            if (placed) lift.animateTo(1f, spring(1f, 600f))
        }

        Box(
            Modifier
                .matchParentSize()
                .onGloballyPositioned { origin = it.positionInRoot(); container = it.size }
                // Nothing is drawn until the preview can be placed, so no frame shows the blur without the card.
                .drawWithContent { if (placed) drawContent() }
                .contextMenuScrim(backdrop, ContextMenuBackgroundBlur, ContextMenuBackgroundDim, glass.blur) { p.coerceIn(0f, 1f) }
                .clickable(interactionSource = null, indication = null, onClick = onDismissRequest)
                .semantics {
                    paneTitle = "Context menu"
                    dismiss { onDismissRequest(); true }
                }
        )
        with(density) {
            val margin = 16.dp.toPx()
            val previewWidth = previewSize?.width?.toPx() ?: anchorBounds.width
            val previewHeight = previewSize?.height?.toPx() ?: anchorBounds.height
            val left = if (previewSize == null) anchorBounds.left - origin.x
            else (anchorBounds.center.x - origin.x - previewWidth / 2)
                .coerceIn(margin, (container.width - previewWidth - margin).coerceAtLeast(margin))
            val top = if (previewSize == null) anchorBounds.top - origin.y
            else (anchorBounds.center.y - origin.y - previewHeight / 2)
                .coerceIn(margin, (container.height - previewHeight - margin).coerceAtLeast(margin))
            // Menu below the preview, else above it. When neither fits, the preview moves up and shrinks
            // so the menu fits under it, as iOS does on short screens.
            fun place(): Triple<Float, Float, Float> { // preview layout top, menu top, preview scale
                val gap = 12.dp.toPx()
                val bottom = container.height - margin
                if (top + previewHeight + gap + menuHeight <= bottom) return Triple(top, top + previewHeight + gap, 1f)
                if (top - gap - menuHeight >= margin) return Triple(top, top - gap - menuHeight, 1f)
                val fit = ((bottom - margin - menuHeight - gap) / previewHeight).coerceIn(0.5f, 1f)
                val visualTop = (bottom - menuHeight - gap - previewHeight * fit).coerceAtLeast(margin)
                return Triple(visualTop - previewHeight * (1f - fit) / 2f, visualTop + previewHeight * fit + gap, fit)
            }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(left.roundToInt(), place().first.roundToInt()) }
                    .size(previewWidth.toDp(), previewHeight.toDp())
                    .drawWithContent {
                        if (placed) {
                            drawContent()
                            if (expanded && state != null && !state.previewDrawn) state.previewDrawn = true
                        }
                    }
                    .graphicsLayer {
                        val s = lift.value * place().third
                        scaleX = s
                        scaleY = s
                        shadowElevation = 24.dp.toPx() * p.coerceIn(0f, 1f)
                        shape = RoundedRectangle(24.dp)
                        clip = true
                    }
            ) {
                preview()
            }
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        val x = left.coerceIn(margin, (container.width - 250.dp.toPx() - margin).coerceAtLeast(margin))
                        val y = place().second
                        IntOffset(x.roundToInt(), y.coerceIn(margin, (container.height - menuHeight - margin).coerceAtLeast(margin)).roundToInt())
                    }
                    .onGloballyPositioned { menuHeight = it.size.height }
                    .width(250.dp)
            ) {
                StackedMenuContent(
                    entries = entries,
                    header = null,
                    onDismissRequest = onDismissRequest,
                    icons = icons,
                    checkmarkPlacement = checkmarkPlacement,
                    backdrop = backdrop,
                    cornerRadius = 26.dp,
                    panelLayer = {
                        val lp = progress.value
                        if (lp < 0.999f) transformOrigin = TransformOrigin(0.1f, 0f)
                        scaleX = lerp(0.3f, 1f, lp)
                        scaleY = lerp(0.2f, 1f, lp)
                        alpha = lp.coerceIn(0f, 1f)
                        // Per-draw alpha: an offscreen alpha layer drops the glass outline clip and flashes a rectangle.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                )
            }
        }
    }
}

/** Dim (and with [blurRadius] > 0, blurred [backdrop]) layer behind an open context menu; [progress] is 0..1. */
internal fun Modifier.contextMenuScrim(backdrop: Backdrop, blurRadius: Dp, dim: Float, blurScale: Float, progress: () -> Float): Modifier =
    if (blurRadius > 0.dp) drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedRectangle(0.dp) },
        effects = { blur(blurRadius.toPx() * progress() * blurScale) },
        highlight = null,
        shadow = null,
        onDrawSurface = { drawRect(Color.Black.copy(alpha = dim * progress())) }
    ) else drawBehind { drawRect(Color.Black.copy(alpha = dim * progress())) }
