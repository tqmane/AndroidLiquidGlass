package com.kyant.backdrop.uikit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import kotlin.math.roundToInt

enum class UITableViewStyle { Plain, Grouped, InsetGrouped, Sidebar, SidebarPlain }

enum class UITableViewCellStyle { Default, Subtitle, Value1, Value2 }

sealed interface UICellAccessory {
    data object DisclosureIndicator : UICellAccessory

    data class OutlineDisclosure(
        val expanded: Boolean,
        val onToggle: () -> Unit,
    ) : UICellAccessory

    data object Checkmark : UICellAccessory

    data class Delete(val onTap: () -> Unit) : UICellAccessory

    data class Insert(val onTap: () -> Unit) : UICellAccessory

    data object Reorder : UICellAccessory

    data class Multiselect(val selected: Boolean) : UICellAccessory

    data class Label(val text: String) : UICellAccessory

    data class Detail(val onTap: () -> Unit) : UICellAccessory

    class CustomView(val content: @Composable () -> Unit) : UICellAccessory
}

data class UIContextualAction(
    val title: String?,
    val image: ImageVector? = null,
    val style: Style = Style.Normal,
    val backgroundColor: Color = Color.Unspecified,
    val handler: (completion: (Boolean) -> Unit) -> Unit,
) {
    enum class Style { Normal, Destructive }
}

data class UISwipeActionsConfiguration(
    val actions: List<UIContextualAction>,
    val performsFirstActionWithFullSwipe: Boolean = true,
)

data class UIContentUnavailableConfiguration(
    val image: ImageVector? = null,
    val text: String? = null,
    val secondaryText: String? = null,
    val button: UIButtonConfiguration? = null,
    val buttonAction: (() -> Unit)? = null,
    internal val isLoading: Boolean = false,
) {
    companion object {
        fun empty() = UIContentUnavailableConfiguration(
            text = "No Items",
            secondaryText = "Try again later.",
        )

        fun loading() = UIContentUnavailableConfiguration(
            text = "Loading...",
            isLoading = true,
        )

        fun search(query: String? = null) = UIContentUnavailableConfiguration(
            image = GlassIcons.Search,
            text = "No Results",
            secondaryText = if (query.isNullOrBlank()) {
                "Check the spelling or try a new search."
            } else {
                "No results found for “$query”. Check the spelling or try a new search."
            },
        )
    }
}

internal data class UITableViewRowContext(
    val showSeparator: Boolean,
    val tableStyle: UITableViewStyle,
    val rowBackgroundColor: Color,
    val sectionIndex: Int,
    val rowIndex: Int,
    val rowCount: Int,
    val isEditing: Boolean,
    val allowsMultipleSelectionDuringEditing: Boolean,
    val selectedRows: Set<Pair<Int, Int>>,
    val onSelectionChange: ((Set<Pair<Int, Int>>) -> Unit)?,
    val onDelete: ((section: Int, row: Int) -> Unit)?,
    val onMove: ((from: Pair<Int, Int>, to: Pair<Int, Int>) -> Unit)?,
    val openSwipeRow: Pair<Int, Int>?,
    val onSwipeRowChange: ((Pair<Int, Int>?) -> Unit),
)

internal fun UICellAccessory.isLeading(): Boolean =
    this is UICellAccessory.Delete ||
        this is UICellAccessory.Insert ||
        this is UICellAccessory.Multiselect

internal fun fullSwipeThreshold(rowWidthPx: Float): Float = rowWidthPx.coerceAtLeast(0f) * 3f / 5f

internal fun rubberBandSwipeOffset(offset: Float, revealLimitPx: Float, rowWidthPx: Float): Float {
    val magnitude = kotlin.math.abs(offset)
    if (magnitude <= revealLimitPx) return offset
    val overshoot = (magnitude - revealLimitPx) * 0.25f
    return (if (offset < 0f) -1f else 1f) * (revealLimitPx + overshoot).coerceAtMost(rowWidthPx)
}

internal fun reorderIndexTarget(from: Int, to: Int, size: Int): Int? {
    if (from !in 0 until size || size == 0) return null
    return to.coerceIn(0, size - 1)
}

internal fun <T> moveListItem(items: List<T>, from: Int, to: Int): List<T> {
    if (from !in items.indices || to !in items.indices || from == to) return items
    val moved = items.toMutableList()
    moved.add(to, moved.removeAt(from))
    return moved
}

