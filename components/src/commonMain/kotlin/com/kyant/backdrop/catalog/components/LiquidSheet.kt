package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.BackHandler
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Heights a [LiquidSheet] can rest at, like `UISheetPresentationController.Detent`. */
sealed class SheetDetent {
    /** Fraction of the available height. */
    data class Fraction(val fraction: Float) : SheetDetent()

    companion object {
        val Medium: SheetDetent = Fraction(0.5f)
        val Large: SheetDetent = Fraction(1f)
    }
}

internal val LocalSheetRecedeProgress = compositionLocalOf { 0f }

internal fun shouldUseFormSheet(allowFormSheet: Boolean, maxWidth: Dp): Boolean =
    allowFormSheet && maxWidth >= 600.dp

internal class LiquidSheetNestedScrollConnection(
    private val currentTop: () -> Float,
    private val highestTop: Float,
    private val dragTo: (Float) -> Unit,
    private val handlePreFling: suspend (Velocity) -> Velocity,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val top = currentTop()
        if (available.y >= 0f || top <= highestTop) return Offset.Zero
        val next = maxOf(highestTop, top + available.y)
        dragTo(next)
        return Offset(0f, next - top)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
        dragTo(currentTop() + available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity = handlePreFling(available)
}

/**
 * iOS 26 sheet (`UISheetPresentationController`). At partial detents the sheet floats inset
 * from the screen edges as a Liquid Glass panel; dragging it to the large detent expands it
 * edge to edge and makes it more opaque. Includes grabber, dimming view, detent snapping with
 * velocity projection and swipe-to-dismiss.
 *
 * Place it last inside a full-size [BoxScope] that also contains the content [backdrop] records.
 *
 * When [allowFormSheet] is true and width >= 600dp it is an iPadOS form sheet whose large detent
 * is [formSheetMaxHeight] tall, capped to the safe area; pass [Dp.Infinity] to fill all the height available.
 */
@Composable
fun BoxScope.LiquidSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    detents: List<SheetDetent> = listOf(SheetDetent.Medium, SheetDetent.Large),
    showGrabber: Boolean = true,
    title: String = "Sheet",
    formSheetMaxHeight: Dp = 635.dp,
    allowFormSheet: Boolean = true,
    isUndimmed: Boolean = false,
    containerOpacity: Float? = null,
    highlight: Highlight? = glassPanelHighlight(),
    content: @Composable LiquidSheetScope.() -> Unit,
) {
    BackHandler(visible) { onDismissRequest() }
    val recedeProgress = LocalSheetRecedeProgress.current
    Box(Modifier.matchParentSize().zIndex(1f)) {
        val density = LocalDensity.current
        val isLightTheme = !isGlassDark()
        val topInset = WindowInsets.safeDrawing.getTop(density) + with(density) { 10.dp.toPx() }
        val bottomInset = maxOf(
            WindowInsets.safeDrawing.getBottom(density),
            WindowInsets.ime.getBottom(density),
        ).toFloat()
        val currentOnDismiss by rememberUpdatedState(onDismissRequest)

        BoxWithConstraints(Modifier.matchParentSize()) {
            val maxH = constraints.maxHeight.toFloat()
            val usable = (maxH - topInset - bottomInset).coerceAtLeast(0f)
            val formSheet = shouldUseFormSheet(allowFormSheet, maxWidth)
            val stableContentWidth = if (formSheet) minOf(580.dp, maxWidth) else (maxWidth - 16.dp).coerceAtLeast(0.dp)
            val formHeight = with(density) { 366.dp.toPx() }
            val formMargin = with(density) { 24.dp.toPx() }
            // iPadOS form sheet: every detent is centered vertically; large is ~635 pt tall, medium ~366 pt.
            val formMinTop = topInset + formMargin
            // Centered within the safe area, so a taller detent always has a higher top even in a short window.
            val formAvailable = (maxH - formMinTop - formMargin - bottomInset).coerceAtLeast(0f)
            val formLargeHeight = if (formSheetMaxHeight == Dp.Infinity) formAvailable
                else minOf(with(density) { formSheetMaxHeight.toPx() }, formAvailable)
            val fullTop = if (!formSheet) {
                maxH - bottomInset - usable
            } else {
                formMinTop + ((formAvailable - formLargeHeight) / 2f).coerceAtLeast(0f)
            }
            val activeDetents = remember(detents) { detents.ifEmpty { listOf(SheetDetent.Medium) } }
            // (top, bottom) of each detent, lowest sheet first.
            val bounds = remember(activeDetents, maxH, topInset, bottomInset, formSheet, formLargeHeight) {
                activeDetents.map { d ->
                    when (d) {
                        is SheetDetent.Fraction -> {
                            val f = d.fraction.coerceIn(0.1f, 1f)
                            if (!formSheet) {
                                maxH - bottomInset - usable * f to maxH
                            } else {
                                val h = if (f >= 1f) formLargeHeight else minOf(formLargeHeight, formHeight * f / 0.5f)
                                val top = formMinTop + ((formAvailable - h) / 2f).coerceAtLeast(0f)
                                top to top + h
                            }
                        }
                    }
                }.sortedByDescending { it.first }
            }
            val stops = remember(bounds) { bounds.map { it.first } }
            val lowestTop = stops.first()
            val highestTop = stops.last()
            val offsetY = remember { Animatable(maxH, visibilityThreshold = 0.5f) }
            val sheetBackdrop = rememberLayerBackdrop()
            sheetBackdrop.graphicsLayer.compositingStrategy =
                androidx.compose.ui.graphics.layer.CompositingStrategy.Auto
            var shown by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            fun expansionAt(top: Float): Float {
                val clamped = top.coerceIn(highestTop, lowestTop)
                return if (lowestTop > fullTop + 0.5f) {
                    ((lowestTop - clamped) / (lowestTop - fullTop)).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }
            var detentIndex by remember { mutableIntStateOf(0) }
            var dismissVelocity by remember { mutableFloatStateOf(0f) }
            var dismissAnchorTop by remember { mutableFloatStateOf(Float.NaN) }
            var dismissAnchorOpaque by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(visible, stops) {
                if (visible) {
                    dismissAnchorTop = Float.NaN
                    dismissAnchorOpaque = null
                    if (!shown) {
                        detentIndex = 0
                        shown = true
                        // Warm up Frame 1 shaders & Shadow while off-screen so opening spring doesn't drop initial frames.
                        withFrameNanos { }
                    }
                    // Critically damped open avoids upward overshoot past lowestTop that would re-measure rows and re-record shadow/highlight FBOs.
                    offsetY.animateTo(stops.getOrElse(detentIndex) { lowestTop }, spring(1f, 340f, visibilityThreshold = 0.5f))
                } else {
                    if (dismissAnchorTop.isNaN()) {
                        val anchor = offsetY.value.coerceIn(highestTop, lowestTop)
                        dismissAnchorTop = anchor
                        val full = if (usable > 0.5f) ((maxH - bottomInset - anchor) / usable).coerceIn(0f, 1f) else 1f
                        dismissAnchorOpaque = expansionAt(anchor) >= 0.5f || full >= 0.75f
                    }
                    // iOS 26 slides a dismissed sheet out in ~0.2 s (a 2400 px drop is 26 % down at 50 ms, 80 % at
                    // 150 ms), keeping the speed of a swipe that dismissed it.
                    offsetY.animateTo(maxH, spring(1f, 450f, visibilityThreshold = 1f), dismissVelocity.coerceAtLeast(0f))
                    dismissVelocity = 0f
                    dismissAnchorTop = Float.NaN
                    dismissAnchorOpaque = null
                    shown = false
                }
            }
            if (!shown && !visible) return@BoxWithConstraints

            // Clamp between highestTop and lowestTop (and freeze during dismissal) so entrance, downward swipe,
            // exit from Large, and overscroll only translate via RenderNode without re-measuring or re-outlining.
            val clampedTopState = remember(lowestTop, highestTop) {
                derivedStateOf {
                    val anchor = dismissAnchorTop
                    if (!anchor.isNaN()) anchor else offsetY.value.coerceIn(highestTop, lowestTop)
                }
            }
            val expansionState = remember(lowestTop, highestTop, fullTop) {
                derivedStateOf { expansionAt(clampedTopState.value) }
            }
            val sheetShapeState = remember(expansionState) {
                derivedStateOf {
                    val quantized = (lerp(36f, 30f, expansionState.value) * 2f).roundToInt() / 2f
                    RoundedRectangle(quantized.dp)
                }
            }
            val contentBottomPadding = if (formSheet) 0.dp else with(density) { bottomInset.toDp() }
            // iOS 26 keeps the translucent material until the sheet passes halfway to the top detent (or >=75% screen height),
            // then fades it opaque in one quick step (and stays locked during exit dismissal).
            val fullnessState = remember(usable, maxH, bottomInset, clampedTopState) {
                derivedStateOf {
                    if (usable > 0.5f) ((maxH - bottomInset - clampedTopState.value) / usable).coerceIn(0f, 1f) else 1f
                }
            }
            val opaqueState = remember(expansionState, fullnessState) {
                derivedStateOf { dismissAnchorOpaque ?: (expansionState.value >= 0.5f || fullnessState.value >= 0.75f) }
            }
            val material = remember { Animatable(if (Snapshot.withoutReadObservation { opaqueState.value }) 1f else 0f) }
            LaunchedEffect(material, opaqueState) {
                snapshotFlow { opaqueState.value }.collect { opaque ->
                    material.animateTo(if (opaque) 1f else 0f, tween(150))
                }
            }
            val materialState = remember(material) { derivedStateOf { material.value } }

            Box(
                Modifier
                    .fillMaxSize()
                    // Drive dim opacity purely through layer alpha so slide animations never re-record draw commands.
                    .graphicsLayer {
                        val top = offsetY.value
                        val denom = (maxH - lowestTop).coerceAtLeast(1f)
                        val presence = ((maxH - top) / denom).coerceIn(0f, 1f)
                        alpha = if (isUndimmed) 0f else lerp(0.12f, 0.3f, expansionAt(top)) * presence
                    }
                    .background(Color.Black)
                    .clickable(interactionSource = null, indication = null) { currentOnDismiss() }
            )

            // A snapTo queued behind a running animation hasn't moved offsetY yet, so the next delta in the same frame
            // must start from the pending top or it is dropped; the pending top is cleared once the snap lands.
            val dragTop = remember { floatArrayOf(Float.NaN) }
            fun currentTop() = dragTop[0].takeUnless { it.isNaN() } ?: offsetY.value
            fun dragTo(next: Float) {
                dragTop[0] = next
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    offsetY.snapTo(next)
                    if (dragTop[0] == next) dragTop[0] = Float.NaN
                }
            }
            suspend fun settle(velocity: Float) {
                val from = currentTop()
                dragTop[0] = Float.NaN
                offsetY.snapTo(from)
                val projected = from + velocity * 0.18f
                if (projected > lowestTop + (maxH - lowestTop) * 0.5f) {
                    dismissVelocity = velocity
                    currentOnDismiss()
                } else {
                    val target = stops.minBy { abs(it - projected) }
                    detentIndex = stops.indexOf(target)
                    // iOS 26 reaches a released detent in ~0.15 s, overshooting it slightly before settling.
                    offsetY.animateTo(target, spring(0.8f, 400f, visibilityThreshold = 0.5f), velocity)
                }
            }
            val draggableState = rememberDraggableState { delta ->
                val top = currentTop()
                val target = top + delta
                dragTo(if (target < highestTop) top + delta * 0.25f else target)
            }

            val nestedScroll = remember(stops) {
                LiquidSheetNestedScrollConnection(
                    currentTop = { currentTop() },
                    highestTop = highestTop,
                    dragTo = { dragTo(it) },
                    handlePreFling = { available ->
                        if (stops.any { abs(it - currentTop()) < 0.5f }) {
                            dragTop[0] = Float.NaN
                            Velocity.Zero
                        } else {
                            settle(available.y)
                            available
                        }
                    },
                )
            }

            val grabberShape = remember { Capsule() }
            Column(
                modifier
                    .semantics {
                        paneTitle = title
                        dismiss { currentOnDismiss(); true }
                    }
                    .layout { measurable, constraints ->
                        val sizeTop = clampedTopState.value
                        val e = expansionState.value
                        val inset = if (formSheet) 0 else lerp(8f, 0f, e).dp.roundToPx()
                        val fullBottom = if (!formSheet) maxH else formMinTop + ((formAvailable - formLargeHeight) / 2f).coerceAtLeast(0f) + formLargeHeight
                        val sheetBottom = lerp(bounds.first().second, fullBottom, e)
                        val height = ((sheetBottom - sizeTop).roundToInt() - inset).coerceAtLeast(0)
                        val width = if (formSheet) minOf(580.dp.roundToPx(), constraints.maxWidth)
                            else (constraints.maxWidth - inset * 2).coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(width, height))
                        layout(constraints.maxWidth, height) {
                            placeable.place((constraints.maxWidth - width) / 2, 0)
                        }
                    }
                    .liquidGlassPanelDeferred(
                        backdrop = backdrop,
                        shape = { sheetShapeState.value },
                        containerColor = {
                            if (isLightTheme) {
                                lerpPremultiplied(
                                    Color(0xFFFAFAFA).copy(alpha = containerOpacity?.coerceIn(0f, 1f) ?: 0.62f),
                                    Color(0xFFF2F2F7),
                                    materialState.value,
                                )
                            } else {
                                lerpPremultiplied(
                                    Color(0xFF2A2A2A).copy(alpha = containerOpacity?.coerceIn(0f, 1f) ?: 0.72f),
                                    Color(0xFF1C1C1E),
                                    materialState.value,
                                )
                            }
                        },
                        blurRadius = { lerp(10f, 24f, materialState.value).dp },
                        layerBlock = { translationY = offsetY.value },
                        exportedBackdrop = sheetBackdrop,
                        highlightStyle = highlight,
                    )
                    .clip(sheetShapeState.value)
                    .drawWithContent {
                        drawContent()
                        val dimAlpha = 0.15f * recedeProgress
                        if (dimAlpha > 0f) drawRect(Color.Black.copy(alpha = dimAlpha))
                    }
                    .clickable(interactionSource = null, indication = null) {}
                    .nestedScroll(nestedScroll)
            ) {
                // The glass behind is re-filtered every frame while the sheet moves; the content keeps its own offscreen
                // layer, so its rows, clips and icons are rasterized once and only composited as the sheet slides.
                // Keep inner Column width constant during drag so text and rows never re-wrap per pixel while outer glass expands cleanly.
                Column(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .requiredWidth(stableContentWidth)
                        .fillMaxHeight()
                        .padding(bottom = contentBottomPadding)
                        .consumeWindowInsets(PaddingValues(bottom = contentBottomPadding))
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Auto }
                ) {
                    if (showGrabber) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
                                .align(Alignment.CenterHorizontally)
                                .size(width = 64.dp, height = 28.dp)
                                .draggable(
                                    draggableState,
                                    Orientation.Vertical,
                                    onDragStopped = { velocity -> settle(velocity) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp, 5.dp)
                                    .clip(grabberShape)
                                    .background(
                                        if (isLightTheme) Color(0xFF3C3C43).copy(alpha = 0.3f)
                                        else Color(0xFFEBEBF5).copy(alpha = 0.36f),
                                    ),
                            )
                        }
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        val sheetScope = remember(this, sheetBackdrop, formSheet, expansionState) {
                            LiquidSheetScope(this, sheetBackdrop, expansionState, materialState, formSheet)
                        }
                        CompositionLocalProvider(LocalGlassBackdrop provides sheetBackdrop) {
                            sheetScope.content()
                        }
                    }
                }
            }
        }
    }
}

