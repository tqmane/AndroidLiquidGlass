package com.kyant.backdrop.catalog.components

import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.kyant.backdrop.catalog.utils.BackHandler
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.RoundedRectangle

/** An entry of a [LiquidMenu] / [LiquidContextMenu]. [iconTint] colors the row's icon (checked rows too); null uses the title color. [titleColor] overrides the title color (and the icon, without [iconTint]). */
sealed interface MenuEntry {
    data class Action(
        val title: String,
        val icon: ImageVector? = null,
        val destructive: Boolean = false,
        val checked: Boolean = false,
        val enabled: Boolean = true,
        val subtitle: String? = null,
        val iconTint: Color? = null,
        val titleColor: Color? = null,
        val onClick: () -> Unit = {},
    ) : MenuEntry

    data class Submenu(
        val title: String,
        val icon: ImageVector? = null,
        val entries: List<MenuEntry>,
        val subtitle: String? = null,
        val iconTint: Color? = null,
    ) : MenuEntry

    data object Divider : MenuEntry

    /** Small secondary header that starts a section, like a titled inline `UIMenu`; a divider goes above it unless it comes first. */
    data class Section(val title: String) : MenuEntry
}

/** Where a checked [MenuEntry.Action] shows its checkmark. */
enum class CheckmarkPlacement {
    /** The checkmark replaces the row's icon. */
    Icon,

    /**
     * A leading gutter holds the checkmark and the row keeps its icon, like an iOS 26 Picker menu (sort order). Only a
     * panel with a checked row gets the gutter, so a parent menu of plain actions stays aligned without one.
     */
    Gutter,
}

private fun List<MenuEntry>.hasGutter(placement: CheckmarkPlacement) =
    placement == CheckmarkPlacement.Gutter && any { it is MenuEntry.Action && it.checked }

/** A gutter panel with no row icons puts labels right after the checkmark column, like an iOS 26 Picker menu. */
private fun List<MenuEntry>.hasIconColumn(placement: CheckmarkPlacement) =
    !hasGutter(placement) || any { (it is MenuEntry.Action && it.icon != null) || (it is MenuEntry.Submenu && it.icon != null) }

/** How a [MenuEntry.Submenu] opens. */
enum class SubmenuPresentation {
    /**
     * iPhone: the submenu panel grows down from the row that opened it, over its parent, which shrinks and fades
     * but keeps its top in view.
     */
    Stacked,

    /** iPad: the submenu opens as its own panel beside the parent, level with the opening row, which stays highlighted. */
    Cascade,

    /** [Cascade] in a window at least 600 dp wide, [Stacked] otherwise. */
    Automatic,
}

@Composable
internal fun SubmenuPresentation.resolve(): SubmenuPresentation {
    if (this != SubmenuPresentation.Automatic) return this
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return if (width >= 600.dp) SubmenuPresentation.Cascade else SubmenuPresentation.Stacked
}

/** Open submenus of one menu, outermost first, and where their rows and panels are. */
@Stable
internal class SubmenuStack {
    val levels = mutableStateListOf<MenuEntry.Submenu>()
    val rows = HashMap<MenuEntry.Submenu, LayoutCoordinates>()
    val appear = HashMap<MenuEntry.Submenu, Animatable<Float, AnimationVector1D>>()
    var base: LayoutCoordinates? = null

    /** Opens [sub] from a row of level [level] (0 is the root), closing what was open past it; reopening closes it. */
    fun open(level: Int, sub: MenuEntry.Submenu) {
        val same = levels.getOrNull(level)?.title == sub.title
        closeFrom(level)
        if (!same) levels.add(sub)
    }

    fun closeFrom(level: Int) {
        while (levels.size > level) levels.removeAt(levels.lastIndex)
    }
}

/** Icons for checked rows, submenu links, and the submenu's return row. */
@Immutable
data class LiquidMenuIcons(
    val check: ImageVector = GlassIcons.Check,
    val submenu: ImageVector = GlassIcons.ChevronRight,
    val back: ImageVector = GlassIcons.ChevronDown,
)

/**
 * Animated Liquid Glass panel shared by menus and popovers: it grows out of [transformOrigin]
 * with a spring, like UIKit's morphing glass presentations, and a tap outside dismisses it.
 */
