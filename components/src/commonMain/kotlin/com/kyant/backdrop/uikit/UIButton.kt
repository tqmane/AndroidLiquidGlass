package com.kyant.backdrop.uikit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.components.ActivityIndicatorSize
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.LiquidActivityIndicator
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.catalog.components.LocalLiquidGlassStyle
import com.kyant.backdrop.catalog.components.drawGlassFill
import com.kyant.backdrop.catalog.components.glassHighlight
import com.kyant.backdrop.catalog.components.glassShadow
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.catalog.components.liquidGlassEffectMember
import com.kyant.backdrop.catalog.components.liquidMenuAnchor
import com.kyant.backdrop.catalog.components.pressTransform
import com.kyant.backdrop.catalog.components.rememberLiquidMenuAnchor
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * UIKit `NSDirectionalRectEdge` used for [UIButtonConfiguration.imagePlacement].
 */
enum class NSDirectionalRectEdge {
    Leading,
    Trailing,
    Top,
    Bottom,
}

/**
 * iOS 26 `UIButton.Configuration`: unified configuration model covering `.glass()`, `.clearGlass()`,
 * `.prominentGlass()`, `.prominentClearGlass()`, `.plain()`, `.gray()`, `.tinted()`, `.filled()`,
 * `.bordered()`, and `.borderedProminent()`.
 */
@Immutable
data class UIButtonConfiguration(
    val material: Material = Material.Glass,
    val title: String? = null,
    val subtitle: String? = null,
    val image: ImageVector? = null,
    val imagePlacement: NSDirectionalRectEdge = NSDirectionalRectEdge.Leading,
    val imagePadding: Dp = 8.dp,
    val buttonSize: Size = Size.Medium,
    val cornerStyle: CornerStyle = CornerStyle.Capsule,
    val fixedCornerRadius: Dp = 14.dp,
    val baseBackgroundColor: Color = Color.Unspecified,
    val baseForegroundColor: Color = Color.Unspecified,
    val showsActivityIndicator: Boolean = false,
    val contentInsets: PaddingValues? = null,
) {
    enum class Material {
        Glass,
        ClearGlass,
        ProminentGlass,
        ProminentClearGlass,
        Plain,
        Gray,
        Tinted,
        Filled,
        Bordered,
        BorderedProminent,
    }

    enum class Size(
        val minHeight: Dp,
        val horizontalPadding: Dp,
        val verticalPadding: Dp,
        val titleSizeSp: Int,
        val subtitleSizeSp: Int,
        val iconSize: Dp,
    ) {
        Mini(28.dp, 10.dp, 4.dp, 13, 11, 15.dp),
        Small(34.dp, 14.dp, 6.dp, 15, 12, 17.dp),
        Medium(44.dp, 18.dp, 10.dp, 16, 13, 20.dp),
        Large(52.dp, 22.dp, 12.dp, 17, 13, 22.dp),
    }

    enum class CornerStyle {
        Capsule,
        Dynamic,
        Small,
        Medium,
        Large,
        Fixed,
    }

    internal val usesGlass: Boolean
        get() = material == Material.Glass ||
            material == Material.ClearGlass ||
            material == Material.ProminentGlass ||
            material == Material.ProminentClearGlass

    internal val isProminent: Boolean
        get() = material == Material.ProminentGlass ||
            material == Material.ProminentClearGlass ||
            material == Material.Filled ||
            material == Material.BorderedProminent

    internal val isClearGlass: Boolean
        get() = material == Material.ClearGlass || material == Material.ProminentClearGlass

    internal fun resolvedShape(): Shape = when (cornerStyle) {
        CornerStyle.Capsule -> Capsule()
        CornerStyle.Dynamic -> Capsule()
        CornerStyle.Small -> RoundedRectangle(8.dp)
        CornerStyle.Medium -> RoundedRectangle(12.dp)
        CornerStyle.Large -> RoundedRectangle(18.dp)
        CornerStyle.Fixed -> RoundedRectangle(fixedCornerRadius)
    }

    companion object {
        /** Standard iOS 26 `.glass()` button configuration. */
        fun glass(
            title: String? = null,
            image: ImageVector? = null,
            subtitle: String? = null,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Glass,
            title = title,
            subtitle = subtitle,
            image = image,
            buttonSize = size,
        )

        /** High-clarity `.clearGlass()` button configuration for rich media backdrops. */
        fun clearGlass(
            title: String? = null,
            image: ImageVector? = null,
            subtitle: String? = null,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.ClearGlass,
            title = title,
            subtitle = subtitle,
            image = image,
            buttonSize = size,
        )

        /** Accent-tinted `.prominentGlass()` button configuration. */
        fun prominentGlass(
            title: String? = null,
            image: ImageVector? = null,
            subtitle: String? = null,
            tintColor: Color = Color.Unspecified,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.ProminentGlass,
            title = title,
            subtitle = subtitle,
            image = image,
            baseBackgroundColor = tintColor,
            buttonSize = size,
        )

        /** Clear accent-tinted `.prominentClearGlass()` button configuration. */
        fun prominentClearGlass(
            title: String? = null,
            image: ImageVector? = null,
            subtitle: String? = null,
            tintColor: Color = Color.Unspecified,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.ProminentClearGlass,
            title = title,
            subtitle = subtitle,
            image = image,
            baseBackgroundColor = tintColor,
            buttonSize = size,
        )

        fun plain(
            title: String? = null,
            image: ImageVector? = null,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Plain,
            title = title,
            image = image,
            buttonSize = size,
        )

        fun gray(
            title: String? = null,
            image: ImageVector? = null,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Gray,
            title = title,
            image = image,
            buttonSize = size,
        )

        fun tinted(
            title: String? = null,
            image: ImageVector? = null,
            tintColor: Color = Color.Unspecified,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Tinted,
            title = title,
            image = image,
            baseBackgroundColor = tintColor,
            buttonSize = size,
        )

        fun filled(
            title: String? = null,
            image: ImageVector? = null,
            tintColor: Color = Color.Unspecified,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Filled,
            title = title,
            image = image,
            baseBackgroundColor = tintColor,
            buttonSize = size,
        )

        fun bordered(
            title: String? = null,
            image: ImageVector? = null,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.Bordered,
            title = title,
            image = image,
            buttonSize = size,
        )

        fun borderedProminent(
            title: String? = null,
            image: ImageVector? = null,
            tintColor: Color = Color.Unspecified,
            size: Size = Size.Medium,
        ): UIButtonConfiguration = UIButtonConfiguration(
            material = Material.BorderedProminent,
            title = title,
            image = image,
            baseBackgroundColor = tintColor,
            buttonSize = size,
        )
    }
}

