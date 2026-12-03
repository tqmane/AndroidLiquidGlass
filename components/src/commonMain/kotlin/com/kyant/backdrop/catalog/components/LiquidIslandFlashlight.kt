package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val FlashlightCore = Color(0xFFFFFFFF)
private val FlashlightBeam = Color(0xFFD6DCFF)
private val FlashlightViolet = Color(0xFF9AA7FF)

/**
 * Authentic iOS 26 Dynamic Island flashlight control:
 * - Drag vertically to adjust brightness, horizontally to adjust beam spread.
 * - Tap the flashlight body to toggle power on/off (restoring previous brightness).
 * - Renders volumetric beam bloom, glowing emitter lens, dotted max-reach arc, and active arc indicator.
 */
@Composable
fun LiquidIslandFlashlight(
    source: FlashlightSource,
    modifier: Modifier = Modifier,
) {
    val rawBrightness = source.brightness
    val rawBeam = source.beamWidth
    val brightness by animateFloatAsState(rawBrightness, spring(dampingRatio = 0.84f, stiffness = 500f))
    val beam by animateFloatAsState(rawBeam, spring(dampingRatio = 0.84f, stiffness = 500f))
    var lastNonZeroBrightness by remember { mutableFloatStateOf(if (rawBrightness > 0.05f) rawBrightness else 0.72f) }
    if (rawBrightness > 0.05f) lastNonZeroBrightness = rawBrightness

    val onBrightness: (Float) -> Unit = source::adjustBrightness
    val onBeam: (Float) -> Unit = { if (source.supportsBeamWidth) source.adjustBeamWidth(it) }
    val currentBrightness by rememberUpdatedState(rawBrightness)
    val currentBeam by rememberUpdatedState(rawBeam)

    Canvas(
        modifier
            .semantics {
                contentDescription = "Flashlight"
                progressBarRangeInfo = ProgressBarRangeInfo(rawBrightness, 0f..1f)
                setProgress { onBrightness(it.coerceIn(0f, 1f)); true }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    // Tapping the lower flashlight body toggles power like iOS
                    if (tapOffset.y >= size.height * 0.62f) {
                        if (currentBrightness > 0f) onBrightness(0f) else onBrightness(lastNonZeroBrightness)
                    }
                }
            }
            .pointerInput(Unit) {
                var b = 0f
                var w = 0f
                detectDragGestures(onDragStart = { b = currentBrightness; w = currentBeam }) { change, drag ->
                    change.consume()
                    b = (b - drag.y / (size.height * 0.58f)).coerceIn(0f, 1f)
                    w = (w + drag.x / (size.width * 0.76f)).coerceIn(0f, 1f)
                    onBrightness(b)
                    onBeam(w)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val emitterOrigin = Offset(w / 2f, h * 0.69f)
        val rMax = h * 0.45f
        val rBeam = rMax * (0.38f + 0.48f * brightness)
        val maxDeg = 52f
        val beamDeg = 17f + 28f * beam

        fun pointOnArc(deg: Float, radius: Float): Offset {
            val rad = deg * (PI.toFloat() / 180f)
            return Offset(emitterOrigin.x + radius * sin(rad), emitterOrigin.y - radius * cos(rad))
        }

        // 1. Volumetric multi-wedge light cone & emitter bloom
        if (brightness > 0.005f) {
            repeat(16) { k ->
                val t = k / 15f
                val spread = beamDeg * (0.52f + 0.85f * t)
                val reach = rBeam * (1.14f + 0.28f * t)
                val cone = Path().apply {
                    moveTo(emitterOrigin.x, emitterOrigin.y)
                    arcTo(
                        Rect(emitterOrigin.x - reach, emitterOrigin.y - reach, emitterOrigin.x + reach, emitterOrigin.y + reach),
                        -90f - spread,
                        2f * spread,
                        false,
                    )
                    close()
                }
                val layerAlpha = (1f - t * 0.72f) * 0.14f * brightness
                drawPath(
                    path = cone,
                    brush = Brush.radialGradient(
                        0f to FlashlightCore.copy(alpha = layerAlpha * 1.6f),
                        0.45f to FlashlightBeam.copy(alpha = layerAlpha),
                        0.82f to FlashlightViolet.copy(alpha = layerAlpha * 0.4f),
                        1f to Color.Transparent,
                        center = emitterOrigin,
                        radius = reach,
                    ),
                )
            }

            // Intense warm-white LED hotspot right above flashlight bezel
            val hotspotR = h * 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to FlashlightCore.copy(alpha = 0.88f * brightness),
                    0.35f to FlashlightBeam.copy(alpha = 0.42f * brightness),
                    1f to Color.Transparent,
                    center = emitterOrigin,
                    radius = hotspotR,
                ),
                radius = hotspotR,
                center = emitterOrigin,
            )
        }

        // 2. Dotted outer maximum-reach boundary arc
        var deg = -maxDeg
        while (deg <= maxDeg + 0.1f) {
            val edgeFade = 1f - 0.35f * (kotlin.math.abs(deg) / maxDeg)
            drawCircle(
                color = Color.White.copy(alpha = 0.38f * edgeFade),
                radius = 1.15.dp.toPx(),
                center = pointOnArc(deg, rMax),
            )
            deg += 4f
        }

        // 3. Active beam arc with luminous glow + crisp white core
        val arcTopLeft = Offset(emitterOrigin.x - rBeam, emitterOrigin.y - rBeam)
        val arcSize = Size(2f * rBeam, 2f * rBeam)
        if (brightness > 0.01f) {
            drawArc(
                color = FlashlightBeam.copy(alpha = 0.36f * brightness),
                startAngle = -90f - beamDeg,
                sweepAngle = 2f * beamDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        drawArc(
            color = if (brightness > 0.01f) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.28f),
            startAngle = -90f - beamDeg,
            sweepAngle = 2f * beamDeg,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
        )

        // 4. Sun glyph indicator beside trailing beam edge
        val sun = pointOnArc(beamDeg + 14f, rBeam.coerceAtLeast(rMax * 0.42f))
        val sunAlpha = if (brightness > 0.01f) 0.82f else 0.38f
        drawCircle(Color.White.copy(alpha = sunAlpha), 3.6.dp.toPx(), sun, style = Stroke(1.3.dp.toPx()))
        repeat(8) { k ->
            val a = k * PI.toFloat() / 4f
            val inner = sun + Offset(cos(a), sin(a)) * 5.6.dp.toPx()
            val outer = sun + Offset(cos(a), sin(a)) * 7.6.dp.toPx()
            drawLine(Color.White.copy(alpha = sunAlpha), inner, outer, strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
        }

        // 5. Detailed iOS Flashlight Hardware Silhouette (glowing lens + tapered neck + power switch pill)
        val isOn = brightness > 0.01f
        val headW = 30.dp.toPx()
        val bodyW = 18.dp.toPx()
        val topY = emitterOrigin.y + 8.dp.toPx()

        if (isOn) {
            drawRoundRect(
                color = FlashlightCore.copy(alpha = (0.5f + 0.5f * brightness).coerceIn(0f, 1f)),
                topLeft = Offset(emitterOrigin.x - headW * 0.44f, topY - 2.5.dp.toPx()),
                size = Size(headW * 0.88f, 3.dp.toPx()),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
            )
        }

        val metalBrush = Brush.horizontalGradient(
            listOf(
                if (isOn) Color(0xFFB8C0E8) else Color(0xFF5A5A60),
                if (isOn) Color(0xFFF2F4FF) else Color(0xFF8E8E95),
                if (isOn) Color(0xFFAAB3DC) else Color(0xFF525258),
            ),
            startX = emitterOrigin.x - headW / 2f,
            endX = emitterOrigin.x + headW / 2f,
        )

        drawRoundRect(
            brush = metalBrush,
            topLeft = Offset(emitterOrigin.x - headW / 2f, topY),
            size = Size(headW, 6.5.dp.toPx()),
            cornerRadius = CornerRadius(2.2.dp.toPx()),
        )

        val neckTop = topY + 8.dp.toPx()
        val neckBottom = neckTop + 11.dp.toPx()
        drawPath(
            path = Path().apply {
                moveTo(emitterOrigin.x - headW / 2f, neckTop)
                lineTo(emitterOrigin.x + headW / 2f, neckTop)
                lineTo(emitterOrigin.x + bodyW / 2f, neckBottom)
                lineTo(emitterOrigin.x - bodyW / 2f, neckBottom)
                close()
            },
            brush = metalBrush,
        )

        val stemTop = neckBottom - 1.dp.toPx()
        val stemH = 40.dp.toPx()
        drawRoundRect(
            brush = metalBrush,
            topLeft = Offset(emitterOrigin.x - bodyW / 2f, stemTop),
            size = Size(bodyW, stemH),
            cornerRadius = CornerRadius(5.dp.toPx()),
        )

        // Power slider pill in the center of the flashlight handle
        val switchSlotW = 5.5.dp.toPx()
        val switchSlotH = 14.dp.toPx()
        val slotTop = stemTop + 9.dp.toPx()
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(emitterOrigin.x - switchSlotW / 2f, slotTop),
            size = Size(switchSlotW, switchSlotH),
            cornerRadius = CornerRadius(switchSlotW / 2f),
        )
        val knobY = if (isOn) slotTop + 1.dp.toPx() else slotTop + switchSlotH - switchSlotW - 1.dp.toPx()
        drawCircle(
            color = if (isOn) Color(0xFF4CD964) else Color(0xFFD1D1D6),
            radius = (switchSlotW - 1.4.dp.toPx()) / 2f,
            center = Offset(emitterOrigin.x, knobY + switchSlotW / 2f - 0.7.dp.toPx()),
        )
    }
}
