package com.kyant.backdrop.uikit

import android.content.Context
import android.util.AttributeSet
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AbstractComposeView
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.catalog.components.LiquidGlassStyle

/**
 * Android `View` (`AbstractComposeView`) equivalent of UIKit's `UIVisualEffectView`, usable directly
 * in imperative `Activity` / `Fragment` / XML `ViewGroup` hierarchies (`parent.addView(effectView)`).
 */
class UIVisualEffectAndroidView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AbstractComposeView(context, attrs, defStyleAttr) {

    var effect: UIVisualEffect? by mutableStateOf(UIGlassEffect.regular())
    var cornerConfiguration: UICornerConfiguration by mutableStateOf(UICornerConfiguration.capsule())
    var backdrop: Backdrop by mutableStateOf(emptyBackdrop())
    var onTap: (() -> Unit)? by mutableStateOf(null)
    private var contentComposable: (@Composable BoxScope.() -> Unit) by mutableStateOf({})

    fun setContentView(content: @Composable BoxScope.() -> Unit) {
        contentComposable = content
    }

    @Composable
    override fun Content() {
        UIVisualEffectView(
            effect = effect,
            cornerConfiguration = cornerConfiguration,
            onClick = onTap,
            backdrop = backdrop,
            content = contentComposable,
        )
    }
}

/**
 * Android `View` (`AbstractComposeView`) equivalent of UIKit's iOS 26 `UIButton`, configurable imperatively:
 *
 * ```kotlin
 * val button = UIButtonAndroidView(context).apply {
 *     configuration = UIButtonConfiguration.prominentGlass(title = "Continue")
 *     setOnClickListener { ... }
 * }
 * ```
 *
 * A [menu] needs a modal host in the same composition: put a Compose `UIButton(menu = ...)` inside
 * [UIGlassSceneAndroidView] instead. On this standalone view the menu is not presented.
 */
class UIButtonAndroidView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AbstractComposeView(context, attrs, defStyleAttr) {

    var configuration: UIButtonConfiguration by mutableStateOf(UIButtonConfiguration.glass(title = "Button"))
    var menu: UIMenu? by mutableStateOf(null)
    var showsMenuAsPrimaryAction: Boolean by mutableStateOf(false)
    var backdrop: Backdrop by mutableStateOf(emptyBackdrop())
    var buttonEnabled: Boolean by mutableStateOf(true)
    private val viewController = UIViewController()
    private var clickAction: () -> Unit = {}

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        buttonEnabled = enabled
    }

    override fun setOnClickListener(l: OnClickListener?) {
        super.setOnClickListener(l)
        clickAction = { l?.onClick(this) }
    }

    fun setOnPress(action: () -> Unit) {
        clickAction = action
    }

    @Composable
    override fun Content() {
        CompositionLocalProvider(LocalUIViewController provides viewController) {
            UIButton(
                configuration = configuration,
                onClick = clickAction,
                enabled = buttonEnabled,
                menu = menu,
                showsMenuAsPrimaryAction = showsMenuAsPrimaryAction,
                backdrop = backdrop,
            )
        }
    }
}

/**
 * Android `View` host wrapping [UIGlassScene] so an imperative Android `Activity` or `Fragment`
 * can mount a full UIKit-style Liquid Glass scene with a [UIViewController] (`view.viewController.present(...)`).
 */
class UIGlassSceneAndroidView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AbstractComposeView(context, attrs, defStyleAttr) {

    val viewController: UIViewController = UIViewController()
    val glassStyle: LiquidGlassStyle = LiquidGlassStyle()

    private var backgroundContent: (@Composable BoxScope.() -> Unit) by mutableStateOf({})
    private var sceneContent: (@Composable UIViewControllerScope.() -> Unit) by mutableStateOf({})

    fun setScene(
        background: @Composable BoxScope.() -> Unit,
        content: @Composable UIViewControllerScope.() -> Unit,
    ) {
        backgroundContent = background
        sceneContent = content
    }

    @Composable
    override fun Content() {
        UIGlassScene(
            viewController = viewController,
            glassStyle = glassStyle,
            background = backgroundContent,
            content = sceneContent,
        )
    }
}