/** Receiver of [LiquidSheet] content: the sheet's own [backdrop] for glass controls inside it, and how far it is expanded (0 at the lowest detent, 1 at the highest). */
@Stable
class LiquidSheetScope internal constructor(
    columnScope: ColumnScope,
    val backdrop: Backdrop,
    private val expansionState: State<Float>,
    private val materialState: State<Float>,
    /** True on regular-width windows (tablets), where the sheet is a centered iPad-style form sheet. */
    val isFormSheet: Boolean = false,
) : ColumnScope by columnScope {
    val expansion: Float get() = expansionState.value

    /** 0 while the sheet shows its translucent partial-detent material, 1 once it has turned opaque past halfway up. */
    val material: Float get() = materialState.value
}

/** Color lerp in premultiplied alpha, so a translucent tint fading into an opaque fill doesn't pass through grey. */
internal fun lerpPremultiplied(a: Color, b: Color, t: Float): Color {
    val alpha = lerp(a.alpha, b.alpha, t)
    if (alpha <= 0f) return Color.Transparent
    fun ch(x: Float, y: Float) = ((x * a.alpha) * (1f - t) + (y * b.alpha) * t) / alpha
    return Color(ch(a.red, b.red), ch(a.green, b.green), ch(a.blue, b.blue), alpha)
}