@Composable
fun BoxScope.LiquidGlassPopup(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    alignment: Alignment,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    transformOrigin: TransformOrigin = TransformOrigin.Center,
    cornerRadius: Dp = 26.dp,
    dim: Boolean = false,
    paneTitle: String = "Menu",
    content: @Composable ColumnScope.(panelBackdrop: Backdrop) -> Unit,
) = LiquidGlassPopupFrame(visible, onDismissRequest, backdrop, alignment, modifier, offset, transformOrigin, cornerRadius, dim, paneTitle, true) { panelBackdrop, _ ->
    content(panelBackdrop)
}

/** [LiquidGlassPopup] whose panel glass is drawn by [content] itself when [glass] is false (stacked menus). */
@Composable
internal fun BoxScope.LiquidGlassPopupFrame(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    alignment: Alignment,
    modifier: Modifier,
    offset: DpOffset,
    transformOrigin: TransformOrigin,
    cornerRadius: Dp,
    dim: Boolean,
    paneTitle: String,
    glass: Boolean,
    overlay: (@Composable BoxScope.(progress: () -> Float) -> Unit)? = null,
    content: @Composable ColumnScope.(panelBackdrop: Backdrop, panelLayer: GraphicsLayerScope.() -> Unit) -> Unit,
) {
    BackHandler(visible) { onDismissRequest() }
    val panelBackdrop = rememberLayerBackdrop()
    Box(Modifier.matchParentSize().zIndex(1f)) {
        val progress = remember { Animatable(0f) }
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(visible) {
            if (visible) {
                shown = true
                progress.animateTo(1f, spring(0.72f, 420f))
            } else {
                progress.animateTo(0f, spring(1f, 700f))
                shown = false
            }
        }
        if (!shown && !visible) return

        val panelLayer: GraphicsLayerScope.() -> Unit = {
            val p = progress.value
            if (p < 0.999f) this.transformOrigin = transformOrigin
            scaleX = lerp(0.3f, 1f, p)
            scaleY = lerp(0.2f, 1f, p)
            alpha = p.coerceIn(0f, 1f)
            // Per-draw alpha: an offscreen alpha layer drops the glass outline clip and flashes a rectangle.
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
        Box(
            Modifier
                .matchParentSize()
                .then(if (dim) Modifier.background(Color.Black.copy(alpha = 0.18f * progress.value.coerceIn(0f, 1f))) else Modifier)
                .clickable(interactionSource = null, indication = null, onClick = onDismissRequest)
        )
        Column(
            Modifier
                // Like Modifier.offset, but the panel is measured in the height left after the offset so it stays on
                // screen. It comes before [modifier] so a height limit the caller already set is not reduced again.
                .layout { measurable, constraints ->
                    val dx = offset.x.roundToPx()
                    val dy = offset.y.roundToPx()
                    val placeable = measurable.measure(constraints.offset(vertical = -abs(dy)))
                    layout(placeable.width, placeable.height) { placeable.placeRelative(dx, dy) }
                }
                .then(modifier)
                .align(alignment)
                .semantics {
                    this.paneTitle = paneTitle
                    dismiss { onDismissRequest(); true }
                }
                // Without frame glass each menu level consumes its own taps, so the empty corners still dismiss.
                .then(
                    if (glass) Modifier
                        .liquidGlassPanel(
                            backdrop = backdrop,
                            shape = { RoundedRectangle(cornerRadius) },
                            exportedBackdrop = panelBackdrop,
                            layerBlock = panelLayer,
                        )
                        .clickable(interactionSource = null, indication = null) {}
                    else Modifier
                )
        ) {
            if (glass) {
                CompositionLocalProvider(LocalGlassBackdrop provides panelBackdrop) {
                    content(panelBackdrop, panelLayer)
                }
            } else {
                content(panelBackdrop, panelLayer)
            }
        }
        overlay?.invoke(this) { progress.value }
    }
}

/** iOS 26 pull-down menu (`UIMenu` from a bar button). Supports icons, checkmarks, destructive items, dividers and submenus. */
@Composable
fun BoxScope.LiquidMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    entries: List<MenuEntry>,
    alignment: Alignment,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    transformOrigin: TransformOrigin = TransformOrigin(1f, 0f),
    width: Dp = 250.dp,
    header: String? = null,
    icons: LiquidMenuIcons = LiquidMenuIcons(),
    checkmarkPlacement: CheckmarkPlacement = CheckmarkPlacement.Icon,
    submenuPresentation: SubmenuPresentation = SubmenuPresentation.Automatic,
) {
    val cascade = submenuPresentation.resolve() == SubmenuPresentation.Cascade
    val submenus = remember { SubmenuStack() }
    LaunchedEffect(expanded) { if (expanded) submenus.closeFrom(0) }
    LiquidGlassPopupFrame(
        visible = expanded,
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        alignment = alignment,
        modifier = modifier.width(width),
        offset = offset,
        transformOrigin = transformOrigin,
        cornerRadius = 26.dp,
        dim = false,
        paneTitle = "Menu",
        glass = false,
        overlay = if (cascade) { progress ->
            CascadeSubmenus(submenus, onDismissRequest, icons, checkmarkPlacement, backdrop, 26.dp, width, progress)
        } else null,
    ) { _, panelLayer ->
        StackedMenuContent(entries, header, onDismissRequest, icons, checkmarkPlacement, backdrop, 26.dp, submenus, cascade, panelLayer)
    }
}

