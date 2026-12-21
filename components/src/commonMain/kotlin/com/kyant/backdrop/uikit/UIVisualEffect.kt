package com.kyant.backdrop.uikit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidGlassEffectContainer
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.catalog.components.LocalLiquidGlassStyle
import com.kyant.backdrop.catalog.components.drawDarkGlass
import com.kyant.backdrop.catalog.components.drawGlassFill
import com.kyant.backdrop.catalog.components.glassHighlight
import com.kyant.backdrop.catalog.components.glassPanelHighlight
import com.kyant.backdrop.catalog.components.glassShadow
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.catalog.components.liquidGlassEffectMember
import com.kyant.backdrop.catalog.components.pressTransform
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.UnevenRoundedRectangle

/**
 * Corner radius of an enclosing glass container, read by [UICornerConfiguration.ContainerConcentric]
 * so nested views automatically adopt concentric rounded corners (`outerRadius - inset`) as in iOS 26 UIKit.
 */
val LocalGlassContainerCornerRadius = staticCompositionLocalOf { 34.dp }

/**
 * Base marker matching Apple UIKit's `UIVisualEffect` hierarchy (`UIGlassEffect`, `UIGlassContainerEffect`, `UIBlurEffect`).
 */
sealed interface UIVisualEffect

/**
 * iOS 26 `UIGlassEffect`: renders a dynamic Liquid Glass material inside a [UIVisualEffectView]
 * or via [Modifier.glassEffect].
 *
 * - [Style.Regular]: standard refractive, adaptive Liquid Glass used by controls and bars.
 * - [Style.Clear]: lighter, higher-clarity glass over rich media or photography.
 * - [Style.Identity]: pass-through identity state for animating glass material in and out (`UIView.animate`).
 */
@Immutable
data class UIGlassEffect(
    val style: Style = Style.Regular,
    val tintColor: Color = Color.Unspecified,
    val isInteractive: Boolean = false,
) : UIVisualEffect {

    enum class Style {
        Regular,
        Clear,
        Identity,
    }

    companion object {
        fun regular(
            tintColor: Color = Color.Unspecified,
            isInteractive: Boolean = false,
        ): UIGlassEffect = UIGlassEffect(Style.Regular, tintColor, isInteractive)

        fun clear(
            tintColor: Color = Color.Unspecified,
            isInteractive: Boolean = false,
        ): UIGlassEffect = UIGlassEffect(Style.Clear, tintColor, isInteractive)

        fun prominent(
            tintColor: Color,
            isInteractive: Boolean = true,
        ): UIGlassEffect = UIGlassEffect(Style.Regular, tintColor, isInteractive)
    }
}

/**
 * iOS 26 `UIGlassContainerEffect`: combines nested [UIVisualEffectView] children within [spacing]
 * into a unified metaball-bridged Liquid Glass surface.
 */
@Immutable
data class UIGlassContainerEffect(
    val spacing: Dp = 20.dp,
) : UIVisualEffect

/**
 * Traditional & iOS 26 `UIBlurEffect` styles for thicker backdrop panels, cards, and chrome.
 */
@Immutable
data class UIBlurEffect(
    val style: Style = Style.SystemMaterial,
) : UIVisualEffect {
    enum class Style(
        internal val blurRadius: Dp,
        internal val lightAlpha: Float,
        internal val darkDim: Float,
        internal val refractionHeight: Dp,
        internal val refractionAmount: Dp,
    ) {
        SystemUltraThinMaterial(6.dp, 0.36f, 0.28f, 10.dp, 20.dp),
        SystemThinMaterial(10.dp, 0.48f, 0.36f, 12.dp, 24.dp),
        SystemMaterial(14.dp, 0.62f, 0.45f, 16.dp, 32.dp),
        SystemThickMaterial(22.dp, 0.78f, 0.58f, 18.dp, 36.dp),
        SystemChromeMaterial(16.dp, 0.68f, 0.50f, 14.dp, 28.dp),
    }
}

/**
 * iOS 26 `UICornerConfiguration`: maps capsule, fixed, asymmetric, or container-concentric corner radii onto a view.
 */
@Immutable
sealed class UICornerConfiguration {

    @Immutable
    data class CapsuleShape(val maximumRadius: Dp = Dp.Unspecified) : UICornerConfiguration()

    @Immutable
    data class UniformCorners(val radius: Dp) : UICornerConfiguration()

    @Immutable
    data class AsymmetricCorners(
        val topLeft: Dp = 0.dp,
        val topRight: Dp = 0.dp,
        val bottomRight: Dp = 0.dp,
        val bottomLeft: Dp = 0.dp,
    ) : UICornerConfiguration()

    @Immutable
    data class ContainerConcentric(
        val minimum: Dp = 12.dp,
        val inset: Dp = 8.dp,
    ) : UICornerConfiguration()

