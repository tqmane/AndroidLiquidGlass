package com.kyant.backdrop.catalog.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.utils.BackHandler
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.roundToInt

enum class AlertActionStyle { Default, Cancel, Destructive, Preferred }

data class AlertAction(
    val title: String,
    val style: AlertActionStyle = AlertActionStyle.Default,
    val onClick: () -> Unit = {},
    /** Leading symbol drawn before the title, tinted like the title (`UIAlertAction` image). */
    val image: ImageVector? = null,
    /** Draws a leading checkmark tinted like the title for single- or multi-choice rows. */
    val checked: Boolean = false,
    val enabled: Boolean = true,
    /** When false, [onClick] runs without automatically calling `onDismissRequest`. */
    val dismissOnClick: Boolean = true,
)

/** A text field in a [LiquidAlert] (`UIAlertController.addTextField`). [secure] hides the input like a password field. */
data class AlertTextField(
    val value: String,
    val onValueChange: (String) -> Unit,
    val placeholder: String = "",
    val secure: Boolean = false,
    val keyboardType: KeyboardType = if (secure) KeyboardType.Password else KeyboardType.Text,
)

/**
 * Splits an action list into scrollable choice/item actions and pinned trailing decision buttons
 * (`Cancel` / `Preferred`) when a dialog has more than a handful of rows, so long lists scroll
 * cleanly without pushing the completion/cancel buttons off screen.
 */
internal fun splitScrollableAndFooterActions(actions: List<AlertAction>): Pair<List<AlertAction>, List<AlertAction>> {
    if (actions.size <= 4) return emptyList<AlertAction>() to actions
    var footerStart = actions.size
    while (
        footerStart > 1 &&
        actions.size - footerStart < 2 &&
        (actions[footerStart - 1].style == AlertActionStyle.Cancel ||
            actions[footerStart - 1].style == AlertActionStyle.Preferred)
    ) {
        footerStart--
    }
    return if (footerStart in 1 until actions.size) {
        actions.subList(0, footerStart) to actions.subList(footerStart, actions.size)
    } else {
        actions to emptyList()
    }
}

/**
 * iOS 26 `UIAlertController` (`.alert`): a Liquid Glass card with capsule action buttons;
 * two actions sit side by side, more stack vertically. [textFields] adds input fields under the message;
 * the first field takes focus when the alert appears.
 *
 * Place it last inside a full-size [BoxScope] that also contains the content [backdrop] records.
 */
