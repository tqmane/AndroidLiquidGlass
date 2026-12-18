package com.kyant.backdrop.catalog.components

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import com.kyant.shapes.RoundedRectangle
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import kotlinx.coroutines.delay

/**
 * Playback state driven by [LiquidVideoPlayerControls]; [position] and [duration] are in seconds. [volume] and
 * [muted] belong to the app: set them from the system volume and collect `snapshotFlow { state.volume }` to apply
 * the slider's changes (or pass your own `volume` slot to the controls).
 */
@Stable
class VideoPlayerState(duration: Float, playing: Boolean = false) {
    var duration by mutableFloatStateOf(duration)
    var position by mutableFloatStateOf(0f)
    var playing by mutableStateOf(playing)
    var volume by mutableFloatStateOf(0.7f)
    var muted by mutableStateOf(false)
    var speed by mutableFloatStateOf(1f)
    var pictureInPicture by mutableStateOf(false)
    var fullscreen by mutableStateOf(false)
    var scrubbing by mutableStateOf(false)

    fun seek(seconds: Float) {
        val maxDuration = duration.coerceAtLeast(0f)
        position = if (seconds.isFinite()) seconds.coerceIn(0f, maxDuration) else 0f
    }

    fun skip(seconds: Float) = seek(position + seconds)
}

@Composable
fun rememberVideoPlayerState(duration: Float = 596f): VideoPlayerState {
    val state = remember { VideoPlayerState(duration) }
    LaunchedEffect(state) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L && state.playing && !state.scrubbing) {
                    state.position = (state.position + (now - last) / 1e9f * state.speed).coerceAtMost(state.duration)
                    if (state.position >= state.duration) state.playing = false
                }
                last = now
            }
        }
    }
    return state
}

/** Icons for the inline and fullscreen video player chrome. */
data class LiquidVideoPlayerIcons(
    val close: ImageVector = GlassIcons.Close,
    val airPlay: ImageVector = GlassIcons.AirPlay,
    val speed: ImageVector = GlassIcons.Gauge,
    val fullscreen: ImageVector = GlassIcons.Expand,
    val pictureInPicture: ImageVector = GlassIcons.PictureInPicture,
    val skipBack: ImageVector = GlassIcons.GoBackward,
    val play: ImageVector = GlassIcons.Play,
    val pause: ImageVector = GlassIcons.Pause,
    val skipForward: ImageVector = GlassIcons.GoForward,
    val more: ImageVector = GlassIcons.Ellipsis,
    val menu: LiquidMenuIcons = LiquidMenuIcons(),
)

@Composable
fun LiquidVideoPlayer(
    state: VideoPlayerState,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    onAirPlay: (() -> Unit)? = null,
    airPlayActive: Boolean = false,
    frame: @Composable BoxScope.() -> Unit,
) = LiquidVideoPlayer(state, modifier, onClose, LiquidVideoPlayerIcons(), onAirPlay = onAirPlay, airPlayActive = airPlayActive, frame = frame)

/** An iOS 26 AVKit-style player: [frame] is the video surface, sampled as the backdrop of the glass chrome. */
@Composable
fun LiquidVideoPlayer(
    state: VideoPlayerState,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    icons: LiquidVideoPlayerIcons,
    onControlsVisibleChange: (Boolean) -> Unit = {},
    showsPictureInPicture: Boolean = true,
    showFullscreenButton: Boolean = true,
    onAirPlay: (() -> Unit)? = null,
    airPlayActive: Boolean = false,
    airPlayActiveColor: Color = GlassColors.accent(),
    frame: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    Box(modifier) {
        Box(Modifier.matchParentSize().clipToBounds().layerBackdrop(backdrop), content = frame)
        CompositionLocalProvider(LocalGlassDarkAppearance provides true) {
            LiquidVideoPlayerControls(state, backdrop, onClose = onClose, icons = icons, onControlsVisibleChange = onControlsVisibleChange, showsPictureInPicture = showsPictureInPicture, showFullscreenButton = showFullscreenButton, onAirPlay = onAirPlay, airPlayActive = airPlayActive, airPlayActiveColor = airPlayActiveColor)
        }
    }
}

