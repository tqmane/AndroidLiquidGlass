package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sin

/** iOS system colors for Dynamic Island activities. */
object IslandColors {
    val Orange = Color(0xFFFF9F0A)
    val Green = Color(0xFF30D158)
    val Red = Color(0xFFFF453A)
    val SilentRed = Color(0xFFFF3B30)
    val Yellow = Color(0xFFFFD60A)
    val MusicPink = Color(0xFFFF375F)
    val AirDropBlue = Color(0xFF0A84FF)
    val Teal = Color(0xFF32D7D0)
    val Indigo = Color(0xFF5E5CE6)
    val SecondaryText = Color(0xFF98989F)
}

/**
 * Authentic iOS 6-bar stereo equalizer visualizer used by Now Playing and Ongoing Calls:
 * - Multi-frequency organic harmonic motion so bars dance musically instead of a rigid sine wave.
 * - Smoothly settles into 6 centered dots when [playing] is `false`, matching iOS Now Playing!
 * - Subtle dual-tone glow on taller peaks.
 */
@Composable
fun LiquidIslandWaveform(
    color: Color,
    playing: Boolean,
    modifier: Modifier = Modifier,
    bars: Int = 6,
) {
    val infinite = rememberInfiniteTransition()
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI * 6.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
    )
    val energy by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
    )

    Canvas(modifier) {
        val barWidth = (size.width / (bars * 1.9f)).coerceAtLeast(1.8.dp.toPx())
        val totalSpan = barWidth * bars + barWidth * 0.9f * (bars - 1)
        val startX = (size.width - totalSpan) / 2f
        val minDotH = barWidth

        // Center bars have fuller envelope than outer bars, like Apple Music's spectrum
        for (i in 0 until bars) {
            val centerBias = 1f - 0.36f * kotlin.math.abs((i - (bars - 1) / 2f) / ((bars - 1) / 2f).coerceAtLeast(1f))
            val w1 = sin(phase * (1.1f + 0.27f * i) + i * 1.15f)
            val w2 = sin(phase * (2.3f - 0.19f * i) + i * 2.4f)
            val w3 = cos(phase * (1.7f + 0.13f * i) - i * 0.8f)
            val rawWave = ((w1 * 0.48f + w2 * 0.34f + w3 * 0.18f) * 0.5f + 0.5f).coerceIn(0.08f, 1f)
            val activeFraction = (0.18f + 0.82f * rawWave * centerBias).coerceIn(0.15f, 1f)
            val h = lerp(minDotH, size.height * activeFraction, energy).coerceAtLeast(minDotH)
            val x = startX + i * barWidth * 1.9f
            val y = (size.height - h) / 2f

            if (energy > 0.1f && activeFraction > 0.55f) {
                drawRoundRect(
                    color = color.copy(alpha = 0.26f * energy),
                    topLeft = Offset(x - 1.dp.toPx(), y - 1.dp.toPx()),
                    size = Size(barWidth + 2.dp.toPx(), h + 2.dp.toPx()),
                    cornerRadius = CornerRadius(barWidth),
                )
            }
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        androidx.compose.ui.graphics.lerp(color, Color.White, 0.24f * energy),
                        color,
                    ),
                    startY = y,
                    endY = y + h,
                ),
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

/** Album artwork with concentric rounded corners, subtle glass inner rim, and rich gradient fallback. */
@Composable
fun LiquidIslandArtwork(
    artwork: ImageBitmap?,
    accentColor: Color,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedRectangle(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(0.6.dp, Color.White.copy(alpha = 0.16f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (artwork != null) {
            Image(
                bitmap = artwork,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            val secondary = androidx.compose.ui.graphics.lerp(accentColor, IslandColors.Indigo, 0.52f)
            val deep = androidx.compose.ui.graphics.lerp(accentColor, Color(0xFF0B0E26), 0.72f)
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.linearGradient(
                        listOf(accentColor, secondary, deep),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height),
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(this.size.width * 0.28f, this.size.height * 0.25f),
                        radius = this.size.width * 0.65f,
                    ),
                    radius = this.size.width * 0.65f,
                    center = Offset(this.size.width * 0.28f, this.size.height * 0.25f),
                )
            }
            GlassIcon(IslandIcons.MusicNote, Color.White.copy(alpha = 0.92f), Modifier.size(size * 0.46f))
        }
    }
}

@Composable
fun LiquidIslandNowPlayingCompactLeading(source: NowPlayingSource) {
    LiquidIslandArtwork(
        artwork = source.artwork,
        accentColor = source.accentColor,
        size = 23.dp,
        cornerRadius = 6.dp,
    )
}

@Composable
fun LiquidIslandNowPlayingCompactTrailing(source: NowPlayingSource) {
    LiquidIslandWaveform(
        color = source.accentColor,
        playing = source.isPlaying,
        modifier = Modifier.size(width = 24.dp, height = 15.dp),
    )
}

