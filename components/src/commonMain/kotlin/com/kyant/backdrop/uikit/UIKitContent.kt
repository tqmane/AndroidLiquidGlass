package com.kyant.backdrop.uikit

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.kyant.shapes.Capsule
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.GroupedNoteCell
import com.kyant.backdrop.catalog.components.GroupedPickerCell
import com.kyant.backdrop.catalog.components.GroupedSection
import com.kyant.backdrop.catalog.components.GroupedSeparator
import com.kyant.backdrop.catalog.components.GroupedTextField
import com.kyant.backdrop.catalog.components.LiquidSheetScope
import com.kyant.backdrop.catalog.components.LiquidSidebarSection
import com.kyant.backdrop.catalog.components.LiquidSplitView
import com.kyant.backdrop.catalog.components.LiquidVideoPlayer
import com.kyant.backdrop.catalog.components.LiquidVideoPlayerIcons
import com.kyant.backdrop.catalog.components.VideoPlayerState
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.catalog.components.lerpPremultiplied
import com.kyant.backdrop.catalog.components.rememberLiquidMenuAnchor
import com.kyant.shapes.RoundedRectangle

/** The sheet a [UIViewController.presentSheet] content is composed in, so [UITableView] cells follow its material. */
internal val LocalUISheetScope = compositionLocalOf<LiquidSheetScope?> { null }
internal val LocalUIModalSurface = compositionLocalOf { false }

/** `UITableViewCell.AccessoryType`. */
enum class UITableViewCellAccessoryType {
    None,
    DisclosureIndicator,
    Checkmark,
    DetailDisclosureButton,
    DetailButton,
}

/** `UITextField.returnKeyType`: [Next] moves focus to the next field, [Done] dismisses the keyboard. */
enum class UIReturnKeyType(internal val imeAction: ImeAction) { Next(ImeAction.Next), Done(ImeAction.Done) }

enum class UITextFieldBorderStyle { None, Line, Bezel, RoundedRect }

enum class UITextFieldViewMode { Never, WhileEditing, UnlessEditing, Always }

/** Rows of a [UITableView] section, added in order like `UITableViewDataSource` cells. Separators go between rows automatically. */
class UITableViewSectionScope internal constructor() {
    internal val rows = mutableListOf<@Composable (UITableViewRowContext) -> Unit>()

    /** A `UITableViewCell` (`.value1`): optional tinted [image], [text], optional trailing [secondaryText], then [accessoryView] or [accessoryType]. */
    fun cell(
        text: String,
        secondaryText: String? = null,
        image: ImageVector? = null,
        accessoryType: UITableViewCellAccessoryType = UITableViewCellAccessoryType.None,
        textColor: Color = Color.Unspecified,
        accessoryView: (@Composable () -> Unit)? = null,
        style: UITableViewCellStyle = if (secondaryText != null) UITableViewCellStyle.Value1 else UITableViewCellStyle.Default,
        accessories: List<UICellAccessory> = emptyList(),
        onAccessoryButtonTap: (() -> Unit)? = null,
        enabled: Boolean = true,
        isHighlighted: Boolean = false,
        isSelected: Boolean = false,
        leadingSwipeActions: UISwipeActionsConfiguration? = null,
        trailingSwipeActions: UISwipeActionsConfiguration? = null,
        onSelect: (() -> Unit)? = null,
    ) {
        rows += { context ->
            UITableViewCellRow(
                text = text,
                secondaryText = secondaryText,
                image = image,
                accessoryType = accessoryType,
                textColor = textColor,
                accessoryView = accessoryView,
                style = style,
                accessories = accessories,
                onAccessoryButtonTap = onAccessoryButtonTap,
                enabled = enabled,
                isHighlighted = isHighlighted,
                isSelected = isSelected,
                leadingSwipeActions = leadingSwipeActions,
                trailingSwipeActions = trailingSwipeActions,
                onSelect = onSelect,
                context = context,
            )
        }
    }

    /** A `UITextField` row, as in a sign-in form. */
    fun textField(
        text: String,
        onTextChange: (String) -> Unit,
        placeholder: String,
        isSecureTextEntry: Boolean = false,
        keyboardType: KeyboardType = if (isSecureTextEntry) KeyboardType.Password else KeyboardType.Text,
        returnKeyType: UIReturnKeyType = UIReturnKeyType.Next,
    ) {
        rows += { context ->
            GroupedTextField(
                text, onTextChange, placeholder,
                secure = isSecureTextEntry,
                keyboardType = keyboardType,
                imeAction = returnKeyType.imeAction,
                showSeparator = context.showSeparator,
            )
        }
    }

    /** A pop-up button row (`UIButton` with `showsMenuAsPrimaryAction` and `changesSelectionAsPrimaryAction`): [text], the current [selection], and [menu] opening from it. */
    fun menu(text: String, selection: String, menu: UIMenu) {
        rows += { context ->
            val controller = LocalUIViewController.current
            val anchor = rememberLiquidMenuAnchor()
            GroupedPickerCell(
                text,
                selection,
                anchor,
                onClick = { controller.presentMenu(anchor, menu) },
                showSeparator = context.showSeparator,
            )
        }
    }

    /** A multi-line explanatory row in secondary text. */
    fun note(text: String) {
        rows += { context -> GroupedNoteCell(text, showSeparator = context.showSeparator) }
    }

    /** Any other row content (`contentConfiguration` / a custom cell). */
    fun custom(content: @Composable () -> Unit) {
        rows += { context ->
            if (context.showSeparator) GroupedSeparator()
            content()
        }
    }
}

/** Sections of a [UITableView]. */
class UITableViewScope internal constructor() {
    internal val sections = mutableListOf<Triple<String?, String?, UITableViewSectionScope>>()