/**
 * iOS 26 AVKit-style player chrome over video content, laid out like AVPlayerViewController:
 * - top leading: close (fullscreen with [onClose]) and a tinted capsule with full screen, Picture in Picture and AirPlay;
 * - top trailing: [volume], which shows and hides with the rest of the chrome ([onControlsVisibleChange] reports it);
 * - center: skip back / play-pause / skip forward as regular glass buttons. On a short player, as AVKit's small inline
 *   player, the row shrinks when it can't keep 8dp from both bars, and when even the small row can't keep 8dp from both bars
 *   it is left out: play/pause moves to the start of the scrubber capsule and skip back/forward are dropped;
 * - bottom: a tinted scrubber capsule with elapsed / remaining time and a "..." Playback Speed menu.
 * While scrubbing only the scrubber stays; a tap on the video toggles the chrome, which auto-hides after 3 s while playing.
 * [controlTint] is the Tinted Liquid Glass color of the capsules. Set [showsPictureInPicture] to false where the player
 * can't enter Picture in Picture: the button is left out and the capsule closes up, as on iOS. Set [showFullscreenButton]
 * to false where the app has no fullscreen presentation: the full screen button (and its accessibility node) is left out
 * the same way. [onAirPlay] is called when the AirPlay button is pressed (open the app's route or Cast picker there); when
 * it is null the button is left out the same way. [airPlayActive] tints the AirPlay icon with [airPlayActiveColor] while
 * the video plays on another device, as AVKit does.
 */