/**
 * Menu rows in their own Liquid Glass panel, with iOS 26 submenus. Stacked (iPhone): a submenu opens as another
 * panel of the same glass and full width, headed by the row that opened it and growing down from there; the parent
 * stays behind, shrunk slightly and faded, with at least its top [StackedSubmenuPeek] in view. A tap on the parent
 * (or the header row) closes it. With [cascade] only the root level is drawn here and [CascadeSubmenus] draws the rest.
 */
@Composable
internal fun StackedMenuContent(
    entries: List<MenuEntry>,
    header: String?,
    onDismissRequest: () -> Unit,
    icons: LiquidMenuIcons,
    checkmarkPlacement: CheckmarkPlacement,
    backdrop: Backdrop,
    cornerRadius: Dp,
    submenus: SubmenuStack = remember { SubmenuStack() },
    cascade: Boolean = false,
    panelLayer: GraphicsLayerScope.() -> Unit = {},
) {
    val stack = submenus.levels
    val rows = submenus.rows
    BackHandler(stack.isNotEmpty()) { submenus.closeFrom(stack.lastIndex) }
    val rowModifier: (MenuEntry.Submenu) -> Modifier = { sub -> Modifier.onGloballyPositioned { rows[sub] = it } }
    if (cascade) {
        MenuLevel(false, {}, backdrop, cornerRadius, Modifier.onGloballyPositioned { submenus.base = it }, layer = panelLayer) {
            if (header != null) MenuSectionTitle(header)
            MenuEntries(
                entries, onDismissRequest, icons, checkmarkPlacement, sectionAfterHeader = header != null, rowModifier,
                onOpenSubmenu = { submenus.open(0, it) }, highlightedSubmenu = stack.firstOrNull()
            )
        }
        return
    }
    val tops = remember { mutableStateMapOf<MenuEntry.Submenu, Float>() }
    var container by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val open: (MenuEntry.Submenu) -> Unit = { sub ->
        val c = container
        val r = rows[sub]
        tops[sub] = if (c != null && r != null && c.isAttached && r.isAttached) c.localPositionOf(r, Offset.Zero).y else 0f
        submenus.open(stack.size, sub)
    }
    Layout(
        content = {
            MenuLevel(stack.isNotEmpty(), { submenus.closeFrom(stack.lastIndex) }, backdrop, cornerRadius, layer = panelLayer) {
                if (header != null) MenuSectionTitle(header)
                MenuEntries(entries, onDismissRequest, icons, checkmarkPlacement, sectionAfterHeader = header != null, rowModifier, open)
            }
            stack.forEachIndexed { level, sub ->
                key(level, sub) {
                    val appear = remember { Animatable(0f) }
                    submenus.appear[sub] = appear
                    SubmenuPanel(level < stack.lastIndex, { submenus.closeFrom(level) }, backdrop, cornerRadius, appear, panelLayer) {
                        MenuRow(
                            title = sub.title,
                            icon = sub.icon,
                            iconColor = sub.iconTint,
                            trailing = icons.back,
                            trailingColor = GlassColors.label(),
                            color = GlassColors.label(),
                            bold = true,
                            gutter = sub.entries.hasGutter(checkmarkPlacement),
                            iconColumn = sub.icon != null || sub.entries.hasIconColumn(checkmarkPlacement),
                            onClick = { submenus.closeFrom(level) }
                        )
                        MenuDivider()
                        MenuEntries(sub.entries, onDismissRequest, icons, checkmarkPlacement, sectionAfterHeader = true, rowModifier, open)
                    }
                }
            }
        },
        modifier = Modifier.onPlaced { container = it }
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val base = measurables.first().measure(loose)
        val panels = measurables.drop(1).map { it.measure(loose.copy(minWidth = base.width, maxWidth = base.width)) }
        // The header row starts where the row that opened the submenu was, then rises to at most the peek below the
        // level under it, so that level's top stays in view; it only moves higher to fit a bounded height.
        val headerInset = MenuLevelPadding.roundToPx()
        val peek = StackedSubmenuPeek.roundToPx()
        val starts = IntArray(panels.size)
        val ends = IntArray(panels.size)
        var parentTop = 0
        panels.forEachIndexed { i, panel ->
            val row = ((tops[stack.getOrNull(i)] ?: 0f).roundToInt() - headerInset).coerceAtLeast(parentTop)
            var end = minOf(row, parentTop + peek)
            if (constraints.hasBoundedHeight) end = end.coerceAtMost(constraints.maxHeight - panel.height)
            end = end.coerceAtLeast(0)
            starts[i] = row
            ends[i] = end
            parentTop = end
        }
        val height = (listOf(base.height) + panels.mapIndexed { i, it -> ends[i] + it.height }).max()
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(base.width, height) {
            base.place(0, 0)
            panels.forEachIndexed { i, panel ->
                val p = stack.getOrNull(i)?.let { submenus.appear[it]?.value } ?: 1f
                panel.place(0, lerp(starts[i].toFloat(), ends[i].toFloat(), p).roundToInt())
            }
        }
    }
}

