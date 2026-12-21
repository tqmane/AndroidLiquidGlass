package com.kyant.backdrop.uikit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import com.kyant.backdrop.catalog.components.AlertAction
import com.kyant.backdrop.catalog.components.AlertActionStyle
import com.kyant.backdrop.catalog.components.AlertTextField
import com.kyant.backdrop.catalog.components.CheckmarkPlacement
import com.kyant.backdrop.catalog.components.MenuEntry

/**
 * Base element of a UIKit [UIMenu], implemented by [UIAction] and [UIMenu] (for submenus or inline sections).
 */
sealed interface UIMenuElement

/**
 * UIKit `UIAction`: an executable item inside a [UIMenu].
 */
@Immutable
data class UIAction(
    val title: String,
    val image: ImageVector? = null,
    val subtitle: String? = null,
    val attributes: Set<Attribute> = emptySet(),
    val state: State = State.Off,
    val iconTint: Color? = null,
    val handler: () -> Unit = {},
) : UIMenuElement {

    enum class Attribute {
        Destructive,
        Disabled,
    }

    enum class State {
        Off,
        On,
    }
}

/**
 * UIKit `UIMenu`: a tree of [UIAction]s and nested [UIMenu]s.
 *
 * - Pass [Option.DisplayInline] on a child [UIMenu] to inline its items as a titled or divider-separated section
 *   (just like `UIMenu(options: .displayInline)` on iOS).
 * - Omit [Option.DisplayInline] on a child [UIMenu] to present it as an interactive Liquid Glass submenu.
 */
