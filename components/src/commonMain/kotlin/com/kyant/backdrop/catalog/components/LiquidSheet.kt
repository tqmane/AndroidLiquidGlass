package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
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
import com.kyant.backdrop.backdrops.emptyBackdrop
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

    /** Sizes the floating bottom sheet to its natural content height, capped to the safe area. */
    data object Intrinsic : SheetDetent()

    companion object {
        val Medium: SheetDetent = Fraction(0.5f)
        val Large: SheetDetent = Fraction(1f)
    }
}

/**
 * iOS 26 sheet (`UISheetPresentationController`). At partial detents the sheet floats inset
 * from the screen edges as a Liquid Glass panel; dragging it to the large detent expands it
 * edge to edge and makes it more opaque. Includes grabber, dimming view, detent snapping with
 * velocity projection and swipe-to-dismiss.
 *
 * Place it last inside a full-size [BoxScope] that also contains the content [backdrop] records.
 *
 * On width >= 600dp it is an iPadOS form sheet whose large detent is [formSheetMaxHeight] tall,
 * capped to the safe area; pass [Dp.Infinity] to fill all the height available.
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
    highlight: Highlight? = glassPanelHighlight(),
    exportBackdrop: Boolean = true,
    cancelable: Boolean = true,
    content: @Composable LiquidSheetScope.() -> Unit,
) {
    BackHandler(visible) {
        if (cancelable) onDismissRequest()
    }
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
            val formSheet = maxWidth >= 600.dp
            val formHeight = with(density) { 366.dp.toPx() }
            val formMargin = with(density) { 24.dp.toPx() }
            // iPadOS form sheet: every detent is centered vertically; large is ~635 pt tall, medium ~366 pt.
            val formMinTop = topInset + formMargin
            // Centered within the safe area, so a taller detent always has a higher top even in a short window.
            val formAvailable = (maxH - formMinTop - formMargin - bottomInset).coerceAtLeast(0f)
            val formLargeHeight = if (formSheetMaxHeight == Dp.Infinity) formAvailable
            else minOf(with(density) { formSheetMaxHeight.toPx() }, formAvailable)

            val activeDetents = remember(detents) {
                detents.ifEmpty { listOf(SheetDetent.Medium) }
            }
            val isIntrinsicOnly = remember(activeDetents) {
                activeDetents.all { it is SheetDetent.Intrinsic }
            }
            var measuredIntrinsicHeight by remember { mutableIntStateOf(0) }
            val floatingInsetPx = if (formSheet) 0 else with(density) { 8.dp.roundToPx() }
            val fullTop = if (!formSheet) {
                maxH - bottomInset - usable
            } else {
                formMinTop + ((formAvailable - formLargeHeight) / 2f).coerceAtLeast(0f)
            }

            // (top, bottom) of each detent, lowest sheet first.
            val bounds = remember(
                activeDetents,
                maxH,
                topInset,
                bottomInset,
                formSheet,
                formLargeHeight,
                measuredIntrinsicHeight,
                floatingInsetPx,
            ) {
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
                        SheetDetent.Intrinsic -> {
                            val h = measuredIntrinsicHeight.toFloat()
                            if (h <= 0f) {
                                maxH to maxH
                            } else if (!formSheet) {
                                (maxH - floatingInsetPx - h).coerceAtLeast(topInset) to maxH
                            } else {
                                val clampedH = minOf(formLargeHeight, h)
                                val top = formMinTop + ((formAvailable - clampedH) / 2f).coerceAtLeast(0f)
                                top to top + clampedH
                            }
                        }
                    }
                }.sortedByDescending { it.first }
            }
            val intrinsicReady = !isIntrinsicOnly || measuredIntrinsicHeight > 0
            val stops = remember(bounds) { bounds.map { it.first } }
            val lowestTop = stops.first()
            val highestTop = stops.last()
            val offsetY = remember { Animatable(maxH) }
            val sheetBackdrop = if (exportBackdrop) rememberLayerBackdrop() else null
            val childBackdrop: Backdrop = sheetBackdrop ?: emptyBackdrop()
            var shown by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            var detentIndex by remember { mutableIntStateOf(0) }
            var dismissVelocity by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(visible, stops, intrinsicReady) {
                if (visible) {
                    if (!shown) detentIndex = 0
                    shown = true
                    if (intrinsicReady) {
                        offsetY.animateTo(stops.getOrElse(detentIndex) { lowestTop }, spring(0.86f, 260f))
                    }
                } else {
                    // iOS 26 slides a dismissed sheet out in ~0.2 s, keeping the speed of a swipe that dismissed it.
                    offsetY.animateTo(maxH, spring(1f, 400f), dismissVelocity.coerceAtLeast(0f))
                    dismissVelocity = 0f
                    shown = false
                }
            }
            if (!shown && !visible) return@BoxWithConstraints

            fun expansionAt(top: Float): Float {
                if (isIntrinsicOnly) return 0f
                val clamped = top.coerceIn(highestTop, lowestTop)
                return if (lowestTop > fullTop + 0.5f) {
                    ((lowestTop - clamped) / (lowestTop - fullTop)).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }

            // Clamped between highestTop and lowestTop so entrance slide-in, downward swipe-to-dismiss,
            // and single-detent rubber-banding never trigger layout re-measurement or outline/shadow churn.
            val clampedTopState = remember(lowestTop, highestTop) {
                derivedStateOf { offsetY.value.coerceIn(highestTop, lowestTop) }
            }
            val expansionState = remember(lowestTop, highestTop, fullTop, isIntrinsicOnly) {
                derivedStateOf { expansionAt(clampedTopState.value) }
            }
            val quantizedCornerRadiusState = remember(expansionState) {
                derivedStateOf {
                    val raw = lerp(36f, 30f, expansionState.value)
                    ((raw * 2f).roundToInt() / 2f).dp
                }
            }
            val contentBottomPadding = if (formSheet) 0.dp else with(density) { bottomInset.toDp() }
            // iOS 26 keeps the translucent material until the sheet passes halfway to the top detent, then fades it
            // opaque in one quick step (and back on the way down); it doesn't follow the finger linearly.
            val material = remember {
                Animatable(if (Snapshot.withoutReadObservation { expansionState.value } >= 0.5f) 1f else 0f)
            }
            LaunchedEffect(material, expansionState) {
                snapshotFlow { expansionState.value >= 0.5f }.collect { opaque ->
                    material.animateTo(if (opaque) 1f else 0f, tween(150))
                }
            }
            val materialState = remember(material) { derivedStateOf { material.value } }

            Box(
                Modifier
                    .fillMaxSize()
                    // Own layer, so the per-frame dim redraw doesn't re-record the page drawn underneath.
                    .graphicsLayer()
                    .drawBehind {
                        if (!intrinsicReady) return@drawBehind
                        val top = offsetY.value
                        val denom = (maxH - lowestTop).coerceAtLeast(1f)
                        val presence = ((maxH - top) / denom).coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = lerp(0.14f, 0.3f, expansionAt(top)) * presence))
                    }
                    .clickable(interactionSource = null, indication = null) {
                        if (cancelable) currentOnDismiss()
                    }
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
                if (cancelable && projected > lowestTop + (maxH - lowestTop) * 0.42f) {
                    dismissVelocity = velocity
                    currentOnDismiss()
                } else {
                    val target = stops.minBy { abs(it - projected) }
                    detentIndex = stops.indexOf(target)
                    // iOS 26 reaches a released detent in ~0.15 s, overshooting it slightly before settling.
                    offsetY.animateTo(target, spring(0.8f, 400f), velocity)
                }
            }
            val draggableState = rememberDraggableState { delta ->
                val top = currentTop()
                val target = top + delta
                val damped = when {
                    target < highestTop -> top + delta * 0.22f
                    !cancelable && target > lowestTop -> top + delta * 0.22f
                    else -> target
                }
                dragTo(damped)
            }

            val nestedScroll = remember(stops, cancelable) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        val top = currentTop()
                        if (available.y >= 0f || top <= highestTop) return Offset.Zero
                        val next = maxOf(highestTop, top + available.y)
                        dragTo(next)
                        return Offset(0f, next - top)
                    }

                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                        val top = currentTop()
                        val delta = if (cancelable) available.y else available.y * 0.22f
                        dragTo(top + delta)
                        return Offset(0f, available.y)
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        if (stops.any { abs(it - currentTop()) < 0.5f }) {
                            dragTop[0] = Float.NaN
                            return Velocity.Zero
                        }
                        settle(available.y)
                        return available
                    }
                }
            }

            Column(
                modifier
                    .semantics {
                        paneTitle = title
                        if (cancelable) {
                            dismiss { currentOnDismiss(); true }
                        }
                    }
                    .layout { measurable, constraints ->
                        if (isIntrinsicOnly) {
                            val inset = floatingInsetPx
                            val width = if (formSheet) {
                                minOf(580.dp.roundToPx(), constraints.maxWidth)
                            } else {
                                (constraints.maxWidth - inset * 2).coerceAtLeast(0)
                            }
                            val maxSheetHeight = if (formSheet) {
                                formLargeHeight.roundToInt().coerceAtLeast(0)
                            } else {
                                (maxH - topInset - inset).roundToInt().coerceAtLeast(0)
                            }
                            val placeable = measurable.measure(
                                Constraints(
                                    minWidth = width,
                                    maxWidth = width,
                                    minHeight = 0,
                                    maxHeight = maxSheetHeight,
                                )
                            )
                            if (measuredIntrinsicHeight != placeable.height) {
                                measuredIntrinsicHeight = placeable.height
                            }
                            layout(constraints.maxWidth, placeable.height) {
                                val y = if (measuredIntrinsicHeight > 0 && lowestTop < maxH) {
                                    offsetY.value.roundToInt()
                                } else {
                                    constraints.maxHeight
                                }
                                placeable.place((constraints.maxWidth - width) / 2, y)
                            }
                        } else {
                            val sizeTop = clampedTopState.value
                            val e = expansionAt(sizeTop)
                            val inset = if (formSheet) 0 else lerp(8f, 0f, e).dp.roundToPx()
                            val sheetBottom = lerp(bounds.first().second, bounds.last().second, e)
                            val height = ((sheetBottom - sizeTop).roundToInt() - inset).coerceAtLeast(0)
                            val width = if (formSheet) {
                                minOf(580.dp.roundToPx(), constraints.maxWidth)
                            } else {
                                (constraints.maxWidth - inset * 2).coerceAtLeast(0)
                            }
                            val placeable = measurable.measure(Constraints.fixed(width, height))
                            layout(constraints.maxWidth, height) {
                                placeable.place((constraints.maxWidth - width) / 2, offsetY.value.roundToInt())
                            }
                        }
                    }
                    .liquidGlassPanelDeferred(
                        backdrop = backdrop,
                        shape = { RoundedRectangle(quantizedCornerRadiusState.value) },
                        containerColor = {
                            if (isLightTheme) {
                                lerpPremultiplied(Color(0xFFFAFAFA).copy(alpha = 0.64f), Color(0xFFF2F2F7), materialState.value)
                            } else {
                                lerpPremultiplied(Color(0xFF28282A).copy(alpha = 0.74f), Color(0xFF1C1C1E), materialState.value)
                            }
                        },
                        blurRadius = { lerp(12f, 24f, materialState.value).dp },
                        exportedBackdrop = sheetBackdrop,
                        highlightStyle = highlight,
                    )
                    .clickable(interactionSource = null, indication = null) {}
                    .draggable(
                        draggableState,
                        Orientation.Vertical,
                        onDragStopped = { velocity -> settle(velocity) }
                    )
                    .nestedScroll(nestedScroll)
            ) {
                // The glass behind is filtered on GPU while the sheet slides; the content keeps its own offscreen
                // layer, so its rows, clips and icons are rasterized once and only composited as the sheet moves.
                Column(
                    Modifier
                        .then(if (isIntrinsicOnly) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                        .padding(bottom = contentBottomPadding)
                        .consumeWindowInsets(PaddingValues(bottom = contentBottomPadding))
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    if (showGrabber) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .align(Alignment.CenterHorizontally)
                                .size(36.dp, 5.dp)
                                .clip(Capsule())
                                .background(
                                    if (isLightTheme) Color(0xFF3C3C43).copy(alpha = 0.3f)
                                    else Color(0xFFEBEBF5).copy(alpha = 0.36f)
                                )
                        )
                    }
                    val sheetScope = remember(this, childBackdrop, formSheet, expansionState) {
                        LiquidSheetScope(this, childBackdrop, expansionState, materialState, formSheet)
                    }
                    CompositionLocalProvider(LocalGlassBackdrop provides childBackdrop) {
                        sheetScope.content()
                    }
                }
            }
        }
    }
}

/**
 * Docked floating Liquid Glass bottom action sheet (`UIAlertController.Style.BottomSheet`):
 * renders a grabber, optional title/message header, scrollable capsule action pills (with an
 * optional prominent accent primary action and leading SF Symbol icons), and a separated Cancel pill
 * inside a single pure-Compose [LiquidSheet] with zero nested `AndroidView` or per-button shader overhead.
 */