/** How much of a level stays in view above a stacked submenu that would otherwise cover it, as in iOS 26 on iPhone. */
private val StackedSubmenuPeek = 60.dp

/** How far a cascaded submenu overlaps the panel it opened from, as on iPadOS 26. */
private val CascadeOverlap = 10.dp

/**
 * Cascaded submenus (iPad): each open submenu is a separate panel of the menu's [width] beside the one that opened it,
 * on the right unless it only fits on the left, its first row level with the opening row, which stays highlighted.
 */
@Composable
private fun BoxScope.CascadeSubmenus(
    submenus: SubmenuStack,
    onDismissRequest: () -> Unit,
    icons: LiquidMenuIcons,
    checkmarkPlacement: CheckmarkPlacement,
    backdrop: Backdrop,
    cornerRadius: Dp,
    width: Dp,
    progress: () -> Float,
) {
    val levels = submenus.levels
    var overlay by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val origins = remember { HashMap<MenuEntry.Submenu, TransformOrigin>() }
    val rowModifier: (MenuEntry.Submenu) -> Modifier = { sub -> Modifier.onGloballyPositioned { submenus.rows[sub] = it } }
    Layout(
        content = {
            levels.forEachIndexed { level, sub ->
                key(level, sub) {
                    val appear = remember { Animatable(0f) }
                    submenus.appear[sub] = appear
                    LaunchedEffect(Unit) { appear.animateTo(1f, spring(0.86f, 600f)) }
                    MenuLevel(
                        covered = false,
                        onUncover = {},
                        backdrop = backdrop,
                        cornerRadius = cornerRadius,
                        modifier = Modifier.semantics { paneTitle = sub.title },
                        layer = {
                            val p = appear.value
                            transformOrigin = origins[sub] ?: TransformOrigin.Center
                            scaleX = lerp(0.6f, 1f, p)
                            scaleY = lerp(0.3f, 1f, p)
                            alpha = p.coerceIn(0f, 1f) * progress().coerceIn(0f, 1f)
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                    ) {
                        MenuEntries(
                            sub.entries, onDismissRequest, icons, checkmarkPlacement, submenuRowModifier = rowModifier,
                            onOpenSubmenu = { submenus.open(level + 1, it) }, highlightedSubmenu = levels.getOrNull(level + 1)
                        )
                    }
                }
            }
        },
        modifier = Modifier.matchParentSize().onPlaced { overlay = it }
    ) { measurables, constraints ->
        val margin = 16.dp.roundToPx()
        val overlap = CascadeOverlap.roundToPx()
        val inset = MenuLevelPadding.roundToPx()
        val w = width.roundToPx()
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight
        val placeables = measurables.map {
            it.measure(Constraints(minWidth = w, maxWidth = w, maxHeight = (maxH - 2 * margin).coerceAtLeast(0)))
        }
        layout(maxW, maxH) {
            val o = overlay?.takeIf { it.isAttached } ?: return@layout
            var parent: Rect = submenus.base?.takeIf { it.isAttached }?.let { o.localBoundingBoxOf(it, false) } ?: return@layout
            var left: Boolean? = null
            placeables.forEachIndexed { i, panel ->
                val sub = levels.getOrNull(i) ?: return@layout
                val row = submenus.rows[sub]?.takeIf { it.isAttached }?.let { o.localBoundingBoxOf(it, false) } ?: return@layout
                val fitsRight = parent.right - overlap + panel.width <= maxW - margin
                val fitsLeft = parent.left + overlap - panel.width >= margin
                val beside = fitsLeft || fitsRight
                val toLeft = if (beside) {
                    if (left == true) fitsLeft || !fitsRight else !fitsRight && fitsLeft
                } else parent.left > maxW - parent.right
                left = toLeft
                val x = (if (toLeft) parent.left + overlap - panel.width else parent.right - overlap)
                    .roundToInt().coerceIn(margin, (maxW - panel.width - margin).coerceAtLeast(margin))
                // With no room on either side the panel would cover its parent, so it opens below the opening row.
                val top = if (beside) row.top.roundToInt() - inset else row.bottom.roundToInt()
                val y = top.coerceIn(margin, (maxH - panel.height - margin).coerceAtLeast(margin))
                origins[sub] = TransformOrigin(if (toLeft) 1f else 0f, ((row.center.y - y) / panel.height).coerceIn(0f, 1f))
                panel.place(x, y)
                parent = Rect(x.toFloat(), y.toFloat(), (x + panel.width).toFloat(), (y + panel.height).toFloat())
            }
        }
    }
}

/** A level under a stacked submenu: its rows leave keyboard focus and the accessibility tree until it is uncovered. */
private val CoveredLevel = Modifier
    .clearAndSetSemantics {}
    .focusProperties { canFocus = false }
    .focusGroup()
    .focusProperties { onEnter = { cancelFocusChange() } }

private val MenuLevelPadding = 8.dp

/** A level's glass: one covered by a submenu shrinks a little and its rows fade, as on iOS 26. */
@Composable
private fun Modifier.menuLevelGlass(covered: Boolean, backdrop: Backdrop, cornerRadius: Dp, layer: GraphicsLayerScope.() -> Unit = {}): Modifier {
    val cover by animateFloatAsState(if (covered) 1f else 0f, spring(0.9f, 500f))
    return liquidGlassPanel(
        backdrop = backdrop,
        shape = { RoundedRectangle(cornerRadius) },
        layerBlock = {
            layer()
            val s = lerp(1f, 0.97f, cover)
            scaleX *= s
            scaleY *= s
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    )
}

@Composable
private fun MenuLevelRows(covered: Boolean, onUncover: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val fade by animateFloatAsState(if (covered) 0.4f else 1f, spring(1f, 500f))
    Box {
        Column(
            Modifier
                .graphicsLayer { alpha = fade }
                .then(if (covered) CoveredLevel else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(vertical = MenuLevelPadding),
            content = content
        )
        if (covered) Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null, onClick = onUncover))
    }
}

@Composable
private fun MenuLevel(
    covered: Boolean,
    onUncover: () -> Unit,
    backdrop: Backdrop,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    layer: GraphicsLayerScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.menuLevelGlass(covered, backdrop, cornerRadius, layer).clickable(interactionSource = null, indication = null) {}) {
        MenuLevelRows(covered, onUncover, content)
    }
}