/**
 * iOS 26 sheet navigation header: centered title text or [titleView] with optional leading/trailing content.
 * With a [SheetLargeTitle] in the content, pass [showTitle] = false until it scrolls away.
 */
@Composable
fun LiquidSheetScope.LiquidSheetHeader(
    title: String = "",
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showTitle: Boolean = true,
    titleView: (@Composable () -> Unit)? = null,
) {
    val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, tween(150))
    SubcomposeLayout(
        modifier
            .fillMaxWidth()
            .padding(top = 5.dp, start = 16.dp, end = 16.dp)
            .height(52.dp),
    ) { constraints ->
        val sideConstraints = constraints.copy(
            minWidth = 0,
            maxWidth = constraints.maxWidth / 2,
            minHeight = 0,
        )
        val leadingPlaceable = leading?.let {
            subcompose("leading") { Box(contentAlignment = Alignment.CenterStart) { it() } }
                .first()
                .measure(sideConstraints)
        }
        val trailingPlaceable = trailing?.let {
            subcompose("trailing") { Box(contentAlignment = Alignment.CenterEnd) { it() } }
                .first()
                .measure(sideConstraints)
        }
        val sideWidth = maxOf(leadingPlaceable?.width ?: 0, trailingPlaceable?.width ?: 0)
        val titleConstraints = constraints.copy(
            minWidth = 0,
            maxWidth = (constraints.maxWidth - sideWidth * 2).coerceAtLeast(0),
            minHeight = 0,
        )
        val titlePlaceable = subcompose("title") {
            Box(
                Modifier.fillMaxWidth().graphicsLayer { alpha = titleAlpha },
                contentAlignment = Alignment.Center,
            ) {
                if (titleView != null) {
                    titleView()
                } else {
                    BasicText(
                        title,
                        Modifier.fillMaxWidth(),
                        style = TextStyle(
                            GlassColors.label(),
                            17.sp,
                            FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }.first().measure(titleConstraints)
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        layout(width, height) {
            leadingPlaceable?.placeRelative(0, (height - leadingPlaceable.height) / 2)
            trailingPlaceable?.placeRelative(width - trailingPlaceable.width, (height - trailingPlaceable.height) / 2)
            titlePlaceable.placeRelative((width - titlePlaceable.width) / 2, (height - titlePlaceable.height) / 2)
        }
    }
}

/** Section header of an inset-grouped list (15 pt regular). */
val GroupedSectionTitleStyle: TextStyle = TextStyle(fontSize = 15.sp)

/** Section header of a SwiftUI `Form` in iOS 26 (17 pt semibold). */
val FormSectionTitleStyle: TextStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

/** iOS 26 large navigation title (34 pt bold) at the top of a sheet's scrolling content, under a [LiquidSheetHeader]. */
@Composable
fun SheetLargeTitle(title: String, modifier: Modifier = Modifier) {
    BasicText(
        title,
        modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 4.dp),
        style = TextStyle(GlassColors.label(), 34.sp, FontWeight.Bold),
        maxLines = 1
    )
}

/** Inset-grouped section inside a sheet. Cells are a translucent fill at the medium detent and turn into opaque grouped cells once the sheet passes halfway up, as on iOS 26. */
@Composable
fun LiquidSheetScope.SheetSection(
    title: String?,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = GroupedSectionTitleStyle,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isLightTheme = !isGlassDark()
    val cell = if (isLightTheme) lerpPremultiplied(Color.Black.copy(alpha = 0.05f), Color.White, material)
    else lerpPremultiplied(Color.White.copy(alpha = 0.08f), Color(0xFF2C2C2E), material)
    GroupedSection(title, cell, modifier, titleStyle = titleStyle, content = content)
}

/** Inset-grouped list section (26 dp corners, 15 pt secondary header). */
@Composable
fun GroupedSection(
    title: String?,
    cellColor: Color,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    titleStyle: TextStyle = GroupedSectionTitleStyle,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
        title?.let {
            BasicText(it, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp), style = titleStyle.merge(TextStyle(GlassColors.secondaryLabel())))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedRectangle(26.dp)).background(cellColor), content = content)
    }
}

/** A 50 dp grouped-list row: optional tinted icon, label, optional trailing secondary value. */
@Composable
fun GroupedCell(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    labelColor: Color = GlassColors.label(),
    showSeparator: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    if (showSeparator) {
        Box(Modifier.padding(start = if (icon != null) 54.dp else 16.dp).fillMaxWidth().height(0.5.dp).background(GlassColors.separator()))
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.let {
            GlassIcon(it, GlassColors.accent(), Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
        }
        BasicText(label, Modifier.weight(1f), style = TextStyle(labelColor, 17.sp), maxLines = 1)
        value?.let { BasicText(it, style = TextStyle(GlassColors.secondaryLabel(), 17.sp), maxLines = 1) }
    }
}