    /** A section with an optional [header] and [footer] (`titleForHeaderInSection` / `titleForFooterInSection`). */
    fun section(header: String? = null, footer: String? = null, rows: UITableViewSectionScope.() -> Unit) {
        sections += Triple(header, footer, UITableViewSectionScope().apply(rows))
    }
}

private val LocalUITableViewSeparatorColor = compositionLocalOf<Color?> { null }
private val LocalUITableViewSelectionBackgroundColor = compositionLocalOf<Color?> { null }

object UITableViewDefaults {
    /** `secondarySystemGroupedBackground`; inside a presented sheet, the translucent cell of the partial detent that turns opaque past halfway up. */
    @Composable
    fun cellBackgroundColor(): Color {
        val light = !isGlassDark()
        val sheet = LocalUISheetScope.current
        val modalSurface = LocalUIModalSurface.current
        val cellColor = UIColor.secondarySystemGroupedBackground
        return when {
            sheet != null && light -> lerpPremultiplied(
                Color.Black.copy(alpha = 0.05f),
                cellColor.copy(alpha = 0.78f),
                sheet.material,
            )
            sheet != null -> lerpPremultiplied(
                Color.White.copy(alpha = 0.08f),
                cellColor.copy(alpha = 0.72f),
                sheet.material,
            )
            modalSurface -> cellColor.copy(alpha = 0.62f)
            else -> cellColor
        }
    }
}

/**
 * iOS 26 `UITableView` in the `.insetGrouped` style: 26 dp rounded sections with secondary headers and footers,
 * built like a data source instead of laying out cells and separators by hand. Lay it out in your own scroll container.
 */
@Composable
fun UITableView(
    modifier: Modifier = Modifier,
    cellBackgroundColor: Color = Color.Unspecified,
    style: UITableViewStyle = UITableViewStyle.InsetGrouped,
    isEditing: Boolean = false,
    allowsMultipleSelectionDuringEditing: Boolean = false,
    selectedRows: Set<Pair<Int, Int>> = emptySet(),
    onSelectionChange: ((Set<Pair<Int, Int>>) -> Unit)? = null,
    onDelete: ((section: Int, row: Int) -> Unit)? = null,
    onMove: ((from: Pair<Int, Int>, to: Pair<Int, Int>) -> Unit)? = null,
    sectionIndexTitles: List<String>? = null,
    sectionIndexColor: Color = Color.Unspecified,
    tableBackgroundColor: Color = Color.Unspecified,
    separatorColor: Color = Color.Unspecified,
    selectionBackgroundColor: Color = Color.Unspecified,
    content: UITableViewScope.() -> Unit,
) {
    val scope = UITableViewScope().apply(content)
    val indexTitles = sectionIndexTitles?.takeIf { it.isNotEmpty() && scope.sections.isNotEmpty() }
    val scrollState = rememberScrollState()
    val sectionPositions = remember(scope.sections.size) {
        mutableStateListOf<Int>().apply { repeat(scope.sections.size) { add(0) } }
    }
    val coroutineScope = rememberCoroutineScope()
    var openSwipeRow by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val resolvedTableBackgroundColor = tableBackgroundColor.takeIf { it != Color.Unspecified } ?: when {
        LocalUIModalSurface.current -> Color.Transparent
        style == UITableViewStyle.Sidebar -> UIColor.secondarySystemBackground
        style == UITableViewStyle.Plain || style == UITableViewStyle.SidebarPlain -> UIColor.systemBackground
        else -> UIColor.groupTableViewBackground
    }
    val resolvedCellBackgroundColor = cellBackgroundColor.takeIf { it != Color.Unspecified } ?: when {
        LocalUIModalSurface.current -> UITableViewDefaults.cellBackgroundColor()
        style == UITableViewStyle.Sidebar -> UIColor.secondarySystemBackground
        style == UITableViewStyle.Plain || style == UITableViewStyle.SidebarPlain -> UIColor.systemBackground
        else -> UITableViewDefaults.cellBackgroundColor()
    }
    val resolvedSectionIndexColor = sectionIndexColor.takeIf { it != Color.Unspecified } ?: UIColor.tintColor
    CompositionLocalProvider(
        LocalUITableViewSeparatorColor provides separatorColor.takeIf { it != Color.Unspecified },
        LocalUITableViewSelectionBackgroundColor provides selectionBackgroundColor.takeIf { it != Color.Unspecified },
    ) {
      Box(
        (if (indexTitles != null) modifier.fillMaxSize() else modifier.fillMaxWidth())
            .background(resolvedTableBackgroundColor),
      ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (indexTitles != null) Modifier.fillMaxHeight().verticalScroll(scrollState) else Modifier)
                .pointerInput(openSwipeRow) {
                    if (openSwipeRow == null) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        if (waitForUpOrCancellation(pass = PointerEventPass.Final) != null) {
                            openSwipeRow = null
                        }
                    }
                },
        ) {
            scope.sections.forEachIndexed { sectionIndex, (header, footer, section) ->
                Box(
                    Modifier.fillMaxWidth().onGloballyPositioned { coordinates ->
                        sectionPositions[sectionIndex] = coordinates.positionInParent().y.roundToInt()
                    }
                ) {
                    when (style) {
                        UITableViewStyle.InsetGrouped -> {
                            GroupedSection(header, Color.Transparent) {
                                UITableViewSectionRows(
                                    section, sectionIndex, style, resolvedCellBackgroundColor,
                                    isEditing, allowsMultipleSelectionDuringEditing, selectedRows,
                                    onSelectionChange, onDelete, onMove, openSwipeRow, { openSwipeRow = it },
                                )
                            }
                        }
                        UITableViewStyle.Grouped -> {
                            Column(Modifier.fillMaxWidth()) {
                                header?.let { UITableViewSectionHeader(it, style) }
                                Box(Modifier.fillMaxWidth().height(0.5.dp).background(tableSeparatorColor()))
                                UITableViewSectionRows(
                                    section, sectionIndex, style, resolvedCellBackgroundColor,
                                    isEditing, allowsMultipleSelectionDuringEditing, selectedRows,
                                    onSelectionChange, onDelete, onMove, openSwipeRow, { openSwipeRow = it },
                                )
                                Box(Modifier.fillMaxWidth().height(0.5.dp).background(tableSeparatorColor()))
                            }
                        }
                        UITableViewStyle.Plain -> {
                            Column(Modifier.fillMaxWidth()) {
                                header?.let { UITableViewSectionHeader(it, style) }
                                UITableViewSectionRows(
                                    section, sectionIndex, style, resolvedCellBackgroundColor,
                                    isEditing, allowsMultipleSelectionDuringEditing, selectedRows,
                                    onSelectionChange, onDelete, onMove, openSwipeRow, { openSwipeRow = it },
                                )
                            }
                        }
                        UITableViewStyle.Sidebar -> {
                            Column(Modifier.fillMaxWidth()) {
                                header?.let { UITableViewSectionHeader(it, style) }
                                UITableViewSectionRows(
                                    section, sectionIndex, style, resolvedCellBackgroundColor,
                                    isEditing, allowsMultipleSelectionDuringEditing, selectedRows,
                                    onSelectionChange, onDelete, onMove, openSwipeRow, { openSwipeRow = it },
                                )
                            }
                        }
                        UITableViewStyle.SidebarPlain -> {
                            Column(Modifier.fillMaxWidth()) {
                                header?.let { UITableViewSectionHeader(it, style) }
                                UITableViewSectionRows(
                                    section, sectionIndex, style, resolvedCellBackgroundColor,
                                    isEditing, allowsMultipleSelectionDuringEditing, selectedRows,
                                    onSelectionChange, onDelete, onMove, openSwipeRow, { openSwipeRow = it },
                                )
                            }
                        }
                    }
                }
                if (footer != null) {
                    BasicText(
                        footer,
                        Modifier.padding(
                            start = if (style == UITableViewStyle.InsetGrouped) 32.dp else 16.dp,
                            end = 32.dp,
                            top = 8.dp,
                        ),
                        style = TextStyle(GlassColors.secondaryLabel(), 13.sp, lineHeight = 18.sp),
                    )
                }
                Spacer(Modifier.height(if (style == UITableViewStyle.Plain || style == UITableViewStyle.SidebarPlain) 12.dp else 16.dp))
            }
        }
        indexTitles?.let { titles ->
            UITableViewSectionIndexBar(
                titles = titles,
                color = resolvedSectionIndexColor,
                modifier = Modifier.align(Alignment.CenterEnd),
            ) { titleIndex ->
                val title = titles[titleIndex]
                val matchingSection = scope.sections.indexOfFirst { (header, _, _) ->
                    header?.startsWith(title, ignoreCase = true) == true
                }
                val targetSection = (if (matchingSection >= 0) matchingSection else titleIndex)
                    .coerceIn(0, scope.sections.lastIndex)
                coroutineScope.launch { scrollState.animateScrollTo(sectionPositions[targetSection]) }
            }
        }
      }
    }
}