@Immutable
data class UIMenu(
    val title: String = "",
    val subtitle: String? = null,
    val image: ImageVector? = null,
    val options: Set<Option> = emptySet(),
    val children: List<UIMenuElement> = emptyList(),
) : UIMenuElement {

    enum class Option {
        DisplayInline,
        Destructive,
        SingleSelection,
    }

    fun toMenuEntries(): List<MenuEntry> {
        val result = mutableListOf<MenuEntry>()
        children.forEachIndexed { index, child ->
            when (child) {
                is UIAction -> {
                    result += MenuEntry.Action(
                        title = child.title,
                        icon = child.image,
                        destructive = UIAction.Attribute.Destructive in child.attributes,
                        checked = child.state == UIAction.State.On,
                        enabled = UIAction.Attribute.Disabled !in child.attributes,
                        subtitle = child.subtitle,
                        iconTint = child.iconTint,
                        onClick = child.handler,
                    )
                }
                is UIMenu -> {
                    if (Option.DisplayInline in child.options) {
                        if (child.title.isNotEmpty()) {
                            result += MenuEntry.Section(child.title)
                        } else if (index > 0 && result.lastOrNull() != MenuEntry.Divider) {
                            result += MenuEntry.Divider
                        }
                        result += child.toMenuEntries()
                        if (index < children.lastIndex) {
                            result += MenuEntry.Divider
                        }
                    } else {
                        result += MenuEntry.Submenu(
                            title = child.title,
                            icon = child.image,
                            entries = child.toMenuEntries(),
                            subtitle = child.subtitle,
                        )
                    }
                }
            }
        }
        while (result.lastOrNull() == MenuEntry.Divider) {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    internal fun resolvedCheckmarkPlacement(): CheckmarkPlacement {
        val hasCheckedWithIcon = hasCheckedActionWithIcon(this)
        return if (hasCheckedWithIcon || Option.SingleSelection in options) {
            CheckmarkPlacement.Gutter
        } else {
            CheckmarkPlacement.Icon
        }
    }

    private fun hasCheckedActionWithIcon(menu: UIMenu): Boolean =
        menu.children.any { element ->
            when (element) {
                is UIAction -> element.state == UIAction.State.On && element.image != null
                is UIMenu -> hasCheckedActionWithIcon(element)
            }
        }

    companion object {
        /** DSL builder for constructing a [UIMenu] concisely in Kotlin. */
        fun build(
            title: String = "",
            subtitle: String? = null,
            image: ImageVector? = null,
            options: Set<Option> = emptySet(),
            block: UIMenuBuilder.() -> Unit,
        ): UIMenu = UIMenuBuilder(title, subtitle, image, options).apply(block).build()
    }
}

class UIMenuBuilder internal constructor(
    private val title: String,
    private val subtitle: String?,
    private val image: ImageVector?,
    private val options: Set<UIMenu.Option>,
) {
    private val children = mutableListOf<UIMenuElement>()

    fun action(
        title: String,
        image: ImageVector? = null,
        subtitle: String? = null,
        destructive: Boolean = false,
        disabled: Boolean = false,
        checked: Boolean = false,
        iconTint: Color? = null,
        handler: () -> Unit = {},
    ) {
        val attrs = buildSet {
            if (destructive) add(UIAction.Attribute.Destructive)
            if (disabled) add(UIAction.Attribute.Disabled)
        }
        children += UIAction(
            title = title,
            image = image,
            subtitle = subtitle,
            attributes = attrs,
            state = if (checked) UIAction.State.On else UIAction.State.Off,
            iconTint = iconTint,
            handler = handler,
        )
    }

    fun section(
        title: String = "",
        block: UIMenuBuilder.() -> Unit,
    ) {
        children += UIMenuBuilder(
            title = title,
            subtitle = null,
            image = null,
            options = setOf(UIMenu.Option.DisplayInline),
        ).apply(block).build()
    }

    fun submenu(
        title: String,
        image: ImageVector? = null,
        subtitle: String? = null,
        block: UIMenuBuilder.() -> Unit,
    ) {
        children += UIMenuBuilder(
            title = title,
            subtitle = subtitle,
            image = image,
            options = emptySet(),
        ).apply(block).build()
    }

    internal fun build(): UIMenu = UIMenu(title, subtitle, image, options, children.toList())
}

/**
 * UIKit `UIAlertAction`: a button added to a [UIAlertController].
 */
@Immutable
data class UIAlertAction(
    val title: String,
    val style: Style = Style.Default,
    val handler: () -> Unit = {},
    /** Leading symbol drawn before the title, tinted like the title. */
    val image: ImageVector? = null,
    val checked: Boolean = false,
    val enabled: Boolean = true,
    val dismissOnClick: Boolean = true,
) {
    enum class Style {
        Default,
        Cancel,
        Destructive,
        Preferred,
    }

    internal fun toAlertAction(): AlertAction = AlertAction(
        title = title,
        style = when (style) {
            Style.Default -> AlertActionStyle.Default
            Style.Cancel -> AlertActionStyle.Cancel
            Style.Destructive -> AlertActionStyle.Destructive
            Style.Preferred -> AlertActionStyle.Preferred
        },
        onClick = handler,
        image = image,
        checked = checked,
        enabled = enabled,
        dismissOnClick = dismissOnClick,
    )
}

/**
 * Mutable text field state owned by a [UIAlertController] (`alertController.addTextField { ... }`).
 */
@Stable
class UITextFieldConfiguration(
    initialText: String = "",
    var placeholder: String = "",
    var isSecureTextEntry: Boolean = false,
    var keyboardType: KeyboardType? = null,
    internal val onTextChanged: (String) -> Unit = {},
) {
    var text by mutableStateOf(initialText)
        internal set

    internal fun updateText(next: String) {
        text = next
        onTextChanged(next)
    }

    internal fun toAlertTextField(): AlertTextField = AlertTextField(
        value = text,
        onValueChange = ::updateText,
        placeholder = placeholder,
        secure = isSecureTextEntry,
        keyboardType = keyboardType ?: if (isSecureTextEntry) KeyboardType.Password else KeyboardType.Text,
    )
}

/**
 * UIKit `UIAlertController`: configure an `.Alert` or `.ActionSheet` with `addAction` and `addTextField`,
 * then present it imperatively via `viewController.present(alert)`.
 */
@Stable
class UIAlertController(
    title: String? = null,
    message: String? = null,
    val preferredStyle: Style = Style.Alert,
) {
    enum class Style {
        Alert,
        ActionSheet,
    }

    var title: String? by mutableStateOf(title)
    var message: String? by mutableStateOf(message)
    var tintColor: Color by mutableStateOf(Color.Unspecified)
    var isCancelable: Boolean by mutableStateOf(true)
    var customContent: (@Composable () -> Unit)? by mutableStateOf(null)

    private val _actions = mutableStateListOf<UIAlertAction>()
    val actions: List<UIAlertAction> get() = _actions

    private val _textFields = mutableStateListOf<UITextFieldConfiguration>()
    val textFields: List<UITextFieldConfiguration> get() = _textFields

    var preferredAction: UIAlertAction? by mutableStateOf(null)

    fun addAction(action: UIAlertAction) {
        _actions += action
    }

    fun addAction(
        title: String,
        style: UIAlertAction.Style = UIAlertAction.Style.Default,
        handler: () -> Unit = {},
    ): UIAlertAction = UIAlertAction(title, style, handler).also { _actions += it }

    fun addAction(
        title: String,
        image: ImageVector?,
        style: UIAlertAction.Style = UIAlertAction.Style.Default,
        handler: () -> Unit = {},
    ): UIAlertAction = UIAlertAction(title, style, handler, image).also { _actions += it }

    fun setActions(actions: List<UIAlertAction>) {
        _actions.clear()
        _actions.addAll(actions)
    }

    fun addTextField(
        configure: (UITextFieldConfiguration.() -> Unit)? = null,
    ): UITextFieldConfiguration {
        check(preferredStyle == Style.Alert) {
            "Text fields can only be added to UIAlertController of style Alert"
        }
        val tf = UITextFieldConfiguration()
        configure?.invoke(tf)
        _textFields += tf
        return tf
    }

    internal fun resolvedActions(): List<AlertAction> = _actions.map { action ->
        if (preferredAction === action && action.style == UIAlertAction.Style.Default) {
            action.copy(style = UIAlertAction.Style.Preferred).toAlertAction()
        } else {
            action.toAlertAction()
        }
    }

    internal fun resolvedTextFields(): List<AlertTextField> =
        _textFields.map { it.toAlertTextField() }
}

/** Kotlin DSL helper for creating a [UIAlertController] in one expression. */
fun uiAlertController(
    title: String? = null,
    message: String? = null,
    preferredStyle: UIAlertController.Style = UIAlertController.Style.Alert,
    configure: UIAlertController.() -> Unit,
): UIAlertController = UIAlertController(title, message, preferredStyle).apply(configure)
