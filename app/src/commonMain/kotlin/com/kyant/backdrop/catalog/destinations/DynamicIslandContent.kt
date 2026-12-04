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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.kyant.backdrop.catalog.components.FlashlightSource
import com.kyant.backdrop.catalog.utils.SystemBackHandler
import com.kyant.backdrop.catalog.components.MutableNowPlayingSource
import com.kyant.backdrop.catalog.components.NowPlayingSource
import com.kyant.backdrop.catalog.components.LiquidIslandFlashlight
import com.kyant.backdrop.catalog.utils.rememberCatalogFlashlight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.lerp
import glass.app.generated.resources.Res
import glass.app.generated.resources.wallpaper_light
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
import androidx.compose.ui.text.style.TextOverflow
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
    // Any NowPlayingSource works here; on Android an app passes rememberMediaControllerNowPlaying(controller) to show the
    // playing track's title, artist and cover art.
    var track by remember { mutableIntStateOf(0) }
    val nowPlaying = remember {
        MutableNowPlayingSource(
            DemoTracks[0], "Reference Audio", isPlaying = true, durationMillis = 214_000L,
            onNext = { track = (track + 1) % DemoTracks.size },
            onPrevious = { track = (track + DemoTracks.size - 1) % DemoTracks.size },
        )
    }
    LaunchedEffect(track) {
        nowPlaying.title = DemoTracks[track]
        nowPlaying.seekTo(0L)
    }
    val playing = nowPlaying.isPlaying
    val flashlight = rememberCatalogFlashlight()
    // Tapping a compact activity opens its app: the window grows out of the island (iOS 26.5 tap-to-open capture).
    var launched by remember { mutableStateOf<IslandDemo?>(null) }
    val launch = remember { Animatable(0f) }
    // The demo drives the real torch on Android: switch it off when the demo ends or the page closes,
    // unless it was already on (e.g. from Quick Settings) when the demo started.
    val flashlightDemo = demo == IslandDemo.Flashlight
    val torchWasOn = remember(flashlightDemo) { flashlight.brightness > 0f }
    DisposableEffect(flashlightDemo) { onDispose { if (flashlightDemo && !torchWasOn) flashlight.adjustBrightness(0f) } }
    LaunchedEffect(launched) { launch.animateTo(if (launched != null) 1f else 0f, spring(0.86f, 420f)) }
    var timerRunning by remember { mutableStateOf(true) }
    var callAnswered by remember { mutableStateOf(false) }
    var elapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(demo, callAnswered) {
        elapsed = 0
        while ((demo == IslandDemo.Call && callAnswered) || demo == IslandDemo.Recording) {
            delay(1000)
            elapsed++
        }
    }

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

    val closeLaunch: () -> Unit = {
        val d = launched
        launched = null
        if (d != null && (demo == d || demo == IslandDemo.TwoActivities)) {
            presentation = if (demo == IslandDemo.TwoActivities) DynamicIslandPresentation.Minimal else DynamicIslandPresentation.Compact
        }
    }
    // Android back closes the opened app and returns to the running activity instead of leaving the page.
    // Desktop/iOS have no system back; the catalog's Back button stays, and tapping the app returns.
    SystemBackHandler(launched != null, closeLaunch)

    val bg = if (isGlassDark()) Color.Black else Color(0xFFF2F2F7)
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(
            Modifier.fillMaxSize().blur((24 * launch.value).dp).verticalScroll(rememberScrollState()).statusBarsPadding().padding(top = 64.dp, bottom = 32.dp).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText("Dynamic Island", style = TextStyle(GlassColors.label(), 34.sp, FontWeight.Bold))
            BasicText(
                "Tap a row to start an activity. Tap the island to open its app, long-press to expand it, tap outside to collapse, swipe it sideways to hide the activity.",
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
                                // An incoming call arrives as the expanded banner, as on iOS.
                                IslandDemo.Call -> DynamicIslandPresentation.Expanded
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
        }

        val d = demo
        // Android's status bar window takes touches over its own strip, so the island sits just below it.
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
        if (launch.value > 0.001f || launched != null) {
            AppLaunchWindow(launched?.title ?: "", launch.value, closeLaunch)
        }
        LiquidDynamicIsland(
            presentation = presentation,
            onPresentationChange = { presentation = if (it == DynamicIslandPresentation.Compact && d == IslandDemo.TwoActivities) DynamicIslandPresentation.Minimal else it },
            // Ring/Silent and charging alerts don't open an app when tapped, as on iOS.
            onClick = { if (d != null && d != IslandDemo.Silent && d != IslandDemo.Charging) { launched = if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d; presentation = DynamicIslandPresentation.Idle } },
            // The detached circle is the music activity: it opens Music while the timer stays in the island.
            onMinimalClick = { launched = IslandDemo.Music; presentation = DynamicIslandPresentation.Compact },
            expandedHeight = when (d) {
                IslandDemo.Silent, IslandDemo.Charging -> 57.dp
                IslandDemo.Call, IslandDemo.Recording -> 76.dp
                IslandDemo.Flashlight -> 370.dp
                IslandDemo.Delivery -> 102.dp
                IslandDemo.Timer -> 85.dp
                IslandDemo.TwoActivities -> 128.dp
                else -> 154.dp
            },
            // The flashlight control opens as a tall card, like iOS 26.
            // Ring/Silent and charging use a short 282pt pill on iOS 26.5, not the full width.
            expandedWidth = when (d) {
                IslandDemo.Flashlight -> 250.dp
                IslandDemo.Silent, IslandDemo.Charging -> 282.dp
                else -> null
            },
            expandedCornerRadius = if (d == IslandDemo.Flashlight) 64.dp else LiquidDynamicIslandDefaults.ExpandedCornerRadius,
            // Call, recording and timer lay out leading/trailing only, so the leading text gets the camera's width too.
            expandedCenterWidth = when (d) {
                IslandDemo.Call, IslandDemo.Recording, IslandDemo.Timer, IslandDemo.TwoActivities -> 0.dp
                else -> LiquidDynamicIslandDefaults.IdleWidth - 12.dp
            },
            compactLeading = { if (d != null) CompactLeading(d, nowPlaying) },
            compactTrailing = { if (d != null) CompactTrailing(if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, seconds, elapsed, playing) },
            minimal = { Box(Modifier.size(17.dp).clip(RoundedRectangle(4.dp)).background(Brush.linearGradient(listOf(Pink, Color(0xFF5E5CE6))))) },
            // Long-pressing the two-activity island expands the attached one (the timer).
            expandedLeading = { if (d != null) ExpandedLeading(if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, nowPlaying, elapsed) },
            expandedTrailing = { if (d != null) ExpandedTrailing(
                    if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, seconds, callAnswered,
                    onAnswer = { callAnswered = true; presentation = DynamicIslandPresentation.Compact },
                    onDecline = { demo = null; presentation = DynamicIslandPresentation.Idle }
                )
            },
            expandedCenter = { if (d != null) ExpandedCenter(d) },
            expandedBottom = {
                if (d != null) ExpandedBottom(if (d == IslandDemo.TwoActivities) IslandDemo.Timer else d, seconds, timerRunning, { timerRunning = !timerRunning }, nowPlaying, flashlight) {
                    demo = null; presentation = DynamicIslandPresentation.Idle
                }
            },
        )
        }
    }
}

