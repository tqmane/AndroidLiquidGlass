package com.kyant.backdrop.uikit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.isGlassDark
import kotlin.math.pow

enum class UIUserInterfaceLevel {
    Base,
    Elevated,
}

enum class UIUserInterfaceStyle {
    Automatic,
    Light,
    Dark,
}

enum class UIViewTintAdjustmentMode {
    Automatic,
    Normal,
    Dimmed,
}

val LocalUIAccessibilityContrast = staticCompositionLocalOf { false }
val LocalUIUserInterfaceLevel = staticCompositionLocalOf { UIUserInterfaceLevel.Base }
val LocalUIUserInterfaceStyle = staticCompositionLocalOf { UIUserInterfaceStyle.Automatic }

internal val LocalUIViewTintAdjustmentMode =
    staticCompositionLocalOf { UIViewTintAdjustmentMode.Automatic }
internal val LocalUIViewAutomaticTintDimmed = staticCompositionLocalOf { false }
internal val LocalUIViewBaseTint = staticCompositionLocalOf<Color?> { null }

private val traitColorTable: Map<String, IntArray> = mapOf(
    "black" to intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()),
    "darkGray" to intArrayOf(0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt(), 0xFF555555.toInt()),
    "lightGray" to intArrayOf(0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt(), 0xFFAAAAAA.toInt()),
    "white" to intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()),
    "gray" to intArrayOf(0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt()),
    "red" to intArrayOf(0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt(), 0xFFFF0000.toInt()),
    "green" to intArrayOf(0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt(), 0xFF00FF00.toInt()),
    "blue" to intArrayOf(0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt(), 0xFF0000FF.toInt()),
    "cyan" to intArrayOf(0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt(), 0xFF00FFFF.toInt()),
    "yellow" to intArrayOf(0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt(), 0xFFFFFF00.toInt()),
    "magenta" to intArrayOf(0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt(), 0xFFFF00FF.toInt()),
    "orange" to intArrayOf(0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt(), 0xFFFF8000.toInt()),
    "purple" to intArrayOf(0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt(), 0xFF800080.toInt()),
    "brown" to intArrayOf(0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt(), 0xFF996633.toInt()),
    "clear" to intArrayOf(0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt(), 0x00000000.toInt()),
    "systemRed" to intArrayOf(0xFFFF383C.toInt(), 0xFFFF383C.toInt(), 0xFFE9152D.toInt(), 0xFFE9152D.toInt(), 0xFFFF4245.toInt(), 0xFFFF4245.toInt(), 0xFFFF6165.toInt(), 0xFFFF6165.toInt()),
    "systemOrange" to intArrayOf(0xFFFF8D28.toInt(), 0xFFFF8D28.toInt(), 0xFFC55300.toInt(), 0xFFC55300.toInt(), 0xFFFF9230.toInt(), 0xFFFF9230.toInt(), 0xFFFFA056.toInt(), 0xFFFFA056.toInt()),
    "systemYellow" to intArrayOf(0xFFFFCC00.toInt(), 0xFFFFCC00.toInt(), 0xFFA16A00.toInt(), 0xFFA16A00.toInt(), 0xFFFFD600.toInt(), 0xFFFFD600.toInt(), 0xFFFEDF43.toInt(), 0xFFFEDF43.toInt()),
    "systemGreen" to intArrayOf(0xFF34C759.toInt(), 0xFF34C759.toInt(), 0xFF008932.toInt(), 0xFF008932.toInt(), 0xFF30D158.toInt(), 0xFF30D158.toInt(), 0xFF4AD968.toInt(), 0xFF4AD968.toInt()),
    "systemMint" to intArrayOf(0xFF00C8B3.toInt(), 0xFF00C8B3.toInt(), 0xFF008575.toInt(), 0xFF008575.toInt(), 0xFF00DAC3.toInt(), 0xFF00DAC3.toInt(), 0xFF54DFCB.toInt(), 0xFF54DFCB.toInt()),
    "systemTeal" to intArrayOf(0xFF00C3D0.toInt(), 0xFF00C3D0.toInt(), 0xFF008198.toInt(), 0xFF008198.toInt(), 0xFF00D2E0.toInt(), 0xFF00D2E0.toInt(), 0xFF3BDDEC.toInt(), 0xFF3BDDEC.toInt()),
    "systemCyan" to intArrayOf(0xFF00C0E8.toInt(), 0xFF00C0E8.toInt(), 0xFF007EAE.toInt(), 0xFF007EAE.toInt(), 0xFF3CD3FE.toInt(), 0xFF3CD3FE.toInt(), 0xFF6DD9FF.toInt(), 0xFF6DD9FF.toInt()),
    "systemBlue" to intArrayOf(0xFF0088FF.toInt(), 0xFF0088FF.toInt(), 0xFF1E6EF4.toInt(), 0xFF1E6EF4.toInt(), 0xFF0091FF.toInt(), 0xFF0091FF.toInt(), 0xFF5CB8FF.toInt(), 0xFF5CB8FF.toInt()),
    "systemIndigo" to intArrayOf(0xFF6155F5.toInt(), 0xFF6155F5.toInt(), 0xFF564ADE.toInt(), 0xFF564ADE.toInt(), 0xFF6D7CFF.toInt(), 0xFF6D7CFF.toInt(), 0xFFA7AAFF.toInt(), 0xFFA7AAFF.toInt()),
    "systemPurple" to intArrayOf(0xFFCB30E0.toInt(), 0xFFCB30E0.toInt(), 0xFFB02FC2.toInt(), 0xFFB02FC2.toInt(), 0xFFDB34F2.toInt(), 0xFFDB34F2.toInt(), 0xFFEA8DFF.toInt(), 0xFFEA8DFF.toInt()),
    "systemPink" to intArrayOf(0xFFFF2D55.toInt(), 0xFFFF2D55.toInt(), 0xFFE7124D.toInt(), 0xFFE7124D.toInt(), 0xFFFF375F.toInt(), 0xFFFF375F.toInt(), 0xFFFF8AC4.toInt(), 0xFFFF8AC4.toInt()),
    "systemBrown" to intArrayOf(0xFFAC7F5E.toInt(), 0xFFAC7F5E.toInt(), 0xFF956D51.toInt(), 0xFF956D51.toInt(), 0xFFB78A66.toInt(), 0xFFB78A66.toInt(), 0xFFDBA679.toInt(), 0xFFDBA679.toInt()),
    "systemGray" to intArrayOf(0xFF8E8E93.toInt(), 0xFF8E8E93.toInt(), 0xFF6C6C70.toInt(), 0xFF6C6C70.toInt(), 0xFF8E8E93.toInt(), 0xFF8E8E93.toInt(), 0xFFAEAEB2.toInt(), 0xFFAEAEB2.toInt()),
    "systemGray2" to intArrayOf(0xFFAEAEB2.toInt(), 0xFFAEAEB2.toInt(), 0xFF8E8E93.toInt(), 0xFF8E8E93.toInt(), 0xFF636366.toInt(), 0xFF636366.toInt(), 0xFF7C7C80.toInt(), 0xFF7C7C80.toInt()),
    "systemGray3" to intArrayOf(0xFFC7C7CC.toInt(), 0xFFC7C7CC.toInt(), 0xFFAEAEB2.toInt(), 0xFFAEAEB2.toInt(), 0xFF48484A.toInt(), 0xFF48484A.toInt(), 0xFF545456.toInt(), 0xFF545456.toInt()),
    "systemGray4" to intArrayOf(0xFFD1D1D6.toInt(), 0xFFD1D1D6.toInt(), 0xFFBCBCC0.toInt(), 0xFFBCBCC0.toInt(), 0xFF3A3A3C.toInt(), 0xFF3A3A3C.toInt(), 0xFF444446.toInt(), 0xFF444446.toInt()),
    "systemGray5" to intArrayOf(0xFFE5E5EA.toInt(), 0xFFE5E5EA.toInt(), 0xFFD8D8DC.toInt(), 0xFFD8D8DC.toInt(), 0xFF2C2C2E.toInt(), 0xFF2C2C2E.toInt(), 0xFF363638.toInt(), 0xFF363638.toInt()),
    "systemGray6" to intArrayOf(0xFFF2F2F7.toInt(), 0xFFF2F2F7.toInt(), 0xFFEBEBF0.toInt(), 0xFFEBEBF0.toInt(), 0xFF1C1C1E.toInt(), 0xFF1C1C1E.toInt(), 0xFF242426.toInt(), 0xFF242426.toInt()),
    "label" to intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()),
    "secondaryLabel" to intArrayOf(0x993C3C43.toInt(), 0x993C3C43.toInt(), 0xCC3C3C43.toInt(), 0xCC3C3C43.toInt(), 0x99EBEBF5.toInt(), 0x99EBEBF5.toInt(), 0xB2EBEBF5.toInt(), 0xB2EBEBF5.toInt()),
    "tertiaryLabel" to intArrayOf(0x4C3C3C43.toInt(), 0x4C3C3C43.toInt(), 0xB23C3C43.toInt(), 0xB23C3C43.toInt(), 0x4CEBEBF5.toInt(), 0x4CEBEBF5.toInt(), 0x8CEBEBF5.toInt(), 0x8CEBEBF5.toInt()),
    "quaternaryLabel" to intArrayOf(0x2D3C3C43.toInt(), 0x2D3C3C43.toInt(), 0x8C3C3C43.toInt(), 0x8C3C3C43.toInt(), 0x28EBEBF5.toInt(), 0x28EBEBF5.toInt(), 0x66EBEBF5.toInt(), 0x66EBEBF5.toInt()),
    "placeholderText" to intArrayOf(0x4C3C3C43.toInt(), 0x4C3C3C43.toInt(), 0xB23C3C43.toInt(), 0xB23C3C43.toInt(), 0x4CEBEBF5.toInt(), 0x4CEBEBF5.toInt(), 0x8CEBEBF5.toInt(), 0x8CEBEBF5.toInt()),
    "link" to intArrayOf(0xFF007AFF.toInt(), 0xFF007AFF.toInt(), 0xFF007AFF.toInt(), 0xFF007AFF.toInt(), 0xFF0984FF.toInt(), 0xFF0984FF.toInt(), 0xFF0984FF.toInt(), 0xFF0984FF.toInt()),
    "separator" to intArrayOf(0x1F3C3C43.toInt(), 0x1F3C3C43.toInt(), 0x1F3C3C43.toInt(), 0x1F3C3C43.toInt(), 0x80545458.toInt(), 0x80545458.toInt(), 0x80545458.toInt(), 0x80545458.toInt()),
    "opaqueSeparator" to intArrayOf(0xFFE7E7E8.toInt(), 0xFFE7E7E8.toInt(), 0xFFE7E7E8.toInt(), 0xFFE7E7E8.toInt(), 0xFF2A2A2C.toInt(), 0xFF2A2A2C.toInt(), 0xFF2A2A2C.toInt(), 0xFF2A2A2C.toInt()),
    "systemBackground" to intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF1C1C1E.toInt(), 0xFF000000.toInt(), 0xFF242426.toInt()),
    "secondarySystemBackground" to intArrayOf(0xFFF2F2F7.toInt(), 0xFFF2F2F7.toInt(), 0xFFEBEBF0.toInt(), 0xFFEBEBF0.toInt(), 0xFF1C1C1E.toInt(), 0xFF2C2C2E.toInt(), 0xFF242426.toInt(), 0xFF363638.toInt()),
    "tertiarySystemBackground" to intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF2C2C2E.toInt(), 0xFF3A3A3C.toInt(), 0xFF363638.toInt(), 0xFF444446.toInt()),
    "systemGroupedBackground" to intArrayOf(0xFFF2F2F7.toInt(), 0xFFF2F2F7.toInt(), 0xFFEBEBF0.toInt(), 0xFFEBEBF0.toInt(), 0xFF000000.toInt(), 0xFF1C1C1E.toInt(), 0xFF000000.toInt(), 0xFF242426.toInt()),
    "secondarySystemGroupedBackground" to intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF1C1C1E.toInt(), 0xFF2C2C2E.toInt(), 0xFF242426.toInt(), 0xFF363638.toInt()),
    "tertiarySystemGroupedBackground" to intArrayOf(0xFFF2F2F7.toInt(), 0xFFF2F2F7.toInt(), 0xFFEBEBF0.toInt(), 0xFFEBEBF0.toInt(), 0xFF2C2C2E.toInt(), 0xFF3A3A3C.toInt(), 0xFF363638.toInt(), 0xFF444446.toInt()),
    "systemFill" to intArrayOf(0x33787880.toInt(), 0x33787880.toInt(), 0x47787880.toInt(), 0x47787880.toInt(), 0x5C787880.toInt(), 0x5C787880.toInt(), 0x70787880.toInt(), 0x70787880.toInt()),
    "secondarySystemFill" to intArrayOf(0x29787880.toInt(), 0x29787880.toInt(), 0x3D787880.toInt(), 0x3D787880.toInt(), 0x52787880.toInt(), 0x52787880.toInt(), 0x66787880.toInt(), 0x66787880.toInt()),
    "tertiarySystemFill" to intArrayOf(0x1F767680.toInt(), 0x1F767680.toInt(), 0x33767680.toInt(), 0x33767680.toInt(), 0x3D767680.toInt(), 0x3D767680.toInt(), 0x52767680.toInt(), 0x52767680.toInt()),
    "quaternarySystemFill" to intArrayOf(0x14747480.toInt(), 0x14747480.toInt(), 0x29747480.toInt(), 0x29747480.toInt(), 0x2E767680.toInt(), 0x2E767680.toInt(), 0x42767680.toInt(), 0x42767680.toInt()),
    "lightText" to intArrayOf(0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x99FFFFFF.toInt()),
    "darkText" to intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()),
    "tintColor" to intArrayOf(0xFF0088FF.toInt(), 0xFF0088FF.toInt(), 0xFF1E6EF4.toInt(), 0xFF1E6EF4.toInt(), 0xFF0091FF.toInt(), 0xFF0091FF.toInt(), 0xFF5CB8FF.toInt(), 0xFF5CB8FF.toInt()),
    "groupTableViewBackground" to intArrayOf(0xFFF2F2F7.toInt(), 0xFFF2F2F7.toInt(), 0xFFEBEBF0.toInt(), 0xFFEBEBF0.toInt(), 0xFF000000.toInt(), 0xFF1C1C1E.toInt(), 0xFF000000.toInt(), 0xFF242426.toInt()),
    "viewFlipsideBackground" to intArrayOf(0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt(), 0xFF1F2124.toInt()),
    "scrollViewTexturedBackground" to intArrayOf(0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt(), 0xFF6F7179.toInt()),
    "underPageBackground" to intArrayOf(0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt(), 0xFFB5B7BD.toInt()),
    "UIView.resolvedDefaultTintColor" to intArrayOf(0xFF0088FF.toInt(), 0xFF0088FF.toInt(), 0xFF1E6EF4.toInt(), 0xFF1E6EF4.toInt(), 0xFF0091FF.toInt(), 0xFF0091FF.toInt(), 0xFF5CB8FF.toInt(), 0xFF5CB8FF.toInt()),
)