/**
 * Authentic iOS Now Playing Expanded Dynamic Island layout (`~184.dp` tall):
 * 1. Top Row: `54.dp` concentric rounded-square Album Art + Track Title & Artist right beside it + 6-bar colored Waveform.
 * 2. Middle Row: Tabular elapsed time + interactive scrubbable capsule progress bar (swells on touch!) + remaining time.
 * 3. Bottom Row: Balanced Previous / Play-Pause / Next transport buttons + trailing AirPlay route button.
 */
@Composable
fun LiquidIslandNowPlayingExpanded(
    source: NowPlayingSource,
    modifier: Modifier = Modifier,
) {
    val duration = source.durationMillis.coerceAtLeast(1L)
    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = (source.positionMillis.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (scrubbing) scrubFraction else liveFraction
    val barScale by animateFloatAsState(if (scrubbing) 1.55f else 1f, spring(0.7f, 600f))

    val elapsedSec = ((displayFraction * duration) / 1000f).toInt().coerceAtLeast(0)
    val remainingSec = ((duration / 1000L).toInt() - elapsedSec).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Header: Album Art + Title/Artist + Equalizer Waveform
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidIslandArtwork(
                artwork = source.artwork,
                accentColor = source.accentColor,
                size = 54.dp,
                cornerRadius = 13.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 13.dp, end = 10.dp),
            ) {
                BasicText(
                    text = source.title.ifEmpty { "Not Playing" },
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = source.artist.ifEmpty { "iPhone" },
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LiquidIslandWaveform(
                color = source.accentColor,
                playing = source.isPlaying,
                modifier = Modifier.size(width = 28.dp, height = 22.dp),
            )
        }

        // 2. Interactive Scrubber Bar + Elapsed / Remaining Timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(
                text = formatMediaSeconds(elapsedSec),
                style = TextStyle(
                    color = Color.White.copy(alpha = if (scrubbing) 0.92f else 0.56f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
            )
            val currentLive by rememberUpdatedState(liveFraction)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .pointerInput(duration) {
                        detectTapGestures { offset ->
                            val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            source.seekTo((f * duration).roundToLong())
                        }
                    }
                    .pointerInput(duration) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                scrubbing = true
                                scrubFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                source.seekTo((scrubFraction * duration).roundToLong())
                                scrubbing = false
                            },
                            onDragCancel = { scrubbing = false },
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                val base = if (scrubbing) scrubFraction else currentLive
                                scrubFraction = (base + delta / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                val trackH = (5.5f * barScale).dp
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(trackH)
                        .clip(Capsule())
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(displayFraction.coerceIn(0.015f, 1f))
                            .height(trackH)
                            .clip(Capsule())
                            .background(Color.White.copy(alpha = if (scrubbing) 1f else 0.86f))
                    )
                }
            }
            BasicText(
                text = "-${formatMediaSeconds(remainingSec)}",
                style = TextStyle(
                    color = Color.White.copy(alpha = if (scrubbing) 0.92f else 0.56f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
            )
        }

        // 3. Transport Controls + Trailing AirPlay Output Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(38.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IslandBounceButton(onClick = source::skipToPrevious, size = 42.dp) {
                    GlassIcon(GlassIcons.Backward, Color.White, Modifier.size(26.dp))
                }
                IslandBounceButton(onClick = source::playPause, size = 46.dp) {
                    GlassIcon(
                        icon = if (source.isPlaying) GlassIcons.Pause else GlassIcons.Play,
                        color = Color.White,
                        modifier = Modifier.size(29.dp),
                    )
                }
                IslandBounceButton(onClick = source::skipToNext, size = 42.dp) {
                    GlassIcon(GlassIcons.Forward, Color.White, Modifier.size(26.dp))
                }
            }
            IslandBounceButton(onClick = source::openAudioRoutePicker, size = 38.dp) {
                GlassIcon(IslandIcons.AirPlay, Color.White.copy(alpha = 0.85f), Modifier.size(21.dp))
            }
        }
    }
}