@Composable
fun BoxScope.LiquidActionBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    title: String?,
    message: String?,
    actions: List<AlertAction>,
    modifier: Modifier = Modifier,
    showGrabber: Boolean = true,
    cancelable: Boolean = true,
) {
    val primaryActions = remember(actions) {
        actions.filter { it.style != AlertActionStyle.Cancel }
    }
    val cancelActions = remember(actions) {
        actions.filter { it.style == AlertActionStyle.Cancel }
    }
    val onAction: (AlertAction) -> Unit = { action ->
        action.onClick()
        if (action.dismissOnClick) onDismissRequest()
    }

    LiquidSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        modifier = modifier,
        detents = listOf(SheetDetent.Intrinsic),
        showGrabber = showGrabber,
        title = title?.takeIf { it.isNotBlank() } ?: "Actions",
        exportBackdrop = false,
        cancelable = cancelable,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp)
        ) {
            if (!title.isNullOrBlank() || !message.isNullOrBlank()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 14.dp)
                ) {
                    if (!title.isNullOrBlank()) {
                        BasicText(
                            title,
                            Modifier.fillMaxWidth(),
                            style = TextStyle(
                                color = GlassColors.label(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Start,
                            ),
                        )
                    }
                    if (!message.isNullOrBlank()) {
                        if (!title.isNullOrBlank()) Spacer(Modifier.height(3.dp))
                        BasicText(
                            message,
                            Modifier.fillMaxWidth(),
                            style = TextStyle(
                                color = GlassColors.secondaryLabel(),
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Start,
                            ),
                        )
                    }
                }
            }

            if (primaryActions.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    primaryActions.forEach { action ->
                        BottomSheetActionPill(
                            action = action,
                            modifier = Modifier.fillMaxWidth(),
                            onAction = onAction,
                        )
                    }
                }
            }

            if (cancelActions.isNotEmpty()) {
                if (primaryActions.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cancelActions.forEach { action ->
                        BottomSheetActionPill(
                            action = action,
                            modifier = Modifier.fillMaxWidth(),
                            onAction = onAction,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomSheetActionPill(
    action: AlertAction,
    modifier: Modifier,
    onAction: (AlertAction) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val isLight = !isGlassDark()
    val preferred = action.style == AlertActionStyle.Preferred
    val background = when {
        preferred -> GlassColors.accent()
        isLight -> Color.Black.copy(alpha = 0.06f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val rimColor = when {
        preferred -> Color.White.copy(alpha = 0.24f)
        isLight -> Color.Black.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val textColor = when (action.style) {
        AlertActionStyle.Preferred -> Color.White
        AlertActionStyle.Destructive -> GlassColors.destructive()
        else -> GlassColors.label()
    }
    val capsuleShape = remember { Capsule() }
    Box(
        modifier
            .height(52.dp)
            .graphicsLayer {
                val s = if (pressed && action.enabled) 0.985f else 1f
                scaleX = s
                scaleY = s
                alpha = if (action.enabled) 1f else 0.42f
            }
            .clip(capsuleShape)
            .background(background)
            .then(
                if (pressed && action.enabled) {
                    Modifier.background(
                        if (isLight && !preferred) Color.Black.copy(alpha = 0.06f)
                        else Color.White.copy(alpha = 0.14f)
                    )
                } else {
                    Modifier
                }
            )
            .border(0.5.dp, rimColor, capsuleShape)
            .semantics {
                if (action.checked) selected = true
                if (!action.enabled) disabled()
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = action.enabled,
                role = Role.Button,
            ) { onAction(action) },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (action.checked) {
                GlassIcon(GlassIcons.Check, textColor, Modifier.size(18.dp))
            }
            action.image?.let {
                Image(it, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(textColor))
            }
            BasicText(
                action.title,
                style = TextStyle(
                    color = textColor,
                    fontSize = 16.sp,
                    fontWeight = if (preferred || action.style == AlertActionStyle.Cancel || action.checked) {
                        FontWeight.SemiBold
                    } else {
                        FontWeight.Medium
                    },
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
 * iOS 26 sheet navigation header: centered 17 pt semibold title with optional leading/trailing glass buttons; pass neither
 * for a title-only sheet. With a [SheetLargeTitle] in the content, pass [showTitle] = false until it scrolls away.
 */
@Composable
fun LiquidSheetScope.LiquidSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showTitle: Boolean = true,
) {
    val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, tween(150))
    Box(modifier.fillMaxWidth().padding(top = 5.dp, start = 16.dp, end = 16.dp).height(52.dp)) {
        leading?.let { Box(Modifier.align(Alignment.CenterStart)) { it() } }
        BasicText(
            title,
            Modifier.align(Alignment.Center).padding(horizontal = 56.dp).graphicsLayer { alpha = titleAlpha },
            style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
            maxLines = 1
        )
        trailing?.let { Box(Modifier.align(Alignment.CenterEnd)) { it() } }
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
    else Color(0xFF2C2C2E)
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
