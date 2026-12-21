package com.kyant.backdrop.uikit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

enum class UISliderStyle { Default, Thumbless }

data class UISliderTrackConfiguration(
    val numberOfTicks: Int = 0,
    val neutralValue: Float? = null,
    val allowsTickValuesOnly: Boolean = true,
    val enabledRange: ClosedFloatingPointRange<Float>? = null,
)

enum class UIPageControlBackgroundStyle { Automatic, Prominent, Minimal }

class UIPageControlTimerProgress(
    val preferredDuration: Duration = 5.seconds,
    isPaused: Boolean = false,
) {
    var isPaused by mutableStateOf(isPaused)
}

enum class UIProgressViewStyle { Default, Bar }

data class UISegmentedControlSegment(
    val title: String? = null,
    val image: ImageVector? = null,
    val accessibilityLabel: String? = title,
    val enabled: Boolean = true,
)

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
    enabled: Boolean = true,
) {
    val currentIsOn by rememberUpdatedState(isOn)
    val readState = remember { { currentIsOn } }
    val thumbColor = thumbTintColor.takeIf { it.isSpecified } ?: Color.White
    val resolvedOnTintColor = onTintColor.takeIf { it.isSpecified } ?: GlassColors.accent()
    LiquidToggle(
        selected = readState,
        onSelect = onValueChange,
        backdrop = backdrop,
        modifier = modifier,
        thumbColor = thumbColor,
        enabled = enabled,
        onTintColor = resolvedOnTintColor,
    )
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
    enabled: Boolean = true,
    maximumTrackTintColor: Color = Color.Unspecified,
    thumbTintColor: Color = Color.Unspecified,
    sliderStyle: UISliderStyle = UISliderStyle.Default,
    trackConfiguration: UISliderTrackConfiguration? = null,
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
                    enabled = enabled,
                    minimumTrackTintColor = minimumTrackTintColor,
                    maximumTrackTintColor = maximumTrackTintColor,
                    thumbTintColor = thumbTintColor,
                    thumbless = sliderStyle == UISliderStyle.Thumbless,
                    numberOfTicks = trackConfiguration?.numberOfTicks ?: 0,
                    neutralValue = trackConfiguration?.neutralValue,
                    allowsTickValuesOnly = trackConfiguration?.allowsTickValuesOnly ?: true,
                    enabledRange = trackConfiguration?.enabledRange,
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
                enabled = enabled,
                minimumTrackTintColor = minimumTrackTintColor,
                maximumTrackTintColor = maximumTrackTintColor,
                thumbTintColor = thumbTintColor,
                thumbless = sliderStyle == UISliderStyle.Thumbless,
                numberOfTicks = trackConfiguration?.numberOfTicks ?: 0,
                neutralValue = trackConfiguration?.neutralValue,
                allowsTickValuesOnly = trackConfiguration?.allowsTickValuesOnly ?: true,
                enabledRange = trackConfiguration?.enabledRange,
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
    enabledSegments: Set<Int>? = null,
    selectedSegmentTintColor: Color = Color.Unspecified,
    titleColor: Color = Color.Unspecified,
    selectedTitleColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
) {
    val segments = remember(items, enabledSegments) {
        items.mapIndexed { index, title ->
            SegmentItem(title = title, enabled = enabledSegments?.contains(index) ?: true)
        }
    }
    LiquidSegmentedControl(
        segments = segments,
        selectedIndex = selectedSegmentIndex,
        onSelect = onSegmentSelected,
        modifier = modifier,
        momentary = isMomentary,
        sizing = if (apportionsSegmentWidthsByContent) SegmentSizing.ByContent else SegmentSizing.Equal,
        backdrop = backdrop,
        selectedSegmentTintColor = selectedSegmentTintColor,
        titleColor = titleColor,
        selectedTitleColor = selectedTitleColor,
        backgroundColor = backgroundColor,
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
    enabledSegments: Set<Int>? = null,
    selectedSegmentTintColor: Color = Color.Unspecified,
    titleColor: Color = Color.Unspecified,
    selectedTitleColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
) {
    val painters = icons.map { (vec, label) -> rememberVectorPainter(vec) to label }
    val segments = remember(painters, enabledSegments) {
        painters.mapIndexed { index, (painter, label) ->
            SegmentItem(
                image = painter,
                contentDescription = label,
                enabled = enabledSegments?.contains(index) ?: true,
            )
        }
    }
    LiquidSegmentedControl(
        segments = segments,
        selectedIndex = selectedSegmentIndex,
        onSelect = onSegmentSelected,
        modifier = modifier,
        momentary = isMomentary,
        backdrop = backdrop,
        selectedSegmentTintColor = selectedSegmentTintColor,
        titleColor = titleColor,
        selectedTitleColor = selectedTitleColor,
        backgroundColor = backgroundColor,
    )
}

@kotlin.jvm.JvmName("UISegmentedControlMixed")
@Composable
fun UISegmentedControl(
    items: List<UISegmentedControlSegment>,
    selectedSegmentIndex: Int?,
    onSegmentSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isMomentary: Boolean = false,
    backdrop: Backdrop? = LocalGlassBackdrop.current,
    enabledSegments: Set<Int>? = null,
    selectedSegmentTintColor: Color = Color.Unspecified,
    titleColor: Color = Color.Unspecified,
    selectedTitleColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
) {
    val segments = items.mapIndexed { index, item ->
        SegmentItem(
            title = item.title,
            image = item.image?.let { rememberVectorPainter(it) },
            contentDescription = item.accessibilityLabel,
            enabled = item.enabled && (enabledSegments?.contains(index) ?: true),
        )
    }
    LiquidSegmentedControl(
        segments = segments,
        selectedIndex = selectedSegmentIndex,
        onSelect = onSegmentSelected,
        modifier = modifier,
        momentary = isMomentary,
        backdrop = backdrop,
        selectedSegmentTintColor = selectedSegmentTintColor,
        titleColor = titleColor,
        selectedTitleColor = selectedTitleColor,
        backgroundColor = backgroundColor,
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
    enabled: Boolean = true,
    autorepeat: Boolean = true,
    isContinuous: Boolean = true,
    tintColor: Color = Color.Unspecified,
) {
    val resolvedTintColor = tintColor.takeIf { it.isSpecified } ?: GlassColors.accent()
    LiquidStepper(
        value = value,
        onValueChange = onValueChange,
        backdrop = backdrop,
        modifier = modifier,
        range = range,
        step = stepValue,
        wraps = wraps,
        enabled = enabled,
        autorepeat = autorepeat,
        isContinuous = isContinuous,
        tintColor = resolvedTintColor,
    )
}

/**
 * iOS 26 `UIPageControl`: interactive Liquid Glass dot scrubber sampling [LocalGlassBackdrop].
 * @param backgroundStyleProminent Deprecated compatibility alias for [UIPageControlBackgroundStyle.Prominent].
 */
@Composable
fun UIPageControl(
    numberOfPages: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hidesForSinglePage: Boolean = true,
    pageIndicatorTintColor: Color = GlassColors.secondaryLabel().copy(alpha = 0.55f),
    currentPageIndicatorTintColor: Color = GlassColors.accent(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    backgroundStyle: UIPageControlBackgroundStyle = UIPageControlBackgroundStyle.Automatic,
    preferredIndicatorImage: ImageVector? = null,
    preferredCurrentPageIndicatorImage: ImageVector? = null,
    indicatorImageForPage: ((Int) -> ImageVector?)? = null,
    progress: UIPageControlTimerProgress? = null,
) {
    if (hidesForSinglePage && numberOfPages <= 1) return
    val currentOnPageChange by rememberUpdatedState(onPageChange)
    var timerFraction by remember(progress) { mutableFloatStateOf(0f) }
    LaunchedEffect(progress, currentPage, numberOfPages) {
        timerFraction = 0f
        if (progress == null || numberOfPages <= 1) return@LaunchedEffect
        val durationNanos = progress.preferredDuration.inWholeNanoseconds.coerceAtLeast(1L)
        var elapsed = 0L
        var previousFrame = 0L
        while (true) {
            val frame = withFrameNanos { it }
            if (progress.isPaused) {
                previousFrame = frame
                continue
            }
            if (previousFrame != 0L) elapsed += frame - previousFrame
            previousFrame = frame
            timerFraction = (elapsed.toDouble() / durationNanos).toFloat().coerceIn(0f, 1f)
            if (elapsed >= durationNanos) {
                currentOnPageChange((currentPage + 1) % numberOfPages)
                return@LaunchedEffect
            }
        }
    }
    val pageIndicatorPainters = (0 until numberOfPages).map { index ->
        val image = indicatorImageForPage?.invoke(index)
            ?: if (index == currentPage) preferredCurrentPageIndicatorImage else preferredIndicatorImage
        image?.let { rememberVectorPainter(it) }
    }
    LiquidPageControl(
        pageCount = numberOfPages,
        currentPage = currentPage,
        onPageChange = onPageChange,
        backdrop = backdrop,
        modifier = modifier,
        alwaysShowPlatter = backgroundStyle == UIPageControlBackgroundStyle.Prominent,
        showPlatterOnInteraction = backgroundStyle != UIPageControlBackgroundStyle.Minimal,
        indicatorColor = pageIndicatorTintColor,
        currentIndicatorColor = currentPageIndicatorTintColor,
        indicatorPainters = pageIndicatorPainters,
        timerProgress = progress?.let { timerFraction },
    )
}

/**
 * @deprecated Use [UIPageControlBackgroundStyle] with [UIPageControl.backgroundStyle] instead.
 */
@Deprecated("Use backgroundStyle instead.")
@Composable
fun UIPageControl(
    numberOfPages: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hidesForSinglePage: Boolean = true,
    backgroundStyleProminent: Boolean,
    pageIndicatorTintColor: Color = GlassColors.secondaryLabel().copy(alpha = 0.55f),
    currentPageIndicatorTintColor: Color = GlassColors.accent(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    backgroundStyle: UIPageControlBackgroundStyle = UIPageControlBackgroundStyle.Automatic,
    preferredIndicatorImage: ImageVector? = null,
    preferredCurrentPageIndicatorImage: ImageVector? = null,
    indicatorImageForPage: ((Int) -> ImageVector?)? = null,
    progress: UIPageControlTimerProgress? = null,
) {
    UIPageControl(
        numberOfPages = numberOfPages,
        currentPage = currentPage,
        onPageChange = onPageChange,
        modifier = modifier,
        hidesForSinglePage = hidesForSinglePage,
        pageIndicatorTintColor = pageIndicatorTintColor,
        currentPageIndicatorTintColor = currentPageIndicatorTintColor,
        backdrop = backdrop,
        backgroundStyle = if (backgroundStyleProminent) {
            UIPageControlBackgroundStyle.Prominent
        } else {
            backgroundStyle
        },
        preferredIndicatorImage = preferredIndicatorImage,
        preferredCurrentPageIndicatorImage = preferredCurrentPageIndicatorImage,
        indicatorImageForPage = indicatorImageForPage,
        progress = progress,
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
    progressViewStyle: UIProgressViewStyle = UIProgressViewStyle.Default,
) {
    LiquidProgressView(
        progress = progress,
        modifier = modifier,
        tint = progressTintColor,
        trackColor = trackTintColor,
        barStyle = progressViewStyle == UIProgressViewStyle.Bar,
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
    tintColor: Color = Color.Unspecified,
    textColor: Color = Color.Unspecified,
    placeholderTextColor: Color = Color.Unspecified,
    backgroundColor: Color = Color.Unspecified,
    searchTextFieldBackgroundColor: Color = Color.Unspecified,
) {
    val resolvedTintColor = tintColor.takeIf { it.isSpecified } ?: GlassColors.accent()
    val resolvedTextColor = textColor.takeIf { it.isSpecified } ?: GlassColors.label()
    val resolvedPlaceholderColor = placeholderTextColor.takeIf { it.isSpecified } ?: UIColor.placeholderText
    val resolvedBackgroundColor = searchTextFieldBackgroundColor.takeIf { it.isSpecified } ?: backgroundColor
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
                textColor = resolvedTextColor,
                placeholderColor = resolvedPlaceholderColor,
                tintColor = resolvedTintColor,
                backgroundColor = resolvedBackgroundColor,
            )
        }
        UISearchBarStyle.Minimal -> {
            SearchFieldInline(
                query = text,
                onQueryChange = onTextChange,
                modifier = modifier,
                placeholder = placeholder,
                searchIcon = icons.search,
                textColor = resolvedTextColor,
                placeholderColor = resolvedPlaceholderColor,
                tintColor = resolvedTintColor,
                backgroundColor = resolvedBackgroundColor,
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
