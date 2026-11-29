package com.kyant.backdrop.catalog.destinations

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.DynamicIslandPresentation
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LiquidDynamicIsland
import com.kyant.backdrop.catalog.components.LiquidDynamicIslandDefaults
import com.kyant.backdrop.catalog.components.isGlassDark
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.delay

private enum class IslandDemo(val title: String) {
    Timer("Timer"),
    Music("Now Playing"),
    Flashlight("Flashlight"),
    Delivery("Live Activity (delivery)"),
    Call("Phone call"),
    Recording("Screen recording"),
    Silent("Silent mode (alert)"),
    Charging("Charging (alert)"),
    TwoActivities("Two activities (minimal)"),
}

private val Orange = Color(0xFFFF9F0A)
private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)
private val Yellow = Color(0xFFFFD60A)
private val Pink = Color(0xFFFF375F)
private val White = Color.White
private val Gray = Color(0xFF8E8E93)
private val Teal = Color(0xFF00D1C1)

@Composable
fun DynamicIslandContent() {
    var demo by remember { mutableStateOf<IslandDemo?>(null) }
    var presentation by remember { mutableStateOf(DynamicIslandPresentation.Idle) }
    var seconds by remember { mutableIntStateOf(5 * 60) }
    var playing by remember { mutableStateOf(true) }
    var torch by remember { mutableFloatStateOf(0.7f) }
    var beam by remember { mutableFloatStateOf(0.6f) }
    var lastTap by remember { mutableStateOf("") }
    var timerRunning by remember { mutableStateOf(true) }
    var callAnswered by remember { mutableStateOf(false) }

    LaunchedEffect(demo, timerRunning) {
        while (timerRunning) {
            delay(1000)
            if (demo == IslandDemo.Timer || demo == IslandDemo.TwoActivities) seconds = (seconds - 1).coerceAtLeast(0)
        }
    }
    // Alerts (ringer switch, charger) expand by themselves and fold back into the bare pill after ~2 s, as on iOS.
    LaunchedEffect(demo) {
        if (demo == IslandDemo.Silent || demo == IslandDemo.Charging) {
            presentation = DynamicIslandPresentation.Expanded
            delay(2200)
            presentation = DynamicIslandPresentation.Idle
            demo = null
        }
    }

    val bg = if (isGlassDark()) Color.Black else Color(0xFFF2F2F7)
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(top = 64.dp, bottom = 32.dp).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText("Dynamic Island", style = TextStyle(GlassColors.label(), 34.sp, FontWeight.Bold))
            BasicText(
                "Tap a row to start an activity. Long-press the island to expand it, tap outside to collapse, swipe it sideways to hide the activity.",
                style = TextStyle(GlassColors.secondaryLabel(), 15.sp)
            )
            Spacer(Modifier.height(8.dp))
            IslandDemo.entries.forEach { d ->
                val selected = demo == d
                Row(
                    Modifier.fillMaxWidth().clip(RoundedRectangle(12.dp))
                        .background(if (isGlassDark()) Color(0xFF1C1C1E) else Color.White)
                        .clickableNoIndication {
                            demo = d
                            if (d == IslandDemo.Timer || d == IslandDemo.TwoActivities) { seconds = 5 * 60; timerRunning = true }
                            callAnswered = false
                            presentation = when (d) {
                                IslandDemo.Silent, IslandDemo.Charging -> DynamicIslandPresentation.Idle
                                IslandDemo.TwoActivities -> DynamicIslandPresentation.Minimal
                                else -> DynamicIslandPresentation.Compact
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(d.title, Modifier.weight(1f), style = TextStyle(GlassColors.label(), 17.sp))
                    if (selected) GlassIcon(GlassIcons.Check, GlassColors.accent(), Modifier.size(18.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedRectangle(12.dp)).background(if (isGlassDark()) Color(0xFF1C1C1E) else Color.White)
                    .clickableNoIndication { demo = null; presentation = DynamicIslandPresentation.Idle }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) { BasicText("End activity", style = TextStyle(Red, 17.sp)) }
            if (lastTap.isNotEmpty()) BasicText(lastTap, style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
        }

        val d = demo
        // Android's status bar window takes touches over its own strip, so the island sits just below it.
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LiquidDynamicIsland(
            presentation = presentation,
            onPresentationChange = { presentation = if (it == DynamicIslandPresentation.Compact && d == IslandDemo.TwoActivities) DynamicIslandPresentation.Minimal else it },
            onClick = { lastTap = if (d != null) "Tapped the island: opens ${d.title}" else "" },
            expandedHeight = when (d) {
                IslandDemo.Silent, IslandDemo.Charging -> 64.dp
                IslandDemo.Call, IslandDemo.Recording -> 80.dp
                IslandDemo.Flashlight -> 300.dp
                IslandDemo.Delivery -> 102.dp
                IslandDemo.Timer, IslandDemo.TwoActivities -> 128.dp
                else -> 154.dp
            },
            // The flashlight control opens as a tall card, like iOS 26.
            expandedWidth = if (d == IslandDemo.Flashlight) 250.dp else null,
            expandedCornerRadius = if (d == IslandDemo.Flashlight) 64.dp else LiquidDynamicIslandDefaults.ExpandedCornerRadius,
            compactLeading = { if (d != null) CompactLeading(d, playing) },
            compactTrailing = { if (d != null) CompactTrailing(d, seconds, playing) },
            minimal = { Box(Modifier.size(22.dp).clip(RoundedRectangle(6.dp)).background(Brush.linearGradient(listOf(Pink, Color(0xFF5E5CE6))))) },
            // Long-pressing the two-activity island expands the attached one (the timer).
            expandedLeading = { if (d != null) ExpandedLeading(if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d) },
            expandedTrailing = { if (d != null) ExpandedTrailing(
                    if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, seconds, callAnswered,
                    onAnswer = { callAnswered = true },
                    onDecline = { demo = null; presentation = DynamicIslandPresentation.Idle }
                )
            },
            expandedCenter = { if (d != null) ExpandedCenter(d) },
            expandedBottom = {
                if (d != null) ExpandedBottom(if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, seconds, timerRunning, { timerRunning = !timerRunning }, playing, { playing = !playing }, torch, { torch = it }, beam, { beam = it }) {
                    demo = null; presentation = DynamicIslandPresentation.Idle
                }
            },
        )
        }
    }
}

private fun clock(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"

@Composable
private fun CompactLeading(d: IslandDemo, playing: Boolean) = when (d) {
    IslandDemo.Timer, IslandDemo.TwoActivities -> GlassIcon(GlassIcons.Clock, Orange, Modifier.size(18.dp))
    IslandDemo.Music -> Box(Modifier.size(22.dp).clip(RoundedRectangle(6.dp)).background(Brush.linearGradient(listOf(Pink, Color(0xFF5E5CE6)))))
    IslandDemo.Flashlight -> GlassIcon(FlashlightIcon, White, Modifier.size(18.dp))
    IslandDemo.Delivery -> GlassIcon(PackageIcon, Teal, Modifier.size(16.dp))
    IslandDemo.Call -> GlassIcon(PhoneIcon, Green, Modifier.size(18.dp))
    IslandDemo.Recording -> Box(Modifier.size(12.dp).clip(RoundedRectangle(6.dp)).background(Red))
    else -> Unit
}

@Composable
private fun CompactTrailing(d: IslandDemo, seconds: Int, playing: Boolean) = when (d) {
    IslandDemo.Timer -> BasicText(clock(seconds), style = TextStyle(Orange, 15.sp, FontWeight.SemiBold))
    IslandDemo.Music -> Waveform(Pink, playing, Modifier.size(22.dp, 16.dp))
    IslandDemo.Flashlight -> Box(Modifier.size(8.dp).clip(RoundedRectangle(4.dp)).background(Yellow))
    IslandDemo.Delivery -> BasicText("8m", style = TextStyle(Teal, 15.sp, FontWeight.SemiBold))
    IslandDemo.Call -> BasicText("0:42", style = TextStyle(Green, 15.sp, FontWeight.SemiBold))
    IslandDemo.Recording -> BasicText("0:07", style = TextStyle(Red, 15.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ExpandedLeading(d: IslandDemo) = when (d) {
    IslandDemo.Timer -> GlassIcon(GlassIcons.Clock, Orange, Modifier.size(34.dp))
    IslandDemo.Music -> Box(Modifier.size(35.dp).clip(RoundedRectangle(8.dp)).background(Brush.linearGradient(listOf(Pink, Color(0xFF5E5CE6)))))
    IslandDemo.Delivery -> GlassIcon(PackageIcon, Teal, Modifier.size(28.dp))
    IslandDemo.Call -> Box(Modifier.size(44.dp).clip(RoundedRectangle(22.dp)).background(Color(0xFF636366)), contentAlignment = Alignment.Center) {
        BasicText("AK", style = TextStyle(White, 17.sp, FontWeight.SemiBold))
    }
    IslandDemo.Recording -> Box(Modifier.size(14.dp).clip(RoundedRectangle(7.dp)).background(Red))
    IslandDemo.Silent -> GlassIcon(BellSlashIcon, Red, Modifier.size(26.dp))
    IslandDemo.Charging -> BasicText("Charging", style = TextStyle(White, 15.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ExpandedTrailing(d: IslandDemo, seconds: Int, callAnswered: Boolean, onAnswer: () -> Unit, onDecline: () -> Unit) = when (d) {
    IslandDemo.Timer -> BasicText(clock(seconds), style = TextStyle(Orange, 40.sp, FontWeight.Light))
    IslandDemo.Music -> Waveform(Pink, true, Modifier.size(22.dp, 24.dp))
    IslandDemo.Delivery -> BasicText("8 min", style = TextStyle(Teal, 20.sp, FontWeight.SemiBold))
    IslandDemo.Call -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircleButton(Red, onClick = onDecline) { GlassIcon(PhoneIcon, White, Modifier.size(20.dp)) }
        if (!callAnswered) CircleButton(Green, onClick = onAnswer) { GlassIcon(PhoneIcon, White, Modifier.size(20.dp)) }
    }
    IslandDemo.Recording -> BasicText("0:07", style = TextStyle(Red, 17.sp, FontWeight.SemiBold))
    IslandDemo.Silent -> BasicText("Silent", style = TextStyle(Red, 15.sp, FontWeight.SemiBold))
    IslandDemo.Charging -> Battery(0.68f)
    else -> Unit
}

@Composable
private fun ExpandedCenter(d: IslandDemo) = when (d) {
    IslandDemo.Call -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText("Aiko", style = TextStyle(White, 17.sp, FontWeight.SemiBold))
        BasicText("mobile", style = TextStyle(Gray, 13.sp))
    }
    IslandDemo.Recording -> BasicText("Screen Recording", style = TextStyle(White, 15.sp, FontWeight.SemiBold))
    IslandDemo.Delivery -> BasicText("Order #204", Modifier.padding(top = 14.dp), style = TextStyle(White, 13.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ColumnScope.ExpandedBottom(
    d: IslandDemo,
    seconds: Int,
    timerRunning: Boolean,
    onToggleTimer: () -> Unit,
    playing: Boolean,
    onPlay: () -> Unit,
    torch: Float,
    onTorch: (Float) -> Unit,
    beam: Float,
    onBeam: (Float) -> Unit,
    onEnd: () -> Unit,
) {
    when (d) {
        IslandDemo.Timer -> Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            CircleButton(Color(0xFF3A2A0A), 52, onToggleTimer) { GlassIcon(if (timerRunning) GlassIcons.Pause else GlassIcons.Play, Orange, Modifier.size(22.dp)) }
            BasicText("Timer", Modifier.align(Alignment.CenterVertically), style = TextStyle(Orange, 17.sp))
            CircleButton(Color(0xFF3A3A3C), 52, onEnd) { GlassIcon(GlassIcons.Close, White, Modifier.size(22.dp)) }
        }
        // Sizes measured from the iOS 26.5 Now Playing activity: 20pt title, 15pt subtitle, transport glyphs ~31pt wide 71pt apart.
        IslandDemo.Music -> {
            BasicText("Coastal Lines", style = TextStyle(White, 20.sp, FontWeight.SemiBold))
            BasicText("Reference Audio", Modifier.padding(top = 4.dp), style = TextStyle(Gray, 15.sp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TransportButton({}) { GlassIcon(GlassIcons.Backward, White, Modifier.size(34.dp)) }
                TransportButton(onPlay) { GlassIcon(if (playing) GlassIcons.Pause else GlassIcons.Play, White, Modifier.size(28.dp)) }
                TransportButton({}) { GlassIcon(GlassIcons.Forward, White, Modifier.size(34.dp)) }
            }
        }
        IslandDemo.Flashlight -> FlashlightControl(torch, onTorch, beam, onBeam, Modifier.fillMaxWidth().height(250.dp))
        IslandDemo.Delivery -> {
            BasicText("Out for delivery", Modifier.padding(top = 0.dp), style = TextStyle(White, 17.sp, FontWeight.SemiBold))
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedRectangle(2.dp)).background(Color(0xFF2C2C2E))) {
                Box(Modifier.fillMaxWidth(0.62f).height(4.dp).background(Teal))
            }
        }
        else -> Unit
    }
}

@Composable
private fun CircleButton(color: Color, size: Int = 40, onClick: () -> Unit = {}, content: @Composable () -> Unit) {
    Box(Modifier.size(size.dp).clip(RoundedRectangle((size / 2).dp)).background(color).clickableNoIndication(onClick), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Waveform(color: Color, playing: Boolean, modifier: Modifier) {
    val t = rememberInfiniteTransition()
    val phase by t.animateFloat(0f, 6.283f, infiniteRepeatable(tween(900), RepeatMode.Restart))
    Canvas(modifier) {
        val bars = 5
        val w = size.width / (bars * 2 - 1)
        repeat(bars) { i ->
            val a = if (playing) 0.35f + 0.65f * ((kotlin.math.sin(phase + i * 1.3f) + 1f) / 2f) else 0.25f
            val h = size.height * a
            drawRoundRect(color, Offset(i * 2 * w, (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
        }
    }
}

@Composable
private fun Battery(level: Float) {
    Canvas(Modifier.size(34.dp, 16.dp)) {
        drawRoundRect(White.copy(0.4f), size = Size(size.width - 3.dp.toPx(), size.height), cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
        drawRoundRect(Green, Offset(2.dp.toPx(), 2.dp.toPx()), Size((size.width - 7.dp.toPx()) * level, size.height - 4.dp.toPx()), CornerRadius(2.dp.toPx()))
        drawLine(White.copy(0.4f), Offset(size.width - 1.dp.toPx(), size.height * 0.35f), Offset(size.width - 1.dp.toPx(), size.height * 0.65f), 2.dp.toPx(), StrokeCap.Round)
    }
}

private fun Modifier.clickableNoIndication(onClick: () -> Unit) = clickable(interactionSource = null, indication = null, onClick = onClick)

private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply { path(fill = SolidColor(Color.Black), pathBuilder = block) }.build()

private val FlashlightIcon = icon("Flashlight") {
    moveTo(7f, 2f); lineTo(17f, 2f); lineTo(17f, 6f); lineTo(14.5f, 10f); lineTo(14.5f, 21f)
    quadTo(14.5f, 22f, 13.5f, 22f); lineTo(10.5f, 22f); quadTo(9.5f, 22f, 9.5f, 21f); lineTo(9.5f, 10f); lineTo(7f, 6f); close()
}

private val PhoneIcon = icon("Phone") {
    moveTo(6.6f, 10.8f); quadTo(8.6f, 14.9f, 13.2f, 17.4f); lineTo(15.4f, 15.2f); quadTo(15.9f, 14.7f, 16.6f, 15f)
    quadTo(18.2f, 15.6f, 20f, 15.6f); quadTo(21f, 15.6f, 21f, 16.6f); lineTo(21f, 20f); quadTo(21f, 21f, 20f, 21f)
    quadTo(11.6f, 21f, 3f, 12.4f); quadTo(3f, 4f, 3f, 4f); quadTo(3f, 3f, 4f, 3f); lineTo(7.5f, 3f); quadTo(8.5f, 3f, 8.5f, 4f)
    quadTo(8.5f, 5.8f, 9.1f, 7.4f); quadTo(9.3f, 8.1f, 8.8f, 8.6f); close()
}

private val BellSlashIcon = icon("BellSlash") {
    moveTo(12f, 2f); quadTo(17.5f, 2f, 18f, 8.5f); lineTo(18f, 14f); lineTo(20f, 17f); lineTo(4f, 17f); lineTo(6f, 14f); lineTo(6f, 8.5f)
    quadTo(6.5f, 2f, 12f, 2f); close()
    moveTo(9.5f, 18.5f); lineTo(14.5f, 18.5f); quadTo(14f, 21f, 12f, 21f); quadTo(10f, 21f, 9.5f, 18.5f); close()
    moveTo(3.3f, 2.3f); lineTo(21.7f, 20.7f); lineTo(20.7f, 21.7f); lineTo(2.3f, 3.3f); close()
}

private val PackageIcon = icon("Package") {
    moveTo(12f, 2f); lineTo(21f, 6.5f); lineTo(12f, 11f); lineTo(3f, 6.5f); close()
    moveTo(2.5f, 8f); lineTo(11.2f, 12.4f); lineTo(11.2f, 22f); lineTo(2.5f, 17.5f); close()
    moveTo(21.5f, 8f); lineTo(21.5f, 17.5f); lineTo(12.8f, 22f); lineTo(12.8f, 12.4f); close()
}

private val Beam = Color(0xFFD2D2F7)

/**
 * The iOS 26 flashlight control: drag up/down for brightness, sideways for beam width.
 * The dotted arc is the farthest reach, the solid arc the current beam, with a cone of light under it.
 */
@Composable
private fun FlashlightControl(
    brightness: Float,
    onBrightness: (Float) -> Unit,
    beam: Float,
    onBeam: (Float) -> Unit,
    modifier: Modifier,
) {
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
                detectDragGestures { change, drag ->
                    change.consume()
                    onBrightness((currentBrightness - drag.y / (size.height * 0.6f)).coerceIn(0f, 1f))
                    onBeam((currentBeam + drag.x / (size.width * 0.8f)).coerceIn(0f, 1f))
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
                drawPath(cone, Brush.radialGradient(listOf(Beam.copy(alpha = 0.1f * brightness), Beam.copy(alpha = 0.03f * brightness), Color.Transparent), o, reach))
            }
            drawCircle(Brush.radialGradient(listOf(Beam.copy(alpha = 0.75f * brightness), Beam.copy(alpha = 0.2f * brightness), Color.Transparent), o, h * 0.16f), h * 0.16f, o)
        }
        // Farthest reach.
        var deg = -maxDeg
        while (deg <= maxDeg + 0.1f) {
            drawCircle(Color.White.copy(alpha = 0.5f), 1.2.dp.toPx(), at(deg, rMax))
            deg += 4.2f
        }
        // Current beam.
        drawArc(
            Beam.copy(alpha = if (brightness > 0f) 0.95f else 0.35f), -90f - beamDeg, 2 * beamDeg, false,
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
        val bodyColor = if (brightness > 0f) Beam else Color(0xFF8E8E93)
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

/** A transport control: a 71pt-wide hit area whose glyph dims and shrinks while pressed, like iOS. */
@Composable
private fun TransportButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.6f, 700f))
    Box(
        Modifier.width(71.dp).height(36.dp)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .graphicsLayer { scaleX = s; scaleY = s; alpha = if (pressed) 0.55f else 1f },
        contentAlignment = Alignment.Center
    ) { content() }
}
