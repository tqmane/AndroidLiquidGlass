package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.catalog.utils.SystemBackHandler
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/** How the Dynamic Island presents its activity, as in ActivityKit's `DynamicIsland` presentations. */
enum class DynamicIslandPresentation {
    /** No activity: the bare camera/sensor pill. */
    Idle,

    /** Leading and trailing views beside the sensors. */
    Compact,

    /** Two activities: the attached one keeps its leading view and a second activity detaches as a minimal droplet. */
    Minimal,

    /** Long-press or alert arrival: the island unrolls into a rounded card. */
    Expanded,
}

/** Hardware privacy dot rendered inside the TrueDepth sensor zone on iOS when mic or camera is active. */
enum class DynamicIslandPrivacyIndicator {
    None,
    Microphone,
    Camera,
}

/**
 * Dynamic lighting modes for [LiquidDynamicIsland]:
 * - [None]: Pure OLED black with directional glass catchlight and optional `keylineTint`.
 * - [Ambient]: Soft inner radial bloom + subtle outer halo (e.g., Now Playing album backlight, Charging MagSafe green, Face ID emerald).
 * - [SiriAura]: Flowing chromatic Apple Intelligence / Siri edge aura with multi-layered outer bloom and inner rim sheen.
 */
@Immutable
sealed class DynamicIslandGlow {
    data object None : DynamicIslandGlow()

    data class Ambient(
        val color: Color,
        val secondaryColor: Color = Color.Unspecified,
        val intensity: Float = 1f,
        val focusRight: Boolean = false,
    ) : DynamicIslandGlow()

    data class SiriAura(
        val intensity: Float = 1f,
        val pulse: Float = 0f,
    ) : DynamicIslandGlow()
}

/** iPhone Pro Dynamic Island geometry in points (= dp), matched to Apple's Live Activities HIG & iOS 26 captures. */
@Immutable
object LiquidDynamicIslandDefaults {
    val IdleWidth: Dp = 125.dp
    val Height: Dp = 37.dp
    val Top: Dp = 14.dp

    /** Outer margin between a compact view and the island's left/right cap; Apple HIG keeps 0 gap against the camera. */
    val CompactSidePadding: Dp = 8.dp

    /** With two activities the attached one keeps only its leading view, growing the island leftward by this much. */
    val MinimalLeadingWidth: Dp = 34.dp
    val MinimalGap: Dp = 10.dp
    val ExpandedInset: Dp = 14.dp
    val ExpandedCornerRadius: Dp = 44.dp
    val ExpandedPadding: Dp = 24.dp
}

private val SiriPalette = listOf(
    Color(0xFF4895FF),
    Color(0xFFB558FF),
    Color(0xFFFF4F8B),
    Color(0xFFFF9E3D),
    Color(0xFF36D6E7),
    Color(0xFF4895FF),
)

/**
 * Computes a tangent-continuous cubic Bézier liquid bridge (metaball neck) between two rounded capsules/circles
 * [leftRect] and [rightRect] while they split apart or merge back together.
 *
 * Returns `null` once the gap exceeds [pinchDistance] (where surface tension snaps the droplet free).
 */
internal fun buildIslandMetaballNeck(
    leftRect: Rect,
    rightRect: Rect,
    pinchDistance: Float,
): Path? {
    val gap = rightRect.left - leftRect.right
    if (pinchDistance <= 0f || gap >= pinchDistance) return null
    val r1 = leftRect.height / 2f
    val r2 = rightRect.height / 2f
    if (r1 <= 1f || r2 <= 1f) return null

    val c1 = Offset(leftRect.right - r1, leftRect.center.y)
    val c2 = Offset(rightRect.left + r2, rightRect.center.y)
    val d = (c2 - c1).getDistance()
    if (d <= abs(r1 - r2) + 0.5f) return null

    // Normalized proximity: 1 when overlapping/touching, 0 right at pinch-off.
    val proximity = ((pinchDistance - gap) / pinchDistance).coerceIn(0f, 1f)
    // Smooth waist factor: thick when emerging, thins rapidly right before snapping apart.
    val v = 0.52f * sqrt(proximity)
    if (v < 0.025f) return null

    val u1 = if (d < r1 + r2) acos(((r1 * r1 + d * d - r2 * r2) / (2f * r1 * d)).coerceIn(-1f, 1f)) else 0f
    val u2 = if (d < r1 + r2) acos(((r2 * r2 + d * d - r1 * r1) / (2f * r2 * d)).coerceIn(-1f, 1f)) else 0f
    val between = atan2(c2.y - c1.y, c2.x - c1.x)
    val maxSpread = acos(((r1 - r2) / d).coerceIn(-1f, 1f))

    val a1 = between + u1 + (maxSpread - u1) * v
    val a2 = between - u1 - (maxSpread - u1) * v
    val a3 = between + PI.toFloat() - u2 - (PI.toFloat() - u2 - maxSpread) * v
    val a4 = between - PI.toFloat() + u2 + (PI.toFloat() - u2 - maxSpread) * v

    fun dir(angle: Float) = Offset(cos(angle), sin(angle))

    val p1 = c1 + dir(a1) * r1
    val p2 = c1 + dir(a2) * r1
    val p3 = c2 + dir(a3) * r2
    val p4 = c2 + dir(a4) * r2

    val totalR = r1 + r2
    val handleScale = min(v * 2.3f, (p1 - p3).getDistance() / totalR) * min(1f, d * 2f / totalR)
    val h1 = p1 + dir(a1 - PI.toFloat() / 2f) * (r1 * handleScale)
    val h2 = p2 + dir(a2 + PI.toFloat() / 2f) * (r1 * handleScale)
    val h3 = p3 + dir(a3 + PI.toFloat() / 2f) * (r2 * handleScale)
    val h4 = p4 + dir(a4 - PI.toFloat() / 2f) * (r2 * handleScale)

    return Path().apply {
        moveTo(p1.x, p1.y)
        cubicTo(h1.x, h1.y, h3.x, h3.y, p3.x, p3.y)
        lineTo(p4.x, p4.y)
        cubicTo(h4.x, h4.y, h2.x, h2.y, p2.x, p2.y)
        close()
    }
}