internal fun sectionIndexHitTest(y: Float, height: Float, titleCount: Int): Int {
    if (titleCount <= 0) return -1
    if (height <= 0f) return 0
    return ((y / height) * titleCount).toInt().coerceIn(0, titleCount - 1)
}

internal fun shouldConsumeRefreshDrag(dragAmount: Float, pullDistance: Float): Boolean =
    dragAmount > 0f || pullDistance > 0f

@Composable
fun UIRefreshControl(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    tintColor: Color = Color.Unspecified,
    attributedTitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val resolvedTintColor = tintColor.takeIf { it != Color.Unspecified } ?: GlassColors.accent()
    val density = LocalDensity.current
    val refreshHoldPx = with(density) { 56.dp.toPx() }
    val maximumPullPx = with(density) { 96.dp.toPx() }
    var pullDistance by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = if (isRefreshing) refreshHoldPx else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
    )
    val contentOffset = if (isDragging) pullDistance else animatedOffset
    val progress = (contentOffset / maximumPullPx).coerceIn(0f, 1f)

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(isRefreshing) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pullDistance = 0f
                    var initialDragAmount = 0f
                    val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                        if (!isRefreshing && shouldConsumeRefreshDrag(overSlop, pullDistance)) {
                            change.consume()
                            initialDragAmount = overSlop
                        }
                    }
                    if (drag == null || isRefreshing || initialDragAmount <= 0f) {
                        return@awaitEachGesture
                    }

                    isDragging = true
                    pullDistance = initialDragAmount.coerceIn(0f, maximumPullPx)
                    val dragFinished = verticalDrag(drag.id) { change ->
                        val dragAmount = change.position.y - change.previousPosition.y
                        if (shouldConsumeRefreshDrag(dragAmount, pullDistance)) {
                            change.consume()
                            pullDistance = (pullDistance + dragAmount).coerceIn(0f, maximumPullPx)
                        }
                    }
                    if (dragFinished && pullDistance >= refreshHoldPx) onRefresh()
                    isDragging = false
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = contentOffset },
        ) {
            content()
        }
        if (contentOffset > 3f || isRefreshing) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = with(density) { (contentOffset * 0.32f).toDp() }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                UIRefreshSpokes(
                    tintColor = resolvedTintColor,
                    progress = progress,
                    isSpinning = isRefreshing,
                    modifier = Modifier.size(22.dp),
                )
                attributedTitle?.let {
                    BasicText(
                        it,
                        style = TextStyle(GlassColors.secondaryLabel(), 13.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun UIContentUnavailableView(
    configuration: UIContentUnavailableConfiguration,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (configuration.isLoading) {
            UIRefreshSpokes(
                tintColor = GlassColors.secondaryLabel(),
                progress = 1f,
                isSpinning = true,
                modifier = Modifier.size(22.dp),
            )
        } else {
            configuration.image?.let {
                GlassIcon(it, GlassColors.secondaryLabel(), Modifier.size(48.dp))
            }
        }
        configuration.text?.let {
            Spacer(Modifier.height(if (configuration.image != null || configuration.isLoading) 18.dp else 0.dp))
            BasicText(
                it,
                style = TextStyle(
                    if (configuration.isLoading) GlassColors.secondaryLabel() else GlassColors.label(),
                    if (configuration.isLoading) 16.sp else 23.sp,
                    fontWeight = if (configuration.isLoading) FontWeight.Normal else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        configuration.secondaryText?.let {
            Spacer(Modifier.height(8.dp))
            BasicText(
                it,
                style = TextStyle(
                    GlassColors.secondaryLabel(),
                    16.sp,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        configuration.button?.let {
            Spacer(Modifier.height(20.dp))
            UIButton(it, onClick = configuration.buttonAction ?: {})
        }
    }
}

@Composable
private fun UIRefreshSpokes(
    tintColor: Color,
    progress: Float,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
    )
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.minDimension * 0.43f
        val innerRadius = size.minDimension * 0.25f
        val visibleSpokes = (progress * 8f).roundToInt().coerceAtLeast(1)
        repeat(8) { index ->
            val alpha = if (isSpinning) {
                val distance = (phase.roundToInt() - index + 8) % 8
                (1f - distance / 8f).coerceAtLeast(0.16f)
            } else if (index < visibleSpokes) {
                1f
            } else {
                0.16f
            }
            val angle = index * 45f
            rotate(angle, pivot = center) {
                drawLine(
                    color = tintColor.copy(alpha = alpha),
                    start = Offset(center.x, center.y - innerRadius),
                    end = Offset(center.x, center.y - outerRadius),
                    strokeWidth = size.minDimension * 0.1f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
