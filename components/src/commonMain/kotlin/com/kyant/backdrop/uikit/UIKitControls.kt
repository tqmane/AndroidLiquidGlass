package com.kyant.backdrop.uikit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.catalog.components.ActivityIndicatorSize
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.LiquidActivityIndicator
import com.kyant.backdrop.catalog.components.LiquidCircularGauge
import com.kyant.backdrop.catalog.components.LiquidPageControl
import com.kyant.backdrop.catalog.components.LiquidProgressView
import com.kyant.backdrop.catalog.components.LiquidSearchBar
import com.kyant.backdrop.catalog.components.LiquidSearchBarIcons
import com.kyant.backdrop.catalog.components.LiquidSegmentedControl
import com.kyant.backdrop.catalog.components.LiquidSlider
import com.kyant.backdrop.catalog.components.LiquidStepper
import com.kyant.backdrop.catalog.components.LiquidToggle
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.catalog.components.SearchFieldInline
import com.kyant.backdrop.catalog.components.SegmentItem
import com.kyant.backdrop.catalog.components.SegmentSizing

/**
 * iOS 26 `UISwitch`: value-based (`isOn: Boolean`) Liquid Glass toggle that automatically samples
 * [LocalGlassBackdrop] and eliminates the manual `() -> Boolean` lambda boilerplate.
 */
@Composable
fun UISwitch(
    isOn: Boolean,
    onValueChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onTintColor: Color = Color.Unspecified,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    thumbTintColor: Color = Color.Unspecified,
) {
    val currentIsOn by rememberUpdatedState(isOn)
    val readState = remember { { currentIsOn } }
    val thumbColor = thumbTintColor.takeIf { it.isSpecified } ?: Color.White
    if (onTintColor.isSpecified) {
        CompositionLocalProvider(LocalGlassAccent provides onTintColor) {
            LiquidToggle(
                selected = readState,
                onSelect = onValueChange,
                backdrop = backdrop,
                modifier = modifier,
                thumbColor = thumbColor,
            )
        }
    } else {
        LiquidToggle(
            selected = readState,
            onSelect = onValueChange,
            backdrop = backdrop,
            modifier = modifier,
            thumbColor = thumbColor,
        )
    }
}

/**
 * iOS 26 `UISlider`: value-based (`value: Float`) Liquid Glass slider with optional leading/trailing
 * `minimumValueImage` and `maximumValueImage` icons, just like UIKit's `UISlider`.
 */
@Composable
fun UISlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    minimumValueImage: ImageVector? = null,
    maximumValueImage: ImageVector? = null,
    minimumTrackTintColor: Color = Color.Unspecified,
    backdrop: Backdrop = LocalGlassBackdrop.current,
) {
    val currentValue by rememberUpdatedState(value)
    val readValue = remember { { currentValue } }
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val threshold = (span * 0.002f).coerceAtLeast(0.0001f)

    val sliderComposable: @Composable (Modifier) -> Unit = { sliderMod ->
        if (minimumTrackTintColor.isSpecified) {
            CompositionLocalProvider(LocalGlassAccent provides minimumTrackTintColor) {
                LiquidSlider(
                    value = readValue,
                    onValueChange = onValueChange,
                    valueRange = range,
                    visibilityThreshold = threshold,
                    backdrop = backdrop,
                    modifier = sliderMod,
                )
            }
        } else {
            LiquidSlider(
                value = readValue,
                onValueChange = onValueChange,
                valueRange = range,
                visibilityThreshold = threshold,
                backdrop = backdrop,
                modifier = sliderMod,
            )
        }
    }

    if (minimumValueImage != null || maximumValueImage != null) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (minimumValueImage != null) {
                GlassIcon(minimumValueImage, GlassColors.secondaryLabel(), Modifier.size(18.dp))
            }
            sliderComposable(Modifier.weight(1f))
            if (maximumValueImage != null) {
                GlassIcon(maximumValueImage, GlassColors.secondaryLabel(), Modifier.size(20.dp))
            }
        }
    } else {
        sliderComposable(modifier)
    }
}

/**
 * iOS 26 `UISegmentedControl` accepting plain `List<String>` titles directly, sampling [LocalGlassBackdrop].
 */
@Composable
fun UISegmentedControl(
    items: List<String>,
    selectedSegmentIndex: Int?,
    onSegmentSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isMomentary: Boolean = false,
    apportionsSegmentWidthsByContent: Boolean = false,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
) {
    val segments = remember(items) { items.map { SegmentItem(title = it) } }
    LiquidSegmentedControl(
        segments = segments,
        selectedIndex = selectedSegmentIndex,
        onSelect = onSegmentSelected,
        modifier = modifier,
        momentary = isMomentary,
        sizing = if (apportionsSegmentWidthsByContent) SegmentSizing.ByContent else SegmentSizing.Equal,
        backdrop = backdrop,
    )
}