    @Composable
    fun toShape(): Shape = when (this) {
        is CapsuleShape -> if (maximumRadius != Dp.Unspecified) RoundedRectangle(maximumRadius) else Capsule()
        is UniformCorners -> RoundedRectangle(radius)
        is AsymmetricCorners -> UnevenRoundedRectangle(
            topStart = topLeft,
            topEnd = topRight,
            bottomEnd = bottomRight,
            bottomStart = bottomLeft,
        )
        is ContainerConcentric -> {
            val outer = LocalGlassContainerCornerRadius.current
            RoundedRectangle((outer - inset).coerceAtLeast(minimum))
        }
    }

    @Composable
    internal fun resolvedOuterRadius(): Dp = when (this) {
        is CapsuleShape -> if (maximumRadius != Dp.Unspecified) maximumRadius else 28.dp
        is UniformCorners -> radius
        is AsymmetricCorners -> maxOf(topLeft, topRight, bottomRight, bottomLeft)
        is ContainerConcentric -> (LocalGlassContainerCornerRadius.current - inset).coerceAtLeast(minimum)
    }

    companion object {
        fun capsule(maximumRadius: Dp = Dp.Unspecified): UICornerConfiguration = CapsuleShape(maximumRadius)

        fun corners(radius: Dp): UICornerConfiguration = UniformCorners(radius)

        fun corners(
            topLeft: Dp = 0.dp,
            topRight: Dp = 0.dp,
            bottomRight: Dp = 0.dp,
            bottomLeft: Dp = 0.dp,
        ): UICornerConfiguration = AsymmetricCorners(topLeft, topRight, bottomRight, bottomLeft)

        fun containerConcentric(minimum: Dp = 12.dp, inset: Dp = 8.dp): UICornerConfiguration =
            ContainerConcentric(minimum, inset)
    }
}

/**
 * iOS 26 `UIVisualEffectView`: renders a [UIGlassEffect], [UIGlassContainerEffect], or [UIBlurEffect]
 * over the active [LocalGlassBackdrop] (or explicit [backdrop]) with automatic child backdrop propagation
 * and smooth spring transitions when [effect] changes between `null` / [UIGlassEffect.Style.Identity] and active glass.
 */