/**
 * iOS 26 `UIButton` configured via [UIButtonConfiguration].
 *
 * - Samples [LocalGlassBackdrop] automatically when using any glass configuration.
 * - Joins any enclosing `UIVisualEffectView(UIGlassContainerEffect)` / `LiquidGlassEffectContainer` automatically.
 * - Attach a [menu] (`UIMenu`) to present an anchored Liquid Glass menu on tap ([showsMenuAsPrimaryAction] = `true`)
 *   or on long-press ([showsMenuAsPrimaryAction] = `false`), matching UIKit's `UIButton.menu` behavior!
 */
@Composable
fun UIButton(
    configuration: UIButtonConfiguration,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menu: UIMenu? = null,
    showsMenuAsPrimaryAction: Boolean = false,
    contentDescription: String? = configuration.title,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onClick: () -> Unit = {},
) {
    val viewController = LocalUIViewController.current
    val menuAnchor = rememberLiquidMenuAnchor()
    val currentClick by rememberUpdatedState(onClick)
    val currentMenu by rememberUpdatedState(menu)

    val isIconOnly = configuration.title.isNullOrEmpty() &&
        configuration.subtitle.isNullOrEmpty() &&
        (configuration.image != null || configuration.showsActivityIndicator)

    val accent = GlassColors.accent()
    val resolvedTint = when {
        configuration.baseBackgroundColor.isSpecified -> configuration.baseBackgroundColor
        configuration.isProminent -> accent
        else -> Color.Unspecified
    }
    val resolvedForeground = when {
        configuration.baseForegroundColor.isSpecified -> configuration.baseForegroundColor
        configuration.isProminent -> Color.White
        configuration.material == UIButtonConfiguration.Material.Plain ||
            configuration.material == UIButtonConfiguration.Material.Tinted ||
            configuration.material == UIButtonConfiguration.Material.Bordered -> {
            if (configuration.baseBackgroundColor.isSpecified) configuration.baseBackgroundColor else accent
        }
        else -> GlassColors.label()
    }

    val sizeSpec = configuration.buttonSize
    val shape = configuration.resolvedShape()
    val insets = configuration.contentInsets ?: if (isIconOnly) {
        PaddingValues(0.dp)
    } else {
        PaddingValues(horizontal = sizeSpec.horizontalPadding, vertical = sizeSpec.verticalPadding)
    }

    val primaryAction: () -> Unit = {
        val m = currentMenu
        if (m != null && showsMenuAsPrimaryAction) {
            viewController.presentMenu(menuAnchor, m)
        } else {
            currentClick()
        }
    }

    if (configuration.usesGlass) {
        val glass = LocalLiquidGlassStyle.current
        val isLight = !isGlassDark()
        val highlight = glassHighlight()
        val shadow = glassShadow()
        val scope = rememberCoroutineScope()
        val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }
        val lifted by remember { derivedStateOf { enabled && interactiveHighlight.pressProgress > 0.01f } }

        Box(
            modifier = modifier
                .then(if (menu != null) Modifier.liquidMenuAnchor(menuAnchor) else Modifier)
                .zIndex(if (lifted) 1f else 0f)
                .liquidGlassEffectMember(
                    glow = { if (enabled) interactiveHighlight.pressProgress else 0f },
                ) { rect ->
                    if (enabled) {
                        val (scale, translation) = pressTransform(interactiveHighlight, rect.size, density)
                        Rect(
                            rect.center + translation - Offset(rect.width * scale / 2f, rect.height * scale / 2f),
                            Size(rect.width * scale, rect.height * scale),
                        )
                    } else {
                        rect
                    }
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        val blurDp = if (configuration.isClearGlass) 1.dp else 2.dp
                        val refH = if (configuration.isClearGlass) 14.dp else 12.dp
                        val refA = if (configuration.isClearGlass) 28.dp else 24.dp
                        blur(blurDp.toPx() * glass.blur)
                        lens(refH.toPx() * glass.refraction, refA.toPx() * glass.refraction, chromaticAberration = true)
                    },
                    highlight = { highlight },
                    shadow = { shadow },
                    layerBlock = {
                        alpha = if (enabled) 1f else 0.45f
                        if (enabled) {
                            val (scale, translation) = pressTransform(interactiveHighlight, size, density)
                            translationX = translation.x
                            translationY = translation.y
                            scaleX = scale
                            scaleY = scale
                        }
                    },
                    onDrawSurface = {
                        val opacityScale = (if (configuration.isClearGlass) 0.45f else 1f) * glass.opacity
                        if (resolvedTint.isSpecified) {
                            drawRect(resolvedTint, blendMode = BlendMode.Hue)
                            drawRect(
                                resolvedTint.copy(
                                    alpha = ((if (configuration.isClearGlass) 0.52f else 0.75f) * glass.opacity).coerceIn(0f, 1f)
                                )
                            )
                        }
                        drawGlassFill(Color.Unspecified, resolvedTint, isLight, opacityScale)
                    },
                )
                .semantics {
                    role = Role.Button
                    if (contentDescription != null) this.contentDescription = contentDescription
                    if (!enabled) disabled()
                    if (enabled) {
                        onClick { primaryAction(); true }
                        if (menu != null && !showsMenuAsPrimaryAction) {
                            onLongClick {
                                currentMenu?.let { viewController.presentMenu(menuAnchor, it) }
                                true
                            }
                        }
                    }
                }
                .then(
                    if (enabled && menu != null && !showsMenuAsPrimaryAction) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { primaryAction() },
                                onLongPress = { currentMenu?.let { viewController.presentMenu(menuAnchor, it) } },
                            )
                        }
                    } else {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            enabled = enabled,
                            role = Role.Button,
                            onClick = primaryAction,
                        )
                    }
                )
                .then(
                    if (enabled) {
                        interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (isIconOnly) {
                        Modifier.size(sizeSpec.minHeight)
                    } else {
                        Modifier.defaultMinSize(minHeight = sizeSpec.minHeight).padding(insets)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            UIButtonInnerContent(configuration, resolvedForeground)
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.7f, 600f))
        val fill = when (configuration.material) {
            UIButtonConfiguration.Material.Plain -> Color.Transparent
            UIButtonConfiguration.Material.Gray -> GlassColors.fill()
            UIButtonConfiguration.Material.Tinted,
            UIButtonConfiguration.Material.Bordered -> {
                val base = if (configuration.baseBackgroundColor.isSpecified) configuration.baseBackgroundColor else accent
                base.copy(alpha = 0.16f)
            }
            UIButtonConfiguration.Material.Filled,
            UIButtonConfiguration.Material.BorderedProminent -> {
                if (configuration.baseBackgroundColor.isSpecified) configuration.baseBackgroundColor else accent
            }
            else -> Color.Transparent
        }

        Box(
            modifier = modifier
                .then(if (menu != null) Modifier.liquidMenuAnchor(menuAnchor) else Modifier)
                .graphicsLayer {
                    val s = 1f - 0.04f * press
                    scaleX = s
                    scaleY = s
                    alpha = if (enabled) 1f - 0.25f * press else 0.4f
                }
                .then(
                    if (isIconOnly) Modifier.size(sizeSpec.minHeight)
                    else Modifier.defaultMinSize(minHeight = sizeSpec.minHeight)
                )
                .clip(shape)
                .background(fill)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = primaryAction,
                )
                .then(if (!isIconOnly) Modifier.padding(insets) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            UIButtonInnerContent(configuration, resolvedForeground)
        }
    }
}