@Composable
private fun SubmenuPanel(
    covered: Boolean,
    onUncover: () -> Unit,
    backdrop: Backdrop,
    cornerRadius: Dp,
    appear: Animatable<Float, AnimationVector1D>,
    panelLayer: GraphicsLayerScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(0.82f, 520f)) }
    Box(
        Modifier
            .menuLevelGlass(covered, backdrop, cornerRadius) {
                panelLayer()
                val p = appear.value
                if (p < 0.999f) transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX *= lerp(0.94f, 1f, p)
                scaleY *= lerp(0.8f, 1f, p)
                alpha *= p.coerceIn(0f, 1f)
            }
            .clickable(interactionSource = null, indication = null) {}
    ) {
        MenuLevelRows(covered, onUncover, content)
    }
}

@Composable
internal fun MenuEntries(
    entries: List<MenuEntry>,
    onDismissRequest: () -> Unit,
    icons: LiquidMenuIcons,
    checkmarkPlacement: CheckmarkPlacement = CheckmarkPlacement.Icon,
    sectionAfterHeader: Boolean = false,
    submenuRowModifier: (MenuEntry.Submenu) -> Modifier = { Modifier },
    onOpenSubmenu: (MenuEntry.Submenu) -> Unit,
    highlightedSubmenu: MenuEntry.Submenu? = null,
) {
    val gutter = entries.hasGutter(checkmarkPlacement)
    val iconColumn = entries.hasIconColumn(checkmarkPlacement)
    entries.forEachIndexed { index, entry ->
        when (entry) {
            is MenuEntry.Action -> MenuRow(
                title = entry.title,
                subtitle = entry.subtitle,
                icon = if (entry.checked && !gutter) icons.check else entry.icon,
                color = when {
                    entry.titleColor != null -> entry.titleColor
                    entry.destructive -> GlassColors.destructive()
                    else -> GlassColors.label()
                }.let { if (entry.enabled) it else it.copy(alpha = 0.3f) },
                iconColor = entry.iconTint?.let { if (entry.enabled) it else it.copy(alpha = it.alpha * 0.3f) },
                enabled = entry.enabled,
                gutter = gutter,
                iconColumn = iconColumn,
                gutterIcon = if (gutter && entry.checked) icons.check else null,
                checked = entry.checked,
                onClick = {
                    entry.onClick()
                    onDismissRequest()
                }
            )

            is MenuEntry.Submenu -> MenuRow(
                title = entry.title,
                icon = entry.icon,
                subtitle = entry.subtitle,
                trailing = icons.submenu,
                color = GlassColors.label(),
                iconColor = entry.iconTint,
                gutter = gutter,
                iconColumn = iconColumn,
                highlighted = entry.title == highlightedSubmenu?.title,
                modifier = submenuRowModifier(entry),
                onClick = { onOpenSubmenu(entry) }
            )

            MenuEntry.Divider -> MenuDivider()

            is MenuEntry.Section -> {
                val first = index == 0 && !sectionAfterHeader
                if (!first && entries.getOrNull(index - 1) != MenuEntry.Divider) MenuDivider()
                MenuSectionTitle(entry.title)
            }
        }
    }
}