@Composable
fun UIVisualEffectView(
    effect: UIVisualEffect? = UIGlassEffect.regular(),
    modifier: Modifier = Modifier,
    cornerConfiguration: UICornerConfiguration = UICornerConfiguration.capsule(),
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    content: @Composable BoxScope.() -> Unit = {},
) {
    when (effect) {
        is UIGlassContainerEffect -> {
            LiquidGlassEffectContainer(
                backdrop = backdrop,
                modifier = modifier,
                spacing = effect.spacing,
                content = content,
            )
        }
        is UIBlurEffect -> {
            val childBackdrop = rememberLayerBackdrop()
            val shape = cornerConfiguration.toShape()
            val outerRadius = cornerConfiguration.resolvedOuterRadius()
            val glass = LocalLiquidGlassStyle.current
            val isLight = !isGlassDark()
            val highlight = glassPanelHighlight()
            val style = effect.style
            Box(
                modifier = modifier
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(style.blurRadius.toPx() * glass.blur)
                            lens(
                                style.refractionHeight.toPx() * glass.refraction,
                                style.refractionAmount.toPx() * glass.refraction,
                                depthEffect = true,
                            )
                        },
                        highlight = { highlight },
                        shadow = {
                            Shadow(
                                radius = 32.dp,
                                color = Color.Black.copy(alpha = if (isLight) 0.12f else 0.36f),
                            )
                        },
                        exportedBackdrop = childBackdrop,
                        onDrawSurface = {
                            if (isLight) {
                                drawRect(Color(0xFFFAFAFA).copy(alpha = (style.lightAlpha * glass.opacity).coerceIn(0f, 1f)))
                            } else {
                                drawDarkGlass(glass.opacity, dim = style.darkDim, lift = 0.095f)
                            }
                        },
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(role = Role.Button, onClick = onClick)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = contentAlignment,
            ) {
                CompositionLocalProvider(
                    LocalGlassBackdrop provides childBackdrop,
                    LocalGlassContainerCornerRadius provides outerRadius,
                ) {
                    content()
                }
            }
        }
        else -> {
            val glassEffect = effect as? UIGlassEffect
            val active = glassEffect != null && glassEffect.style != UIGlassEffect.Style.Identity
            val presence by animateFloatAsState(
                targetValue = if (active) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f),
            )
            val isClear = glassEffect?.style == UIGlassEffect.Style.Clear
            val tint = glassEffect?.tintColor?.takeIf { it.isSpecified }
                ?: LocalGlassAccent.current
                ?: Color.Unspecified
            val interactive = (glassEffect?.isInteractive == true) || onClick != null
            val shape = cornerConfiguration.toShape()
            val outerRadius = cornerConfiguration.resolvedOuterRadius()
            val glass = LocalLiquidGlassStyle.current
            val isLight = !isGlassDark()
            val highlight = glassHighlight()
            val baseShadow = glassShadow()
            val childBackdrop = rememberLayerBackdrop()

            val scope = rememberCoroutineScope()
            val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }
            val lifted by remember { derivedStateOf { interactive && interactiveHighlight.pressProgress > 0.01f } }

            Box(
                modifier = modifier
                    .then(if (interactive) Modifier.zIndex(if (lifted) 1f else 0f) else Modifier)
                    .liquidGlassEffectMember(
                        glow = { if (interactive) interactiveHighlight.pressProgress else 0f },
                    ) { rect ->
                        if (interactive) {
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
                            val p = presence.coerceIn(0f, 1f)
                            if (p > 0.001f) {
                                vibrancy()
                                val baseBlur = if (isClear) 1.dp.toPx() else 2.5.dp.toPx()
                                val refH = if (isClear) 14.dp.toPx() else 12.dp.toPx()
                                val refA = if (isClear) 28.dp.toPx() else 24.dp.toPx()
                                blur(baseBlur * glass.blur * p)
                                lens(refH * glass.refraction * p, refA * glass.refraction * p, chromaticAberration = true)
                            }
                        },
                        highlight = {
                            val p = presence.coerceIn(0f, 1f)
                            highlight.copy(alpha = highlight.alpha * p)
                        },
                        shadow = {
                            val p = presence.coerceIn(0f, 1f)
                            baseShadow.copy(color = baseShadow.color.copy(alpha = baseShadow.color.alpha * p))
                        },
                        exportedBackdrop = childBackdrop,
                        layerBlock = if (interactive) {
                            {
                                val (scale, translation) = pressTransform(interactiveHighlight, size, density)
                                translationX = translation.x
                                translationY = translation.y
                                scaleX = scale
                                scaleY = scale
                            }
                        } else {
                            null
                        },
                        onDrawBackdrop = { draw ->
                            if (presence > 0.001f) draw()
                        },
                        onDrawSurface = {
                            val p = presence.coerceIn(0f, 1f)
                            if (p > 0.001f) {
                                val opacityScale = (if (isClear) 0.42f else 1f) * glass.opacity * p
                                if (tint.isSpecified) {
                                    drawRect(tint.copy(alpha = p), blendMode = BlendMode.Hue)
                                    drawRect(tint.copy(alpha = ((if (isClear) 0.48f else 0.75f) * glass.opacity * p).coerceIn(0f, 1f)))
                                }
                                drawGlassFill(Color.Unspecified, tint, isLight, opacityScale)
                            }
                        },
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                                onClick = onClick,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (interactive) {
                            interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = contentAlignment,
            ) {
                CompositionLocalProvider(
                    LocalGlassBackdrop provides childBackdrop,
                    LocalGlassContainerCornerRadius provides outerRadius,
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Concise SwiftUI/UIKit-inspired modifier for applying a [UIGlassEffect] with [UICornerConfiguration]
 * directly onto any composable without manually passing a [Backdrop].
 */
@Composable
fun Modifier.glassEffect(
    effect: UIGlassEffect = UIGlassEffect.regular(),
    cornerConfiguration: UICornerConfiguration = UICornerConfiguration.capsule(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
): Modifier {
    if (effect.style == UIGlassEffect.Style.Identity) return this
    val shape = cornerConfiguration.toShape()
    val glass = LocalLiquidGlassStyle.current
    val isLight = !isGlassDark()
    val isClear = effect.style == UIGlassEffect.Style.Clear
    val tint = effect.tintColor
    val highlight = glassHighlight()
    val shadow = glassShadow()
    val scope = rememberCoroutineScope()
    val interactiveHighlight = remember(scope) { InteractiveHighlight(scope) }

    return this
        .liquidGlassEffectMember(
            glow = { if (effect.isInteractive) interactiveHighlight.pressProgress else 0f },
        ) { rect ->
            if (effect.isInteractive) {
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
                val blurBase = if (isClear) 1.dp.toPx() else 2.dp.toPx()
                val refH = if (isClear) 14.dp.toPx() else 12.dp.toPx()
                val refA = if (isClear) 28.dp.toPx() else 24.dp.toPx()
                blur(blurBase * glass.blur)
                lens(refH * glass.refraction, refA * glass.refraction, chromaticAberration = true)
            },
            highlight = { highlight },
            shadow = { shadow },
            layerBlock = if (effect.isInteractive) {
                {
                    val (scale, translation) = pressTransform(interactiveHighlight, size, density)
                    translationX = translation.x
                    translationY = translation.y
                    scaleX = scale
                    scaleY = scale
                }
            } else {
                null
            },
            onDrawSurface = {
                val opacityScale = (if (isClear) 0.42f else 1f) * glass.opacity
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = ((if (isClear) 0.48f else 0.75f) * glass.opacity).coerceIn(0f, 1f)))
                }
                drawGlassFill(Color.Unspecified, tint, isLight, opacityScale)
            },
        )
        .then(
            if (effect.isInteractive) {
                interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier)
            } else {
                Modifier
            }
        )
}