@Composable
@ReadOnlyComposable
private fun isUIColorDark(): Boolean = when (LocalUIUserInterfaceStyle.current) {
    UIUserInterfaceStyle.Automatic -> isGlassDark()
    UIUserInterfaceStyle.Light -> false
    UIUserInterfaceStyle.Dark -> true
}

@Composable
@ReadOnlyComposable
private fun traitColor(name: String): Color {
    val index =
        (if (isUIColorDark()) 4 else 0) +
            (if (LocalUIAccessibilityContrast.current) 2 else 0) +
            (if (LocalUIUserInterfaceLevel.current == UIUserInterfaceLevel.Elevated) 1 else 0)
    return Color(traitColorTable.getValue(name)[index])
}

@Immutable
data class UIDynamicColor(
    val light: Color,
    val dark: Color,
    val lightHighContrast: Color = light,
    val darkHighContrast: Color = dark,
) {
    @Composable
    @ReadOnlyComposable
    fun resolve(): Color = resolveForTraits(
        isDark = isUIColorDark(),
        highContrast = LocalUIAccessibilityContrast.current,
    )

    internal fun resolveForTraits(isDark: Boolean, highContrast: Boolean): Color = when {
        isDark && highContrast -> darkHighContrast
        isDark -> dark
        highContrast -> lightHighContrast
        else -> light
    }
}