/**
 * Concise title + optional icon overload of [UIButton] defaulting to iOS 26 `.glass()` (or `.prominentGlass()` when [prominent] is `true`).
 */
@Composable
fun UIButton(
    title: String,
    modifier: Modifier = Modifier,
    image: ImageVector? = null,
    prominent: Boolean = false,
    tintColor: Color = Color.Unspecified,
    size: UIButtonConfiguration.Size = UIButtonConfiguration.Size.Medium,
    enabled: Boolean = true,
    menu: UIMenu? = null,
    showsMenuAsPrimaryAction: Boolean = false,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onClick: () -> Unit = {},
) {
    val config = if (prominent) {
        UIButtonConfiguration.prominentGlass(title = title, image = image, tintColor = tintColor, size = size)
    } else {
        UIButtonConfiguration.glass(title = title, image = image, size = size).copy(baseBackgroundColor = tintColor)
    }
    UIButton(
        configuration = config,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        menu = menu,
        showsMenuAsPrimaryAction = showsMenuAsPrimaryAction,
        backdrop = backdrop,
    )
}

/**
 * Concise icon-only overload of [UIButton] (44 dp circular Liquid Glass button by default, or menu trigger when [menu] is passed).
 */
@Composable
fun UIButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    tintColor: Color = Color.Unspecified,
    size: UIButtonConfiguration.Size = UIButtonConfiguration.Size.Medium,
    enabled: Boolean = true,
    menu: UIMenu? = null,
    showsMenuAsPrimaryAction: Boolean = menu != null,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    onClick: () -> Unit = {},
) {
    val config = if (prominent) {
        UIButtonConfiguration.prominentGlass(image = icon, tintColor = tintColor, size = size)
    } else {
        UIButtonConfiguration.glass(image = icon, size = size).copy(baseBackgroundColor = tintColor)
    }
    UIButton(
        configuration = config,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        menu = menu,
        showsMenuAsPrimaryAction = showsMenuAsPrimaryAction,
        contentDescription = contentDescription,
        backdrop = backdrop,
    )
}