@Composable
fun BoxScope.LiquidVideoPlayerControls(
    state: VideoPlayerState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    skipInterval: Float = 10f,
    icons: LiquidVideoPlayerIcons = LiquidVideoPlayerIcons(),
    controlTint: Color = LiquidVideoPlayerDefaults.ControlTint,
    onControlsVisibleChange: (Boolean) -> Unit = {},
    showsPictureInPicture: Boolean = true,
    showFullscreenButton: Boolean = true,
    onAirPlay: (() -> Unit)? = null,
    airPlayActive: Boolean = false,
    airPlayActiveColor: Color = GlassColors.accent(),
    volume: (@Composable (onInteraction: () -> Unit) -> Unit)? = { onInteraction ->
        LiquidVolumeControl(state, backdrop, icons = LiquidVolumeIcons(), onInteraction = onInteraction, tint = controlTint)
    },
) {
    var visible by remember { mutableStateOf(true) }
    var lastInteraction by remember { mutableStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (visible) 1f else 0f)
    val chromeAlpha by animateFloatAsState(if (state.scrubbing) 0f else 1f)
    val touch = { lastInteraction++; visible = true }
    val full = state.fullscreen
    val density = LocalDensity.current
    var chromeHeight by remember { mutableStateOf(0.dp) }
    val currentOnVisibleChange by rememberUpdatedState(onControlsVisibleChange)

    LaunchedEffect(visible) { currentOnVisibleChange(visible) }
    LaunchedEffect(visible, state.playing, state.scrubbing, lastInteraction, menuOpen) {
        if (visible && state.playing && !state.scrubbing && !menuOpen) {
            delay(3000)
            visible = false
        }
    }

    Box(
        Modifier
            .matchParentSize()
            .pointerInput(Unit) { detectTapGestures { if (menuOpen) menuOpen = false else visible = !visible } }
    )
    if (alpha == 0f) return

    val edge = if (full) 16.dp else 8.dp
    val barHeight = if (full) 44.dp else 40.dp
    val togglePlay = {
        touch()
        if (!state.playing && state.position >= state.duration) state.seek(0f)
        state.playing = !state.playing
    }
    BoxWithConstraints(
        modifier
            .matchParentSize()
            .then(if (full) Modifier.cutoutAwarePadding() else Modifier)
            .graphicsLayer { this.alpha = alpha }
            .onSizeChanged { chromeHeight = with(density) { it.height.toDp() } }
    ) {
        val playSize = if (full) 92.dp else 76.dp
        // Room between the top and bottom bars for the center row.
        val centerRoom = maxHeight - (edge + barHeight) * 2
        val center = when {
            centerRoom >= playSize + CenterGap * 2 -> CenterControls.Regular
            centerRoom >= CompactPlaySize + CenterGap * 2 -> CenterControls.Compact
            else -> CenterControls.None
        }
        Box(Modifier.matchParentSize().graphicsLayer { this.alpha = chromeAlpha }) {
            // One row, so an expanded volume slider is capped to the room left of the leading controls on narrow players.
            Row(
                Modifier.align(Alignment.TopStart).fillMaxWidth().padding(edge),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (full && onClose != null) {
                    LiquidIconButton(icons.close, "Close", { touch(); onClose() }, backdrop, size = barHeight, iconSize = 18.dp, iconColor = Color.White, tint = controlTint)
                }
                val showsFullscreen = !full && showFullscreenButton
                if (showsFullscreen || showsPictureInPicture || onAirPlay != null) {
                    LiquidButtonGroup(backdrop, height = barHeight, tint = controlTint) {
                        if (showsFullscreen) LiquidGroupItem(icons.fullscreen, "Full screen", { touch(); state.fullscreen = true }, color = Color.White)
                        if (showsPictureInPicture) LiquidGroupItem(icons.pictureInPicture, "Picture in Picture", { touch(); state.pictureInPicture = !state.pictureInPicture }, color = Color.White)
                        if (onAirPlay != null) {
                            LiquidGroupItem(
                                icons.airPlay,
                                "AirPlay",
                                { touch(); onAirPlay() },
                                Modifier.semantics { stateDescription = if (airPlayActive) "Connected" else "Not connected" },
                                color = if (airPlayActive) airPlayActiveColor else Color.White,
                            )
                        }
                    }
                }
                if (volume != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { volume(touch) }
                }
            }
            if (center != CenterControls.None) {
                val compact = center == CenterControls.Compact
                Row(
                    Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 20.dp else if (full) 64.dp else 28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val small = if (compact) CompactSkipSize else if (full) 64.dp else 56.dp
                    val play = if (compact) CompactPlaySize else playSize
                    SkipButton(icons.skipBack, "Skip back ${skipInterval.toInt()} seconds", skipInterval, small, backdrop) { touch(); state.skip(-skipInterval) }
                    LiquidIconButton(
                        if (state.playing) icons.pause else icons.play,
                        if (state.playing) "Pause" else "Play",
                        togglePlay,
                        backdrop,
                        size = play,
                        iconSize = play * if (full && !compact) 54f / 92f else 44f / 76f,
                        iconColor = Color.White,
                    )
                    SkipButton(icons.skipForward, "Skip forward ${skipInterval.toInt()} seconds", skipInterval, small, backdrop) { touch(); state.skip(skipInterval) }
                }
            }
        }

        val barPadding = if (full) 16.dp else 12.dp
        val barSpacing = if (full) 12.dp else 8.dp
        val timeStyle = TextStyle(Color.White.copy(alpha = 0.75f), if (full) 13.sp else 12.sp, FontWeight.Medium)
        val elapsed = formatTime(state.position)
        val remaining = "\u2212" + formatTime(state.duration - state.position)
        val textMeasurer = rememberTextMeasurer()
        val timesWidth = with(density) {
            (textMeasurer.measure(elapsed, timeStyle).size.width + textMeasurer.measure(remaining, timeStyle).size.width).toDp()
        }
        val iconSlots = if (center == CenterControls.None) 2 else 1
        // The scrubber gets what is left after the icons; on narrow players (or large text) the times go first, as in AVKit.
        val scrubberRoom = maxWidth - (edge + barPadding) * 2 - (BarIconSlot + barSpacing) * iconSlots
        val showTimes = scrubberRoom - timesWidth - barSpacing * 2 >= MinScrubberWidth
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(edge)
                .height(barHeight)
                .liquidGlass(backdrop, { Capsule() }, tint = controlTint)
                .padding(horizontal = barPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(barSpacing)
        ) {
            if (center == CenterControls.None) {
                Box(
                    Modifier
                        .graphicsLayer { this.alpha = chromeAlpha }
                        .semantics { contentDescription = if (state.playing) "Pause" else "Play" }
                        .clickable(role = Role.Button, onClick = togglePlay)
                        .padding(horizontal = 2.dp)
                ) { GlassIcon(if (state.playing) icons.pause else icons.play, Color.White, Modifier.width(18.dp).height(18.dp)) }
            }
            if (showTimes) BasicText(elapsed, style = timeStyle, maxLines = 1)
            LiquidScrubber(state, Modifier.weight(1f), thickness = if (full) 8.dp else 6.dp, onInteraction = touch)
            if (showTimes) BasicText(remaining, style = timeStyle, maxLines = 1)
            Box(
                Modifier
                    .graphicsLayer { this.alpha = chromeAlpha }
                    .semantics { contentDescription = "More" }
                    .clickable(role = Role.Button) { touch(); menuOpen = true }
                    .padding(horizontal = 2.dp)
            ) { GlassIcon(icons.more, Color.White, Modifier.width(18.dp).height(18.dp)) }
        }

        val close = { menuOpen = false }
        val bottomGap = edge + barHeight + 4.dp
        LiquidMenu(
            modifier = Modifier.heightIn(max = (chromeHeight - bottomGap - edge).coerceAtLeast(120.dp)),
            expanded = menuOpen,
            onDismissRequest = close,
            backdrop = backdrop,
            entries = listOf(2f, 1.5f, 1.25f, 1f, 0.5f).map { s ->
                MenuEntry.Action(speedLabel(s), checked = state.speed == s, onClick = { state.speed = s; close() })
            },
            // Stays inside the player: Compose does not deliver touches outside a parent's bounds.
            alignment = Alignment.BottomEnd,
            offset = DpOffset(-edge, -bottomGap),
            transformOrigin = TransformOrigin(1f, 1f),
            width = 250.dp,
            header = "Playback Speed",
            icons = icons.menu,
        )
    }
}