/**
 * Builds the unified silhouette path of the main island pill, optional detached minimal droplet, and the
 * liquid metaball neck connecting them before surface-tension pinch-off.
 */
internal fun buildUnifiedDynamicIslandPath(
    mainRect: Rect,
    mainCornerRadius: Float,
    minimalRect: Rect?,
    pinchDistance: Float,
): Path {
    val clampedMainR = mainCornerRadius.coerceIn(0f, min(mainRect.width, mainRect.height) / 2f)
    val mainPath = Path().apply {
        addRoundRect(RoundRect(mainRect, CornerRadius(clampedMainR, clampedMainR)))
    }
    if (minimalRect == null || minimalRect.width <= 0.5f || minimalRect.height <= 0.5f) {
        return mainPath
    }
    val miniR = min(minimalRect.width, minimalRect.height) / 2f
    val neck = buildIslandMetaballNeck(mainRect, minimalRect, pinchDistance)
    if (neck == null && minimalRect.left > mainRect.right + 0.5f) {
        mainPath.addRoundRect(RoundRect(minimalRect, CornerRadius(miniR, miniR)))
        return mainPath
    }
    val miniPath = Path().apply {
        addRoundRect(RoundRect(minimalRect, CornerRadius(miniR, miniR)))
    }
    var combined = Path.combine(PathOperation.Union, mainPath, miniPath)
    if (neck != null) {
        combined = Path.combine(PathOperation.Union, combined, neck)
    }
    return combined
}

/**
 * Authentic iOS Dynamic Island component with:
 * - Coupled asymmetric width/height spring physics & volume-preserving landing squish
 * - True gooey metaball droplet split & merge for [DynamicIslandPresentation.Minimal]
 * - ActivityKit `keylineTint`, top-lip optical specular catchlight, ambient inner bloom, and Siri chromatic edge aura
 * - TrueDepth optical sensor lens detail & live microphone/camera privacy indicator dot
 * - Rubber-band directional touch swell, horizontal swipe-to-hide, pull-down-to-expand, and swipe-up-to-collapse
 */