object UIColor {
    val colorNames: List<String> = listOf("black",
        "darkGray",
        "lightGray",
        "white",
        "gray",
        "red",
        "green",
        "blue",
        "cyan",
        "yellow",
        "magenta",
        "orange",
        "purple",
        "brown",
        "clear",
        "systemRed",
        "systemOrange",
        "systemYellow",
        "systemGreen",
        "systemMint",
        "systemTeal",
        "systemCyan",
        "systemBlue",
        "systemIndigo",
        "systemPurple",
        "systemPink",
        "systemBrown",
        "systemGray",
        "systemGray2",
        "systemGray3",
        "systemGray4",
        "systemGray5",
        "systemGray6",
        "label",
        "secondaryLabel",
        "tertiaryLabel",
        "quaternaryLabel",
        "placeholderText",
        "link",
        "separator",
        "opaqueSeparator",
        "systemBackground",
        "secondarySystemBackground",
        "tertiarySystemBackground",
        "systemGroupedBackground",
        "secondarySystemGroupedBackground",
        "tertiarySystemGroupedBackground",
        "systemFill",
        "secondarySystemFill",
        "tertiarySystemFill",
        "quaternarySystemFill",
        "lightText",
        "darkText",
        "tintColor",
        "groupTableViewBackground",
        "viewFlipsideBackground",
        "scrollViewTexturedBackground",
        "underPageBackground",
        "UIView.resolvedDefaultTintColor")