private val DemoTracks = listOf("Coastal Lines", "Night Ferry", "Paper Lanterns")

private fun clock(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"

@Composable
private fun CompactLeading(d: IslandDemo, np: NowPlayingSource) = when (d) {
    // iOS 26.5 keeps the countdown's side wider than its glyph: about 32pt leading and 42pt trailing.
    IslandDemo.Timer -> Box(Modifier.widthIn(min = 24.dp), contentAlignment = Alignment.CenterStart) { GlassIcon(GlassIcons.Clock, Orange, Modifier.size(17.dp)) }
    IslandDemo.TwoActivities -> GlassIcon(GlassIcons.Clock, Orange, Modifier.size(18.dp))
    IslandDemo.Music -> Artwork(np.artwork, 17.dp, 4.dp)
    IslandDemo.Flashlight -> GlassIcon(FlashlightIcon, White, Modifier.size(18.dp))
    IslandDemo.Delivery -> GlassIcon(PackageIcon, Teal, Modifier.size(16.dp))
    IslandDemo.Call -> GlassIcon(PhoneIcon, Green, Modifier.size(18.dp))
    IslandDemo.Recording -> Box(Modifier.size(12.dp).clip(RoundedRectangle(6.dp)).background(Red))
    else -> Unit
}

@Composable
private fun CompactTrailing(d: IslandDemo, seconds: Int, elapsed: Int, playing: Boolean) = when (d) {
    IslandDemo.Timer -> Box(Modifier.widthIn(min = 34.dp), contentAlignment = Alignment.CenterEnd) { BasicText(clock(seconds), style = TextStyle(Orange, 13.sp, FontWeight.SemiBold), softWrap = false) }
    IslandDemo.Music -> Waveform(Pink, playing, Modifier.size(12.dp, 14.dp))
    IslandDemo.Flashlight -> Box(Modifier.size(8.dp).clip(RoundedRectangle(4.dp)).background(Yellow))
    IslandDemo.Delivery -> BasicText("8m", style = TextStyle(Teal, 13.sp, FontWeight.SemiBold))
    IslandDemo.Call -> BasicText(clock(elapsed), style = TextStyle(Green, 13.sp, FontWeight.SemiBold))
    IslandDemo.Recording -> BasicText(clock(elapsed), style = TextStyle(Red, 13.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ExpandedLeading(d: IslandDemo, np: NowPlayingSource, elapsed: Int) = when (d) {
    IslandDemo.Timer -> GlassIcon(GlassIcons.Clock, Orange, Modifier.size(24.dp))
    IslandDemo.Music -> Artwork(np.artwork, 33.dp, 8.dp)
    IslandDemo.Delivery -> GlassIcon(PackageIcon, Teal, Modifier.size(31.dp))
    IslandDemo.Call -> Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(50.dp).clip(RoundedRectangle(25.dp)).background(Color(0xFF636366)), contentAlignment = Alignment.Center) {
            BasicText("AK", style = TextStyle(White, 19.sp, FontWeight.SemiBold))
        }
        Column(Modifier.padding(start = 10.dp)) {
            BasicText("mobile", style = TextStyle(Gray, 14.sp))
            BasicText("Aiko Tanaka", style = TextStyle(White, 19.sp, FontWeight.Medium), overflow = TextOverflow.Ellipsis, maxLines = 1)
        }
    }
    IslandDemo.Recording -> Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(RoundedRectangle(4.5.dp)).background(Red))
            BasicText(clock(elapsed).padStart(5, '0'), Modifier.padding(start = 6.dp), style = TextStyle(Red, 15.sp, FontWeight.Medium))
        }
        BasicText("Screen Recording", Modifier.padding(top = 2.dp), style = TextStyle(White, 15.sp, FontWeight.Medium))
    }
    IslandDemo.Silent -> GlassIcon(BellSlashIcon, Red, Modifier.size(26.dp))
    IslandDemo.Charging -> BasicText("Charging", style = TextStyle(White, 15.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ExpandedTrailing(d: IslandDemo, seconds: Int, callAnswered: Boolean, onAnswer: () -> Unit, onDecline: () -> Unit) = when (d) {
    IslandDemo.Timer -> BasicText(clock(seconds), style = TextStyle(Orange, 17.sp, FontWeight.SemiBold))
    IslandDemo.Music -> Waveform(Pink, true, Modifier.size(20.dp, 22.dp))
    IslandDemo.Delivery -> BasicText("8 min", style = TextStyle(Teal, 18.sp, FontWeight.SemiBold))
    // Incoming call on iOS: red decline, then green answer, 50pt circles on the right.
    IslandDemo.Call -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircleButton(Red, 50, onDecline) { GlassIcon(PhoneIcon, White, Modifier.size(24.dp).graphicsLayer { rotationZ = 135f }) }
        if (!callAnswered) CircleButton(Green, 50, onAnswer) { GlassIcon(PhoneIcon, White, Modifier.size(24.dp)) }
    }
    IslandDemo.Recording -> Box(Modifier.size(46.dp).clip(RoundedRectangle(23.dp)).background(White).clickableNoIndication(onDecline), contentAlignment = Alignment.Center) {
        Box(Modifier.size(41.dp).clip(RoundedRectangle(20.5.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
            Box(Modifier.size(19.dp).clip(RoundedRectangle(4.dp)).background(Red))
        }
    }
    IslandDemo.Silent -> BasicText("Silent", style = TextStyle(Red, 15.sp, FontWeight.SemiBold))
    IslandDemo.Charging -> Battery(0.68f)
    else -> Unit
}

@Composable
private fun ExpandedCenter(d: IslandDemo) = when (d) {
    IslandDemo.Delivery -> BasicText("Order #204", Modifier.padding(top = 20.dp), style = TextStyle(White, 13.sp, FontWeight.SemiBold))
    else -> Unit
}

@Composable
private fun ColumnScope.ExpandedBottom(
    d: IslandDemo,
    seconds: Int,
    timerRunning: Boolean,
    onToggleTimer: () -> Unit,
    np: NowPlayingSource,
    flashlight: FlashlightSource,
    onEnd: () -> Unit,
) {
    when (d) {
        // iOS 26.5 timer activity: symbol and digits on one line, the name under them; no buttons inside.
        IslandDemo.Timer -> BasicText("Timer", Modifier.padding(top = 4.dp), style = TextStyle(White, 16.sp, FontWeight.SemiBold))
        // Sizes measured from the iOS 26.5 Now Playing activity: 20pt title, 15pt subtitle, transport glyphs ~31pt wide 71pt apart.
        IslandDemo.Music -> {
            BasicText(np.title, style = TextStyle(White, 18.sp, FontWeight.SemiBold), maxLines = 1)
            BasicText(np.artist, Modifier.padding(top = 4.dp), style = TextStyle(Gray, 14.sp), maxLines = 1)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TransportButton(np::skipToPrevious) { GlassIcon(GlassIcons.Backward, White, Modifier.requiredSize(39.dp)) }
                TransportButton(np::playPause) { GlassIcon(if (np.isPlaying) GlassIcons.Pause else GlassIcons.Play, White, Modifier.size(26.dp)) }
                TransportButton(np::skipToNext) { GlassIcon(GlassIcons.Forward, White, Modifier.requiredSize(39.dp)) }
            }
        }
        IslandDemo.Flashlight -> LiquidIslandFlashlight(flashlight, Modifier.fillMaxWidth().height(320.dp))
        IslandDemo.Delivery -> {
            BasicText("Out for delivery", Modifier.padding(top = 0.dp), style = TextStyle(White, 16.sp, FontWeight.SemiBold))
            Spacer(Modifier.height(4.dp))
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

/** A transport control: a 71pt-wide hit area whose glyph dims and shrinks while pressed, like iOS. */
@Composable
private fun TransportButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.86f else 1f, spring(0.6f, 700f))
    Box(
        Modifier.width(71.dp).height(44.dp)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .graphicsLayer { scaleX = s; scaleY = s; alpha = if (pressed) 0.55f else 1f },
        contentAlignment = Alignment.Center
    ) { content() }
}

/** The app window opening from the island: starts at the idle pill's bounds, springs to full screen. */
@Composable
private fun AppLaunchWindow(title: String, progress: Float, onClose: () -> Unit) {
    val dark = isGlassDark()
    Layout(
        content = {
            Box(
                Modifier.clip(RoundedRectangle(lerp(18.dp, 0.dp, progress)))
                    .background(if (dark) Color(0xFF1C1C1E) else Color(0xFFDCE7F7))
                    .clickableNoIndication(onClose),
                contentAlignment = Alignment.Center
            ) {
                Column(Modifier.graphicsLayer { alpha = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(title, style = TextStyle(GlassColors.label(), 28.sp, FontWeight.Bold))
                    BasicText("Tap to return", Modifier.padding(top = 6.dp), style = TextStyle(GlassColors.secondaryLabel(), 15.sp))
                }
            }
        },
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.15f * progress))
    ) { measurables, c ->
        val iw = 125.dp.toPx()
        val ih = 37.dp.toPx()
        val top = 14.dp.toPx()
        val w = androidx.compose.ui.util.lerp(iw, c.maxWidth.toFloat(), progress)
        val h = androidx.compose.ui.util.lerp(ih, c.maxHeight.toFloat(), progress)
        val p = measurables.first().measure(Constraints.fixed(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)))
        layout(c.maxWidth, c.maxHeight) {
            p.place(((c.maxWidth - w) / 2f).toInt(), androidx.compose.ui.util.lerp(top, 0f, progress).toInt())
        }
    }
}

/** The playing track's cover art, as iOS shows it in the Now Playing island. */
@Composable
private fun Artwork(art: androidx.compose.ui.graphics.ImageBitmap?, size: androidx.compose.ui.unit.Dp, radius: androidx.compose.ui.unit.Dp) {
    if (art != null) {
        androidx.compose.foundation.Image(art, null, Modifier.size(size).clip(RoundedRectangle(radius)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        return
    }
    androidx.compose.foundation.Image(
        org.jetbrains.compose.resources.painterResource(Res.drawable.wallpaper_light),
        null,
        Modifier.size(size).clip(RoundedRectangle(radius)),
        contentScale = androidx.compose.ui.layout.ContentScale.Crop
    )
}
