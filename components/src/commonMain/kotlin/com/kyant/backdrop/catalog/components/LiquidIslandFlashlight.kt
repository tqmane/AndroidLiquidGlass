package com.kyant.backdrop.catalog.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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

private val FlashlightBeam = Color(0xFFD2D2F7)

/**
 * The iOS 26 flashlight control, for [LiquidDynamicIsland]'s expanded content: drag up/down for brightness, sideways for beam width.
 * The dotted arc is the farthest reach, the solid arc the current beam, with a cone of light under it.
 */
@Composable
fun LiquidIslandFlashlight(
    source: FlashlightSource,
    modifier: Modifier = Modifier,
) {
    val brightness = source.brightness
    val beam = source.beamWidth
    val onBrightness: (Float) -> Unit = source::adjustBrightness
    val onBeam: (Float) -> Unit = { if (source.supportsBeamWidth) source.adjustBeamWidth(it) }
    val currentBrightness by rememberUpdatedState(brightness)
    val currentBeam by rememberUpdatedState(beam)
    Canvas(
        modifier
            .semantics {
                contentDescription = "Flashlight"
                progressBarRangeInfo = ProgressBarRangeInfo(brightness, 0f..1f)
                setProgress { onBrightness(it.coerceIn(0f, 1f)); true }
            }
            .pointerInput(Unit) {
                // Accumulate the drag locally: an on/off torch snaps brightness back to 1, so per-event deltas would never reach 0.
                var b = 0f
                var w = 0f
                detectDragGestures(onDragStart = { b = currentBrightness; w = currentBeam }) { change, drag ->
                    change.consume()
                    b = (b - drag.y / (size.height * 0.6f)).coerceIn(0f, 1f)
                    w = (w + drag.x / (size.width * 0.8f)).coerceIn(0f, 1f)
                    onBrightness(b)
                    onBeam(w)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val o = Offset(w / 2, h * 0.68f)
        val rMax = h * 0.43f
        val rBeam = rMax * (0.42f + 0.3f * brightness)
        val maxDeg = 50f
        val beamDeg = 20f + 26f * beam
        fun at(deg: Float, r: Float): Offset {
            val a = deg * (PI.toFloat() / 180f)
            return Offset(o.x + r * sin(a), o.y - r * cos(a))
        }
        // Soft cone of light: stacked wedges fade its edges like the iOS bloom.
        if (brightness > 0f) {
            repeat(12) { k ->
                val spread = beamDeg * (0.6f + 0.09f * k)
                val reach = rBeam * (1.2f + 0.03f * k)
                val cone = Path().apply {
                    moveTo(o.x, o.y)
                    arcTo(Rect(o, reach), -90f - spread, 2 * spread, false)
                    close()
                }
                drawPath(cone, Brush.radialGradient(listOf(FlashlightBeam.copy(alpha = 0.32f * brightness), FlashlightBeam.copy(alpha = 0.1f * brightness), Color.Transparent), o, reach))
            }
            drawCircle(Brush.radialGradient(listOf(FlashlightBeam.copy(alpha = 0.75f * brightness), FlashlightBeam.copy(alpha = 0.2f * brightness), Color.Transparent), o, h * 0.16f), h * 0.16f, o)
        }
        // Farthest reach.
        var deg = -maxDeg
        while (deg <= maxDeg + 0.1f) {
            drawCircle(Color.White.copy(alpha = 0.5f), 1.2.dp.toPx(), at(deg, rMax))
            deg += 4.2f
        }
        // Current beam.
        drawArc(
            FlashlightBeam.copy(alpha = if (brightness > 0f) 0.95f else 0.35f), -90f - beamDeg, 2 * beamDeg, false,
            Offset(o.x - rBeam, o.y - rBeam), Size(2 * rBeam, 2 * rBeam), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        )
        // Brightness mark just past the beam's trailing end.
        val sun = at(beamDeg + 16f, rBeam * 0.72f)
        drawCircle(Color.White.copy(alpha = 0.75f), 4.dp.toPx(), sun, style = Stroke(1.2.dp.toPx()))
        repeat(8) { k ->
            val a = k * PI.toFloat() / 4f
            drawCircle(Color.White.copy(alpha = 0.75f), 1.dp.toPx(), sun + Offset(cos(a), sin(a)) * 7.5.dp.toPx())
        }
        // Flashlight: a head band over a slim rounded body.
        val bodyColor = if (brightness > 0f) FlashlightBeam else Color(0xFF8E8E93)
        val headW = 26.dp.toPx()
        val top = o.y + 10.dp.toPx()
        drawRoundRect(bodyColor, Offset(o.x - headW / 2, top), Size(headW, 6.dp.toPx()), CornerRadius(2.dp.toPx()))
        val bodyTop = top + 9.dp.toPx()
        drawPath(
            Path().apply {
                moveTo(o.x - headW / 2, bodyTop)
                lineTo(o.x + headW / 2, bodyTop)
                lineTo(o.x + 8.dp.toPx(), bodyTop + 12.dp.toPx())
                lineTo(o.x - 8.dp.toPx(), bodyTop + 12.dp.toPx())
                close()
            },
            bodyColor
        )
        drawRoundRect(bodyColor, Offset(o.x - 8.dp.toPx(), bodyTop + 10.dp.toPx()), Size(16.dp.toPx(), 38.dp.toPx()), CornerRadius(4.dp.toPx()))
    }
}