@Composable
private fun MenuSectionTitle(title: String) {
    BasicText(
        title,
        Modifier.padding(horizontal = 20.dp, vertical = 6.dp).semantics { heading() },
        style = TextStyle(GlassColors.secondaryLabel(), 13.sp, FontWeight.SemiBold)
    )
}

@Composable
private fun MenuDivider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(GlassColors.separator())
    )
}

@Composable
private fun MenuRow(
    title: String,
    icon: ImageVector?,
    color: Color,
    onClick: () -> Unit,
    iconColor: Color? = null,
    subtitle: String? = null,
    trailing: ImageVector? = null,
    trailingColor: Color? = null,
    enabled: Boolean = true,
    bold: Boolean = false,
    gutter: Boolean = false,
    iconColumn: Boolean = true,
    gutterIcon: ImageVector? = null,
    checked: Boolean = false,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedRectangle(14.dp))
            .background(if (pressed || highlighted) GlassColors.fill() else Color.Transparent)
            .clickable(interactionSource, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (checked) selected = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (gutter) {
            Box(Modifier.width(22.dp)) {
                if (gutterIcon != null) GlassIcon(gutterIcon, color, Modifier.size(15.dp))
            }
        }
        if (icon != null) {
            GlassIcon(icon, iconColor ?: color, Modifier.size(19.dp))
            Spacer(Modifier.width(12.dp))
        } else if (iconColumn) {
            Spacer(Modifier.width(31.dp))
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = TextStyle(color, 17.sp, if (bold) FontWeight.SemiBold else FontWeight.Normal))
            if (subtitle != null) {
                BasicText(subtitle, style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
            }
        }
        if (trailing != null) {
            GlassIcon(trailing, trailingColor ?: GlassColors.secondaryLabel(), Modifier.size(14.dp))
        }
    }
}

/** iOS 26 popover: arbitrary content in an anchored Liquid Glass panel. */
@Composable
fun BoxScope.LiquidPopover(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    alignment: Alignment,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    transformOrigin: TransformOrigin = TransformOrigin(0.5f, 0f),
    content: @Composable ColumnScope.(panelBackdrop: Backdrop) -> Unit,
) {
    LiquidGlassPopup(
        visible = visible,
        onDismissRequest = onDismissRequest,
        backdrop = backdrop,
        alignment = alignment,
        modifier = modifier,
        offset = offset,
        transformOrigin = transformOrigin,
        cornerRadius = 30.dp,
        paneTitle = "Popover",
        content = content
    )
}