/**
 * iOS 26 `UISegmentedControl` accepting icon `ImageVector`s with accessibility labels.
 */
@Composable
fun UISegmentedControl(
    icons: List<Pair<ImageVector, String>>,
    selectedSegmentIndex: Int?,
    onSegmentSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isMomentary: Boolean = false,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
) {
    val painters = icons.map { (vec, label) -> rememberVectorPainter(vec) to label }
    val segments = remember(painters) {
        painters.map { (painter, label) -> SegmentItem(image = painter, contentDescription = label) }
    }
    LiquidSegmentedControl(
        segments = segments,
        selectedIndex = selectedSegmentIndex,
        onSelect = onSegmentSelected,
        modifier = modifier,
        momentary = isMomentary,
        backdrop = backdrop,
    )
}

/**
 * iOS 26 `UIStepper`: auto-repeating Liquid Glass stepper sampling [LocalGlassBackdrop].
 */
@Composable
fun UIStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..100,
    stepValue: Int = 1,
    wraps: Boolean = false,
    backdrop: Backdrop = LocalGlassBackdrop.current,
) {
    LiquidStepper(
        value = value,
        onValueChange = onValueChange,
        backdrop = backdrop,
        modifier = modifier,
        range = range,
        step = stepValue,
        wraps = wraps,
    )
}

/**
 * iOS 26 `UIPageControl`: interactive Liquid Glass dot scrubber sampling [LocalGlassBackdrop].
 */
@Composable
fun UIPageControl(
    numberOfPages: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hidesForSinglePage: Boolean = true,
    backgroundStyleProminent: Boolean = false,
    pageIndicatorTintColor: Color = Color.White.copy(alpha = 0.3f),
    currentPageIndicatorTintColor: Color = Color.White,
    backdrop: Backdrop = LocalGlassBackdrop.current,
) {
    if (hidesForSinglePage && numberOfPages <= 1) return
    LiquidPageControl(
        pageCount = numberOfPages,
        currentPage = currentPage,
        onPageChange = onPageChange,
        backdrop = backdrop,
        modifier = modifier,
        alwaysShowPlatter = backgroundStyleProminent,
        indicatorColor = pageIndicatorTintColor,
        currentIndicatorColor = currentPageIndicatorTintColor,
    )
}

/**
 * iOS 26 `UIProgressView`: smooth spring-animated capsule progress bar.
 */
@Composable
fun UIProgressView(
    progress: Float,
    modifier: Modifier = Modifier,
    progressTintColor: Color = GlassColors.accent(),
    trackTintColor: Color = GlassColors.fill(),
) {
    LiquidProgressView(
        progress = progress,
        modifier = modifier,
        tint = progressTintColor,
        trackColor = trackTintColor,
    )
}

/**
 * iOS `UIActivityIndicatorView`: spinning 8-spoke indicator with `hidesWhenStopped`.
 */
@Composable
fun UIActivityIndicatorView(
    modifier: Modifier = Modifier,
    isAnimating: Boolean = true,
    style: ActivityIndicatorSize = ActivityIndicatorSize.Medium,
    hidesWhenStopped: Boolean = true,
    color: Color = GlassColors.secondaryLabel(),
) {
    if (!isAnimating && hidesWhenStopped) return
    LiquidActivityIndicator(
        modifier = modifier,
        size = style,
        color = color,
    )
}

/**
 * iOS 26 `UISearchBar`: supports both the floating Liquid Glass capsule ([Style.Prominent])
 * and the inline list/header capsule ([Style.Minimal]), automatically sampling [LocalGlassBackdrop].
 */
@Composable
fun UISearchBar(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    style: UISearchBarStyle = UISearchBarStyle.Prominent,
    icons: LiquidSearchBarIcons = LiquidSearchBarIcons(),
    onSearchButtonClicked: (String) -> Unit = {},
    backdrop: Backdrop = LocalGlassBackdrop.current,
) {
    when (style) {
        UISearchBarStyle.Prominent -> {
            LiquidSearchBar(
                query = text,
                onQueryChange = onTextChange,
                backdrop = backdrop,
                modifier = modifier,
                placeholder = placeholder,
                icons = icons,
                onSearch = onSearchButtonClicked,
            )
        }
        UISearchBarStyle.Minimal -> {
            SearchFieldInline(
                query = text,
                onQueryChange = onTextChange,
                modifier = modifier,
                placeholder = placeholder,
                searchIcon = icons.search,
            )
        }
    }
}

enum class UISearchBarStyle {
    Prominent,
    Minimal,
}

/**
 * Circular capacity gauge (`UICircularGauge` / `Gauge`).
 */
@Composable
fun UICircularGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    label: String = "${(progress.coerceIn(0f, 1f) * 100).toInt()}",
    color: Color = GlassColors.label(),
) {
    LiquidCircularGauge(
        progress = progress,
        modifier = modifier,
        size = size,
        label = label,
        color = color,
    )
}
