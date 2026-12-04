package com.kyant.backdrop.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** `UITableViewCell.AccessoryType`. */
enum class UITableViewCellAccessoryType { None, DisclosureIndicator, Checkmark }

/** `UITextField.returnKeyType`: [Next] moves focus to the next field, [Done] dismisses the keyboard. */
enum class UIReturnKeyType(internal val imeAction: ImeAction) { Next(ImeAction.Next), Done(ImeAction.Done) }

/** Rows of a [UITableView] section, added in order like `UITableViewDataSource` cells. Separators go between rows automatically. */
class UITableViewSectionScope internal constructor() {
    internal val rows = mutableListOf<@Composable (showSeparator: Boolean) -> Unit>()

    /** A `UITableViewCell` (`.value1`): optional tinted [image], [text], optional trailing [secondaryText], then [accessoryView] or [accessoryType]. */
    fun cell(
        text: String,
        secondaryText: String? = null,
        image: ImageVector? = null,
        accessoryType: UITableViewCellAccessoryType = UITableViewCellAccessoryType.None,
        textColor: Color = Color.Unspecified,
        accessoryView: (@Composable () -> Unit)? = null,
        onSelect: (() -> Unit)? = null,
    ) {
        rows += { showSeparator ->
            UITableViewCellRow(text, secondaryText, image, accessoryType, textColor, accessoryView, onSelect, showSeparator)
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
        rows += { showSeparator ->
            GroupedTextField(
                text, onTextChange, placeholder,
                secure = isSecureTextEntry,
                keyboardType = keyboardType,
                imeAction = returnKeyType.imeAction,
                showSeparator = showSeparator,
            )
        }
    }

    /** A pop-up button row (`UIButton` with `showsMenuAsPrimaryAction` and `changesSelectionAsPrimaryAction`): [text], the current [selection], and [menu] opening from it. */
    fun menu(text: String, selection: String, menu: UIMenu) {
        rows += { showSeparator ->
            val controller = LocalUIViewController.current
            val anchor = rememberLiquidMenuAnchor()
            GroupedPickerCell(text, selection, anchor, onClick = { controller.presentMenu(anchor, menu) }, showSeparator = showSeparator)
        }
    }

    /** A multi-line explanatory row in secondary text. */
    fun note(text: String) {
        rows += { showSeparator -> GroupedNoteCell(text, showSeparator = showSeparator) }
    }

    /** Any other row content (`contentConfiguration` / a custom cell). */
    fun custom(content: @Composable () -> Unit) {
        rows += { showSeparator ->
            if (showSeparator) GroupedSeparator()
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

object UITableViewDefaults {
    /** `secondarySystemGroupedBackground`; inside a presented sheet, the translucent cell of the partial detent that turns opaque past halfway up. */
    @Composable
    fun cellBackgroundColor(): Color {
        val light = !isGlassDark()
        val sheet = LocalUISheetScope.current
        return when {
            sheet != null && light -> lerpPremultiplied(Color.Black.copy(alpha = 0.05f), Color.White, sheet.material)
            sheet != null -> Color(0xFF2C2C2E)
            light -> Color.White
            else -> Color(0xFF1C1C1E)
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
    cellBackgroundColor: Color = UITableViewDefaults.cellBackgroundColor(),
    content: UITableViewScope.() -> Unit,
) {
    val scope = UITableViewScope().apply(content)
    Column(modifier.fillMaxWidth()) {
        scope.sections.forEach { (header, footer, section) ->
            // Accessory glass (a UISwitch thumb) samples the cell background over the page, not the wallpaper behind the section.
            val cellBackdrop = rememberLayerBackdrop()
            val accessoryBackdrop = rememberCombinedBackdrop(LocalGlassBackdrop.current, cellBackdrop)
            GroupedSection(header, Color.Transparent) {
                Box(Modifier.fillMaxWidth()) {
                    Box(Modifier.matchParentSize().layerBackdrop(cellBackdrop).background(cellBackgroundColor))
                    Column(Modifier.fillMaxWidth()) {
                        CompositionLocalProvider(LocalGlassBackdrop provides accessoryBackdrop) {
                            section.rows.forEachIndexed { index, row -> row(index > 0) }
                        }
                    }
                }
            }
            if (footer != null) {
                BasicText(
                    footer,
                    Modifier.padding(start = 32.dp, end = 32.dp, top = 8.dp),
                    style = TextStyle(GlassColors.secondaryLabel(), 13.sp, lineHeight = 18.sp),
                )
            }
            Spacer(Modifier.height(if (footer != null) 16.dp else 8.dp))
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
    onSelect: (() -> Unit)?,
    showSeparator: Boolean,
) {
    if (showSeparator) {
        Box(Modifier.padding(start = if (image != null) 54.dp else 16.dp).fillMaxWidth().height(0.5.dp).background(GlassColors.separator()))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .then(if (onSelect != null) Modifier.clickable(role = Role.Button, onClick = onSelect) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        image?.let {
            GlassIcon(it, GlassColors.accent(), Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
        }
        BasicText(
            text,
            Modifier.weight(1f),
            style = TextStyle(if (textColor.isSpecified) textColor else GlassColors.label(), 17.sp),
            maxLines = 1,
        )
        secondaryText?.let { BasicText(it, style = TextStyle(GlassColors.secondaryLabel(), 17.sp), maxLines = 1) }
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
            else -> Unit
        }
    }
}

/** A standalone `UITextField` with the `.roundedRect` border style. Inside a [UITableView], use its `textField` row instead. */
@Composable
fun UITextField(
    text: String,
    onTextChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isSecureTextEntry: Boolean = false,
    keyboardType: KeyboardType = if (isSecureTextEntry) KeyboardType.Password else KeyboardType.Text,
    returnKeyType: UIReturnKeyType = UIReturnKeyType.Done,
) {
    val shape = RoundedRectangle(12.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(UITableViewDefaults.cellBackgroundColor())
            .border(0.5.dp, GlassColors.separator(), shape)
    ) {
        GroupedTextField(
            text, onTextChange, placeholder,
            secure = isSecureTextEntry,
            keyboardType = keyboardType,
            imeAction = returnKeyType.imeAction,
        )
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