private enum class CenterControls { Regular, Compact, None }

private val CompactPlaySize = 56.dp
private val CompactSkipSize = 44.dp
private val CenterGap = 8.dp
private val BarIconSlot = 22.dp
private val MinScrubberWidth = 48.dp

object LiquidVideoPlayerDefaults {
    /** The dark tint AVKit lays over its control capsules so they read on bright video. */
    val ControlTint = Color.Black.copy(alpha = 0.32f)
}

/** AVKit gobackward.10 / goforward.10: circular arrow glass button with the interval drawn inside. */
@Composable
private fun SkipButton(icon: ImageVector, description: String, interval: Float, size: Dp, backdrop: Backdrop, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.Center) {
        LiquidIconButton(icon, description, onClick, backdrop, size = size, iconSize = size * 0.58f, iconColor = Color.White)
        BasicText(
            interval.toInt().toString(),
            Modifier.padding(top = 2.dp).clearAndSetSemantics {},
            style = TextStyle(Color.White, (size.value * 0.2f).sp, FontWeight.Bold)
        )
    }
}

internal fun scrubberPositionForX(x: Float, width: Int, duration: Float, isRtl: Boolean): Float {
    if (width <= 0 || !duration.isFinite() || duration <= 0f || !x.isFinite()) return 0f
    val raw = (x / width.toFloat()).coerceIn(0f, 1f)
    val fraction = if (isRtl) 1f - raw else raw
    return fraction * duration
}

internal fun scrubberFraction(position: Float, duration: Float): Float {
    if (!position.isFinite() || !duration.isFinite() || duration <= 0f) return 0f
    return (position / duration).coerceIn(0f, 1f)
}

/** Video scrubber track: thin capsule that thickens while dragged; tap or drag to seek. */
@Composable
fun LiquidScrubber(state: VideoPlayerState, modifier: Modifier = Modifier, thickness: Dp = 6.dp, onInteraction: () -> Unit = {}) {
    val thickness by animateFloatAsState(if (state.scrubbing) thickness.value * 1.5f else thickness.value)
    val currentOnInteraction by rememberUpdatedState(onInteraction)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val maxDuration = state.duration.coerceAtLeast(0f)
    Canvas(
        modifier
            .height(24.dp)
            .semantics {
                contentDescription = "Playback position"
                progressBarRangeInfo = ProgressBarRangeInfo(state.position.coerceIn(0f, maxDuration), 0f..maxDuration)
                setProgress { state.seek(it); currentOnInteraction(); true }
            }
            .pointerInput(state, isRtl) {
                detectTapGestures {
                    state.seek(scrubberPositionForX(it.x, size.width, state.duration, isRtl))
                    currentOnInteraction()
                }
            }
            .pointerInput(state, isRtl) {
                detectDragGestures(
                    onDragStart = {
                        state.scrubbing = true
                        state.seek(scrubberPositionForX(it.x, size.width, state.duration, isRtl))
                    },
                    onDragEnd = { state.scrubbing = false; currentOnInteraction() },
                    onDragCancel = { state.scrubbing = false },
                ) { change, _ ->
                    state.seek(scrubberPositionForX(change.position.x, size.width, state.duration, isRtl))
                }
            }
    ) {
        val h = thickness.dp.toPx()
        val top = (size.height - h) / 2f
        val fraction = scrubberFraction(state.position, state.duration)
        drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f))
        if (fraction > 0f) {
            val activeWidth = (size.width * fraction).coerceIn(0f, size.width)
            val activeLeft = if (isRtl) size.width - activeWidth else 0f
            drawRoundRect(Color.White.copy(alpha = 0.92f), Offset(activeLeft, top), Size(activeWidth, h), CornerRadius(h / 2f))
        }
    }
}

