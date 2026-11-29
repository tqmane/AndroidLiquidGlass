package com.kyant.backdrop.catalog.components

import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.roundToInt
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Layout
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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

    /** A leading gutter holds the checkmark and the row keeps its icon, like an iOS 26 Picker menu (sort order). */
    Gutter,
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
) = LiquidGlassPopupFrame(visible, onDismissRequest, backdrop, alignment, modifier, offset, transformOrigin, cornerRadius, dim, paneTitle, true, content)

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
    content: @Composable ColumnScope.(panelBackdrop: Backdrop) -> Unit,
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

        Box(
            Modifier
                .matchParentSize()
                .then(if (dim) Modifier.background(Color.Black.copy(alpha = 0.18f * progress.value.coerceIn(0f, 1f))) else Modifier)
                .clickable(interactionSource = null, indication = null, onClick = onDismissRequest)
        )
        Column(
            modifier
                .align(alignment)
                .offset(offset.x, offset.y)
                .semantics {
                    this.paneTitle = paneTitle
                    dismiss { onDismissRequest(); true }
                }
                .graphicsLayer {
                    val p = progress.value
                    this.transformOrigin = transformOrigin
                    scaleX = lerp(0.3f, 1f, p)
                    scaleY = lerp(0.2f, 1f, p)
                    alpha = p.coerceIn(0f, 1f)
                    // Per-draw alpha: an offscreen alpha layer drops the glass outline clip and flashes a rectangle.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                // Without frame glass each menu level consumes its own taps, so the empty corners still dismiss.
                .then(
                    if (glass) Modifier
                        .liquidGlassPanel(backdrop, { RoundedRectangle(cornerRadius) }, exportedBackdrop = panelBackdrop)
                        .clickable(interactionSource = null, indication = null) {}
                    else Modifier
                )
        ) { content(panelBackdrop) }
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
) {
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
    ) {
        StackedMenuContent(entries, header, onDismissRequest, icons, checkmarkPlacement, backdrop, 26.dp)
    }
}

/**
 * Menu rows in their own Liquid Glass panel, with iOS 26 submenus: a submenu opens as another panel of the same
 * glass and full width over the row that opened it, headed by that row; the parent stays behind, shrunk slightly
 * and faded, so the submenu stands just outside it. A tap on the parent (or the header row) closes it.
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
) {
    val stack = remember { mutableStateListOf<MenuEntry.Submenu>() }
    val tops = remember { mutableStateMapOf<MenuEntry.Submenu, Float>() }
    val rows = remember { HashMap<MenuEntry.Submenu, LayoutCoordinates>() }
    var container by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val open: (MenuEntry.Submenu) -> Unit = { sub ->
        val c = container
        val r = rows[sub]
        tops[sub] = if (c != null && r != null && c.isAttached && r.isAttached) c.localPositionOf(r, Offset.Zero).y else 0f
        stack.add(sub)
    }
    val rowModifier: (MenuEntry.Submenu) -> Modifier = { sub -> Modifier.onGloballyPositioned { rows[sub] = it } }
    Layout(
        content = {
            MenuLevel(stack.isNotEmpty(), { stack.removeAt(stack.lastIndex) }, backdrop, cornerRadius) {
                if (header != null) MenuSectionTitle(header)
                MenuEntries(entries, onDismissRequest, icons, checkmarkPlacement, sectionAfterHeader = header != null, rowModifier, open)
            }
            stack.forEachIndexed { level, sub ->
                key(level, sub) {
                    SubmenuPanel(level < stack.lastIndex, { while (stack.size > level) stack.removeAt(stack.lastIndex) }, backdrop, cornerRadius) {
                        MenuRow(
                            title = sub.title,
                            icon = sub.icon,
                            iconColor = sub.iconTint,
                            trailing = icons.back,
                            trailingColor = GlassColors.label(),
                            color = GlassColors.label(),
                            bold = true,
                            gutter = checkmarkPlacement == CheckmarkPlacement.Gutter,
                            onClick = { while (stack.size > level) stack.removeAt(stack.lastIndex) }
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
        val height = (listOf(base.height) + panels.map { it.height }).max().coerceIn(constraints.minHeight, constraints.maxHeight)
        // The header row lands where the row that opened the submenu was.
        val headerInset = MenuLevelPadding.roundToPx()
        layout(base.width, height) {
            base.place(0, 0)
            panels.forEachIndexed { i, panel ->
                val top = (tops[stack.getOrNull(i)] ?: 0f) - headerInset
                panel.place(0, top.roundToInt().coerceIn(0, (height - panel.height).coerceAtLeast(0)))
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
    return graphicsLayer {
        layer()
        val s = lerp(1f, 0.97f, cover)
        scaleX *= s
        scaleY *= s
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }.liquidGlassPanel(backdrop, { RoundedRectangle(cornerRadius) })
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
private fun MenuLevel(covered: Boolean, onUncover: () -> Unit, backdrop: Backdrop, cornerRadius: Dp, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.menuLevelGlass(covered, backdrop, cornerRadius).clickable(interactionSource = null, indication = null) {}) {
        MenuLevelRows(covered, onUncover, content)
    }
}

@Composable
private fun SubmenuPanel(covered: Boolean, onUncover: () -> Unit, backdrop: Backdrop, cornerRadius: Dp, content: @Composable ColumnScope.() -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(0.82f, 520f)) }
    Box(
        Modifier
            .menuLevelGlass(covered, backdrop, cornerRadius) {
                val p = appear.value
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = lerp(0.94f, 1f, p)
                scaleY = lerp(0.8f, 1f, p)
                alpha = p.coerceIn(0f, 1f)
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
) {
    val gutter = checkmarkPlacement == CheckmarkPlacement.Gutter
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
    gutterIcon: ImageVector? = null,
    checked: Boolean = false,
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
            .background(if (pressed) GlassColors.fill() else Color.Transparent)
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
        } else {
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