    val black: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("black")

    val darkGray: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("darkGray")

    val lightGray: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("lightGray")

    val white: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("white")

    val gray: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("gray")

    val red: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("red")

    val green: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("green")

    val blue: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("blue")

    val cyan: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("cyan")

    val yellow: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("yellow")

    val magenta: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("magenta")

    val orange: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("orange")

    val purple: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("purple")

    val brown: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("brown")

    val clear: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("clear")

    val systemRed: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemRed")

    val systemOrange: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemOrange")

    val systemYellow: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemYellow")

    val systemGreen: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGreen")

    val systemMint: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemMint")

    val systemTeal: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemTeal")

    val systemCyan: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemCyan")

    val systemBlue: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemBlue")

    val systemIndigo: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemIndigo")

    val systemPurple: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemPurple")

    val systemPink: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemPink")

    val systemBrown: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemBrown")

    val systemGray: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray")

    val systemGray2: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray2")

    val systemGray3: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray3")

    val systemGray4: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray4")

    val systemGray5: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray5")

    val systemGray6: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGray6")

    val label: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("label")

    val secondaryLabel: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("secondaryLabel")

    val tertiaryLabel: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("tertiaryLabel")

    val quaternaryLabel: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("quaternaryLabel")

    val placeholderText: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("placeholderText")

