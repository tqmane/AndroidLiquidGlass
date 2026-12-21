package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.DampedDragAnimation
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LiquidSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minimumTrackTintColor: Color = Color.Unspecified,
    maximumTrackTintColor: Color = Color.Unspecified,
    thumbTintColor: Color = Color.Unspecified,
    thumbless: Boolean = false,
    numberOfTicks: Int = 0,
    neutralValue: Float? = null,
    allowsTickValuesOnly: Boolean = true,
    enabledRange: ClosedFloatingPointRange<Float>? = null,
) {
    val glass = LocalLiquidGlassStyle.current
    val isLightTheme = !isGlassDark()
    val accentColor = minimumTrackTintColor.takeIf { it != Color.Unspecified } ?: GlassColors.accent()
    val trackColor =
        maximumTrackTintColor.takeIf { it != Color.Unspecified }
            ?: if (isLightTheme) Color(0xFF787878).copy(0.2f)
            else Color(0xFF787880).copy(0.36f)
    val resolvedTrackColor = if (enabled) trackColor else {
        if (isLightTheme) Color(0xFF787878).copy(alpha = 0.12f) else Color(0xFF787880).copy(alpha = 0.2f)
    }
    val resolvedAccentColor = if (enabled) accentColor else accentColor.copy(alpha = accentColor.alpha * 0.5f)
    val resolvedThumbColor = thumbTintColor.takeIf { it != Color.Unspecified } ?: Color.White

    val trackBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier.fillMaxWidth().graphicsLayer { alpha = if (enabled) 1f else 0.65f },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = if (constraints.hasBoundedWidth) constraints.maxWidth.coerceAtLeast(0) else 0
        val safeValueRange = if (valueRange.endInclusive > valueRange.start) {
            valueRange
        } else {
            valueRange.start..(valueRange.start + 1f)
        }
        val safeEnabledRange = enabledRange?.let {
            val lower = it.start.coerceIn(safeValueRange)
            val upper = it.endInclusive.coerceIn(safeValueRange)
            if (lower <= upper) lower..upper else safeValueRange
        } ?: safeValueRange
        val safeThreshold = visibilityThreshold.takeIf { it.isFinite() && it > 0f } ?: 0.001f

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var didDrag by remember { mutableStateOf(false) }
        var lastTickIndex by remember { mutableIntStateOf(-1) }
        var tickBump by remember { mutableStateOf(false) }
        val detentScale by animateFloatAsState(
            if (tickBump) 1.12f else 1f,
            spring(dampingRatio = 0.55f, stiffness = 700f),
        )
        fun resolvedValue(next: Float): Float {
            val clamped = next.coerceIn(safeEnabledRange)
            return if (allowsTickValuesOnly) {
                snapSliderValueToTick(clamped, safeValueRange, numberOfTicks).coerceIn(safeEnabledRange)
            } else {
                clamped
            }
        }
        fun publishValue(next: Float) {
            val resolved = resolvedValue(next)
            if (allowsTickValuesOnly && numberOfTicks > 1) {
                val tickIndex = sliderTickIndex(resolved, safeValueRange, numberOfTicks)
                if (lastTickIndex >= 0 && lastTickIndex != tickIndex) {
                    tickBump = true
                    animationScope.launch {
                        delay(70)
                        tickBump = false
                    }
                }
                lastTickIndex = tickIndex
            }
            onValueChange(resolved)
        }
        val dampedDragAnimation = remember(
            animationScope,
            trackWidth,
            safeValueRange,
            safeEnabledRange,
            safeThreshold,
            numberOfTicks,
            allowsTickValuesOnly,
            isLtr,
        ) {
            var rawDragValue = value().let { if (it.isFinite()) it else safeValueRange.start }
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = value().let { if (it.isFinite()) resolvedValue(it) else safeValueRange.start },
                valueRange = safeValueRange,
                visibilityThreshold = safeThreshold,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {
                    didDrag = false
                    rawDragValue = value().let { if (it.isFinite()) it.coerceIn(safeEnabledRange) else safeEnabledRange.start }
                    lastTickIndex = if (numberOfTicks > 1) {
                        sliderTickIndex(value(), safeValueRange, numberOfTicks)
                    } else {
                        -1
                    }
                },
                onDragStopped = {
                    if (didDrag) {
                        publishValue(targetValue)
                    }
                },
                onDrag = { _, dragAmount ->
                    if (trackWidth <= 0) return@DampedDragAnimation
                    if (!didDrag) {
                        didDrag = dragAmount.x != 0f
                    }
                    val delta = (safeValueRange.endInclusive - safeValueRange.start) * (dragAmount.x / trackWidth)
                    if (!delta.isFinite()) return@DampedDragAnimation
                    rawDragValue = accumulateSliderDragValue(
                        rawDragValue,
                        if (isLtr) delta else -delta,
                        safeEnabledRange,
                    )
                    publishValue(rawDragValue)
                }
            )
        }
        LaunchedEffect(dampedDragAnimation, safeValueRange, safeEnabledRange, numberOfTicks, allowsTickValuesOnly) {
            snapshotFlow { value() }
                .collectLatest { value ->
                    val clamped = if (value.isFinite()) resolvedValue(value) else safeValueRange.start
                    if (dampedDragAnimation.targetValue != clamped) {
                        dampedDragAnimation.updateValue(clamped)
                    }
                }
        }

        Box(Modifier.layerBackdrop(trackBackdrop)) {
            Box(
                Modifier
                    .clip(Capsule())
                    .background(resolvedTrackColor)
                    .pointerInput(enabled, animationScope, trackWidth, safeValueRange, safeEnabledRange, numberOfTicks, allowsTickValuesOnly) {
                        if (!enabled) return@pointerInput
                        detectTapGestures { position ->
                            if (trackWidth <= 0) return@detectTapGestures
                            val delta = (safeValueRange.endInclusive - safeValueRange.start) * (position.x / trackWidth)
                            if (!delta.isFinite()) return@detectTapGestures
                            val targetValue = resolvedValue(
                                (if (isLtr) safeValueRange.start + delta
                                else safeValueRange.endInclusive - delta)
                                    .coerceIn(safeValueRange),
                            )
                            dampedDragAnimation.animateToValue(targetValue)
                            publishValue(targetValue)
                        }
                    }
                    .pointerInput(enabled, thumbless, trackWidth, safeValueRange, safeEnabledRange, numberOfTicks, allowsTickValuesOnly) {
                        if (!enabled || !thumbless) return@pointerInput
                        var dragValue = value()
                        detectHorizontalDragGestures(
                            onDragStart = { dragValue = value() },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                if (trackWidth <= 0) return@detectHorizontalDragGestures
                                val delta = (safeValueRange.endInclusive - safeValueRange.start) *
                                    dragAmount / trackWidth
                                dragValue = resolvedValue(if (isLtr) dragValue + delta else dragValue - delta)
                                publishValue(dragValue)
                            },
                        )
                    }
                    .height(if (thumbless) 12.dp else 6.dp)
                    .fillMaxWidth()
            )

            Canvas(
                Modifier
                    .height(if (thumbless) 12.dp else 6.dp)
                    .fillMaxWidth()
            ) {
                val totalSpan = (safeValueRange.endInclusive - safeValueRange.start).coerceAtLeast(0.0001f)
                val progress = dampedDragAnimation.progress.coerceIn(0f, 1f)
                val neutralProgress = neutralValue?.let {
                    ((it.coerceIn(safeValueRange) - safeValueRange.start) / totalSpan).coerceIn(0f, 1f)
                } ?: 0f
                val startProgress = minOf(progress, neutralProgress)
                val endProgress = maxOf(progress, neutralProgress)
                val startX = size.width * startProgress
                val activeWidth = size.width * (endProgress - startProgress)
                if (activeWidth > 0f) {
                    drawRoundRect(
                        color = resolvedAccentColor,
                        topLeft = Offset(startX, 0f),
                        size = Size(activeWidth, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
        }

        if (enabledRange != null) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp),
            ) {
                val span = (safeValueRange.endInclusive - safeValueRange.start).coerceAtLeast(0.0001f)
                val lower = (safeEnabledRange.start - safeValueRange.start) / span
                val upper = (safeEnabledRange.endInclusive - safeValueRange.start) / span
                val mask = if (isLightTheme) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.1f)
                if (lower > 0f) drawRect(mask, size = Size(size.width * lower, size.height))
                if (upper < 1f) {
                    drawRect(
                        mask,
                        topLeft = Offset(size.width * upper, 0f),
                        size = Size(size.width * (1f - upper), size.height),
                    )
                }
            }
        }

        if (numberOfTicks > 0) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp),
            ) {
                val count = numberOfTicks.coerceAtLeast(1)
                val radius = 1.5.dp.toPx()
                val dotY = (size.height - 4.dp.toPx()).coerceAtLeast(radius)
                repeat(count) { index ->
                    val fraction = if (count == 1) 0.5f else index.toFloat() / (count - 1)
                    drawCircle(
                        Color(0xFF8E8E93).copy(alpha = if (enabled) 0.72f else 0.35f),
                        radius,
                        Offset(size.width * fraction, dotY),
                    )
                }
            }
        }

        if (!thumbless) Box(
            Modifier
                .graphicsLayer {
                    translationX = sliderThumbTranslationX(
                        trackWidth = trackWidth,
                        thumbWidth = size.width,
                        progress = dampedDragAnimation.progress,
                        isLtr = isLtr,
                    )
                }
                .then(if (enabled) dampedDragAnimation.modifier else Modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val scaleX = lerp(2f / 3f, 1f, progress)
                            val scaleY = lerp(0f, 1f, progress)
                            scale(scaleX, scaleY) {
                                drawBackdrop()
                            }
                        }
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur((8f.dp.toPx() * (1f - progress)) * glass.blur)
                        lens(
                            (10f.dp.toPx() * progress) * glass.refraction,
                            (14f.dp.toPx() * progress) * glass.refraction,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 4f.dp,
                            color = Color.Black.copy(alpha = 0.05f)
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 4f.dp * progress,
                            alpha = progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX * detentScale
                        scaleY = dampedDragAnimation.scaleY * detentScale
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(resolvedThumbColor.copy(alpha = (1f - progress) * if (enabled) 1f else 0.5f))
                    }
                )
                .size(40f.dp, 24f.dp)
        )
    }
}