/** Authentic iOS Clock Timer Expanded Dynamic Island layout (`~90.dp` tall): Pause/Play + Cancel circles on left, label + large tabular digits on right. */
@Composable
fun LiquidIslandTimerExpanded(
    secondsRemaining: Int,
    isRunning: Boolean,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    label: String = "Timer",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IslandCircleAction(
                background = IslandColors.Orange.copy(alpha = 0.24f),
                size = 48.dp,
                onClick = onTogglePause,
            ) {
                GlassIcon(
                    icon = if (isRunning) GlassIcons.Pause else GlassIcons.Play,
                    color = IslandColors.Orange,
                    modifier = Modifier.size(21.dp),
                )
            }
            IslandCircleAction(
                background = Color.White.copy(alpha = 0.16f),
                size = 48.dp,
                onClick = onCancel,
            ) {
                GlassIcon(GlassIcons.Close, Color.White, Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(
                text = label,
                modifier = Modifier.padding(bottom = 5.dp),
                style = TextStyle(
                    color = IslandColors.Orange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            BasicText(
                text = formatMediaSeconds(secondsRemaining),
                style = TextStyle(
                    color = IslandColors.Orange,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

/**
 * Authentic iOS Incoming & Ongoing Phone Call Dynamic Island layout:
 * - [CallState.Incoming] (`88.dp` tall): Contact avatar + subtitle + caller name + Red Decline & Green Accept circles.
 * - [CallState.Active] (`140.dp` tall): Contact header with live green duration & waveform + 4-button Speaker / FaceTime / Mute / End Call row.
 */
@Composable
fun LiquidIslandCallExpanded(
    source: CallSource,
    modifier: Modifier = Modifier,
) {
    val initials = remember(source.callerName) {
        source.callerName.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "?" }
    }

    if (source.state == CallState.Incoming) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContactAvatar(source.callerPhoto, initials, 50.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                BasicText(
                    text = source.callerDetail.ifEmpty { "iPhone" },
                    style = TextStyle(IslandColors.SecondaryText, 13.sp, FontWeight.Medium),
                    maxLines = 1,
                )
                BasicText(
                    text = source.callerName.ifEmpty { "Unknown Caller" },
                    style = TextStyle(Color.White, 19.sp, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IslandCircleAction(
                    background = IslandColors.Red,
                    size = 48.dp,
                    onClick = source::decline,
                ) {
                    GlassIcon(IslandIcons.PhoneFilled, Color.White, Modifier.size(23.dp).graphicsLayer { rotationZ = 135f })
                }
                IslandCircleAction(
                    background = IslandColors.Green,
                    size = 48.dp,
                    onClick = source::answer,
                ) {
                    GlassIcon(IslandIcons.PhoneFilled, Color.White, Modifier.size(23.dp))
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ContactAvatar(source.callerPhoto, initials, 42.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    BasicText(
                        text = source.callerName.ifEmpty { "Active Call" },
                        style = TextStyle(Color.White, 17.sp, FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = formatMediaSeconds(source.elapsedSeconds),
                        style = TextStyle(
                            color = IslandColors.Green,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
                LiquidIslandWaveform(
                    color = IslandColors.Green,
                    playing = !source.isMuted,
                    modifier = Modifier.size(26.dp, 18.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val speakerOn = source.isSpeakerOn
                IslandCircleAction(
                    background = if (speakerOn) Color.White else Color.White.copy(alpha = 0.15f),
                    size = 48.dp,
                    onClick = { source.updateSpeaker(!speakerOn) },
                ) {
                    GlassIcon(IslandIcons.SpeakerWave, if (speakerOn) Color.Black else Color.White, Modifier.size(21.dp))
                }

                IslandCircleAction(
                    background = Color.White.copy(alpha = 0.15f),
                    size = 48.dp,
                    onClick = {},
                ) {
                    GlassIcon(IslandIcons.VideoCamera, Color.White, Modifier.size(21.dp))
                }

                val muted = source.isMuted
                IslandCircleAction(
                    background = if (muted) Color.White else Color.White.copy(alpha = 0.15f),
                    size = 48.dp,
                    onClick = { source.updateMuted(!muted) },
                ) {
                    GlassIcon(GlassIcons.Mic, if (muted) Color.Black else Color.White, Modifier.size(21.dp))
                }

                IslandCircleAction(
                    background = IslandColors.Red,
                    size = 48.dp,
                    onClick = source::end,
                ) {
                    GlassIcon(IslandIcons.PhoneFilled, Color.White, Modifier.size(22.dp).graphicsLayer { rotationZ = 135f })
                }
            }
        }
    }
}

@Composable
private fun ContactAvatar(photo: ImageBitmap?, initials: String, size: Dp) {
    val shape = RoundedRectangle(size / 2)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF6E7485), Color(0xFF434754)))),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            BasicText(initials, style = TextStyle(Color.White, (size.value * 0.38f).sp, FontWeight.SemiBold))
        }
    }
}

/**
 * Iconic iOS Face ID Dynamic Island squircle (`156 x 156.dp`, `42.dp` radius):
 * Animates from scanning Face ID corner brackets + smiling face glyph into a glowing emerald circle + stroke checkmark!
 */
@Composable
fun LiquidIslandFaceIdExpanded(
    approved: Boolean,
    modifier: Modifier = Modifier,
) {
    val checkProgress = remember { Animatable(if (approved) 1f else 0f) }
    LaunchedEffect(approved) {
        if (approved) {
            checkProgress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 260f))
        } else {
            checkProgress.snapTo(0f)
        }
    }
    val infinite = rememberInfiniteTransition()
    val scanPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(76.dp)) {
            val p = checkProgress.value.coerceIn(0f, 1f)
            val faceAlpha = (1f - p * 1.8f).coerceIn(0f, 1f)
            val stroke = 3.2.dp.toPx()
            val w = size.width
            val h = size.height

            // 1. Scanning Face ID brackets + eyes + nose + smile
            if (faceAlpha > 0.01f) {
                val breathe = 1f + 0.035f * sin(scanPulse)
                val inset = w * 0.08f * (2f - breathe)
                val cornerLen = w * 0.24f
                val radius = w * 0.16f
                val faceColor = androidx.compose.ui.graphics.lerp(Color(0xFF64D2FF), IslandColors.Green, p).copy(alpha = faceAlpha)

                fun cornerArc(sx: Float, sy: Float, dx: Float, dy: Float) {
                    val path = Path().apply {
                        moveTo(sx, sy + dy * cornerLen)
                        lineTo(sx, sy + dy * radius)
                        quadraticTo(sx, sy, sx + dx * radius, sy)
                        lineTo(sx + dx * cornerLen, sy)
                    }
                    drawPath(path, faceColor, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                cornerArc(inset, inset, 1f, 1f)
                cornerArc(w - inset, inset, -1f, 1f)
                cornerArc(inset, h - inset, 1f, -1f)
                cornerArc(w - inset, h - inset, -1f, -1f)

                // Eyes
                drawLine(faceColor, Offset(w * 0.36f, h * 0.35f), Offset(w * 0.36f, h * 0.43f), stroke, StrokeCap.Round)
                drawLine(faceColor, Offset(w * 0.64f, h * 0.35f), Offset(w * 0.64f, h * 0.43f), stroke, StrokeCap.Round)
                // Nose
                val nose = Path().apply {
                    moveTo(w * 0.50f, h * 0.37f)
                    lineTo(w * 0.50f, h * 0.53f)
                    quadraticTo(w * 0.50f, h * 0.56f, w * 0.45f, h * 0.56f)
                }
                drawPath(nose, faceColor, style = Stroke(stroke * 0.9f, cap = StrokeCap.Round))
                // Smile
                val smile = Path().apply {
                    moveTo(w * 0.35f, h * 0.65f)
                    quadraticTo(w * 0.50f, h * 0.76f, w * 0.65f, h * 0.65f)
                }
                drawPath(smile, faceColor, style = Stroke(stroke, cap = StrokeCap.Round))
            }

            // 2. Approved glowing emerald ring + animated checkmark
            if (p > 0.05f) {
                val ringP = ((p - 0.05f) / 0.65f).coerceIn(0f, 1f)
                val checkP = ((p - 0.32f) / 0.68f).coerceIn(0f, 1f)
                val ringR = w * 0.42f

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(IslandColors.Green.copy(alpha = 0.25f * ringP), Color.Transparent),
                        center = center,
                        radius = ringR * 1.45f,
                    ),
                    radius = ringR * 1.45f,
                    center = center,
                )
                drawArc(
                    color = IslandColors.Green,
                    startAngle = -90f,
                    sweepAngle = 360f * ringP,
                    useCenter = false,
                    topLeft = Offset(center.x - ringR, center.y - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = stroke * 1.05f, cap = StrokeCap.Round),
                )

                if (checkP > 0.01f) {
                    val p0 = Offset(w * 0.33f, h * 0.52f)
                    val p1 = Offset(w * 0.45f, h * 0.64f)
                    val p2 = Offset(w * 0.68f, h * 0.38f)
                    val checkPath = Path().apply {
                        moveTo(p0.x, p0.y)
                        val seg1 = (checkP / 0.42f).coerceIn(0f, 1f)
                        lineTo(lerp(p0.x, p1.x, seg1), lerp(p0.y, p1.y, seg1))
                        if (checkP > 0.42f) {
                            val seg2 = ((checkP - 0.42f) / 0.58f).coerceIn(0f, 1f)
                            lineTo(lerp(p1.x, p2.x, seg2), lerp(p1.y, p2.y, seg2))
                        }
                    }
                    drawPath(
                        path = checkPath,
                        color = IslandColors.Green,
                        style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}

/**
 * Authentic iOS MagSafe / USB-C Charging alert pill (`346 x 58.dp`):
 * `"Charging"` on the left, glowing emerald percentage + rounded iOS battery with lightning bolt on the right.
 */
@Composable
fun LiquidIslandChargingExpanded(
    level: Float = 0.78f,
    modifier: Modifier = Modifier,
) {
    val animatedLevel = remember { Animatable((level - 0.18f).coerceAtLeast(0.05f)) }
    LaunchedEffect(level) {
        animatedLevel.animateTo(level.coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = 180f))
    }
    val pct = (animatedLevel.value * 100).toInt()

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = "Charging",
            style = TextStyle(Color.White, 16.sp, FontWeight.SemiBold),
        )
        Spacer(Modifier.weight(1f))
        BasicText(
            text = "$pct%",
            modifier = Modifier.padding(end = 9.dp),
            style = TextStyle(
                color = IslandColors.Green,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
        )
        Canvas(Modifier.size(width = 36.dp, height = 17.dp)) {
            val nubW = 2.2.dp.toPx()
            val bodyW = size.width - nubW - 1.5.dp.toPx()
            val r = 4.8.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                size = Size(bodyW, size.height),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(1.3.dp.toPx()),
            )
            val pad = 2.2.dp.toPx()
            val fillW = ((bodyW - pad * 2f) * animatedLevel.value).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = IslandColors.Green,
                topLeft = Offset(pad, pad),
                size = Size(fillW, size.height - pad * 2f),
                cornerRadius = CornerRadius(r - pad, r - pad),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.4f),
                topLeft = Offset(size.width - nubW, size.height * 0.30f),
                size = Size(nubW, size.height * 0.40f),
                cornerRadius = CornerRadius(nubW / 2f),
            )
            // Crisp white lightning bolt centered over the battery
            val cx = bodyW / 2f
            val cy = size.height / 2f
            val bolt = Path().apply {
                moveTo(cx + 1.5.dp.toPx(), cy - 5.8.dp.toPx())
                lineTo(cx - 3.2.dp.toPx(), cy + 0.6.dp.toPx())
                lineTo(cx + 0.2.dp.toPx(), cy + 0.6.dp.toPx())
                lineTo(cx - 1.5.dp.toPx(), cy + 5.8.dp.toPx())
                lineTo(cx + 3.2.dp.toPx(), cy - 0.6.dp.toPx())
                lineTo(cx - 0.2.dp.toPx(), cy - 0.6.dp.toPx())
                close()
            }
            drawPath(bolt, Color.White)
        }
    }
}

/**
 * Authentic iOS Silent / Ring toggle pill (`284 x 56.dp`):
 * - Silent ON: bright `#FF3B30` capsule badge on the left holding a white slashed bell that performs a damped shake, `"Silent"` in `#FF3B30` on the right!
 * - Ring ON: swinging white bell on the left, `"Ring"` in white on the right!
 */
@Composable
fun LiquidIslandSilentExpanded(
    isSilent: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(isSilent) {
        shake.snapTo(1f)
        shake.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 360f))
    }
    val bellAngle = sin(shake.value * PI.toFloat() * 3f) * 18f * shake.value

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSilent) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .width(54.dp)
                    .clip(Capsule())
                    .background(IslandColors.SilentRed),
                contentAlignment = Alignment.Center,
            ) {
                GlassIcon(
                    icon = IslandIcons.BellSlash,
                    color = Color.White,
                    modifier = Modifier.size(19.dp).graphicsLayer { rotationZ = bellAngle },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .width(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassIcon(
                    icon = IslandIcons.Bell,
                    color = Color.White,
                    modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = bellAngle },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        BasicText(
            text = if (isSilent) "Silent" else "Ring",
            modifier = Modifier.padding(end = 8.dp),
            style = TextStyle(
                color = if (isSilent) IslandColors.SilentRed else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

/** Authentic iOS AirDrop Live Activity (Compact & Expanded) with concentric radio arcs and circular progress ring. */
@Composable
fun LiquidIslandAirDropCompactTrailing(progress: Float) {
    IslandCircularRing(
        progress = progress,
        color = IslandColors.AirDropBlue,
        size = 21.dp,
        strokeWidth = 2.4.dp,
    )
}

@Composable
fun LiquidIslandAirDropExpanded(
    progress: Float,
    senderName: String = "Yuki's iPhone",
    itemSummary: String = "Receiving 3 Photos",
    modifier: Modifier = Modifier,
) {
    val done = progress >= 0.995f
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedRectangle(24.dp))
                .background(IslandColors.AirDropBlue.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            GlassIcon(IslandIcons.AirDrop, IslandColors.AirDropBlue, Modifier.size(27.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
        ) {
            BasicText(
                text = "AirDrop · $senderName",
                style = TextStyle(IslandColors.AirDropBlue, 13.sp, FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = if (done) "Completed" else itemSummary,
                style = TextStyle(Color.White, 17.sp, FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            IslandCircularRing(
                progress = progress,
                color = if (done) IslandColors.Green else IslandColors.AirDropBlue,
                size = 42.dp,
                strokeWidth = 3.6.dp,
            )
            if (done) {
                GlassIcon(GlassIcons.Check, IslandColors.Green, Modifier.size(18.dp))
            } else {
                BasicText(
                    text = "${(progress * 100).toInt()}%",
                    style = TextStyle(Color.White, 11.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

/** Authentic iOS AirPods Pro Connection Banner (Compact & Expanded) with floating earbuds & circular battery ring. */
@Composable
fun LiquidIslandAirPodsExpanded(
    deviceName: String = "AirPods Pro",
    batteryLevel: Float = 0.94f,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition()
    val bob by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedRectangle(24.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            GlassIcon(
                icon = IslandIcons.AirPodsPro,
                color = Color.White,
                modifier = Modifier.size(28.dp).graphicsLayer { translationY = bob.dp.toPx() },
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
        ) {
            BasicText("Connected", style = TextStyle(IslandColors.SecondaryText, 13.sp, FontWeight.Medium))
            BasicText(deviceName, style = TextStyle(Color.White, 18.sp, FontWeight.SemiBold), maxLines = 1)
        }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            IslandCircularRing(
                progress = batteryLevel,
                color = IslandColors.Green,
                size = 42.dp,
                strokeWidth = 3.6.dp,
            )
            BasicText(
                text = "${(batteryLevel * 100).toInt()}",
                style = TextStyle(IslandColors.Green, 13.sp, FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
        }
    }
}

/** Authentic iOS Screen Recording Expanded layout with pulsing red indicator, live MM:SS, and double-ring Stop button. */
@Composable
fun LiquidIslandScreenRecordingExpanded(
    elapsedSeconds: Int,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition()
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .graphicsLayer { alpha = pulse }
                        .clip(Capsule())
                        .background(IslandColors.Red)
                )
                BasicText(
                    text = formatMediaSeconds(elapsedSeconds, padMinutes = true),
                    modifier = Modifier.padding(start = 7.dp),
                    style = TextStyle(IslandColors.Red, 15.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.height(2.dp))
            BasicText("Screen Recording", style = TextStyle(Color.White, 16.sp, FontWeight.Medium))
        }

        IslandBounceButton(onClick = onStop, size = 46.dp) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(Capsule())
                    .border(2.4.dp, Color.White, Capsule()),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedRectangle(4.5.dp))
                        .background(IslandColors.Red)
                )
            }
        }
    }
}

/** Authentic iOS Delivery Live Activity Expanded layout with route milestones, courier badge, and ETA. */
@Composable
fun LiquidIslandDeliveryExpanded(
    etaMinutes: Int = 8,
    statusTitle: String = "Out for delivery",
    orderDetail: String = "Courier is 4 stops away · Order #204",
    progress: Float = 0.68f,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedRectangle(12.dp))
                    .background(IslandColors.Teal.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                GlassIcon(IslandIcons.PackageBox, IslandColors.Teal, Modifier.size(22.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                BasicText(statusTitle, style = TextStyle(Color.White, 16.sp, FontWeight.SemiBold), maxLines = 1)
                BasicText(orderDetail, style = TextStyle(IslandColors.SecondaryText, 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText("$etaMinutes min", style = TextStyle(IslandColors.Teal, 19.sp, FontWeight.Bold, fontFeatureSettings = "tnum"))
                BasicText("ETA", style = TextStyle(IslandColors.SecondaryText, 11.sp, FontWeight.Medium))
            }
        }

        // Route milestone progress bar with glowing courier dot
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val cy = size.height / 2f
            val trackH = 4.5.dp.toPx()
            val p = progress.coerceIn(0f, 1f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            val fillW = max(trackH, size.width * p)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(IslandColors.Teal.copy(alpha = 0.7f), IslandColors.Teal)),
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(fillW, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
            listOf(0.02f, 0.35f, 0.68f, 0.98f).forEach { stop ->
                val sx = size.width * stop
                val passed = stop <= p + 0.01f
                drawCircle(
                    color = if (passed) IslandColors.Teal else Color(0xFF3A3A3C),
                    radius = 3.5.dp.toPx(),
                    center = Offset(sx, cy),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(IslandColors.Teal.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(fillW, cy),
                    radius = 10.dp.toPx(),
                ),
                radius = 10.dp.toPx(),
                center = Offset(fillW, cy),
            )
            drawCircle(Color.White, 4.5.dp.toPx(), Offset(fillW, cy))
        }
    }
}

/**
 * iOS Siri / Apple Intelligence Dynamic Island layout paired with [DynamicIslandGlow.SiriAura]:
 * Multi-layered glowing chromatic Siri orb + fluid voice waveform + live prompt.
 */
@Composable
fun LiquidIslandSiriOrb(size: Dp, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition()
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        rotate(angle, center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFF4895FF),
                        Color(0xFFB558FF),
                        Color(0xFFFF4F8B),
                        Color(0xFFFF9E3D),
                        Color(0xFF36D6E7),
                        Color(0xFF4895FF),
                    ),
                    center = center,
                ),
                radius = r,
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.1f), Color.Transparent),
                center = center + Offset(-r * 0.2f, -r * 0.2f),
                radius = r * 0.85f,
            ),
            radius = r * 0.85f,
        )
    }
}

@Composable
fun LiquidIslandSiriExpanded(
    prompt: String = "What's on my schedule today?",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidIslandSiriOrb(size = 36.dp)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
        ) {
            BasicText("Apple Intelligence", style = TextStyle(Color(0xFFB58CFF), 12.sp, FontWeight.SemiBold))
            Spacer(Modifier.height(2.dp))
            BasicText(prompt, style = TextStyle(Color.White, 16.sp, FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LiquidIslandWaveform(
            color = Color(0xFF7AD7FF),
            playing = true,
            modifier = Modifier.size(26.dp, 18.dp),
        )
    }
}

@Composable
internal fun IslandCircularRing(
    progress: Float,
    color: Color,
    size: Dp,
    strokeWidth: Dp,
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), spring(0.85f, 260f))
    Canvas(Modifier.size(size)) {
        val sw = strokeWidth.toPx()
        val arcSize = Size(this.size.width - sw, this.size.height - sw)
        val topLeft = Offset(sw / 2f, sw / 2f)
        drawArc(color.copy(alpha = 0.24f), 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
        drawArc(color, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

@Composable
private fun IslandCircleAction(
    background: Color,
    size: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(0.6f, 680f))
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (pressed) 0.78f else 1f
            }
            .clip(Capsule())
            .background(background)
            .clickable(interaction, null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun IslandBounceButton(
    onClick: () -> Unit,
    size: Dp,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.84f else 1f, spring(0.58f, 700f))
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (pressed) 0.58f else 1f
            }
            .clip(Capsule())
            .background(if (pressed) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(interaction, null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

fun formatMediaSeconds(totalSeconds: Int, padMinutes: Boolean = false): String {
    val s = totalSeconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = (s % 60).toString().padStart(2, '0')
    val minStr = if (padMinutes) mins.toString().padStart(2, '0') else mins.toString()
    return "$minStr:$secs"
}

/** Crisp SF Symbols-inspired vector glyphs tailored for Dynamic Island activities. */
object IslandIcons {
    private fun fillIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathBuilder = block)
        }.build()

    private fun strokeIcon(name: String, width: Float = 2f, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    val MusicNote: ImageVector = fillIcon("music.note") {
        moveTo(9f, 17.5f)
        arcTo(2.5f, 2.2f, 0f, true, true, 9f, 13.1f)
        lineTo(9f, 6f)
        lineTo(19f, 4f)
        lineTo(19f, 15.5f)
        arcTo(2.5f, 2.2f, 0f, true, true, 17f, 13.4f)
        lineTo(17f, 7.6f)
        lineTo(11f, 8.8f)
        lineTo(11f, 17.5f)
        close()
    }

    val AirPlay: ImageVector = ImageVector.Builder("airplayaudio", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(6.2f, 15.6f)
            arcTo(7.2f, 7.2f, 0f, true, true, 17.8f, 15.6f)
            moveTo(8.7f, 13.2f)
            arcTo(4.2f, 4.2f, 0f, true, true, 15.3f, 13.2f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 13.5f)
            lineTo(17f, 20f)
            lineTo(7f, 20f)
            close()
        }
    }.build()

    val AirDrop: ImageVector = ImageVector.Builder("airdrop", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(5.2f, 17.2f)
            arcTo(8.5f, 8.5f, 0f, true, true, 18.8f, 17.2f)
            moveTo(7.6f, 14.8f)
            arcTo(5.5f, 5.5f, 0f, true, true, 16.4f, 14.8f)
            moveTo(10f, 12.6f)
            arcTo(2.6f, 2.6f, 0f, true, true, 14f, 12.6f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 13.8f)
            lineTo(16.2f, 20.2f)
            lineTo(7.8f, 20.2f)
            close()
        }
    }.build()

    val AirPodsPro: ImageVector = fillIcon("airpodspro") {
        // Left earbud
        moveTo(5.5f, 6.5f)
        curveTo(3.2f, 6.5f, 2f, 8.2f, 2f, 10.2f)
        curveTo(2f, 12.2f, 3.4f, 13.6f, 5.5f, 13.6f)
        lineTo(6.8f, 13.6f)
        lineTo(6.8f, 19.2f)
        curveTo(6.8f, 20.1f, 7.5f, 20.8f, 8.4f, 20.8f)
        curveTo(9.3f, 20.8f, 10f, 20.1f, 10f, 19.2f)
        lineTo(10f, 9.6f)
        curveTo(10f, 7.8f, 8.2f, 6.5f, 5.5f, 6.5f)
        close()
        // Right earbud
        moveTo(18.5f, 6.5f)
        curveTo(20.8f, 6.5f, 22f, 8.2f, 22f, 10.2f)
        curveTo(22f, 12.2f, 20.6f, 13.6f, 18.5f, 13.6f)
        lineTo(17.2f, 13.6f)
        lineTo(17.2f, 19.2f)
        curveTo(17.2f, 20.1f, 16.5f, 20.8f, 15.6f, 20.8f)
        curveTo(14.7f, 20.8f, 14f, 20.1f, 14f, 19.2f)
        lineTo(14f, 9.6f)
        curveTo(14f, 7.8f, 15.8f, 6.5f, 18.5f, 6.5f)
        close()
    }

    val PhoneFilled: ImageVector = fillIcon("phone.fill") {
        moveTo(6.6f, 10.8f)
        quadTo(8.6f, 14.9f, 13.2f, 17.4f)
        lineTo(15.4f, 15.2f)
        quadTo(15.9f, 14.7f, 16.6f, 15f)
        quadTo(18.2f, 15.6f, 20f, 15.6f)
        quadTo(21f, 15.6f, 21f, 16.6f)
        lineTo(21f, 20f)
        quadTo(21f, 21f, 20f, 21f)
        quadTo(11.6f, 21f, 3f, 12.4f)
        quadTo(3f, 3f, 4f, 3f)
        lineTo(7.5f, 3f)
        quadTo(8.5f, 3f, 8.5f, 4f)
        quadTo(8.5f, 5.8f, 9.1f, 7.4f)
        quadTo(9.3f, 8.1f, 8.8f, 8.6f)
        close()
    }

    val SpeakerWave: ImageVector = ImageVector.Builder("speaker.wave.2.fill", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3.5f, 9.2f); lineTo(7.2f, 9.2f); lineTo(12f, 5f); lineTo(12f, 19f); lineTo(7.2f, 14.8f); lineTo(3.5f, 14.8f); close()
        }
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(15.2f, 9.2f); arcTo(4.2f, 4.2f, 0f, false, true, 15.2f, 14.8f)
            moveTo(17.8f, 6.8f); arcTo(7.5f, 7.5f, 0f, false, true, 17.8f, 17.2f)
        }
    }.build()

    val VideoCamera: ImageVector = fillIcon("video.fill") {
        moveTo(3f, 7.5f)
        quadTo(3f, 6f, 4.5f, 6f)
        lineTo(13.5f, 6f)
        quadTo(15f, 6f, 15f, 7.5f)
        lineTo(15f, 16.5f)
        quadTo(15f, 18f, 13.5f, 18f)
        lineTo(4.5f, 18f)
        quadTo(3f, 18f, 3f, 16.5f)
        close()
        moveTo(16f, 10.2f)
        lineTo(21f, 7.2f)
        lineTo(21f, 16.8f)
        lineTo(16f, 13.8f)
        close()
    }

    val Bell: ImageVector = fillIcon("bell.fill") {
        moveTo(12f, 2.5f)
        quadTo(17.5f, 2.5f, 18f, 9f)
        lineTo(18f, 14.2f)
        lineTo(20f, 17f)
        lineTo(4f, 17f)
        lineTo(6f, 14.2f)
        lineTo(6f, 9f)
        quadTo(6.5f, 2.5f, 12f, 2.5f)
        close()
        moveTo(9.5f, 18.5f)
        lineTo(14.5f, 18.5f)
        quadTo(14f, 21.2f, 12f, 21.2f)
        quadTo(10f, 21.2f, 9.5f, 18.5f)
        close()
    }

    val BellSlash: ImageVector = fillIcon("bell.slash.fill") {
        moveTo(12f, 2.5f)
        quadTo(17.5f, 2.5f, 18f, 9f)
        lineTo(18f, 14.2f)
        lineTo(20f, 17f)
        lineTo(4f, 17f)
        lineTo(6f, 14.2f)
        lineTo(6f, 9f)
        quadTo(6.5f, 2.5f, 12f, 2.5f)
        close()
        moveTo(9.5f, 18.5f)
        lineTo(14.5f, 18.5f)
        quadTo(14f, 21.2f, 12f, 21.2f)
        quadTo(10f, 21.2f, 9.5f, 18.5f)
        close()
        moveTo(3.2f, 2.4f)
        lineTo(21.6f, 20.8f)
        lineTo(20.2f, 22.2f)
        lineTo(1.8f, 3.8f)
        close()
    }

    val Flashlight: ImageVector = fillIcon("flashlight.on.fill") {
        moveTo(7f, 2f); lineTo(17f, 2f); lineTo(17f, 6f); lineTo(14.5f, 10f); lineTo(14.5f, 21f)
        quadTo(14.5f, 22f, 13.5f, 22f); lineTo(10.5f, 22f); quadTo(9.5f, 22f, 9.5f, 21f); lineTo(9.5f, 10f); lineTo(7f, 6f); close()
    }

    val PackageBox: ImageVector = fillIcon("shippingbox.fill") {
        moveTo(12f, 2f); lineTo(21f, 6.5f); lineTo(12f, 11f); lineTo(3f, 6.5f); close()
        moveTo(2.5f, 8f); lineTo(11.2f, 12.4f); lineTo(11.2f, 22f); lineTo(2.5f, 17.5f); close()
        moveTo(21.5f, 8f); lineTo(21.5f, 17.5f); lineTo(12.8f, 22f); lineTo(12.8f, 12.4f); close()
    }

    val FaceId: ImageVector = strokeIcon("faceid", 2f) {
        moveTo(4f, 8f); lineTo(4f, 5.5f); quadTo(4f, 4f, 5.5f, 4f); lineTo(8f, 4f)
        moveTo(16f, 4f); lineTo(18.5f, 4f); quadTo(20f, 4f, 20f, 5.5f); lineTo(20f, 8f)
        moveTo(4f, 16f); lineTo(4f, 18.5f); quadTo(4f, 20f, 5.5f, 20f); lineTo(8f, 20f)
        moveTo(16f, 20f); lineTo(18.5f, 20f); quadTo(20f, 20f, 20f, 18.5f); lineTo(20f, 16f)
        moveTo(9f, 9f); lineTo(9f, 10.5f)
        moveTo(15f, 9f); lineTo(15f, 10.5f)
        moveTo(12f, 9.5f); lineTo(12f, 13f); lineTo(10.8f, 13f)
        moveTo(8.8f, 15.5f); quadTo(12f, 18f, 15.2f, 15.5f)
    }
}