@Composable
fun BoxScope.LiquidDynamicIsland(
    presentation: DynamicIslandPresentation,
    onPresentationChange: (DynamicIslandPresentation) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onMinimalClick: (() -> Unit)? = null,
    contentDescription: String = "Dynamic Island",
    compactSideWidth: Dp? = null,
    expandedHeight: Dp = 160.dp,
    expandedWidth: Dp? = null,
    expandedCornerRadius: Dp = LiquidDynamicIslandDefaults.ExpandedCornerRadius,
    expandedCenterWidth: Dp = LiquidDynamicIslandDefaults.IdleWidth - 12.dp,
    keylineTint: Color = Color.Unspecified,
    minimalKeylineTint: Color = keylineTint,
    glow: DynamicIslandGlow = DynamicIslandGlow.None,
    privacyIndicator: DynamicIslandPrivacyIndicator = DynamicIslandPrivacyIndicator.None,
    showSensorLens: Boolean = true,
    motionScale: Float = 1f,
    compactLeading: @Composable BoxScope.() -> Unit = {},
    compactTrailing: @Composable BoxScope.() -> Unit = {},
    minimal: @Composable BoxScope.() -> Unit = {},
    expandedContent: (@Composable BoxScope.() -> Unit)? = null,
    expandedLeading: @Composable BoxScope.() -> Unit = {},
    expandedTrailing: @Composable BoxScope.() -> Unit = {},
    expandedCenter: @Composable BoxScope.() -> Unit = {},
    expandedBottom: @Composable ColumnScope.() -> Unit = {},
) {
    val d = LiquidDynamicIslandDefaults
    val dark = isGlassDark()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val currentPresentation by rememberUpdatedState(presentation)
    val currentChange by rememberUpdatedState(onPresentationChange)
    val currentClick by rememberUpdatedState(onClick)
    val currentMinimalClick by rememberUpdatedState(onMinimalClick ?: onClick)

    var leadingPx by remember { mutableIntStateOf(0) }
    var trailingPx by remember { mutableIntStateOf(0) }

    // Stiffness scales by 1 / motionScale^2 so slow-motion preserves exact damping Ratio (overshoot shape)!
    val speedScale = (1f / motionScale.coerceIn(0.15f, 2f))
    val kScale = speedScale * speedScale

    val compactWProgress = remember { Animatable(if (presentation == DynamicIslandPresentation.Compact || presentation == DynamicIslandPresentation.Expanded) 1f else 0f) }
    val expandWProgress = remember { Animatable(if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f) }
    val expandHProgress = remember { Animatable(if (presentation == DynamicIslandPresentation.Expanded) 1f else 0f) }
    val miniProgress = remember { Animatable(if (presentation == DynamicIslandPresentation.Minimal) 1f else 0f) }
    val wakeShimmer = remember { Animatable(0f) }

    // Smoothly morph target expanded dimensions when switching directly between two active activities!
    val targetExpHeightPx = with(density) { expandedHeight.toPx() }
    val animExpandedHeightPx = remember { Animatable(targetExpHeightPx) }
    LaunchedEffect(targetExpHeightPx) {
        animExpandedHeightPx.animateTo(targetExpHeightPx, spring(dampingRatio = 0.78f, stiffness = 380f * kScale))
    }

    val targetExpCornerPx = with(density) { expandedCornerRadius.toPx() }
    val animExpandedCornerPx = remember { Animatable(targetExpCornerPx) }
    LaunchedEffect(targetExpCornerPx) {
        animExpandedCornerPx.animateTo(targetExpCornerPx, spring(dampingRatio = 0.82f, stiffness = 420f * kScale))
    }

    // Touch inflation & directional rubber-band drag state
    val pressProgress = remember { Animatable(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val settleX = remember { Animatable(0f) }
    val settleY = remember { Animatable(0f) }

    var lastCollapsed by remember {
        mutableStateOf(
            if (presentation == DynamicIslandPresentation.Minimal) DynamicIslandPresentation.Minimal
            else DynamicIslandPresentation.Compact
        )
    }
    if (presentation == DynamicIslandPresentation.Compact || presentation == DynamicIslandPresentation.Minimal) {
        lastCollapsed = presentation
    }
    var previous by remember { mutableStateOf(presentation) }
    LaunchedEffect(presentation, kScale) {
        val from = previous
        previous = presentation
        val isExpanding = presentation == DynamicIslandPresentation.Expanded
        val isAttached = presentation != DynamicIslandPresentation.Idle

        if (from != presentation && ((from == DynamicIslandPresentation.Idle && isAttached) || isExpanding)) {
            launch {
                wakeShimmer.snapTo(0f)
                wakeShimmer.animateTo(1f, tween((460 * motionScale).roundToInt(), easing = LinearEasing))
                wakeShimmer.snapTo(0f)
            }
        }

        coroutineScope {
            launch {
                if (!isAttached && from == DynamicIslandPresentation.Compact) {
                    delay((75 * motionScale).toLong())
                }
                compactWProgress.animateTo(
                    targetValue = if (presentation == DynamicIslandPresentation.Compact || isExpanding) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = if (isAttached) 0.72f else 0.76f,
                        stiffness = (if (isAttached) 440f else 480f) * kScale,
                    ),
                )
            }
            launch {
                // Width leads height slightly on expand for iOS's fluid liquid-unroll feel
                expandWProgress.animateTo(
                    targetValue = if (isExpanding) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = if (isExpanding) 0.74f else 0.80f,
                        stiffness = (if (isExpanding) 430f else 470f) * kScale,
                    ),
                )
            }
            launch {
                expandHProgress.animateTo(
                    targetValue = if (isExpanding) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = if (isExpanding) 0.75f else 0.79f,
                        stiffness = (if (isExpanding) 355f else 420f) * kScale,
                    ),
                )
            }
            launch {
                // Underdamped droplet bounce (0.64) when detaching into Minimal so the snapped droplet recoils!
                miniProgress.animateTo(
                    targetValue = if (presentation == DynamicIslandPresentation.Minimal) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = if (presentation == DynamicIslandPresentation.Minimal) 0.64f else 0.78f,
                        stiffness = (if (presentation == DynamicIslandPresentation.Minimal) 340f else 410f) * kScale,
                    ),
                )
            }
        }
    }

    val collapseTarget = lastCollapsed
    SystemBackHandler(presentation == DynamicIslandPresentation.Expanded) {
        currentChange(collapseTarget)
    }

    if (presentation == DynamicIslandPresentation.Expanded) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures { currentChange(collapseTarget) }
                }
        )
    }

    // Continuous rotation phase for Siri / Apple Intelligence edge aura & privacy dot pulse
    // Runs only while a glow is shown, so a resting island draws no frames.
    val auraAngle = remember { Animatable(0f) }
    val ambientBreath = remember { Animatable(1f) }
    val glowing = glow != DynamicIslandGlow.None
    LaunchedEffect(glowing, motionScale) {
        if (!glowing) return@LaunchedEffect
        launch {
            auraAngle.snapTo(0f)
            auraAngle.animateTo(
                360f,
                infiniteRepeatable(tween((2800 * motionScale).roundToInt(), easing = LinearEasing), RepeatMode.Restart),
            )
        }
        launch {
            ambientBreath.snapTo(0.85f)
            ambientBreath.animateTo(1.12f, infiniteRepeatable(tween((1600 * motionScale).roundToInt()), RepeatMode.Reverse))
        }
    }

    val privacyAlpha by animateFloatAsState(
        targetValue = if (privacyIndicator != DynamicIslandPrivacyIndicator.None) 1f else 0f,
        animationSpec = tween(220),
    )

    // Host container spanning full width at top so both the main pill, metaball neck, and detached minimal bubble
    // share a single coordinate frame and unified lighting/rim pass!
    Box(
        modifier
            .align(Alignment.TopCenter)
            .padding(top = d.Top)
            .layout { measurable, constraints ->
                val ew = expandWProgress.value
                val eh = expandHProgress.value
                val c = compactWProgress.value
                val m = miniProgress.value

                val idleW = d.IdleWidth.toPx()
                val baseH = d.Height.toPx()
                val side = compactSideWidth?.toPx()
                    ?: (maxOf(leadingPx, trailingPx) + d.CompactSidePadding.toPx())
                val compactW = idleW + 2f * side
                val maxAllowedW = (constraints.maxWidth - 2f * d.ExpandedInset.toPx()).coerceAtLeast(idleW)
                val targetExpandedW = (expandedWidth?.toPx()?.coerceAtMost(maxAllowedW) ?: maxAllowedW)
                    .coerceAtLeast(min(compactW, maxAllowedW))

                val miniExtra = d.MinimalLeadingWidth.toPx() * m.coerceAtLeast(0f)

                // Volume-preserving squish: when collapsing (eh < 0 undershoot), pill widens slightly as it lands!
                val landingSquishW = if (eh < 0f) (-eh * 26.dp.toPx()) else 0f

                val activeDx = dragOffsetX + settleX.value
                val activeDy = dragOffsetY + settleY.value
                val rubberX = 16.dp.toPx() * tanh(activeDx / (72.dp.toPx()))
                val rubberY = 18.dp.toPx() * tanh(activeDy / (80.dp.toPx()))
                val dragStretchW = abs(rubberX) * 0.45f
                val dragStretchH = max(0f, rubberY) * 0.65f

                val press = pressProgress.value
                val pressScaleX = 1f + 0.068f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))
                val pressScaleY = 1f + 0.045f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))

                val rawMainW = (lerp(lerp(idleW, compactW, c), targetExpandedW, ew) + miniExtra + landingSquishW + dragStretchW) * pressScaleX
                val rawMainH = (lerp(baseH, animExpandedHeightPx.value, eh) + dragStretchH) * pressScaleY

                val mainW = rawMainW.coerceIn(idleW * 0.88f, constraints.maxWidth.toFloat())
                val mainH = rawMainH.coerceAtLeast(baseH * 0.85f)

                // Extra horizontal room on the right when minimal droplet detaches
                val gapPx = d.MinimalGap.toPx()
                val dropletExtent = if (m > 0.002f) (gapPx + baseH) * m.coerceAtLeast(0f) + 16.dp.toPx() else 0f
                val hostW = min(constraints.maxWidth, (mainW + dropletExtent * 2f + 32.dp.toPx()).roundToInt().coerceAtLeast(mainW.roundToInt()))
                val hostH = (mainH + abs(rubberY) + 4.dp.toPx()).roundToInt().coerceAtLeast(1)

                val placeable = measurable.measure(
                    constraints.copy(minWidth = hostW, maxWidth = hostW, minHeight = hostH, maxHeight = hostH)
                )
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            }
    ) {
        val idleWPx = with(density) { d.IdleWidth.toPx() }
        val baseHPx = with(density) { d.Height.toPx() }
        val gapPx = with(density) { d.MinimalGap.toPx() }
        val pinchPx = gapPx * 0.82f

        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val ew = expandWProgress.value
                    val eh = expandHProgress.value
                    val c = compactWProgress.value
                    val m = miniProgress.value
                    val press = pressProgress.value
                    val activeDx = dragOffsetX + settleX.value
                    val activeDy = dragOffsetY + settleY.value
                    val hostCenterX = size.width / 2f
                    val rubberX = 16.dp.toPx() * tanh(activeDx / 72.dp.toPx())
                    val rubberY = 18.dp.toPx() * tanh(activeDy / 80.dp.toPx())

                    val side = compactSideWidth?.toPx()
                        ?: (maxOf(leadingPx, trailingPx) + d.CompactSidePadding.toPx())
                    val compactW = idleWPx + 2f * side
                    val maxAllowedW = (size.width - 2f * d.ExpandedInset.toPx()).coerceAtLeast(idleWPx)
                    val targetExpandedW = (expandedWidth?.toPx()?.coerceAtMost(maxAllowedW) ?: maxAllowedW)
                        .coerceAtLeast(min(compactW, maxAllowedW))
                    val miniExtra = d.MinimalLeadingWidth.toPx() * m.coerceAtLeast(0f)
                    val landingSquishW = if (eh < 0f) (-eh * 26.dp.toPx()) else 0f

                    val pressScaleX = 1f + 0.068f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))
                    val pressScaleY = 1f + 0.045f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))

                    val mainW = ((lerp(lerp(idleWPx, compactW, c), targetExpandedW, ew) + miniExtra + landingSquishW + abs(rubberX) * 0.45f) * pressScaleX)
                        .coerceAtLeast(idleWPx * 0.88f)
                    val mainH = ((lerp(baseHPx, animExpandedHeightPx.value, eh) + max(0f, rubberY) * 0.65f) * pressScaleY)
                        .coerceAtLeast(baseHPx * 0.85f)

                    // Minimal shifts main pill leftward by miniExtra/2 so right cap stays anchored at sensor housing!
                    val mainCenterX = hostCenterX - miniExtra / 2f + rubberX * 0.65f
                    val mainTop = max(0f, rubberY * 0.35f) + min(0f, rubberY * 0.25f)
                    val mainRect = Rect(
                        left = mainCenterX - mainW / 2f,
                        top = mainTop,
                        right = mainCenterX + mainW / 2f,
                        bottom = mainTop + mainH,
                    )
                    val mainRadius = lerp(baseHPx / 2f, animExpandedCornerPx.value, ew.coerceIn(0f, 1f))
                        .coerceIn(0f, min(mainW, mainH) / 2f)

                    // Detached minimal droplet geometry (buds out of sensor housing's right edge with spring overshoot!)
                    val miniRect = if (m > 0.004f && ew < 0.65f) {
                        val fadeByExpand = (1f - ew / 0.65f).coerceIn(0f, 1f)
                        val dropletScale = (lerp(0.52f, 1f, m.coerceIn(0f, 1.2f)) * fadeByExpand).coerceAtLeast(0.05f)
                        val dw = baseHPx * dropletScale
                        val dh = baseHPx * dropletScale
                        val sensorRight = hostCenterX + idleWPx / 2f + rubberX * 0.4f
                        // Start overlapping inside sensorRight so metaball neck emerges organically, then travel to sensorRight + gapPx!
                        val travel = lerp(-dw * 0.65f, gapPx, m)
                        val left = sensorRight + travel
                        val cy = mainTop + baseHPx / 2f
                        Rect(left, cy - dh / 2f, left + dw, cy + dh / 2f)
                    } else null

                    val unifiedPath = buildUnifiedDynamicIslandPath(mainRect, mainRadius, miniRect, pinchPx)

                    // 1. Soft Light-Mode Elevation Shadow (when expanded or active over light surfaces)
                    val shadowStrength = 0.24f * eh.coerceIn(0f, 1f)
                    if (!dark && shadowStrength > 0.001f) {
                        drawRoundRect(
                            color = Color.Black.copy(alpha = shadowStrength * 0.45f),
                            topLeft = Offset(mainRect.left - 2.dp.toPx(), mainRect.top + 4.dp.toPx()),
                            size = Size(mainRect.width + 4.dp.toPx(), mainRect.height + 6.dp.toPx()),
                            cornerRadius = CornerRadius(mainRadius + 3.dp.toPx()),
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = shadowStrength * 0.22f),
                            topLeft = Offset(mainRect.left - 6.dp.toPx(), mainRect.top + 8.dp.toPx()),
                            size = Size(mainRect.width + 12.dp.toPx(), mainRect.height + 12.dp.toPx()),
                            cornerRadius = CornerRadius(mainRadius + 8.dp.toPx()),
                        )
                    }

                    // 2. Outer Glow / Siri Chromatic Aura
                    drawIslandOuterGlow(
                        unifiedPath = unifiedPath,
                        mainRect = mainRect,
                        glow = glow,
                        auraAngle = auraAngle.value,
                        breath = ambientBreath.value,
                    )

                    // 3. Pure OLED #000000 Fill + Inner Ambient Lighting + Hardware Sensor Lens + Rim
                    clipPath(unifiedPath) {
                        drawRect(Color.Black)

                        // Inner ambient lighting bloom
                        drawIslandInnerGlow(
                            mainRect = mainRect,
                            glow = glow,
                            auraAngle = auraAngle.value,
                            breath = ambientBreath.value,
                        )

                        // Hardware TrueDepth sensor lens & live privacy dot inside sensor zone
                        if (showSensorLens) {
                            val lensCenter = Offset(
                                x = hostCenterX + idleWPx * 0.28f + rubberX * 0.35f,
                                y = mainTop + baseHPx / 2f,
                            )
                            val lensDim = 1f - 0.55f * eh.coerceIn(0f, 1f)
                            val lensR = 5.4.dp.toPx()
                            drawCircle(Color(0xFF0B1120).copy(alpha = 0.9f * lensDim), lensR, lensCenter)
                            drawCircle(
                                color = Color(0xFF1D2F5E).copy(alpha = 0.45f * lensDim),
                                radius = lensR - 0.8.dp.toPx(),
                                center = lensCenter,
                                style = Stroke(0.9.dp.toPx()),
                            )
                            drawCircle(
                                color = Color(0xFF5A8BFF).copy(alpha = 0.28f * lensDim),
                                radius = 1.3.dp.toPx(),
                                center = lensCenter + Offset(-1.6.dp.toPx(), -1.6.dp.toPx()),
                            )
                        }

                        if (privacyAlpha > 0.01f) {
                            val dotColor = when (privacyIndicator) {
                                DynamicIslandPrivacyIndicator.Microphone -> Color(0xFFFF9500)
                                DynamicIslandPrivacyIndicator.Camera -> Color(0xFF30D158)
                                DynamicIslandPrivacyIndicator.None -> Color.Transparent
                            }
                            val dotCenter = Offset(
                                x = hostCenterX + idleWPx * 0.09f + rubberX * 0.35f,
                                y = mainTop + baseHPx / 2f,
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(dotColor.copy(alpha = 0.45f * privacyAlpha), Color.Transparent),
                                    center = dotCenter,
                                    radius = 7.dp.toPx(),
                                ),
                                radius = 7.dp.toPx(),
                                center = dotCenter,
                            )
                            drawCircle(dotColor.copy(alpha = privacyAlpha), 2.8.dp.toPx(), dotCenter)
                        }

                        // 4. Directional Specular Top-Lip Catchlight + ActivityKit keylineTint Rim
                        val strokePx = 1.1.dp.toPx()
                        val topLipAlpha = if (dark) 0.24f else 0.15f
                        drawPath(
                            path = unifiedPath,
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = topLipAlpha + 0.12f * press),
                                0.35f to Color.White.copy(alpha = topLipAlpha * 0.24f),
                                1f to Color.White.copy(alpha = if (dark) 0.05f else 0.02f),
                                startY = mainRect.top,
                                endY = mainRect.bottom,
                            ),
                            style = Stroke(width = strokePx * 1.4f),
                        )

                        if (keylineTint.isSpecified) {
                            val topTintAlpha = if (dark) 0.56f else 0.36f
                            val bottomTintAlpha = if (dark) 0.28f else 0.18f
                            drawPath(
                                path = unifiedPath,
                                brush = Brush.verticalGradient(
                                    0f to keylineTint.copy(alpha = topTintAlpha),
                                    0.5f to keylineTint.copy(alpha = (topTintAlpha + bottomTintAlpha) * 0.5f),
                                    1f to keylineTint.copy(alpha = bottomTintAlpha),
                                    startY = mainRect.top,
                                    endY = mainRect.bottom,
                                ),
                                style = Stroke(width = strokePx * 1.35f),
                            )
                        } else if (dark) {
                            drawPath(
                                path = unifiedPath,
                                color = Color.White.copy(alpha = 0.09f),
                                style = Stroke(width = strokePx),
                            )
                        }

                        // Separate keyline tint on detached minimal bubble when distinct
                        if (miniRect != null && minimalKeylineTint.isSpecified && minimalKeylineTint != keylineTint && miniRect.left - mainRect.right >= pinchPx) {
                            val mr = min(miniRect.width, miniRect.height) / 2f
                            drawRoundRect(
                                color = minimalKeylineTint.copy(alpha = if (dark) 0.52f else 0.34f),
                                topLeft = miniRect.topLeft,
                                size = miniRect.size,
                                cornerRadius = CornerRadius(mr, mr),
                                style = Stroke(width = strokePx * 1.2f),
                            )
                        }

                        // 5. Specular Wake Shimmer across top rim when activity arrives or expands
                        val shimmer = wakeShimmer.value
                        if (shimmer > 0.001f && shimmer < 0.999f) {
                            val sx = lerp(mainRect.left - mainRect.width * 0.3f, mainRect.right + mainRect.width * 0.3f, shimmer)
                            val band = mainRect.width * 0.38f
                            val fade = sin(shimmer * PI.toFloat()).coerceIn(0f, 1f)
                            val shimmerColor = if (keylineTint.isSpecified) {
                                androidx.compose.ui.graphics.lerp(Color.White, keylineTint, 0.45f)
                            } else {
                                Color.White
                            }
                            drawPath(
                                path = unifiedPath,
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    0.5f to shimmerColor.copy(alpha = 0.55f * fade),
                                    1f to Color.Transparent,
                                    startX = sx - band,
                                    endX = sx + band,
                                ),
                                style = Stroke(width = 2.dp.toPx()),
                            )
                        }
                    }
                }
        ) {
            // Main pill interactive & content frame positioned at exact mainRect coordinates
            Box(
                Modifier
                    .layout { measurable, constraints ->
                        val ew = expandWProgress.value
                        val eh = expandHProgress.value
                        val c = compactWProgress.value
                        val m = miniProgress.value
                        val press = pressProgress.value
                        val activeDx = dragOffsetX + settleX.value
                        val activeDy = dragOffsetY + settleY.value
                        val hostCenterX = constraints.maxWidth / 2f
                        val rubberX = 16.dp.toPx() * tanh(activeDx / 72.dp.toPx())
                        val rubberY = 18.dp.toPx() * tanh(activeDy / 80.dp.toPx())
                        val side = compactSideWidth?.toPx()
                            ?: (maxOf(leadingPx, trailingPx) + d.CompactSidePadding.toPx())
                        val compactW = idleWPx + 2f * side
                        val maxAllowedW = (constraints.maxWidth - 2f * d.ExpandedInset.toPx()).coerceAtLeast(idleWPx)
                        val targetExpandedW = (expandedWidth?.toPx()?.coerceAtMost(maxAllowedW) ?: maxAllowedW)
                            .coerceAtLeast(min(compactW, maxAllowedW))
                        val miniExtra = d.MinimalLeadingWidth.toPx() * m.coerceAtLeast(0f)
                        val landingSquishW = if (eh < 0f) (-eh * 26.dp.toPx()) else 0f

                        val pressScaleX = 1f + 0.068f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))
                        val pressScaleY = 1f + 0.045f * press * (1f - 0.55f * ew.coerceIn(0f, 1f))

                        val w = ((lerp(lerp(idleWPx, compactW, c), targetExpandedW, ew) + miniExtra + landingSquishW + abs(rubberX) * 0.45f) * pressScaleX)
                            .roundToInt().coerceIn(1, constraints.maxWidth)
                        val h = ((lerp(baseHPx, animExpandedHeightPx.value, eh) + max(0f, rubberY) * 0.65f) * pressScaleY)
                            .roundToInt().coerceIn(1, constraints.maxHeight)

                        val cx = hostCenterX - miniExtra / 2f + rubberX * 0.65f
                        val top = max(0f, rubberY * 0.35f) + min(0f, rubberY * 0.25f)
                        val p = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = h, maxHeight = h))
                        layout(p.width, p.height) {
                            p.place((cx - w / 2f).roundToInt(), top.roundToInt())
                        }
                    }
                    .graphicsLayer {
                        val ew = expandWProgress.value
                        val r = lerp(baseHPx / 2f, animExpandedCornerPx.value, ew.coerceIn(0f, 1f))
                            .coerceIn(0f, min(size.width, size.height) / 2f)
                        shape = RoundedRectangle(r.toDp())
                        clip = true
                    }
                    .semantics {
                        role = Role.Button
                        this.contentDescription = contentDescription
                        onClick { currentClick(); true }
                        onLongClick {
                            if (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal) {
                                currentChange(DynamicIslandPresentation.Expanded)
                            }
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTime = down.uptimeMillis
                            scope.launch {
                                settleX.stop()
                                settleY.stop()
                                pressProgress.animateTo(1f, spring(0.58f, 650f * kScale))
                            }
                            var dragged = false
                            var longPressTriggered = false
                            var totalDx = 0f
                            var totalDy = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break

                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y
                                totalDx = dx
                                totalDy = dy

                                if (!dragged && (abs(dx) > viewConfiguration.touchSlop || abs(dy) > viewConfiguration.touchSlop)) {
                                    dragged = true
                                }

                                if (dragged) {
                                    change.consume()
                                    dragOffsetX = dx
                                    dragOffsetY = dy
                                    // Pull-down to expand interactively from Compact/Minimal!
                                    if (!longPressTriggered && dy > 26.dp.toPx() &&
                                        (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal)
                                    ) {
                                        longPressTriggered = true
                                        currentChange(DynamicIslandPresentation.Expanded)
                                    }
                                    // Swipe-up on Expanded to collapse!
                                    if (!longPressTriggered && dy < -28.dp.toPx() && currentPresentation == DynamicIslandPresentation.Expanded) {
                                        longPressTriggered = true
                                        currentChange(lastCollapsed)
                                    }
                                } else if (!longPressTriggered &&
                                    change.uptimeMillis - downTime >= viewConfiguration.longPressTimeoutMillis &&
                                    (currentPresentation == DynamicIslandPresentation.Compact || currentPresentation == DynamicIslandPresentation.Minimal)
                                ) {
                                    longPressTriggered = true
                                    currentChange(DynamicIslandPresentation.Expanded)
                                }
                            }

                            val endDx = dragOffsetX
                            val endDy = dragOffsetY
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                            scope.launch {
                                pressProgress.animateTo(0f, spring(0.52f, 520f * kScale))
                            }
                            scope.launch {
                                settleX.snapTo(endDx)
                                settleX.animateTo(0f, spring(0.62f, 520f * kScale))
                            }
                            scope.launch {
                                settleY.snapTo(endDy)
                                settleY.animateTo(0f, spring(0.65f, 520f * kScale))
                            }

                            if (!longPressTriggered) {
                                if (dragged && abs(totalDx) > 26.dp.toPx() && abs(totalDx) > abs(totalDy) &&
                                    currentPresentation == DynamicIslandPresentation.Compact
                                ) {
                                    currentChange(DynamicIslandPresentation.Idle)
                                } else if (!dragged && currentPresentation != DynamicIslandPresentation.Expanded) {
                                    currentClick()
                                }
                            }
                        }
                    }
            ) {
                // Spring-coupled visibility curves: compact blurs & travels outward rapidly as expand rises;
                // expanded unblurs and scales smoothly from top-center!
                // Read from layer blocks so springs only redraw, not recompose the slots.
                fun expandClamped() = expandHProgress.value.coerceIn(0f, 1f)
                fun compactPresence() = (compactWProgress.value.coerceIn(0f, 1f) * (1f - expandClamped() * 3.1f)).coerceIn(0f, 1f)
                fun minimalLeadingPresence() = max(
                    compactPresence(),
                    (miniProgress.value.coerceIn(0f, 1f) * (1f - expandClamped() * 3.1f)).coerceIn(0f, 1f),
                )
                fun expandedPresence() = ((expandClamped() - 0.16f) / 0.84f).coerceIn(0f, 1f)
                val showExpanded by remember { derivedStateOf { expandedPresence() > 0.005f } }
                // Hidden slots leave composition so their own animations (waveforms, timers) stop drawing.
                val showLeading by remember { derivedStateOf { minimalLeadingPresence() > 0f } }
                val showTrailing by remember { derivedStateOf { compactPresence() > 0f } }

                val sidePadding = d.CompactSidePadding

                // Leading Compact / Minimal slot (blur applied only during active morph transitions)
                if (showLeading) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = minimalLeadingPresence()
                                alpha = p
                                val s = lerp(0.78f, 1f, p)
                                scaleX = s
                                scaleY = s
                                translationX = -10.dp.toPx() * (1f - p)
                                translationY = 6.dp.toPx() * expandClamped()
                                morphBlur(10.dp, p)
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            Modifier
                                .padding(start = sidePadding)
                                .wrapContentWidth()
                                .height(d.Height)
                                .onSizeChanged { leadingPx = it.width },
                            contentAlignment = Alignment.Center,
                            content = compactLeading,
                        )
                    }
                }

                // Trailing Compact slot
                if (showTrailing) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = compactPresence()
                                alpha = p
                                val s = lerp(0.78f, 1f, p)
                                scaleX = s
                                scaleY = s
                                translationX = 10.dp.toPx() * (1f - p)
                                translationY = 6.dp.toPx() * expandClamped()
                                morphBlur(10.dp, p)
                            },
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Box(
                            Modifier
                                .padding(end = sidePadding)
                                .wrapContentWidth()
                                .height(d.Height)
                                .onSizeChanged { trailingPx = it.width },
                            contentAlignment = Alignment.Center,
                            content = compactTrailing,
                        )
                    }
                }

                // Expanded presentation (either custom full-bleed `expandedContent` or 4-region ActivityKit layout)
                if (showExpanded) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = expandedPresence()
                                alpha = p
                                val s = lerp(0.86f, 1f, p)
                                scaleX = s
                                scaleY = s
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                morphBlur(13.dp, p)
                            }
                    ) {
                        if (expandedContent != null) {
                            expandedContent()
                        } else {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = d.ExpandedPadding,
                                        end = d.ExpandedPadding,
                                        top = 16.dp,
                                        bottom = 14.dp,
                                    )
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart, content = expandedLeading)
                                    Box(Modifier.width(expandedCenterWidth), contentAlignment = Alignment.Center, content = expandedCenter)
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd, content = expandedTrailing)
                                }
                                Spacer(Modifier.height(8.dp))
                                expandedBottom()
                            }
                        }
                    }
                }
            }

            // Detached minimal droplet content & tap/long-press target
            val showDroplet by remember { derivedStateOf { miniProgress.value > 0.02f && expandWProgress.value < 0.65f } }
            if (showDroplet) {
                fun fadeByExpand() = (1f - expandWProgress.value / 0.65f).coerceIn(0f, 1f)
                fun dropletAlpha() = ((miniProgress.value - 0.25f) / 0.75f).coerceIn(0f, 1f) * fadeByExpand()
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val m = miniProgress.value
                            val fadeByExpand = fadeByExpand()
                            val activeDx = dragOffsetX + settleX.value
                            val activeDy = dragOffsetY + settleY.value
                            val hostCenterX = constraints.maxWidth / 2f
                            val rubberX = 16.dp.toPx() * tanh(activeDx / 72.dp.toPx())
                            val rubberY = 18.dp.toPx() * tanh(activeDy / 80.dp.toPx())
                            val mainTop = max(0f, rubberY * 0.35f) + min(0f, rubberY * 0.25f)
                            val dropletScale = (lerp(0.52f, 1f, m.coerceIn(0f, 1.2f)) * fadeByExpand).coerceAtLeast(0.05f)
                            val dw = (baseHPx * dropletScale).roundToInt().coerceAtLeast(1)
                            val sensorRight = hostCenterX + idleWPx / 2f + rubberX * 0.4f
                            val travel = lerp(-dw * 0.65f, gapPx, m)
                            val x = (sensorRight + travel).roundToInt()
                            val y = (mainTop + (baseHPx - dw) / 2f).roundToInt()
                            val p = measurable.measure(constraints.copy(minWidth = dw, maxWidth = dw, minHeight = dw, maxHeight = dw))
                            layout(p.width, p.height) { p.place(x, y) }
                        }
                        .graphicsLayer {
                            val dropletAlpha = dropletAlpha()
                            alpha = dropletAlpha
                            val s = lerp(0.6f, 1f, dropletAlpha)
                            scaleX = s
                            scaleY = s
                            shape = RoundedRectangle(d.Height / 2)
                            clip = true
                        }
                        .graphicsLayer {
                            val r = 8.dp.toPx() * (1f - dropletAlpha())
                            renderEffect = if (r > 0f) BlurEffect(r, r, TileMode.Clamp) else null
                            clip = true
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { currentMinimalClick() },
                                onLongPress = { currentChange(DynamicIslandPresentation.Expanded) },
                            )
                        },
                    contentAlignment = Alignment.Center,
                    content = minimal,
                )
            }
        }
    }
}