internal fun snapSliderValueToTick(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    numberOfTicks: Int,
): Float {
    if (numberOfTicks <= 1 || range.endInclusive <= range.start) return value.coerceIn(range)
    val span = range.endInclusive - range.start
    val index = ((value.coerceIn(range) - range.start) / span * (numberOfTicks - 1))
        .roundToInt()
        .coerceIn(0, numberOfTicks - 1)
    return range.start + span * index / (numberOfTicks - 1)
}

internal fun accumulateSliderDragValue(
    rawValue: Float,
    delta: Float,
    range: ClosedFloatingPointRange<Float>,
): Float = (rawValue + delta).coerceIn(range)

private fun sliderTickIndex(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    numberOfTicks: Int,
): Int {
    if (numberOfTicks <= 1 || range.endInclusive <= range.start) return 0
    return (((value.coerceIn(range) - range.start) / (range.endInclusive - range.start)) * (numberOfTicks - 1))
        .roundToInt()
        .coerceIn(0, numberOfTicks - 1)
}

internal fun safeSliderTrackWidth(maxWidth: Int, hasBoundedWidth: Boolean, placeableWidth: Int): Int =
    if (hasBoundedWidth) maxWidth.coerceAtLeast(0) else placeableWidth.coerceAtLeast(0)

internal fun sliderActiveTrackWidth(trackWidth: Int, progress: Float): Int {
    if (trackWidth <= 0 || !progress.isFinite()) return 0
    return (trackWidth * progress.coerceIn(0f, 1f)).fastRoundToInt().coerceIn(0, trackWidth)
}

internal fun sliderThumbTranslationX(trackWidth: Int, thumbWidth: Float, progress: Float, isLtr: Boolean): Float {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val minOffset = -thumbWidth / 4f
    val maxOffset = (trackWidth - thumbWidth * 3f / 4f).coerceAtLeast(minOffset)
    return ((-thumbWidth / 2f + trackWidth * safeProgress).coerceIn(minOffset, maxOffset)) *
        if (isLtr) 1f else -1f
}