@Composable
private fun BoxScope.UITableViewSectionIndexBar(
    titles: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    onIndexSelected: (Int) -> Unit,
) {
    Column(
        modifier
            .align(Alignment.CenterEnd)
            .heightIn(max = 420.dp)
            .padding(horizontal = 3.dp)
            .pointerInput(titles) {
                detectTapGestures { position ->
                    onIndexSelected(sectionIndexHitTest(position.y, size.height.toFloat(), titles.size))
                }
            }
            .pointerInput(titles) {
                detectVerticalDragGestures(
                    onDragStart = { position ->
                        onIndexSelected(sectionIndexHitTest(position.y, size.height.toFloat(), titles.size))
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        onIndexSelected(sectionIndexHitTest(change.position.y, size.height.toFloat(), titles.size))
                    },
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        titles.forEach {
            BasicText(it, style = TextStyle(color, 12.sp, FontWeight.SemiBold), maxLines = 1)
        }
    }
}

@Composable
private fun tableSeparatorColor(): Color =
    LocalUITableViewSeparatorColor.current ?: UIColor.separator

@Composable
private fun UITableViewSectionHeader(text: String, style: UITableViewStyle) {
    val isSidebar = style == UITableViewStyle.Sidebar || style == UITableViewStyle.SidebarPlain
    BasicText(
        text,
        Modifier.padding(
            start = if (style == UITableViewStyle.InsetGrouped) 16.dp else 16.dp,
            top = if (style == UITableViewStyle.Plain || style == UITableViewStyle.SidebarPlain) 20.dp else 14.dp,
            bottom = 8.dp,
        ),
        style = TextStyle(
            GlassColors.secondaryLabel(),
            if (isSidebar) 15.sp else 16.sp,
            if (style == UITableViewStyle.Plain || isSidebar) FontWeight.SemiBold else FontWeight.Medium,
        ),
    )
}

@Composable
private fun UITableViewSectionRows(
    section: UITableViewSectionScope,
    sectionIndex: Int,
    tableStyle: UITableViewStyle,
    cellBackgroundColor: Color,
    isEditing: Boolean,
    allowsMultipleSelectionDuringEditing: Boolean,
    selectedRows: Set<Pair<Int, Int>>,
    onSelectionChange: ((Set<Pair<Int, Int>>) -> Unit)?,
    onDelete: ((section: Int, row: Int) -> Unit)?,
    onMove: ((from: Pair<Int, Int>, to: Pair<Int, Int>) -> Unit)?,
    openSwipeRow: Pair<Int, Int>?,
    onSwipeRowChange: (Pair<Int, Int>?) -> Unit,
) {
    val cellBackdrop = rememberLayerBackdrop()
    val accessoryBackdrop = rememberCombinedBackdrop(LocalGlassBackdrop.current, cellBackdrop)
    val effectiveCellBackgroundColor = cellBackgroundColor
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().layerBackdrop(cellBackdrop).background(effectiveCellBackgroundColor))
        Column(Modifier.fillMaxWidth()) {
            CompositionLocalProvider(LocalGlassBackdrop provides accessoryBackdrop) {
                section.rows.forEachIndexed { rowIndex, row ->
                    row(
                        UITableViewRowContext(
                            showSeparator = rowIndex > 0,
                            tableStyle = tableStyle,
                            rowBackgroundColor = effectiveCellBackgroundColor,
                            sectionIndex = sectionIndex,
                            rowIndex = rowIndex,
                            rowCount = section.rows.size,
                            isEditing = isEditing,
                            allowsMultipleSelectionDuringEditing = allowsMultipleSelectionDuringEditing,
                            selectedRows = selectedRows,
                            onSelectionChange = onSelectionChange,
                            onDelete = onDelete,
                            onMove = onMove,
                            openSwipeRow = openSwipeRow,
                            onSwipeRowChange = onSwipeRowChange,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun UITableViewCellRow(
    text: String,
    secondaryText: String?,
    image: ImageVector?,
    accessoryType: UITableViewCellAccessoryType,
    textColor: Color,
    accessoryView: (@Composable () -> Unit)?,
    style: UITableViewCellStyle,
    accessories: List<UICellAccessory>,
    onAccessoryButtonTap: (() -> Unit)?,
    enabled: Boolean,
    isHighlighted: Boolean,
    isSelected: Boolean,
    leadingSwipeActions: UISwipeActionsConfiguration?,
    trailingSwipeActions: UISwipeActionsConfiguration?,
    onSelect: (() -> Unit)?,
    context: UITableViewRowContext,
) {
    val leadingAccessories = accessories.filter { it.isLeading() }
    val trailingAccessories = accessories.filterNot { it.isLeading() }
    val sidebar = context.tableStyle == UITableViewStyle.Sidebar || context.tableStyle == UITableViewStyle.SidebarPlain
    val resolvedSelectionBackgroundColor = LocalUITableViewSelectionBackgroundColor.current
        ?: if (sidebar) UIColor.tertiarySystemFill else UIColor.systemFill
    val rowKey = context.sectionIndex to context.rowIndex
    val selectedInEditMode = rowKey in context.selectedRows
    val rowSelected = isSelected || selectedInEditMode
    var deleteConfirmationVisible by remember(rowKey) { mutableStateOf(false) }
    var fullSwipeCollapsed by remember(rowKey) { mutableStateOf(false) }
    var reorderLifted by remember(rowKey) { mutableStateOf(false) }
    LaunchedEffect(context.isEditing) {
        if (!context.isEditing) deleteConfirmationVisible = false
    }
    val deleteMinusRotation by animateFloatAsState(
        targetValue = if (deleteConfirmationVisible) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
    )
    val onRowTap: () -> Unit = {
        context.onSwipeRowChange(null)
        if (context.isEditing && context.allowsMultipleSelectionDuringEditing) {
            val selection = context.selectedRows.toMutableSet()
            if (selectedInEditMode) selection.remove(rowKey) else selection.add(rowKey)
            context.onSelectionChange?.invoke(selection)
        } else if (enabled) {
            onSelect?.invoke()
        }
    }

    AnimatedVisibility(
        visible = !fullSwipeCollapsed,
        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            if (context.showSeparator) {
                Box(
                    Modifier
                        .padding(start = if (context.isEditing || image != null || leadingAccessories.isNotEmpty()) 54.dp else 16.dp)
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(tableSeparatorColor()),
                )
            }
            UITableViewSwipeActions(
                context = context,
                leadingActions = if (context.isEditing) null else leadingSwipeActions,
                trailingActions = if (context.isEditing) null else trailingSwipeActions,
                onAction = { action, fullSwipe ->
                    context.onSwipeRowChange(null)
                    action.handler { completed ->
                        if (fullSwipe && completed && action.style == UIContextualAction.Style.Destructive) {
                            fullSwipeCollapsed = true
                        }
                    }
                },
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (style == UITableViewCellStyle.Subtitle) 64.dp else if (sidebar) 44.dp else 50.dp)
                        .then(
                            when {
                                context.isEditing && selectedInEditMode -> Modifier.background(resolvedSelectionBackgroundColor)
                                isHighlighted || isSelected -> Modifier.background(resolvedSelectionBackgroundColor)
                                else -> Modifier
                            },
                        )
                        .then(
                            if ((onSelect != null && enabled) || (context.isEditing && context.allowsMultipleSelectionDuringEditing)) {
                                Modifier.clickable(role = Role.Button, onClick = onRowTap)
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 16.dp)
                        .animateContentSize()
                        .graphicsLayer {
                            scaleX = if (reorderLifted) 1.02f else 1f
                            scaleY = if (reorderLifted) 1.02f else 1f
                            shadowElevation = if (reorderLifted) 12.dp.toPx() else 0f
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(
                        visible = context.isEditing,
                        enter = slideInHorizontally(
                            initialOffsetX = { -it / 2 },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) + fadeIn(),
                        exit = slideOutHorizontally(
                            targetOffsetX = { -it / 2 },
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) + fadeOut(),
                    ) {
                        if (context.allowsMultipleSelectionDuringEditing) {
                            Box(
                                Modifier.size(32.dp).clickable {
                                    val selection = context.selectedRows.toMutableSet()
                                    if (selectedInEditMode) selection.remove(rowKey) else selection.add(rowKey)
                                    context.onSelectionChange?.invoke(selection)
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                UICellAccessoryView(UICellAccessory.Multiselect(selectedInEditMode))
                            }
                        } else {
                            Box(
                                Modifier.size(32.dp).clickable { deleteConfirmationVisible = !deleteConfirmationVisible },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape).background(GlassColors.red()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    GlassIcon(
                                        GlassIcons.Minus,
                                        Color.White,
                                        Modifier.size(15.dp).graphicsLayer { rotationZ = deleteMinusRotation },
                                    )
                                }
                            }
                        }
                    }
                    if (context.isEditing) {
                        Spacer(Modifier.width(12.dp))
                    } else {
                        leadingAccessories.forEach {
                            UICellAccessoryView(it)
                            Spacer(Modifier.width(10.dp))
                        }
                    }
                    image?.let {
                        GlassIcon(
                            it,
                            if (context.tableStyle == UITableViewStyle.Sidebar) GlassColors.label() else GlassColors.accent(),
                            Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                    }
                    val labelColor = when {
                        !enabled -> GlassColors.secondaryLabel()
                        textColor.isSpecified -> textColor
                        else -> GlassColors.label()
                    }
                    when (style) {
                        UITableViewCellStyle.Default -> BasicText(
                            text,
                            Modifier.weight(1f),
                            style = TextStyle(labelColor, if (sidebar) 15.sp else 17.sp),
                            maxLines = if (accessoryView != null) 2 else 1,
                        )
                        UITableViewCellStyle.Subtitle -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            BasicText(text, style = TextStyle(labelColor, 17.sp), maxLines = 1)
                            secondaryText?.let {
                                BasicText(it, style = TextStyle(GlassColors.secondaryLabel(), 15.sp), maxLines = 1)
                            }
                        }
                        UITableViewCellStyle.Value1 -> {
                            BasicText(
                                text,
                                Modifier.weight(0.75f),
                                style = TextStyle(labelColor, 17.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            secondaryText?.let {
                                Spacer(Modifier.width(8.dp))
                                BasicText(
                                    it,
                                    Modifier.weight(0.25f),
                                    style = TextStyle(
                                        GlassColors.secondaryLabel(),
                                        17.sp,
                                        textAlign = TextAlign.End,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        UITableViewCellStyle.Value2 -> {
                            BasicText(
                                text,
                                Modifier.weight(1f),
                                style = TextStyle(
                                    if (textColor.isSpecified) textColor else GlassColors.accent(),
                                    17.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            secondaryText?.let {
                                Spacer(Modifier.width(8.dp))
                                BasicText(
                                    it,
                                    Modifier.widthIn(max = 88.dp),
                                    style = TextStyle(GlassColors.label(), 15.sp, textAlign = TextAlign.End),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    when {
                        accessoryView != null -> {
                            Spacer(Modifier.width(8.dp))
                            accessoryView()
                        }
                        accessoryType == UITableViewCellAccessoryType.DisclosureIndicator -> {
                            Spacer(Modifier.width(8.dp))
                            GlassIcon(GlassIcons.ChevronRight, GlassColors.secondaryLabel().copy(alpha = 0.6f), Modifier.size(14.dp))
                        }
                        accessoryType == UITableViewCellAccessoryType.Checkmark -> {
                            Spacer(Modifier.width(8.dp))
                            GlassIcon(GlassIcons.Check, GlassColors.accent(), Modifier.size(18.dp))
                        }
                        accessoryType == UITableViewCellAccessoryType.DetailDisclosureButton -> {
                            Spacer(Modifier.width(8.dp))
                            BasicText(
                                "ⓘ",
                                Modifier.then(if (onAccessoryButtonTap != null) Modifier.clickable(onClick = onAccessoryButtonTap) else Modifier),
                                style = TextStyle(GlassColors.accent(), 21.sp),
                            )
                            Spacer(Modifier.width(8.dp))
                            GlassIcon(GlassIcons.ChevronRight, GlassColors.secondaryLabel().copy(alpha = 0.6f), Modifier.size(14.dp))
                        }
                        accessoryType == UITableViewCellAccessoryType.DetailButton -> {
                            Spacer(Modifier.width(8.dp))
                            BasicText(
                                "ⓘ",
                                Modifier.then(if (onAccessoryButtonTap != null) Modifier.clickable(onClick = onAccessoryButtonTap) else Modifier),
                                style = TextStyle(GlassColors.accent(), 21.sp),
                            )
                        }
                        else -> Unit
                    }
                    if (deleteConfirmationVisible) {
                        Spacer(Modifier.width(8.dp))
                        BasicText(
                            "Delete",
                            Modifier
                                .clip(Capsule())
                                .background(GlassColors.red())
                                .clickable {
                                    context.onDelete?.invoke(context.sectionIndex, context.rowIndex)
                                    deleteConfirmationVisible = false
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            style = TextStyle(Color.White, 14.sp),
                        )
                    }
                    if (context.isEditing && context.onMove != null) {
                        Spacer(Modifier.width(8.dp))
                        UITableViewReorderHandle(context, onDragStateChange = { reorderLifted = it })
                    } else {
                        trailingAccessories.forEach {
                            Spacer(Modifier.width(8.dp))
                            UICellAccessoryView(it)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UITableViewSwipeActions(
    context: UITableViewRowContext,
    leadingActions: UISwipeActionsConfiguration?,
    trailingActions: UISwipeActionsConfiguration?,
    onAction: (UIContextualAction, fullSwipe: Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    if (leadingActions?.actions.isNullOrEmpty() && trailingActions?.actions.isNullOrEmpty()) {
        content()
        return
    }
    val rowKey = context.sectionIndex to context.rowIndex
    val density = LocalDensity.current
    var dragOffset by remember(rowKey) { mutableStateOf(0f) }
    var rawDragOffset by remember(rowKey) { mutableStateOf(0f) }
    var isDragging by remember(rowKey) { mutableStateOf(false) }
    var settledDirection by remember(rowKey) { mutableStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rowWidthPx = constraints.maxWidth.toFloat()
        val leadingRevealPx = with(density) { swipeActionRevealWidth(leadingActions?.actions?.size ?: 0).toPx() }
        val trailingRevealPx = with(density) { swipeActionRevealWidth(trailingActions?.actions?.size ?: 0).toPx() }
        val openTarget = when {
            context.openSwipeRow != rowKey -> 0f
            settledDirection > 0 -> leadingRevealPx
            else -> -trailingRevealPx
        }
        val animatedOffset by animateFloatAsState(
            targetValue = openTarget,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        )
        val offset = if (isDragging) dragOffset else animatedOffset
        val thresholdOffset = if (isDragging) rawDragOffset else offset
        val fullSwipeDirection = when {
            thresholdOffset > fullSwipeThreshold(rowWidthPx) && leadingActions?.performsFirstActionWithFullSwipe == true -> 1
            thresholdOffset < -fullSwipeThreshold(rowWidthPx) && trailingActions?.performsFirstActionWithFullSwipe == true -> -1
            else -> 0
        }
        val renderedOffset = if (isDragging && fullSwipeDirection != 0) {
            rowWidthPx * fullSwipeDirection
        } else {
            offset
        }
        val onActionTap: (UIContextualAction) -> Unit = { action -> onAction(action, false) }

        Box(Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
            leadingActions?.takeIf { it.actions.isNotEmpty() }?.let { actions ->
                if (fullSwipeDirection > 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        UITableViewSwipeActionPill(actions.actions.first(), Modifier.fillMaxWidth(), true) {
                            onActionTap(actions.actions.first())
                        }
                    }
                } else {
                    Row(
                        Modifier.align(Alignment.CenterStart).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        actions.actions.forEach { action ->
                            UITableViewSwipeActionPill(action, Modifier.widthIn(min = 88.dp), false) { onActionTap(action) }
                        }
                    }
                }
            }
            trailingActions?.takeIf { it.actions.isNotEmpty() }?.let { actions ->
                if (fullSwipeDirection < 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        UITableViewSwipeActionPill(actions.actions.first(), Modifier.fillMaxWidth(), true) {
                            onActionTap(actions.actions.first())
                        }
                    }
                } else {
                    Row(
                        Modifier.align(Alignment.CenterEnd).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        actions.actions.forEach { action ->
                            UITableViewSwipeActionPill(action, Modifier.widthIn(min = 88.dp), false) { onActionTap(action) }
                        }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = renderedOffset
                        if (renderedOffset != 0f) {
                            shape = Capsule()
                            clip = true
                        }
                    }
                    .background(
                        if (renderedOffset != 0f) GlassColors.tertiaryFill() else context.rowBackgroundColor,
                    )
                    .pointerInput(leadingActions, trailingActions, rowKey, context.isEditing) {
                        if (context.isEditing) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragOffset = animatedOffset
                                rawDragOffset = animatedOffset
                                context.onSwipeRowChange(null)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val nextOffset = rawDragOffset + dragAmount
                                rawDragOffset = nextOffset
                                val revealLimit = if (nextOffset >= 0f) leadingRevealPx else trailingRevealPx
                                dragOffset = if (kotlin.math.abs(nextOffset) > fullSwipeThreshold(rowWidthPx)) {
                                    nextOffset.coerceIn(-rowWidthPx, rowWidthPx)
                                } else {
                                    rubberBandSwipeOffset(
                                        nextOffset,
                                        revealLimit,
                                        rowWidthPx,
                                    ).coerceIn(-rowWidthPx, rowWidthPx)
                                }
                            },
                            onDragEnd = {
                                val direction = if (dragOffset >= 0f) 1 else -1
                                val actions = if (direction > 0) leadingActions else trailingActions
                                if (
                                    actions?.performsFirstActionWithFullSwipe == true &&
                                    kotlin.math.abs(rawDragOffset) > fullSwipeThreshold(rowWidthPx)
                                ) {
                                    actions.actions.firstOrNull()?.let { onAction(it, true) }
                                    context.onSwipeRowChange(null)
                                } else if (
                                    actions?.actions?.isNotEmpty() == true &&
                                    kotlin.math.abs(dragOffset) > (if (direction > 0) leadingRevealPx else trailingRevealPx) * 0.45f
                                ) {
                                    settledDirection = direction
                                    context.onSwipeRowChange(rowKey)
                                } else {
                                    context.onSwipeRowChange(null)
                                }
                                isDragging = false
                            },
                            onDragCancel = {
                                isDragging = false
                                context.onSwipeRowChange(null)
                            },
                        )
                    },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun UITableViewSwipeActionPill(
    action: UIContextualAction,
    modifier: Modifier = Modifier,
    emphasized: Boolean,
    onClick: () -> Unit,
) {
    val background = if (action.backgroundColor.isSpecified) {
        action.backgroundColor
    } else if (action.style == UIContextualAction.Style.Destructive) {
        GlassColors.red()
    } else {
        Color(0xFF8E8E93)
    }
    val scale by animateFloatAsState(
        targetValue = if (emphasized) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
    )
    Row(
        modifier
            .height(44.dp)
            .clip(Capsule())
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        action.image?.let {
            GlassIcon(it, Color.White, Modifier.size(17.dp))
            if (action.title != null) Spacer(Modifier.width(6.dp))
        }
        action.title?.let { BasicText(it, style = TextStyle(Color.White, 15.sp), maxLines = 1) }
    }
}

private fun swipeActionRevealWidth(actionCount: Int) =
    (88.dp * actionCount.coerceAtLeast(0) + 8.dp * (actionCount - 1).coerceAtLeast(0) + 16.dp)

@Composable
private fun UITableViewReorderHandle(
    context: UITableViewRowContext,
    onDragStateChange: (Boolean) -> Unit,
) {
    var isDragging by remember(context.sectionIndex, context.rowIndex) { mutableStateOf(false) }
    val density = LocalDensity.current
    BasicText(
        "≡",
        Modifier
            .size(width = 28.dp, height = 36.dp)
            .graphicsLayer {
                scaleX = if (isDragging) 1.06f else 1f
                scaleY = if (isDragging) 1.06f else 1f
                shadowElevation = if (isDragging) 12.dp.toPx() else 0f
            }
            .pointerInput(context.sectionIndex, context.rowCount, context.onMove) {
                if (context.onMove == null) return@pointerInput
                var accumulated = 0f
                var currentIndex = context.rowIndex
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        currentIndex = context.rowIndex
                        isDragging = true
                        onDragStateChange(true)
                    },
                    onDragEnd = {
                        isDragging = false
                        onDragStateChange(false)
                    },
                    onDragCancel = {
                        isDragging = false
                        onDragStateChange(false)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        accumulated += amount.y
                        val rowHeight = with(density) { 50.dp.toPx() }
                        val rowDelta = (accumulated / rowHeight).toInt()
                        if (rowDelta != 0) {
                            val target = reorderIndexTarget(currentIndex, currentIndex + rowDelta, context.rowCount)
                            if (target != null && target != currentIndex) {
                                context.onMove.invoke(
                                    context.sectionIndex to currentIndex,
                                    context.sectionIndex to target,
                                )
                                currentIndex = target
                                accumulated -= rowDelta * rowHeight
                            }
                        }
                    },
                )
            },
        style = TextStyle(GlassColors.secondaryLabel(), 23.sp),
        maxLines = 1,
    )
}

@Composable
private fun UICellAccessoryView(accessory: UICellAccessory) {
    when (accessory) {
        UICellAccessory.DisclosureIndicator ->
            GlassIcon(GlassIcons.ChevronRight, GlassColors.secondaryLabel().copy(alpha = 0.6f), Modifier.size(14.dp))
        is UICellAccessory.OutlineDisclosure -> {
            val rotation by animateFloatAsState(
                targetValue = if (accessory.expanded) 90f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
            GlassIcon(
                GlassIcons.ChevronRight,
                GlassColors.secondaryLabel(),
                Modifier.size(16.dp).graphicsLayer { rotationZ = rotation }.clickable(onClick = accessory.onToggle),
            )
        }
        UICellAccessory.Checkmark ->
            GlassIcon(GlassIcons.Check, GlassColors.accent(), Modifier.size(18.dp))
        is UICellAccessory.Delete ->
            Box(Modifier.size(22.dp).clip(CircleShape).background(GlassColors.red()).clickable(onClick = accessory.onTap), contentAlignment = Alignment.Center) {
                GlassIcon(GlassIcons.Minus, Color.White, Modifier.size(15.dp))
            }
        is UICellAccessory.Insert ->
            Box(Modifier.size(22.dp).clip(CircleShape).background(GlassColors.Green).clickable(onClick = accessory.onTap), contentAlignment = Alignment.Center) {
                GlassIcon(GlassIcons.Plus, Color.White, Modifier.size(15.dp))
            }
        UICellAccessory.Reorder ->
            BasicText("≡", style = TextStyle(GlassColors.secondaryLabel(), 23.sp))
        is UICellAccessory.Multiselect ->
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .then(if (accessory.selected) Modifier.background(GlassColors.accent()) else Modifier.border(1.5.dp, GlassColors.secondaryLabel(), CircleShape)),
                contentAlignment = Alignment.Center,
            ) {
                if (accessory.selected) GlassIcon(GlassIcons.Check, Color.White, Modifier.size(14.dp))
            }
        is UICellAccessory.Label ->
            BasicText(accessory.text, style = TextStyle(GlassColors.secondaryLabel(), 17.sp), maxLines = 1)
        is UICellAccessory.Detail ->
            BasicText(
                "ⓘ",
                Modifier.clickable(onClick = accessory.onTap),
                style = TextStyle(GlassColors.accent(), 21.sp),
            )
        is UICellAccessory.CustomView -> accessory.content()
    }
}

/** A standalone `UITextField`. Inside a [UITableView], use its `textField` row instead. */
@Composable
fun UITextField(
    text: String,
    onTextChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isSecureTextEntry: Boolean = false,
    keyboardType: KeyboardType = if (isSecureTextEntry) KeyboardType.Password else KeyboardType.Text,
    returnKeyType: UIReturnKeyType = UIReturnKeyType.Done,
    borderStyle: UITextFieldBorderStyle = UITextFieldBorderStyle.RoundedRect,
    clearButtonMode: UITextFieldViewMode = UITextFieldViewMode.Never,
    leftView: ImageVector? = null,
    enabled: Boolean = true,
    rightView: ImageVector? = null,
    textColor: Color = Color.Unspecified,
    placeholderTextColor: Color = Color.Unspecified,
    tintColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val darkAppearance = isGlassDark()
    val shape = if (borderStyle == UITextFieldBorderStyle.RoundedRect) RoundedRectangle(6.dp) else RectangleShape
    val resolvedTintColor = tintColor.takeIf { it.isSpecified } ?: GlassColors.accent()
    val resolvedTextColor = textColor.takeIf { it.isSpecified } ?: GlassColors.label()
    val resolvedPlaceholderColor = placeholderTextColor.takeIf { it.isSpecified } ?: UIColor.placeholderText
    val fieldBackground = backgroundColor.takeIf { it.isSpecified } ?: when (borderStyle) {
        UITextFieldBorderStyle.None, UITextFieldBorderStyle.Line -> Color.Transparent
        UITextFieldBorderStyle.Bezel ->
            if (darkAppearance) UIColor.secondarySystemBackground else UIColor.systemBackground
        UITextFieldBorderStyle.RoundedRect ->
            if (darkAppearance) UIColor.tertiarySystemFill else UIColor.systemBackground
    }
    val bezelInsetEdge = borderColor.takeIf { it.isSpecified }
        ?: if (darkAppearance) Color(0xFF6E6E73) else Color(0xFF8E8E93)
    val bezelOuterEdge = if (darkAppearance) UIColor.opaqueSeparator else UIColor.systemGray5
    val border = when (borderStyle) {
        UITextFieldBorderStyle.None -> Modifier
        UITextFieldBorderStyle.Line -> Modifier.border(
            1.dp,
            borderColor.takeIf { it.isSpecified } ?: GlassColors.label(),
            shape,
        )
        UITextFieldBorderStyle.Bezel -> Modifier.drawWithContent {
            drawContent()
            drawLine(bezelInsetEdge, Offset(0f, 0f), Offset(size.width, 0f), 1.5.dp.toPx())
            drawLine(bezelInsetEdge, Offset(0f, 0f), Offset(0f, size.height), 1.5.dp.toPx())
            drawLine(bezelOuterEdge, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            drawLine(bezelOuterEdge, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx())
        }
        UITextFieldBorderStyle.RoundedRect ->
            Modifier.border(
                0.5.dp,
                borderColor.takeIf { it.isSpecified }
                    ?: if (darkAppearance) UIColor.systemGray3 else UIColor.systemGray4,
                shape,
            )
    }
    val showsClearButton = enabled && text.isNotEmpty() && when (clearButtonMode) {
        UITextFieldViewMode.Never -> false
        UITextFieldViewMode.WhileEditing -> isFocused
        UITextFieldViewMode.UnlessEditing -> !isFocused
        UITextFieldViewMode.Always -> true
    }
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fieldBackground)
            .then(border)
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = resolvedTintColor,
                backgroundColor = resolvedTintColor.copy(alpha = 0.4f),
            ),
        ) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    if (enabled) resolvedTextColor else GlassColors.secondaryLabel(),
                    17.sp,
                ),
                cursorBrush = SolidColor(resolvedTintColor),
                visualTransformation = if (isSecureTextEntry) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = returnKeyType.imeAction),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    onDone = { focusManager.clearFocus() },
                ),
                decorationBox = { innerTextField ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = if (borderStyle == UITextFieldBorderStyle.RoundedRect) 16.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (leftView != null) {
                            GlassIcon(leftView, resolvedTintColor, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) {
                                BasicText(
                                    placeholder,
                                    style = TextStyle(resolvedPlaceholderColor, 17.sp),
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                        if (rightView != null) {
                            Spacer(Modifier.width(8.dp))
                            if (rightView == GlassIcons.XmarkCircleFill) {
                                UITextFieldXmarkCircle(resolvedTintColor)
                            } else {
                                GlassIcon(rightView, resolvedTintColor, Modifier.size(20.dp))
                            }
                        }
                        if (showsClearButton) {
                            Spacer(Modifier.width(8.dp))
                            UITextFieldXmarkCircle(
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.clickable { onTextChange("") },
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun UITextFieldXmarkCircle(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        GlassIcon(GlassIcons.Close, Color.White, Modifier.size(10.dp))
    }
}

/**
 * AVKit `AVPlayerViewController`: [content] is the video surface and [player] drives the iOS 26 Liquid Glass playback
 * controls drawn over it. [showsPlaybackControls] false leaves only the video; [allowsPictureInPicturePlayback] and
 * [showsFullscreenButton] false leave those buttons (and their accessibility nodes) out. [onDismiss] adds the close button.
 * [onRoutePicker] shows the AirPlay button (`AVRoutePickerView`) and is called when it is pressed; [isExternalPlaybackActive]
 * tints it with [routeActiveTintColor].
 */
@Composable
fun AVPlayerViewController(
    player: VideoPlayerState,
    modifier: Modifier = Modifier,
    showsPlaybackControls: Boolean = true,
    allowsPictureInPicturePlayback: Boolean = true,
    showsFullscreenButton: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    onControlsVisibleChange: (Boolean) -> Unit = {},
    onRoutePicker: (() -> Unit)? = null,
    isExternalPlaybackActive: Boolean = false,
    routeActiveTintColor: Color = GlassColors.accent(),
    content: @Composable BoxScope.() -> Unit,
) {
    if (showsPlaybackControls) {
        LiquidVideoPlayer(
            player,
            modifier,
            onClose = onDismiss,
            icons = LiquidVideoPlayerIcons(),
            onControlsVisibleChange = onControlsVisibleChange,
            showsPictureInPicture = allowsPictureInPicturePlayback,
            showFullscreenButton = showsFullscreenButton,
            onAirPlay = onRoutePicker,
            airPlayActive = isExternalPlaybackActive,
            airPlayActiveColor = routeActiveTintColor,
            frame = content,
        )
    } else {
        Box(modifier, content = content)
    }
}

/**
 * iPadOS 26 `UISplitViewController` (`.doubleColumn`) with a built-in [UIViewController] modal presentation host:
 * a floating glass sidebar of [sections] beside the secondary [content], docked on regular width and toggled on compact width.
 */
@Composable
fun UISplitViewController(
    sections: List<LiquidSidebarSection>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    tintColor: Color = GlassColors.accent(),
    viewController: UIViewController = rememberUIViewController(),
    content: @Composable (PaddingValues) -> Unit,
) {
    val modalBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalUIViewController provides viewController) {
        Box(modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().layerBackdrop(modalBackdrop)) {
                LiquidSplitView(
                    sections = sections,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    title = title,
                    selectedColor = tintColor,
                    content = content,
                )
            }
            UIModalHost(viewController = viewController, backdrop = modalBackdrop)
        }
    }
}