// Modifier.blur, set from a layer block so the radius can follow a spring without recomposing.
private fun GraphicsLayerScope.morphBlur(radius: Dp, presence: Float) {
    val blurring = presence in 0.005f..0.995f
    val r = radius.toPx() * (1f - presence)
    renderEffect = if (blurring) BlurEffect(r, r, TileMode.Clamp) else null
    clip = blurring
}

private fun DrawScope.drawIslandOuterGlow(
    unifiedPath: Path,
    mainRect: Rect,
    glow: DynamicIslandGlow,
    auraAngle: Float,
    breath: Float,
) {
    when (glow) {
        DynamicIslandGlow.None -> Unit
        is DynamicIslandGlow.Ambient -> {
            val intensity = (glow.intensity * breath).coerceIn(0f, 1.6f)
            val layers = listOf(
                3.dp.toPx() to 0.22f,
                7.dp.toPx() to 0.11f,
                14.dp.toPx() to 0.05f,
            )
            val secondary = if (glow.secondaryColor.isSpecified) glow.secondaryColor else glow.color
            val brush = Brush.horizontalGradient(
                listOf(
                    (if (glow.focusRight) secondary else glow.color).copy(alpha = 0.9f),
                    (if (glow.focusRight) glow.color else secondary).copy(alpha = 0.9f),
                ),
                startX = mainRect.left,
                endX = mainRect.right,
            )
            layers.forEach { (widthPx, alphaBase) ->
                drawPath(
                    path = unifiedPath,
                    brush = brush,
                    alpha = (alphaBase * intensity).coerceIn(0f, 1f),
                    style = Stroke(width = widthPx, cap = StrokeCap.Round),
                )
            }
        }
        is DynamicIslandGlow.SiriAura -> {
            val boost = (glow.intensity * (1f + 0.25f * glow.pulse) * breath).coerceIn(0f, 1.8f)
            val center = mainRect.center
            val rings = listOf(
                2.5.dp.toPx() to 0.65f,
                6.dp.toPx() to 0.34f,
                12.dp.toPx() to 0.18f,
                20.dp.toPx() to 0.09f,
                30.dp.toPx() to 0.04f,
            )
            rotate(degrees = auraAngle, pivot = center) {
                val sweep = Brush.sweepGradient(colors = SiriPalette, center = center)
                rings.forEach { (wPx, a) ->
                    drawPath(
                        path = unifiedPath,
                        brush = sweep,
                        alpha = (a * boost).coerceIn(0f, 1f),
                        style = Stroke(width = wPx, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawIslandInnerGlow(
    mainRect: Rect,
    glow: DynamicIslandGlow,
    auraAngle: Float,
    breath: Float,
) {
    when (glow) {
        DynamicIslandGlow.None -> Unit
        is DynamicIslandGlow.Ambient -> {
            val intensity = (glow.intensity * breath).coerceIn(0f, 1.5f)
            val primaryOrigin = if (glow.focusRight) {
                Offset(mainRect.right - mainRect.width * 0.18f, mainRect.center.y)
            } else {
                Offset(mainRect.left + mainRect.width * 0.20f, mainRect.top + mainRect.height * 0.34f)
            }
            val radius = max(mainRect.width * 0.62f, mainRect.height * 0.95f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glow.color.copy(alpha = (0.28f * intensity).coerceIn(0f, 0.55f)),
                        glow.color.copy(alpha = (0.09f * intensity).coerceIn(0f, 0.25f)),
                        Color.Transparent,
                    ),
                    center = primaryOrigin,
                    radius = radius,
                ),
                radius = radius,
                center = primaryOrigin,
            )
            if (glow.secondaryColor.isSpecified) {
                val secondaryOrigin = Offset(mainRect.right - mainRect.width * 0.16f, mainRect.top + mainRect.height * 0.3f)
                val secR = mainRect.width * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glow.secondaryColor.copy(alpha = (0.20f * intensity).coerceIn(0f, 0.4f)),
                            Color.Transparent,
                        ),
                        center = secondaryOrigin,
                        radius = secR.coerceAtLeast(1f),
                    ),
                    radius = secR.coerceAtLeast(1f),
                    center = secondaryOrigin,
                )
            }
        }
        is DynamicIslandGlow.SiriAura -> {
            val boost = (glow.intensity * (1f + 0.25f * glow.pulse) * breath).coerceIn(0f, 1.8f)
            val center = mainRect.center
            val r = min(mainRect.width, mainRect.height) / 2f
            rotate(degrees = auraAngle, pivot = center) {
                val sweep = Brush.sweepGradient(colors = SiriPalette, center = center)
                drawRoundRect(
                    brush = sweep,
                    topLeft = mainRect.topLeft,
                    size = mainRect.size,
                    cornerRadius = CornerRadius(r, r),
                    alpha = (0.55f * boost).coerceIn(0f, 0.85f),
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawRoundRect(
                    brush = sweep,
                    topLeft = mainRect.topLeft,
                    size = mainRect.size,
                    cornerRadius = CornerRadius(r, r),
                    alpha = (0.18f * boost).coerceIn(0f, 0.4f),
                    style = Stroke(width = 9.dp.toPx()),
                )
            }
        }
    }
}