    val link: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassAccent.current ?: traitColor("link")

    val separator: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("separator")

    val opaqueSeparator: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("opaqueSeparator")

    val systemBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemBackground")

    val secondarySystemBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("secondarySystemBackground")

    val tertiarySystemBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("tertiarySystemBackground")

    val systemGroupedBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemGroupedBackground")

    val secondarySystemGroupedBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("secondarySystemGroupedBackground")

    val tertiarySystemGroupedBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("tertiarySystemGroupedBackground")

    val systemFill: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("systemFill")

    val secondarySystemFill: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("secondarySystemFill")

    val tertiarySystemFill: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("tertiarySystemFill")

    val quaternarySystemFill: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("quaternarySystemFill")

    val lightText: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("lightText")

    val darkText: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("darkText")

    val tintColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassAccent.current ?: traitColor("tintColor")

    val groupTableViewBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("groupTableViewBackground")

    val viewFlipsideBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("viewFlipsideBackground")

    val scrollViewTexturedBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("scrollViewTexturedBackground")

    val underPageBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("underPageBackground")

    val resolvedDefaultTintColor: Color
        @Composable
        @ReadOnlyComposable
        get() = traitColor("UIView.resolvedDefaultTintColor")

    fun dynamic(
        light: Color,
        dark: Color,
        lightHighContrast: Color = light,
        darkHighContrast: Color = dark,
    ): UIDynamicColor = UIDynamicColor(light, dark, lightHighContrast, darkHighContrast)