@Composable
fun BoxScope.LiquidAlert(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    title: String,
    message: String?,
    actions: List<AlertAction>,
    modifier: Modifier = Modifier,
    textFields: List<AlertTextField> = emptyList(),
    cancelable: Boolean = true,
    dismissOnOutsideClick: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    BackHandler(visible) {
        if (cancelable) onDismissRequest()
    }
    Box(Modifier.matchParentSize().zIndex(1f)) {
        val progress = rememberPresentation(visible) ?: return
        val p = progress.value
        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.2f * p.coerceIn(0f, 1f)))
                .clickable(interactionSource = null, indication = null) {
                    if (cancelable && dismissOnOutsideClick) onDismissRequest()
                }
        )
        BoxWithConstraints(
            Modifier
                .matchParentSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(vertical = 12.dp)
        ) {
            val maxCardHeight = maxHeight.coerceAtLeast(160.dp)
            val (scrollableActions, footerActions) = remember(actions) {
                splitScrollableAndFooterActions(actions)
            }
            val onAction: (AlertAction) -> Unit = { action ->
                action.onClick()
                if (action.dismissOnClick) onDismissRequest()
            }
            val hasHeader = title.isNotEmpty() || !message.isNullOrEmpty()
            val hasBody = hasHeader || content != null || textFields.isNotEmpty() || scrollableActions.isNotEmpty()
            val panelBackdrop = rememberLayerBackdrop()

            Column(
                modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 36.dp)
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .semantics {
                        paneTitle = title.ifEmpty { "Alert" }
                        if (cancelable) {
                            dismiss { onDismissRequest(); true }
                        }
                    }
                    .liquidGlassPanel(
                        backdrop = backdrop,
                        shape = { RoundedRectangle(34.dp) },
                        exportedBackdrop = panelBackdrop,
                        layerBlock = {
                            // iOS 26: shrinks in from 1.08 while fading in, and shrinks slightly away while fading out.
                            val lp = progress.value
                            val s = if (visible) lerp(1.08f, 1f, lp) else lerp(0.94f, 1f, lp)
                            scaleX = s
                            scaleY = s
                            alpha = lp.coerceIn(0f, 1f)
                            // Per-draw alpha: an offscreen alpha layer drops the glass outline clip and flashes a rectangle.
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                        },
                    )
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides panelBackdrop) {
                if (hasBody) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (hasHeader) {
                            Column(
                                Modifier.padding(
                                    start = 8.dp,
                                    end = 8.dp,
                                    top = 6.dp,
                                    bottom = if (content != null || textFields.isNotEmpty() || scrollableActions.isNotEmpty() || footerActions.isNotEmpty()) 18.dp else 4.dp,
                                )
                            ) {
                                if (title.isNotEmpty()) {
                                    BasicText(
                                        title,
                                        Modifier.fillMaxWidth(),
                                        style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold, textAlign = TextAlign.Start)
                                    )
                                }
                                if (!message.isNullOrEmpty()) {
                                    if (title.isNotEmpty()) Spacer(Modifier.height(6.dp))
                                    BasicText(
                                        message,
                                        Modifier.fillMaxWidth(),
                                        style = TextStyle(GlassColors.label().copy(alpha = 0.8f), 15.sp, textAlign = TextAlign.Start)
                                    )
                                }
                            }
                        }
                        if (content != null) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (textFields.isNotEmpty() || scrollableActions.isNotEmpty() || footerActions.isNotEmpty()) 16.dp else 0.dp)
                            ) {
                                content()
                            }
                        }
                        if (textFields.isNotEmpty()) {
                            AlertTextFields(textFields, visible)
                            if (scrollableActions.isNotEmpty() || footerActions.isNotEmpty()) {
                                Spacer(Modifier.height(20.dp))
                            }
                        }
                        if (scrollableActions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                scrollableActions.forEach { AlertButton(it, Modifier.fillMaxWidth(), onAction) }
                            }
                        }
                    }
                }
                if (footerActions.isNotEmpty()) {
                    if (scrollableActions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                    }
                    if (footerActions.size == 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            footerActions.forEach { AlertButton(it, Modifier.weight(1f), onAction) }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            footerActions.forEach { AlertButton(it, Modifier.fillMaxWidth(), onAction) }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AlertTextFields(fields: List<AlertTextField>, visible: Boolean) {
    val first = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(visible) {
        if (visible) first.requestFocus() else focusManager.clearFocus()
    }
    val isLight = !isGlassDark()
    val fill = if (isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f)
    val style = TextStyle(GlassColors.label(), 16.sp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fields.forEachIndexed { i, field ->
            BasicTextField(
                value = field.value,
                onValueChange = field.onValueChange,
                modifier = (if (i == 0) Modifier.focusRequester(first) else Modifier)
                    .fillMaxWidth()
                    .clip(Capsule())
                    .background(fill)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(GlassColors.accent()),
                visualTransformation = if (field.secure) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = field.keyboardType,
                    imeAction = if (i < fields.lastIndex) ImeAction.Next else ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                decorationBox = { inner ->
                    Box {
                        if (field.value.isEmpty() && field.placeholder.isNotEmpty()) {
                            BasicText(field.placeholder, style = style.copy(color = GlassColors.secondaryLabel()))
                        }
                        inner()
                    }
                },
            )
        }
    }
}

/**
 * iOS 26 action sheet (`UIAlertController` `.actionSheet` / `confirmationDialog`): a glass panel
 * floating with a header, stacked actions and completion/cancel buttons.
 */
@Composable
fun BoxScope.LiquidActionSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    backdrop: Backdrop,
    title: String?,
    message: String?,
    actions: List<AlertAction>,
    modifier: Modifier = Modifier,
    anchorBounds: Rect? = null,
    cancelable: Boolean = true,
) {
    BackHandler(visible) {
        if (cancelable) onDismissRequest()
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    BoxWithConstraints(
        Modifier
            .matchParentSize()
            .zIndex(1f)
            .onGloballyPositioned { origin = it.positionInRoot() }
    ) {
        val regular = maxWidth >= 600.dp
        val progress = rememberPresentation(
            visible,
            // iOS 26 springs an action sheet in slightly faster than a centered alert and settles smoothly without a bounce.
            enter = if (regular) spring(0.8f, 380f) else spring(1f, 320f),
        ) ?: return@BoxWithConstraints
        val p = progress.value
        val density = LocalDensity.current
        val safeTopPx = WindowInsets.safeDrawing.getTop(density).toFloat()
        val safeBottomPx = maxOf(
            WindowInsets.safeDrawing.getBottom(density),
            WindowInsets.ime.getBottom(density),
        ).toFloat()
        val margin = with(density) { 16.dp.toPx() }
        val minTopPx = safeTopPx + margin
        val maxBottomPx = (constraints.maxHeight.toFloat() - safeBottomPx - margin).coerceAtLeast(minTopPx + 1f)
        val maxCardHeight = with(density) { (maxBottomPx - minTopPx).toDp().coerceAtLeast(160.dp) }

        // iPad: a popover above (or below) its source with an arrow pointing at it; centered when there is no source.
        val anchored = regular && anchorBounds != null && cardSize != IntSize.Zero
        val gap = with(density) { ActionSheetArrow.height.toPx() + 4.dp.toPx() }
        val anchor = anchorBounds?.translate(-origin.x, -origin.y)
        val spaceAbove = if (anchor == null) 0f else anchor.top - gap - minTopPx
        val spaceBelow = if (anchor == null) 0f else maxBottomPx - anchor.bottom - gap
        val above = anchor != null && (cardSize.height <= spaceAbove || (cardSize.height > spaceBelow && spaceAbove > spaceBelow))
        val cardX = if (anchor == null) 0f else
            (anchor.center.x - cardSize.width / 2f).coerceIn(margin, maxOf(margin, constraints.maxWidth - cardSize.width - margin))
        val idealY = if (anchor == null) 0f else if (above) anchor.top - gap - cardSize.height else anchor.bottom + gap
        // When neither side fits, keep every action inside safe screen bounds; the arrow is dropped if detached.
        val cardY = idealY.coerceIn(minTopPx, maxOf(minTopPx, maxBottomPx - cardSize.height))
        val arrowColor = if (isGlassDark()) Color(0xFF3A3A3C) else Color(0xFFF2F2F7)
        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = 0.2f * p.coerceIn(0f, 1f)))
                .clickable(interactionSource = null, indication = null) {
                    if (cancelable) onDismissRequest()
                }
        )
        if (anchored && anchor != null && cardY == idealY) {
            Box(
                Modifier
                    .offset {
                        val aw = ActionSheetArrow.width.roundToPx()
                        IntOffset(
                            (anchor.center.x.roundToInt() - aw / 2).coerceIn(cardX.roundToInt() + aw, cardX.roundToInt() + cardSize.width - aw * 2),
                            if (above) cardY.roundToInt() + cardSize.height else cardY.roundToInt() - ActionSheetArrow.height.roundToPx(),
                        )
                    }
                    .size(ActionSheetArrow)
                    .graphicsLayer {
                        alpha = p.coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        rotationZ = if (above) 0f else 180f
                    }
                    .background(arrowColor, ArrowShape)
            )
        }

        val visibleActions = remember(actions, regular, anchorBounds) {
            actions.filter { !(regular && anchorBounds != null && it.style == AlertActionStyle.Cancel) }
        }
        val (scrollableActions, footerActions) = remember(visibleActions) {
            splitScrollableAndFooterActions(visibleActions)
        }
        val onAction: (AlertAction) -> Unit = { action ->
            action.onClick()
            if (action.dismissOnClick) onDismissRequest()
        }
        val panelBackdrop = rememberLayerBackdrop()

        Column(
            modifier
                .then(
                    when {
                        anchored -> Modifier.align(Alignment.TopStart).offset { IntOffset(cardX.roundToInt(), cardY.roundToInt()) }
                        regular -> Modifier
                            .align(Alignment.Center)
                            .padding(
                                top = with(density) { minTopPx.toDp() },
                                bottom = with(density) { (safeBottomPx + margin).toDp() },
                            )
                        // iOS 26 iPhone: the action sheet is a centered card, not docked to the bottom edge.
                        else -> Modifier
                            .align(Alignment.Center)
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = with(density) { minTopPx.toDp() },
                                bottom = with(density) { (safeBottomPx + margin).toDp() },
                            )
                    }
                )
                .then(if (regular) Modifier.width(280.dp) else Modifier.fillMaxWidth())
                .heightIn(max = maxCardHeight)
                .onSizeChanged { cardSize = it }
                .semantics {
                    paneTitle = title ?: "Actions"
                    if (cancelable) {
                        dismiss { onDismissRequest(); true }
                    }
                }
                .liquidGlassPanel(
                    backdrop = backdrop,
                    shape = { RoundedRectangle(34.dp) },
                    exportedBackdrop = panelBackdrop,
                    layerBlock = {
                        // iOS 26: an anchored dialog grows out of its anchor (~0.45 -> 1); the others shrink in from
                        // slightly larger (1.1 on iPhone, 1.08 centered on iPad). All fade out at scale 0.94.
                        val lp = progress.value
                        val s = when {
                            !visible -> lerp(0.94f, 1f, lp)
                            anchored -> lerp(0.45f, 1f, lp)
                            regular -> lerp(1.08f, 1f, lp)
                            else -> lerp(1.1f, 1f, lp)
                        }
                        scaleX = s
                        scaleY = s
                        if (anchored) transformOrigin = TransformOrigin(0.5f, if (above) 1f else 0f)
                        alpha = lp.coerceIn(0f, 1f)
                        // Per-draw alpha: an offscreen alpha layer drops the glass outline clip and flashes a rectangle.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    },
                )
                .clickable(interactionSource = null, indication = null) {}
                .padding(16.dp)
        ) {
            CompositionLocalProvider(LocalGlassBackdrop provides panelBackdrop) {
            if (!title.isNullOrEmpty() || !message.isNullOrEmpty()) {
                Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 14.dp)) {
                    if (!title.isNullOrEmpty()) {
                        BasicText(
                            title,
                            Modifier.fillMaxWidth(),
                            style = TextStyle(GlassColors.label(), 15.sp, FontWeight.SemiBold, textAlign = TextAlign.Start),
                        )
                    }
                    if (!message.isNullOrEmpty()) {
                        if (!title.isNullOrEmpty()) Spacer(Modifier.height(2.dp))
                        BasicText(
                            message,
                            Modifier.fillMaxWidth(),
                            style = TextStyle(GlassColors.secondaryLabel(), 13.sp, textAlign = TextAlign.Start),
                        )
                    }
                }
            }
            if (scrollableActions.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    scrollableActions.forEach { AlertButton(it, Modifier.fillMaxWidth(), onAction) }
                }
            }
            if (footerActions.isNotEmpty()) {
                if (scrollableActions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    footerActions.forEach { AlertButton(it, Modifier.fillMaxWidth(), onAction) }
                }
            }
            }
        }
    }
}

