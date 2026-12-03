package com.kyant.backdrop.catalog.destinations

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.CallState
import com.kyant.backdrop.catalog.components.DynamicIslandGlow
import com.kyant.backdrop.catalog.components.DynamicIslandPresentation
import com.kyant.backdrop.catalog.components.DynamicIslandPrivacyIndicator
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.IslandColors
import com.kyant.backdrop.catalog.components.IslandIcons
import com.kyant.backdrop.catalog.components.LiquidDynamicIsland
import com.kyant.backdrop.catalog.components.LiquidDynamicIslandDefaults
import com.kyant.backdrop.catalog.components.LiquidIslandAirDropCompactTrailing
import com.kyant.backdrop.catalog.components.LiquidIslandAirDropExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandAirPodsExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandArtwork
import com.kyant.backdrop.catalog.components.LiquidIslandCallExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandChargingExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandDeliveryExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandFaceIdExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandFlashlight
import com.kyant.backdrop.catalog.components.LiquidIslandNowPlayingCompactLeading
import com.kyant.backdrop.catalog.components.LiquidIslandNowPlayingCompactTrailing
import com.kyant.backdrop.catalog.components.LiquidIslandNowPlayingExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandScreenRecordingExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandSilentExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandSiriExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandSiriOrb
import com.kyant.backdrop.catalog.components.LiquidIslandTimerExpanded
import com.kyant.backdrop.catalog.components.LiquidIslandWaveform
import com.kyant.backdrop.catalog.components.LocalGlassDarkAppearance
import com.kyant.backdrop.catalog.components.MutableCallSource
import com.kyant.backdrop.catalog.components.MutableNowPlayingSource
import com.kyant.backdrop.catalog.components.formatMediaSeconds
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.catalog.utils.SystemBackHandler
import com.kyant.backdrop.catalog.utils.rememberCatalogFlashlight
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.delay

private enum class IslandDemo(val title: String, val subtitle: String) {
    Music("Now Playing", "Artwork glow, 6-bar spectrum, interactive scrubber & AirPlay"),
    Timer("Timer", "Pause / Cancel circles & 36pt tabular countdown"),
    Call("Phone Call", "Incoming banner → Ongoing call with mic privacy dot & controls"),
    FaceId("Face ID", "156pt squircle scan morphing into glowing emerald checkmark"),
    Siri("Siri / Apple Intelligence", "Rotating chromatic edge aura & luminous Siri orb"),
    TwoActivities("Two Activities (Gooey Split)", "Metaball droplet split & merge between Timer and Music"),
    AirDrop("AirDrop Transfer", "Concentric blue radio waves & live circular progress ring"),
    AirPods("AirPods Pro", "Floating earbuds banner & circular battery gauge"),
    Flashlight("Flashlight", "Volumetric beam cone, reach/spread drag & switch toggle"),
    Delivery("Live Activity (Delivery)", "Courier route milestones, glowing marker & ETA"),
    Recording("Screen Recording", "Pulsing red indicator, live timer & double-ring stop"),
    Charging("Charging (MagSafe)", "Emerald right-edge bloom, percentage & lightning battery"),
    Silent("Silent / Ring Switch", "Tap repeatedly to toggle Silent (red shake) ↔ Ring"),
}

private data class SampleTrack(
    val title: String,
    val artist: String,
    val durationMillis: Long,
    val accent: Color,
)

private val DemoTracks = listOf(
    SampleTrack("Midnight Bloom", "Aurora Drive", 214_000L, Color(0xFFFF375F)),
    SampleTrack("Coastal Lines", "Reference Audio", 198_000L, Color(0xFF38C8FF)),
    SampleTrack("Golden Hour", "Solstice Ensemble", 242_000L, Color(0xFFFF9F0A)),
)