    @Composable
    @ReadOnlyComposable
    fun color(name: String): Color = when (name) {
        "tintColor" -> tintColor
        "link" -> link
        "UIView.resolvedDefaultTintColor" -> resolvedDefaultTintColor
        else -> traitColor(name)
    }
}

internal fun dimTintColor(color: Color): Color {
    fun linear(channel: Float): Float {
        val value = channel.coerceIn(0f, 1f)
        return if (value <= 0.04045f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)
    }

    fun encoded(channel: Float): Float =
        if (channel <= 0.0031308f) channel * 12.92f else 1.055f * channel.pow(1f / 2.4f) - 0.055f

    val luminance = 0.2126f * linear(color.red) +
        0.7152f * linear(color.green) +
        0.0722f * linear(color.blue)
    val gray = encoded(luminance).coerceIn(0f, 1f)
    return Color(gray, gray, gray, color.alpha, color.colorSpace)
}

@Composable
fun UIView(
    tintColor: Color = Color.Unspecified,
    tintAdjustmentMode: UIViewTintAdjustmentMode = UIViewTintAdjustmentMode.Automatic,
    content: @Composable () -> Unit,
) {
    val inheritedTint = if (tintColor.isSpecified) {
        tintColor
    } else {
        LocalUIViewBaseTint.current ?: LocalGlassAccent.current ?: UIColor.systemBlue
    }
    val inheritedMode = LocalUIViewTintAdjustmentMode.current
    val resolvedMode = if (tintAdjustmentMode == UIViewTintAdjustmentMode.Automatic) {
        inheritedMode
    } else {
        tintAdjustmentMode
    }
    val isDimmed = resolvedMode == UIViewTintAdjustmentMode.Dimmed ||
        (resolvedMode == UIViewTintAdjustmentMode.Automatic && LocalUIViewAutomaticTintDimmed.current)
    val targetTint = if (isDimmed) dimTintColor(inheritedTint) else inheritedTint
    val tint = animateColorAsState(targetTint, animationSpec = tween(250), label = "UIView tint").value

    CompositionLocalProvider(
        LocalGlassAccent provides tint,
        LocalUIViewBaseTint provides inheritedTint,
        LocalUIViewTintAdjustmentMode provides resolvedMode,
        LocalUIViewAutomaticTintDimmed provides isDimmed,
        content = content,
    )
}