private val ActionSheetArrow = DpSize(18.dp, 9.dp)

private val ArrowShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width / 2f, size.height)
    lineTo(size.width, 0f)
    close()
}

@Composable
private fun AlertButton(action: AlertAction, modifier: Modifier, onAction: (AlertAction) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val preferred = action.style == AlertActionStyle.Preferred
    val background = if (preferred) GlassColors.accent() else GlassColors.fill()
    val textColor = when (action.style) {
        AlertActionStyle.Preferred -> Color.White
        AlertActionStyle.Destructive -> GlassColors.destructive()
        else -> GlassColors.label()
    }
    val capsuleShape = remember { Capsule() }
    Box(
        modifier
            .height(48.dp)
            .graphicsLayer {
                val s = if (pressed && action.enabled) 1.04f else 1f
                scaleX = s
                scaleY = s
                alpha = if (action.enabled) 1f else 0.42f
            }
            .clip(capsuleShape)
            .background(background)
            .then(if (pressed && action.enabled) Modifier.background(Color.White.copy(alpha = 0.15f)) else Modifier)
            .semantics {
                if (action.checked) selected = true
                if (!action.enabled) disabled()
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = action.enabled,
                role = Role.Button,
            ) { onAction(action) },
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (action.checked) {
                GlassIcon(GlassIcons.Check, textColor, Modifier.size(18.dp))
            }
            action.image?.let {
                Image(it, null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(textColor))
            }
            BasicText(
                action.title,
                style = TextStyle(
                    textColor,
                    17.sp,
                    if (action.style == AlertActionStyle.Cancel || preferred || action.checked) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Drives [0, 1] presentation progress and keeps the overlay composed until the exit animation settles. */
@Composable
internal fun rememberPresentation(
    visible: Boolean,
    enter: AnimationSpec<Float> = spring(1f, 380f),
    exit: AnimationSpec<Float> = spring(1f, 500f),
): Animatable<Float, *>? {
    val progress = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            shown = true
            progress.animateTo(1f, enter)
        } else {
            progress.animateTo(0f, exit)
            shown = false
        }
    }
    return if (shown || visible) progress else null
}