@Composable
fun DynamicIslandContent() {
    var demo by remember { mutableStateOf<IslandDemo?>(IslandDemo.Music) }
    var presentation by remember { mutableStateOf(DynamicIslandPresentation.Compact) }
    var slowMotion by remember { mutableStateOf(false) }
    var darkBackdropOverride by remember { mutableStateOf<Boolean?>(null) }

    var timerSeconds by remember { mutableIntStateOf(4 * 60 + 59) }
    var timerRunning by remember { mutableStateOf(true) }
    var recordingSeconds by remember { mutableIntStateOf(4) }
    var airDropProgress by remember { mutableFloatStateOf(0.12f) }
    var faceIdApproved by remember { mutableStateOf(false) }
    var silentModeOn by remember { mutableStateOf(true) }

    var trackIndex by remember { mutableIntStateOf(0) }
    val nowPlaying = remember {
        lateinit var source: MutableNowPlayingSource
        fun applyTrack(index: Int) {
            val t = DemoTracks[index]
            source.title = t.title
            source.artist = t.artist
            source.durationMillis = t.durationMillis
            source.accentColor = t.accent
            source.positionMillis = 48_000L
            source.isPlaying = true
        }
        source = MutableNowPlayingSource(
            title = DemoTracks[0].title,
            artist = DemoTracks[0].artist,
            isPlaying = true,
            durationMillis = DemoTracks[0].durationMillis,
            accentColor = DemoTracks[0].accent,
            onNext = {
                trackIndex = (trackIndex + 1) % DemoTracks.size
                applyTrack(trackIndex)
            },
            onPrevious = {
                trackIndex = (trackIndex - 1 + DemoTracks.size) % DemoTracks.size
                applyTrack(trackIndex)
            },
        ).also { it.positionMillis = 84_000L }
        source
    }

    val callSource = remember {
        lateinit var cs: MutableCallSource
        cs = MutableCallSource(
            callerName = "Aiko Tanaka",
            callerDetail = "iPhone · Tokyo",
            state = CallState.Incoming,
            onEnd = {
                demo = null
                presentation = DynamicIslandPresentation.Idle
            },
        )
        cs
    }

    val flashlight = rememberCatalogFlashlight()
    val flashlightDemo = demo == IslandDemo.Flashlight
    val torchWasOn = remember(flashlightDemo) { flashlight.brightness > 0f }
    DisposableEffect(flashlightDemo) {
        onDispose { if (flashlightDemo && !torchWasOn) flashlight.adjustBrightness(0f) }
    }

    var launched by remember { mutableStateOf<IslandDemo?>(null) }
    val launchProgress = remember { Animatable(0f) }
    LaunchedEffect(launched) {
        launchProgress.animateTo(if (launched != null) 1f else 0f, spring(0.84f, 400f))
    }

    // Live advancing music playback clock
    LaunchedEffect(nowPlaying.isPlaying, demo) {
        while (nowPlaying.isPlaying && (demo == IslandDemo.Music || demo == IslandDemo.TwoActivities)) {
            delay(250)
            val next = nowPlaying.positionMillis + 250L
            nowPlaying.positionMillis = if (next >= nowPlaying.durationMillis) 0L else next
        }
    }

    // Live Timer countdown
    LaunchedEffect(demo, timerRunning) {
        while (timerRunning && (demo == IslandDemo.Timer || demo == IslandDemo.TwoActivities)) {
            delay(1000)
            timerSeconds = (timerSeconds - 1).coerceAtLeast(0)
        }
    }

    // Live Call & Screen Recording elapsed clocks
    LaunchedEffect(demo, callSource.state) {
        if (demo == IslandDemo.Call && callSource.state == CallState.Active) {
            // Answering an incoming call folds smoothly into Compact ongoing call, as on iOS
            if (presentation == DynamicIslandPresentation.Expanded) {
                presentation = DynamicIslandPresentation.Compact
            }
            while (demo == IslandDemo.Call && callSource.state == CallState.Active) {
                delay(1000)
                callSource.elapsedSeconds += 1
            }
        }
    }
    LaunchedEffect(demo) {
        if (demo == IslandDemo.Recording) {
            recordingSeconds = 1
            while (demo == IslandDemo.Recording) {
                delay(1000)
                recordingSeconds += 1
            }
        }
    }

    // Live AirDrop progress simulation
    LaunchedEffect(demo) {
        if (demo == IslandDemo.AirDrop) {
            airDropProgress = 0.08f
            while (demo == IslandDemo.AirDrop && airDropProgress < 1f) {
                delay(90)
                airDropProgress = (airDropProgress + 0.025f).coerceAtMost(1f)
            }
            if (demo == IslandDemo.AirDrop) {
                delay(1400)
                if (demo == IslandDemo.AirDrop) {
                    presentation = DynamicIslandPresentation.Idle
                    demo = null
                }
            }
        }
    }

    // Transient system alerts (Face ID, Charging, Silent/Ring, AirPods) auto-expand & fold back into Idle
    var transientTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(demo, transientTrigger) {
        when (demo) {
            IslandDemo.FaceId -> {
                faceIdApproved = false
                presentation = DynamicIslandPresentation.Expanded
                delay(920)
                faceIdApproved = true
                delay(1250)
                if (demo == IslandDemo.FaceId) {
                    presentation = DynamicIslandPresentation.Idle
                    demo = null
                }
            }
            IslandDemo.Charging, IslandDemo.Silent, IslandDemo.AirPods -> {
                presentation = DynamicIslandPresentation.Expanded
                delay(2400)
                if (demo == IslandDemo.Charging || demo == IslandDemo.Silent || demo == IslandDemo.AirPods) {
                    presentation = DynamicIslandPresentation.Idle
                    demo = null
                }
            }
            else -> Unit
        }
    }

    val closeLaunch: () -> Unit = {
        val d = launched
        launched = null
        if (d != null && demo == d) {
            presentation = if (d == IslandDemo.TwoActivities) DynamicIslandPresentation.Minimal else DynamicIslandPresentation.Compact
        }
    }
    SystemBackHandler(launched != null, closeLaunch)

    val effectiveDark = darkBackdropOverride ?: isGlassDark()
    CompositionLocalProvider(LocalGlassDarkAppearance provides effectiveDark) {
        val bgBrush = if (effectiveDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF090C15),
                    Color(0xFF0E1324),
                    Color(0xFF07080D),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFEAF0FA),
                    Color(0xFFF4F4F9),
                    Color(0xFFECEFF6),
                )
            )
        }

        Box(Modifier.fillMaxSize().background(bgBrush)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .blur((24 * launchProgress.value).dp)
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(top = 72.dp, bottom = 36.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BasicText("Dynamic Island", style = TextStyle(GlassColors.label(), 32.sp, FontWeight.Bold))
                BasicText(
                    "Long-press or pull down on the island to expand · Tap to launch app · Swipe sideways to hide · Tap outside or swipe up to collapse.",
                    style = TextStyle(GlassColors.secondaryLabel(), 14.sp),
                )

                // Quick inspection pills: Dark OLED Wallpaper & Slow-Motion Physics
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        label = if (effectiveDark) "OLED Dark Backdrop: ON" else "Light Backdrop",
                        active = effectiveDark,
                        accent = Color(0xFF5E5CE6),
                        onClick = { darkBackdropOverride = !effectiveDark },
                    )
                    FilterChip(
                        label = if (slowMotion) "Slow Motion (0.28×): ON" else "Slow Motion (0.28×)",
                        active = slowMotion,
                        accent = IslandColors.Orange,
                        onClick = { slowMotion = !slowMotion },
                    )
                }

                // Presentation mode switcher when an activity is active
                if (demo != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            DynamicIslandPresentation.Idle to "Idle",
                            DynamicIslandPresentation.Compact to "Compact",
                            DynamicIslandPresentation.Minimal to "Minimal",
                            DynamicIslandPresentation.Expanded to "Expanded",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                label = label,
                                active = presentation == mode,
                                accent = GlassColors.accent(),
                                modifier = Modifier.weight(1f),
                                onClick = { presentation = mode },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                val cardBg = if (effectiveDark) Color(0xFF171A26).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)
                val cardBorder = if (effectiveDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

                IslandDemo.entries.forEach { entry ->
                    val selected = demo == entry
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedRectangle(14.dp))
                            .background(cardBg)
                            .border(0.7.dp, if (selected) GlassColors.accent().copy(alpha = 0.65f) else cardBorder, RoundedRectangle(14.dp))
                            .clickableNoIndication {
                                if (entry == IslandDemo.Silent && demo == IslandDemo.Silent) {
                                    silentModeOn = !silentModeOn
                                } else if (entry == IslandDemo.Silent) {
                                    silentModeOn = !silentModeOn
                                }
                                demo = entry
                                transientTrigger++
                                when (entry) {
                                    IslandDemo.Timer -> {
                                        timerSeconds = 4 * 60 + 59
                                        timerRunning = true
                                        presentation = DynamicIslandPresentation.Compact
                                    }
                                    IslandDemo.TwoActivities -> {
                                        timerRunning = true
                                        presentation = DynamicIslandPresentation.Minimal
                                    }
                                    IslandDemo.Call -> {
                                        callSource.state = CallState.Incoming
                                        callSource.elapsedSeconds = 0
                                        callSource.isMuted = false
                                        callSource.isSpeakerOn = false
                                        presentation = DynamicIslandPresentation.Expanded
                                    }
                                    IslandDemo.Siri -> {
                                        presentation = DynamicIslandPresentation.Expanded
                                    }
                                    IslandDemo.FaceId, IslandDemo.Silent, IslandDemo.Charging, IslandDemo.AirPods -> {
                                        presentation = DynamicIslandPresentation.Expanded
                                    }
                                    else -> {
                                        presentation = DynamicIslandPresentation.Compact
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            BasicText(entry.title, style = TextStyle(GlassColors.label(), 16.sp, FontWeight.SemiBold))
                            BasicText(entry.subtitle, Modifier.padding(top = 2.dp), style = TextStyle(GlassColors.secondaryLabel(), 12.sp))
                        }
                        if (selected) {
                            GlassIcon(GlassIcons.Check, GlassColors.accent(), Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedRectangle(14.dp))
                        .background(cardBg)
                        .clickableNoIndication {
                            demo = null
                            presentation = DynamicIslandPresentation.Idle
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    BasicText("Dismiss to Idle Pill", style = TextStyle(IslandColors.Red, 16.sp, FontWeight.SemiBold))
                }
            }

            val activeDemo = demo
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                if (launchProgress.value > 0.001f || launched != null) {
                    AppLaunchWindow(launched?.title.orEmpty(), launchProgress.value, closeLaunch)
                }

                val isTransientAlert = activeDemo == IslandDemo.Silent ||
                    activeDemo == IslandDemo.Charging ||
                    activeDemo == IslandDemo.FaceId ||
                    activeDemo == IslandDemo.AirPods

                val resolvedKeyline: Color = when (activeDemo) {
                    IslandDemo.Music -> nowPlaying.accentColor
                    IslandDemo.Timer, IslandDemo.TwoActivities -> IslandColors.Orange
                    IslandDemo.Call -> IslandColors.Green
                    IslandDemo.FaceId -> if (faceIdApproved) IslandColors.Green else Color(0xFF64D2FF)
                    IslandDemo.Charging, IslandDemo.AirPods -> IslandColors.Green
                    IslandDemo.AirDrop -> IslandColors.AirDropBlue
                    IslandDemo.Delivery -> IslandColors.Teal
                    IslandDemo.Recording -> IslandColors.Red
                    IslandDemo.Silent -> if (silentModeOn) IslandColors.SilentRed else Color.White.copy(alpha = 0.5f)
                    IslandDemo.Flashlight -> Color(0xFFB8C2FF)
                    else -> Color.Unspecified
                }

                val resolvedGlow: DynamicIslandGlow = when (activeDemo) {
                    IslandDemo.Siri -> DynamicIslandGlow.SiriAura(intensity = 1.05f)
                    IslandDemo.Music -> DynamicIslandGlow.Ambient(
                        color = nowPlaying.accentColor,
                        secondaryColor = androidx.compose.ui.graphics.lerp(nowPlaying.accentColor, IslandColors.Indigo, 0.5f),
                        intensity = if (presentation == DynamicIslandPresentation.Expanded) 1.05f else 0.55f,
                    )
                    IslandDemo.Charging -> DynamicIslandGlow.Ambient(
                        color = IslandColors.Green,
                        intensity = 1.1f,
                        focusRight = true,
                    )
                    IslandDemo.FaceId -> DynamicIslandGlow.Ambient(
                        color = if (faceIdApproved) IslandColors.Green else Color(0xFF64D2FF),
                        intensity = if (faceIdApproved) 1.15f else 0.65f,
                    )
                    IslandDemo.Call -> DynamicIslandGlow.Ambient(
                        color = IslandColors.Green,
                        secondaryColor = if (callSource.state == CallState.Incoming) IslandColors.Red else Color.Unspecified,
                        intensity = 0.55f,
                        focusRight = true,
                    )
                    IslandDemo.AirDrop -> DynamicIslandGlow.Ambient(
                        color = IslandColors.AirDropBlue,
                        intensity = 0.75f,
                    )
                    IslandDemo.Silent -> if (silentModeOn) {
                        DynamicIslandGlow.Ambient(IslandColors.SilentRed, intensity = 0.7f)
                    } else DynamicIslandGlow.None
                    IslandDemo.Timer, IslandDemo.TwoActivities -> DynamicIslandGlow.Ambient(
                        color = IslandColors.Orange,
                        intensity = 0.45f,
                    )
                    IslandDemo.Delivery -> DynamicIslandGlow.Ambient(
                        color = IslandColors.Teal,
                        intensity = 0.5f,
                    )
                    IslandDemo.Recording -> DynamicIslandGlow.Ambient(
                        color = IslandColors.Red,
                        intensity = 0.55f,
                    )
                    else -> DynamicIslandGlow.None
                }

                val privacyDot = when {
                    activeDemo == IslandDemo.Call && callSource.state == CallState.Active -> DynamicIslandPrivacyIndicator.Microphone
                    activeDemo == IslandDemo.Siri -> DynamicIslandPrivacyIndicator.Microphone
                    activeDemo == IslandDemo.FaceId -> DynamicIslandPrivacyIndicator.Camera
                    else -> DynamicIslandPrivacyIndicator.None
                }

                LiquidDynamicIsland(
                    presentation = presentation,
                    onPresentationChange = { next ->
                        presentation = if (next == DynamicIslandPresentation.Compact && activeDemo == IslandDemo.TwoActivities) {
                            DynamicIslandPresentation.Minimal
                        } else {
                            next
                        }
                    },
                    onClick = {
                        if (activeDemo != null && !isTransientAlert) {
                            launched = activeDemo
                            presentation = DynamicIslandPresentation.Idle
                        }
                    },
                    onMinimalClick = {
                        // Tapping the detached Music minimal droplet switches straight to Now Playing Expanded!
                        if (activeDemo == IslandDemo.TwoActivities) {
                            demo = IslandDemo.Music
                            presentation = DynamicIslandPresentation.Expanded
                        }
                    },
                    expandedHeight = when (activeDemo) {
                        IslandDemo.Music -> 184.dp
                        IslandDemo.Timer, IslandDemo.TwoActivities -> 90.dp
                        IslandDemo.Call -> if (callSource.state == CallState.Incoming) 88.dp else 142.dp
                        IslandDemo.FaceId -> 156.dp
                        IslandDemo.Siri -> 84.dp
                        IslandDemo.AirDrop -> 92.dp
                        IslandDemo.AirPods -> 90.dp
                        IslandDemo.Flashlight -> 370.dp
                        IslandDemo.Delivery -> 108.dp
                        IslandDemo.Recording -> 78.dp
                        IslandDemo.Charging -> 58.dp
                        IslandDemo.Silent -> 56.dp
                        null -> 154.dp
                    },
                    expandedWidth = when (activeDemo) {
                        IslandDemo.FaceId -> 156.dp
                        IslandDemo.Flashlight -> 252.dp
                        IslandDemo.Silent -> 284.dp
                        IslandDemo.Charging -> 346.dp
                        else -> null
                    },
                    expandedCornerRadius = when (activeDemo) {
                        IslandDemo.FaceId -> 42.dp
                        IslandDemo.Flashlight -> 62.dp
                        IslandDemo.Silent -> 28.dp
                        IslandDemo.Charging -> 29.dp
                        else -> LiquidDynamicIslandDefaults.ExpandedCornerRadius
                    },
                    keylineTint = if (presentation == DynamicIslandPresentation.Idle) Color.Unspecified else resolvedKeyline,
                    minimalKeylineTint = nowPlaying.accentColor,
                    glow = if (presentation == DynamicIslandPresentation.Idle) DynamicIslandGlow.None else resolvedGlow,
                    privacyIndicator = if (presentation == DynamicIslandPresentation.Idle) DynamicIslandPrivacyIndicator.None else privacyDot,
                    motionScale = if (slowMotion) 3.5f else 1f,
                    compactLeading = {
                        when (activeDemo) {
                            IslandDemo.Music -> LiquidIslandNowPlayingCompactLeading(nowPlaying)
                            IslandDemo.Timer, IslandDemo.TwoActivities -> GlassIcon(GlassIcons.Clock, IslandColors.Orange, Modifier.size(18.dp))
                            IslandDemo.Call -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                GlassIcon(IslandIcons.PhoneFilled, IslandColors.Green, Modifier.size(15.dp))
                                BasicText(
                                    formatMediaSeconds(callSource.elapsedSeconds),
                                    style = TextStyle(IslandColors.Green, 13.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                )
                            }
                            IslandDemo.Siri -> LiquidIslandSiriOrb(size = 20.dp)
                            IslandDemo.AirDrop -> GlassIcon(IslandIcons.AirDrop, IslandColors.AirDropBlue, Modifier.size(19.dp))
                            IslandDemo.AirPods -> GlassIcon(IslandIcons.AirPodsPro, Color.White, Modifier.size(19.dp))
                            IslandDemo.Flashlight -> GlassIcon(IslandIcons.Flashlight, IslandColors.Yellow, Modifier.size(17.dp))
                            IslandDemo.Delivery -> GlassIcon(IslandIcons.PackageBox, IslandColors.Teal, Modifier.size(17.dp))
                            IslandDemo.Recording -> Box(Modifier.size(11.dp).clip(Capsule()).background(IslandColors.Red))
                            IslandDemo.FaceId -> GlassIcon(IslandIcons.FaceId, IslandColors.Green, Modifier.size(18.dp))
                            else -> Unit
                        }
                    },
                    compactTrailing = {
                        when (activeDemo) {
                            IslandDemo.Music -> LiquidIslandNowPlayingCompactTrailing(nowPlaying)
                            IslandDemo.Timer -> BasicText(
                                formatMediaSeconds(timerSeconds),
                                style = TextStyle(IslandColors.Orange, 14.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            )
                            IslandDemo.Call -> LiquidIslandWaveform(
                                color = IslandColors.Green,
                                playing = !callSource.isMuted,
                                modifier = Modifier.size(22.dp, 14.dp),
                            )
                            IslandDemo.Siri -> LiquidIslandWaveform(
                                color = Color(0xFF8BE2FF),
                                playing = true,
                                modifier = Modifier.size(22.dp, 14.dp),
                            )
                            IslandDemo.AirDrop -> LiquidIslandAirDropCompactTrailing(airDropProgress)
                            IslandDemo.AirPods -> BasicText("94%", style = TextStyle(IslandColors.Green, 13.sp, FontWeight.SemiBold))
                            IslandDemo.Flashlight -> BasicText(
                                if (flashlight.brightness > 0f) "${(flashlight.brightness * 100).toInt()}%" else "Off",
                                style = TextStyle(IslandColors.Yellow, 13.sp, FontWeight.SemiBold),
                            )
                            IslandDemo.Delivery -> BasicText("8m", style = TextStyle(IslandColors.Teal, 14.sp, FontWeight.SemiBold))
                            IslandDemo.Recording -> BasicText(
                                formatMediaSeconds(recordingSeconds),
                                style = TextStyle(IslandColors.Red, 14.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            )
                            else -> Unit
                        }
                    },
                    minimal = {
                        LiquidIslandArtwork(
                            artwork = nowPlaying.artwork,
                            accentColor = nowPlaying.accentColor,
                            size = 23.dp,
                            cornerRadius = 11.5.dp,
                        )
                    },
                    expandedContent = {
                        when (activeDemo) {
                            IslandDemo.Music -> LiquidIslandNowPlayingExpanded(nowPlaying)
                            IslandDemo.Timer, IslandDemo.TwoActivities -> LiquidIslandTimerExpanded(
                                secondsRemaining = timerSeconds,
                                isRunning = timerRunning,
                                onTogglePause = { timerRunning = !timerRunning },
                                onCancel = {
                                    demo = null
                                    presentation = DynamicIslandPresentation.Idle
                                },
                            )
                            IslandDemo.Call -> LiquidIslandCallExpanded(callSource)
                            IslandDemo.FaceId -> LiquidIslandFaceIdExpanded(approved = faceIdApproved)
                            IslandDemo.Siri -> LiquidIslandSiriExpanded()
                            IslandDemo.AirDrop -> LiquidIslandAirDropExpanded(progress = airDropProgress)
                            IslandDemo.AirPods -> LiquidIslandAirPodsExpanded()
                            IslandDemo.Flashlight -> Box(
                                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LiquidIslandFlashlight(flashlight, Modifier.fillMaxSize())
                            }
                            IslandDemo.Delivery -> LiquidIslandDeliveryExpanded()
                            IslandDemo.Recording -> LiquidIslandScreenRecordingExpanded(
                                elapsedSeconds = recordingSeconds,
                                onStop = {
                                    demo = null
                                    presentation = DynamicIslandPresentation.Idle
                                },
                            )
                            IslandDemo.Charging -> LiquidIslandChargingExpanded(level = 0.78f)
                            IslandDemo.Silent -> LiquidIslandSilentExpanded(isSilent = silentModeOn)
                            null -> Unit
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (active) accent.copy(alpha = 0.22f) else GlassColors.fill()
    val fg = if (active) accent else GlassColors.label()
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(Capsule())
            .background(bg)
            .border(0.8.dp, if (active) accent.copy(alpha = 0.6f) else Color.Transparent, Capsule())
            .clickableNoIndication(onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = TextStyle(fg, 12.sp, if (active) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1,
        )
    }
}

private fun Modifier.clickableNoIndication(onClick: () -> Unit) =
    clickable(interactionSource = null, indication = null, onClick = onClick)

@Composable
private fun AppLaunchWindow(title: String, progress: Float, onClose: () -> Unit) {
    val dark = isGlassDark()
    Layout(
        content = {
            Box(
                Modifier
                    .clip(RoundedRectangle(lerp(18.5.dp, 0.dp, progress)))
                    .background(if (dark) Color(0xFF151824) else Color(0xFFDCE7F7))
                    .clickableNoIndication(onClose),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier.graphicsLayer { alpha = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BasicText(title, style = TextStyle(GlassColors.label(), 28.sp, FontWeight.Bold))
                    BasicText("Tap anywhere to fold back into Dynamic Island", Modifier.padding(top = 6.dp), style = TextStyle(GlassColors.secondaryLabel(), 15.sp))
                }
            }
        },
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f * progress)),
    ) { measurables, c ->
        val iw = 125.dp.toPx()
        val ih = 37.dp.toPx()
        val top = 12.dp.toPx()
        val w = androidx.compose.ui.util.lerp(iw, c.maxWidth.toFloat(), progress)
        val h = androidx.compose.ui.util.lerp(ih, c.maxHeight.toFloat(), progress)
        val p = measurables.first().measure(Constraints.fixed(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)))
        layout(c.maxWidth, c.maxHeight) {
            p.place(((c.maxWidth - w) / 2f).toInt(), androidx.compose.ui.util.lerp(top, 0f, progress).toInt())
        }
    }
}
