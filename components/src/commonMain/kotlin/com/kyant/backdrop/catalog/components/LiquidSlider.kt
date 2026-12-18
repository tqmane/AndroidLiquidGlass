package com.kyant.backdrop.catalog.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun LiquidSlider(
    value: () -> Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    visibilityThreshold: Float,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassStyle.current
    val isLightTheme = !isGlassDark()
    val accentColor = GlassColors.accent()
    val trackColor =
        if (isLightTheme) Color(0xFF787878).copy(0.2f)
        else Color(0xFF787880).copy(0.36f)

    val trackBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = if (constraints.hasBoundedWidth) constraints.maxWidth.coerceAtLeast(0) else 0
        val safeValueRange = if (valueRange.endInclusive > valueRange.start) {
            valueRange
        } else {
            valueRange.start..(valueRange.start + 1f)
        }
        val safeThreshold = visibilityThreshold.takeIf { it.isFinite() && it > 0f } ?: 0.001f

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var didDrag by remember { mutableStateOf(false) }
        val dampedDragAnimation = remember(animationScope, trackWidth, safeValueRange, safeThreshold) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = value().let { if (it.isFinite()) it.coerceIn(safeValueRange) else safeValueRange.start },
                valueRange = safeValueRange,
                visibilityThreshold = safeThreshold,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {},
                onDragStopped = {
                    if (didDrag) {
                        onValueChange(targetValue.coerceIn(safeValueRange))
                    }
                },
                onDrag = { _, dragAmount ->
                    if (trackWidth <= 0) return@DampedDragAnimation
                    if (!didDrag) {
                        didDrag = dragAmount.x != 0f
                    }
                    val delta = (safeValueRange.endInclusive - safeValueRange.start) * (dragAmount.x / trackWidth)
                    if (!delta.isFinite()) return@DampedDragAnimation
                    onValueChange(
                        if (isLtr) (targetValue + delta).coerceIn(safeValueRange)
                        else (targetValue - delta).coerceIn(safeValueRange)
                    )
                }
            )
        }
        LaunchedEffect(dampedDragAnimation, safeValueRange) {
            snapshotFlow { value() }
                .collectLatest { value ->
                    val clamped = if (value.isFinite()) value.coerceIn(safeValueRange) else safeValueRange.start
                    if (dampedDragAnimation.targetValue != clamped) {
                        dampedDragAnimation.updateValue(clamped)
                    }
                }
        }

        Box(Modifier.layerBackdrop(trackBackdrop)) {
            Box(
                Modifier
                    .clip(Capsule())
                    .background(trackColor)
                    .pointerInput(animationScope, trackWidth, safeValueRange) {
                        detectTapGestures { position ->
                            if (trackWidth <= 0) return@detectTapGestures
                            val delta = (safeValueRange.endInclusive - safeValueRange.start) * (position.x / trackWidth)
                            if (!delta.isFinite()) return@detectTapGestures
                            val targetValue =
                                (if (isLtr) safeValueRange.start + delta
                                else safeValueRange.endInclusive - delta)
                                    .coerceIn(safeValueRange)
                            dampedDragAnimation.animateToValue(targetValue)
                            onValueChange(targetValue)
                        }
                    }
                    .height(6f.dp)
                    .fillMaxWidth()
            )

            Box(
                Modifier
                    .clip(Capsule())
                    .background(accentColor)
                    .height(6f.dp)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val maxTrackWidth = safeSliderTrackWidth(
                            maxWidth = constraints.maxWidth,
                            hasBoundedWidth = constraints.hasBoundedWidth,
                            placeableWidth = placeable.width,
                        )
                        val width = sliderActiveTrackWidth(maxTrackWidth, dampedDragAnimation.progress)
                        layout(width, placeable.height) {
                            placeable.place(0, 0)
                        }
                    }
            )
        }

        Box(
            Modifier
                .graphicsLayer {
                    translationX = sliderThumbTranslationX(
                        trackWidth = trackWidth,
                        thumbWidth = size.width,
                        progress = dampedDragAnimation.progress,
                        isLtr = isLtr,
                    )
                }
                .then(dampedDragAnimation.modifier)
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
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    }
                )
                .size(40f.dp, 24f.dp)
        )
    }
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