/** Speaker glass button that expands into a volume slider capsule; a tap on the speaker mutes. */
@Composable
fun LiquidVolumeControl(state: VideoPlayerState, backdrop: Backdrop, modifier: Modifier = Modifier, onInteraction: () -> Unit = {}) =
    LiquidVolumeControl(state, backdrop, modifier, LiquidVolumeIcons(), onInteraction)

/** Icons for the expanded volume slider's speaker button. */
data class LiquidVolumeIcons(
    val speaker: ImageVector = GlassIcons.Speaker,
    val muted: ImageVector = GlassIcons.SpeakerSlash,
)

@Composable
fun LiquidVolumeControl(
    state: VideoPlayerState,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    icons: LiquidVolumeIcons,
    onInteraction: () -> Unit = {},
    tint: Color = Color.Unspecified,
) {
    var expanded by remember { mutableStateOf(false) }
    val width by animateFloatAsState(if (expanded) 180f else 44f)
    Row(
        modifier
            .width(width.dp)
            .height(44.dp)
            .liquidGlass(backdrop, { Capsule() }, tint = tint),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(44.dp)
                .fillMaxSize()
                .semantics {
                    contentDescription = if (state.muted) "Unmute" else "Mute"
                    role = Role.Button
                    onClick(if (expanded) "Toggle mute" else "Show volume") {
                        onInteraction(); if (expanded) state.muted = !state.muted else expanded = true; true
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onInteraction(); if (expanded) state.muted = !state.muted else expanded = true },
                        onLongPress = { onInteraction(); expanded = !expanded }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            GlassIcon(if (state.muted || state.volume == 0f) icons.muted else icons.speaker, Color.White, Modifier.width(20.dp).height(20.dp))
        }
        if (expanded && width > 120f) {
            Canvas(
                Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
                    .height(24.dp)
                    .semantics {
                        contentDescription = "Volume"
                        progressBarRangeInfo = ProgressBarRangeInfo(state.volume, 0f..1f)
                        setProgress { state.volume = it.coerceIn(0f, 1f); true }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures {
                            state.volume = (it.x / size.width).coerceIn(0f, 1f)
                            state.muted = false
                            onInteraction()
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            state.volume = (change.position.x / size.width).coerceIn(0f, 1f)
                            state.muted = false
                            onInteraction()
                        }
                    }
            ) {
                val h = 5.dp.toPx()
                val top = (size.height - h) / 2f
                val v = if (state.muted) 0f else state.volume
                drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f))
                drawRoundRect(Color.White, Offset(0f, top), Size(size.width * v, h), CornerRadius(h / 2f))
            }
        }
    }
}

private fun speedLabel(speed: Float): String =
    (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "×"

private fun formatTime(seconds: Float): String {
    val s = seconds.coerceAtLeast(0f).toInt()
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/**
 * Safe-drawing padding that overlaps the chrome's own [edge] margin: each side gets the larger of its
 * inset and [edge] in total, so a landscape camera cutout pushes the chrome in only by the part of the
 * cutout that the normal margin does not already cover.
 */
@Composable
private fun Modifier.cutoutAwarePadding(edge: Dp = 16.dp): Modifier {
    val insets = WindowInsets.safeDrawing
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    return with(density) {
        fun extra(px: Int) = (px.toDp() - edge).coerceAtLeast(0.dp)
        padding(
            start = extra(if (direction == LayoutDirection.Ltr) insets.getLeft(this, direction) else insets.getRight(this, direction)),
            end = extra(if (direction == LayoutDirection.Ltr) insets.getRight(this, direction) else insets.getLeft(this, direction)),
            top = extra(insets.getTop(this)),
            bottom = extra(insets.getBottom(this)),
        )
    }
}