@Composable
private fun UIButtonInnerContent(
    configuration: UIButtonConfiguration,
    foreground: Color,
) {
    val sizeSpec = configuration.buttonSize
    val leadingOrTopSlot: (@Composable () -> Unit)? = when {
        configuration.showsActivityIndicator -> {
            {
                LiquidActivityIndicator(
                    size = ActivityIndicatorSize.Medium,
                    color = foreground,
                )
            }
        }
        configuration.image != null -> {
            {
                GlassIcon(
                    icon = configuration.image,
                    color = foreground,
                    modifier = Modifier.size(sizeSpec.iconSize),
                )
            }
        }
        else -> null
    }

    val hasText = !configuration.title.isNullOrEmpty() || !configuration.subtitle.isNullOrEmpty()
    val textBlock: @Composable () -> Unit = {
        Column(
            horizontalAlignment = if (configuration.imagePlacement == NSDirectionalRectEdge.Top || configuration.imagePlacement == NSDirectionalRectEdge.Bottom) {
                Alignment.CenterHorizontally
            } else {
                Alignment.Start
            }
        ) {
            if (!configuration.title.isNullOrEmpty()) {
                BasicText(
                    text = configuration.title,
                    style = TextStyle(
                        color = foreground,
                        fontSize = sizeSpec.titleSizeSp.sp,
                        fontWeight = if (configuration.isProminent) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            if (!configuration.subtitle.isNullOrEmpty()) {
                BasicText(
                    text = configuration.subtitle,
                    style = TextStyle(
                        color = foreground.copy(alpha = 0.72f),
                        fontSize = sizeSpec.subtitleSizeSp.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    when {
        leadingOrTopSlot != null && !hasText -> leadingOrTopSlot()
        leadingOrTopSlot == null && hasText -> textBlock()
        leadingOrTopSlot != null && hasText -> {
            when (configuration.imagePlacement) {
                NSDirectionalRectEdge.Leading -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(configuration.imagePadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        leadingOrTopSlot()
                        textBlock()
                    }
                }
                NSDirectionalRectEdge.Trailing -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(configuration.imagePadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        textBlock()
                        leadingOrTopSlot()
                    }
                }
                NSDirectionalRectEdge.Top -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(configuration.imagePadding / 2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        leadingOrTopSlot()
                        textBlock()
                    }
                }
                NSDirectionalRectEdge.Bottom -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(configuration.imagePadding / 2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        textBlock()
                        leadingOrTopSlot()
                    }
                }
            }
        }
    }
}
