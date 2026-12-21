package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.ActivityIndicatorSize
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.uikit.UIAction
import com.kyant.backdrop.uikit.UIButton
import com.kyant.backdrop.uikit.UIButtonConfiguration
import com.kyant.backdrop.uikit.NSDirectionalRectEdge
import com.kyant.backdrop.uikit.UIPageControl as UIKitUIPageControl
import com.kyant.backdrop.uikit.UIPageControlBackgroundStyle
import com.kyant.backdrop.uikit.UIPageControlTimerProgress
import com.kyant.backdrop.uikit.UIProgressView
import com.kyant.backdrop.uikit.UIProgressViewStyle
import com.kyant.backdrop.uikit.UISegmentedControl
import com.kyant.backdrop.uikit.UISegmentedControlSegment
import com.kyant.backdrop.uikit.UISlider
import com.kyant.backdrop.uikit.UISliderStyle
import com.kyant.backdrop.uikit.UISliderTrackConfiguration
import com.kyant.backdrop.uikit.UIStepper
import com.kyant.backdrop.uikit.UISwitch
import com.kyant.backdrop.uikit.UISystemButton
import com.kyant.backdrop.uikit.UISystemButtonType
import com.kyant.backdrop.uikit.UIActivityIndicatorView
import com.kyant.backdrop.uikit.UIGlassHost
import com.kyant.backdrop.uikit.UIMenu
import com.kyant.backdrop.uikit.rememberUIViewController
import kotlin.time.Duration.Companion.seconds

@Composable
fun UIKitControlsContent(onBack: () -> Unit = {}) {
    val viewController = rememberUIViewController()
    val dark = isGlassDark()
    val wallpaper = Brush.linearGradient(
        listOf(Color(0xFFB8D7FF), Color(0xFFE6C9FF), Color(0xFFFFD9BF), Color(0xFFC9F0E7)),
    )
    var sliderZero by remember { mutableFloatStateOf(0f) }
    var sliderHalf by remember { mutableFloatStateOf(0.5f) }
    var sliderFull by remember { mutableFloatStateOf(1f) }
    var tickSlider by remember { mutableFloatStateOf(0.5f) }
    var neutralSlider by remember { mutableFloatStateOf(0.72f) }
    var freeSlider by remember { mutableFloatStateOf(0.63f) }
    var rangedSlider by remember { mutableFloatStateOf(0.52f) }
    var tickNeutralSlider by remember { mutableFloatStateOf(0.68f) }
    var disabledTrackSlider by remember { mutableFloatStateOf(0.5f) }
    var thumblessSlider by remember { mutableFloatStateOf(0.38f) }
    var customSlider by remember { mutableFloatStateOf(0.64f) }
    var switchValues by remember { mutableStateOf(List(12) { it % 3 == 0 }) }
    var minStepper by remember { mutableIntStateOf(0) }
    var middleStepper by remember { mutableIntStateOf(5) }
    var maxStepper by remember { mutableIntStateOf(10) }
    var continuousStepper by remember { mutableIntStateOf(4) }
    var disabledStepper by remember { mutableIntStateOf(5) }
    var disabledMinStepper by remember { mutableIntStateOf(0) }
    var disabledMaxStepper by remember { mutableIntStateOf(10) }
    var selectedTextSegment by remember { mutableIntStateOf(0) }
    var selectedTruncatedSegment by remember { mutableIntStateOf(0) }
    var selectedApportionedSegment by remember { mutableIntStateOf(0) }
    var selectedImageSegment by remember { mutableIntStateOf(1) }
    var selectedMixedSegment by remember { mutableIntStateOf(0) }
    var pages3 by remember { mutableIntStateOf(0) }
    var pages10 by remember { mutableIntStateOf(4) }
    var pages30 by remember { mutableIntStateOf(14) }
    var pages5 by remember { mutableIntStateOf(0) }
    var timerPage by remember { mutableIntStateOf(0) }
    var timerPaused by remember { mutableStateOf(true) }
    val pageTimer = remember { UIPageControlTimerProgress(preferredDuration = 6.seconds, isPaused = true) }
    var progress by remember { mutableFloatStateOf(0.62f) }
    var selectedToggle by remember { mutableStateOf(false) }
    var popupChoice by remember { mutableStateOf("First") }
    var menuStatus by remember { mutableStateOf("Choose a menu item.") }

    UIGlassHost(
        viewController = viewController,
        background = {
            Box(Modifier.fillMaxSize().background(wallpaper))
            if (dark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)))
        },
        pageContent = {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    UIButton(
                        icon = GlassIcons.ChevronLeft,
                        contentDescription = "Back",
                        modifier = Modifier.size(42.dp),
                        onClick = onBack,
                    )
                    BasicText(
                        "UIKit: controls",
                        style = TextStyle(GlassColors.label(), 22.sp, FontWeight.SemiBold),
                    )
                }

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                        ControlSection("07 · UISlider") {
                        ControlLabel("Values and disabled state")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UISlider(value = sliderZero, onValueChange = { sliderZero = it }, modifier = Modifier.weight(1f))
                            UISlider(value = sliderHalf, onValueChange = { sliderHalf = it }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UISlider(value = sliderFull, onValueChange = { sliderFull = it }, modifier = Modifier.weight(1f))
                            UISlider(value = 0.5f, onValueChange = {}, enabled = false, modifier = Modifier.weight(1f))
                        }
                        ControlLabel("Value images · custom track and thumb tints")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UISlider(
                                value = tickSlider,
                                onValueChange = { tickSlider = it },
                                minimumValueImage = GlassIcons.Minus,
                                maximumValueImage = GlassIcons.Plus,
                                modifier = Modifier.weight(1f),
                            )
                            UISlider(
                                value = customSlider,
                                onValueChange = { customSlider = it },
                                minimumTrackTintColor = Color(0xFFFF2DCC),
                                maximumTrackTintColor = Color(0xFFFF9F0A).copy(alpha = 0.35f),
                                thumbTintColor = Color(0xFFFF3B30),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        ControlLabel("Default · thumbless")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UISlider(
                                value = thumblessSlider,
                                onValueChange = { thumblessSlider = it },
                                sliderStyle = UISliderStyle.Default,
                                modifier = Modifier.weight(1f),
                            )
                            UISlider(
                                value = thumblessSlider,
                                onValueChange = { thumblessSlider = it },
                                sliderStyle = UISliderStyle.Thumbless,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        ControlLabel("Five ticks · drag and release on a detent")
                        UISlider(
                            value = tickSlider,
                            onValueChange = { tickSlider = it },
                            range = 0f..1f,
                            trackConfiguration = UISliderTrackConfiguration(numberOfTicks = 5),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BasicText("neutralValue = 0.5", style = controlLabelStyle())
                        UISlider(
                            value = neutralSlider,
                            onValueChange = { neutralSlider = it },
                            trackConfiguration = UISliderTrackConfiguration(neutralValue = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BasicText("Five ticks + neutralValue = 0.5", style = controlLabelStyle())
                        UISlider(
                            value = tickNeutralSlider,
                            onValueChange = { tickNeutralSlider = it },
                            trackConfiguration = UISliderTrackConfiguration(numberOfTicks = 5, neutralValue = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BasicText("allowsTickValuesOnly = false · enabledRange", style = controlLabelStyle())
                        UISlider(
                            value = freeSlider,
                            onValueChange = { freeSlider = it },
                            trackConfiguration = UISliderTrackConfiguration(
                                numberOfTicks = 5,
                                allowsTickValuesOnly = false,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UISlider(
                            value = rangedSlider,
                            onValueChange = { rangedSlider = it },
                            trackConfiguration = UISliderTrackConfiguration(
                                numberOfTicks = 5,
                                enabledRange = 0.2f..0.8f,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BasicText("Disabled track configuration", style = controlLabelStyle())
                        UISlider(
                            value = disabledTrackSlider,
                            onValueChange = { disabledTrackSlider = it },
                            enabled = false,
                            trackConfiguration = UISliderTrackConfiguration(numberOfTicks = 5),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    ControlSection("12 · UISwitch") {
                        ControlLabel("Twelve interactive switches; the final row is disabled.")
                        switchValues.forEachIndexed { index, isOn ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("Switch ${index + 1}", style = controlBodyStyle())
                                UISwitch(
                                    isOn = isOn,
                                    onValueChange = { next ->
                                        switchValues = switchValues.toMutableList().also { it[index] = next }
                                    },
                                    enabled = index != 11,
                                )
                            }
                        }
                    }

                    ControlSection("13 · UIStepper") {
                        ControlLabel("Minimum · middle · maximum")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UIStepper(value = minStepper, onValueChange = { minStepper = it }, range = 0..10)
                            UIStepper(value = middleStepper, onValueChange = { middleStepper = it }, range = 0..10)
                            UIStepper(value = maxStepper, onValueChange = { maxStepper = it }, range = 0..10)
                        }
                        ControlLabel("Disabled · minimum · maximum")
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            UIStepper(value = disabledStepper, onValueChange = { disabledStepper = it }, range = 0..10, enabled = false)
                            UIStepper(value = disabledMinStepper, onValueChange = { disabledMinStepper = it }, range = 0..10)
                            UIStepper(value = disabledMaxStepper, onValueChange = { disabledMaxStepper = it }, range = 0..10)
                        }
                        ControlLabel("Autorepeat and isContinuous variants")
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            UIStepper(value = continuousStepper, onValueChange = { continuousStepper = it }, range = 0..10)
                            UIStepper(
                                value = continuousStepper,
                                onValueChange = { continuousStepper = it },
                                range = 0..10,
                                isContinuous = false,
                                autorepeat = false,
                            )
                        }
                    }

                    ControlSection("11 · UISegmentedControl") {
                        ControlLabel("Text segments · enabledSegments · selectedSegmentTintColor")
                        UISegmentedControl(
                            items = listOf("First", "Second", "Third", "Fourth", "Fifth"),
                            selectedSegmentIndex = selectedTextSegment,
                            onSegmentSelected = { selectedTextSegment = it },
                            enabledSegments = setOf(0, 1, 3, 4),
                            selectedSegmentTintColor = Color(0xFFFF9F0A),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ControlLabel("Five text segments · truncation")
                        UISegmentedControl(
                            items = listOf("Favorites", "Recent Items", "Documents", "Shared", "Browse"),
                            selectedSegmentIndex = selectedTruncatedSegment,
                            onSegmentSelected = { selectedTruncatedSegment = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ControlLabel("apportionsSegmentWidthsByContent = true")
                        UISegmentedControl(
                            items = listOf("All", "Missed", "Voicemail"),
                            selectedSegmentIndex = selectedApportionedSegment,
                            onSegmentSelected = { selectedApportionedSegment = it },
                            apportionsSegmentWidthsByContent = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ControlLabel("Icon variants: two, three and five segments.")
                        UISegmentedControl(
                            icons = listOf(
                                GlassIcons.PersonCircle to "Profile",
                                GlassIcons.Heart to "Favorites",
                            ),
                            selectedSegmentIndex = selectedImageSegment.coerceAtMost(1),
                            onSegmentSelected = { selectedImageSegment = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UISegmentedControl(
                            icons = listOf(
                                GlassIcons.Document to "Documents",
                                GlassIcons.Heart to "Favorites",
                                GlassIcons.PersonCircle to "Profile",
                            ),
                            selectedSegmentIndex = selectedImageSegment.coerceAtMost(2),
                            onSegmentSelected = { selectedImageSegment = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UISegmentedControl(
                            icons = listOf(
                                GlassIcons.Document to "Documents",
                                GlassIcons.Heart to "Favorites",
                                GlassIcons.PersonCircle to "Profile",
                                GlassIcons.Clock to "Recent",
                                GlassIcons.Ellipsis to "More",
                            ),
                            selectedSegmentIndex = selectedImageSegment.coerceAtMost(4),
                            onSegmentSelected = { selectedImageSegment = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UISegmentedControl(
                            items = listOf(
                                UISegmentedControlSegment(title = "List", image = GlassIcons.Document),
                                UISegmentedControlSegment(title = "Favorites", image = GlassIcons.Heart),
                                UISegmentedControlSegment(title = "Profile", image = GlassIcons.PersonCircle),
                            ),
                            selectedSegmentIndex = selectedMixedSegment,
                            onSegmentSelected = { selectedMixedSegment = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    ControlSection("09 · UIPageControl", gradient = true) {
                        ControlLabel("Three pages · Automatic")
                        UIPageControl(numberOfPages = 3, currentPage = pages3, onPageChange = { pages3 = it })
                        ControlLabel("Ten pages · Prominent")
                        UIPageControl(
                            numberOfPages = 10,
                            currentPage = pages10,
                            onPageChange = { pages10 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Prominent,
                        )
                        ControlLabel("Thirty pages · Minimal")
                        UIPageControl(
                            numberOfPages = 30,
                            currentPage = pages30,
                            onPageChange = { pages30 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Minimal,
                        )
                        ControlLabel("Other count and background-style combinations")
                        UIPageControl(
                            numberOfPages = 3,
                            currentPage = pages3,
                            onPageChange = { pages3 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Prominent,
                        )
                        UIPageControl(
                            numberOfPages = 10,
                            currentPage = pages10,
                            onPageChange = { pages10 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Automatic,
                        )
                        UIPageControl(
                            numberOfPages = 30,
                            currentPage = pages30,
                            onPageChange = { pages30 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Automatic,
                        )
                        UIPageControl(
                            numberOfPages = 3,
                            currentPage = pages3,
                            onPageChange = { pages3 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Minimal,
                        )
                        UIPageControl(
                            numberOfPages = 10,
                            currentPage = pages10,
                            onPageChange = { pages10 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Minimal,
                        )
                        UIPageControl(
                            numberOfPages = 30,
                            currentPage = pages30,
                            onPageChange = { pages30 = it },
                            backgroundStyle = UIPageControlBackgroundStyle.Prominent,
                        )
                        ControlLabel("Custom preferred and current-page indicators")
                        UIPageControl(
                            numberOfPages = 5,
                            currentPage = pages5,
                            onPageChange = { pages5 = it },
                            preferredIndicatorImage = GlassIcons.Document,
                            preferredCurrentPageIndicatorImage = GlassIcons.Heart,
                            indicatorImageForPage = { if (it == 2) GlassIcons.Clock else null },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            UIPageControl(
                                numberOfPages = 4,
                                currentPage = timerPage,
                                onPageChange = { timerPage = it },
                                progress = pageTimer,
                            )
                            UIButton(
                                title = if (timerPaused) "Resume timer" else "Pause timer",
                                onClick = {
                                    timerPaused = !timerPaused
                                    pageTimer.isPaused = timerPaused
                                },
                            )
                        }
                    }

                    ControlSection("10 · UIProgressView & UIActivityIndicatorView") {
                        ControlLabel("Progress value")
                        UISlider(value = progress, onValueChange = { progress = it })
                        UIProgressView(progress = progress, modifier = Modifier.fillMaxWidth())
                        UIProgressView(
                            progress = progress,
                            modifier = Modifier.fillMaxWidth(),
                            progressViewStyle = UIProgressViewStyle.Bar,
                        )
                        ControlLabel("Activity indicator · Medium and Large")
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UIActivityIndicatorView(style = ActivityIndicatorSize.Medium, color = GlassColors.accent())
                            UIActivityIndicatorView(style = ActivityIndicatorSize.Large, color = Color(0xFFFF9F0A))
                            UIActivityIndicatorView(style = ActivityIndicatorSize.Large, color = GlassColors.red())
                        }
                    }

                    val materialVariants = listOf(
                        "Plain" to UIButtonConfiguration.Material.Plain,
                        "Gray" to UIButtonConfiguration.Material.Gray,
                        "Tinted" to UIButtonConfiguration.Material.Tinted,
                        "Filled" to UIButtonConfiguration.Material.Filled,
                        "Borderless" to UIButtonConfiguration.Material.Plain,
                        "Bordered" to UIButtonConfiguration.Material.Bordered,
                        "Bordered tinted" to UIButtonConfiguration.Material.BorderedTinted,
                        "Bordered prominent" to UIButtonConfiguration.Material.BorderedProminent,
                        "Glass" to UIButtonConfiguration.Material.Glass,
                        "Prominent glass" to UIButtonConfiguration.Material.ProminentGlass,
                        "Clear glass" to UIButtonConfiguration.Material.ClearGlass,
                        "Prominent clear glass" to UIButtonConfiguration.Material.ProminentClearGlass,
                    )
                    val cornerStyles = listOf(
                        UIButtonConfiguration.CornerStyle.Fixed,
                        UIButtonConfiguration.CornerStyle.Dynamic,
                        UIButtonConfiguration.CornerStyle.Small,
                        UIButtonConfiguration.CornerStyle.Medium,
                        UIButtonConfiguration.CornerStyle.Large,
                        UIButtonConfiguration.CornerStyle.Capsule,
                    )
                    val sizes = UIButtonConfiguration.Size.values()
                    materialVariants.forEach { (title, material) ->
                        val materialName = when (title) {
                            "Bordered tinted" -> "borderedTinted"
                            "Bordered prominent" -> "borderedProminent"
                            "Prominent glass" -> "prominentGlass"
                            "Clear glass" -> "clearGlass"
                            "Prominent clear glass" -> "prominentClearGlass"
                            else -> title.lowercase()
                        }
                        val isGlass = material == UIButtonConfiguration.Material.Glass ||
                            material == UIButtonConfiguration.Material.ProminentGlass ||
                            material == UIButtonConfiguration.Material.ClearGlass ||
                            material == UIButtonConfiguration.Material.ProminentClearGlass
                        ControlSection(
                            "08 · UIButtonConfiguration · ${title.lowercase()} · size × cornerStyle",
                        ) {
                            sizes.forEach { size ->
                                val showsGlassBackdrop =
                                    isGlass && size == UIButtonConfiguration.Size.Large
                                val cardBrush = if (showsGlassBackdrop) {
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFFFF536D),
                                            Color(0xFFFF9D45),
                                            Color(0xFFE849B7),
                                            Color(0xFF7E66F8),
                                            Color(0xFF238DFF),
                                            Color(0xFF24C7C5),
                                        ),
                                    )
                                } else {
                                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                                val cardHeight =
                                    size.minHeight + (if (showsGlassBackdrop) 52.dp else 40.dp)
                                BasicText(size.name.lowercase(), style = controlLabelStyle())
                                cornerStyles.chunked(3).forEach { group ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        group.forEach { corner ->
                                            val tint = when (material) {
                                                UIButtonConfiguration.Material.Tinted,
                                                UIButtonConfiguration.Material.Filled,
                                                UIButtonConfiguration.Material.BorderedTinted,
                                                UIButtonConfiguration.Material.BorderedProminent,
                                                UIButtonConfiguration.Material.ProminentGlass,
                                                UIButtonConfiguration.Material.ProminentClearGlass -> GlassColors.accent()
                                                else -> Color.Unspecified
                                            }
                                            Column(
                                                Modifier
                                                    .weight(1f)
                                                    .height(cardHeight)
                                                    .then(
                                                        if (showsGlassBackdrop) Modifier
                                                        else Modifier
                                                            .background(cardBrush, RoundedCornerShape(14.dp))
                                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                                    ),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                val configuration = UIButtonConfiguration(
                                                    material = material,
                                                    title = "Button",
                                                    buttonSize = size,
                                                    cornerStyle = corner,
                                                    baseBackgroundColor = tint,
                                                )
                                                val metadata = @Composable {
                                                    BasicText(
                                                        "$materialName size:${size.name.lowercase()}\ncornerStyle:${corner.name.lowercase()}",
                                                        style = TextStyle(
                                                            color = if (showsGlassBackdrop) {
                                                                Color.White.copy(alpha = 0.82f)
                                                            } else {
                                                                GlassColors.secondaryLabel()
                                                            },
                                                            fontSize = 8.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            textAlign = TextAlign.Center,
                                                        ),
                                                    )
                                                }
                                                if (showsGlassBackdrop) {
                                                    val buttonBackdrop = rememberLayerBackdrop()
                                                    Box(
                                                        Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Column(
                                                            Modifier
                                                                .matchParentSize()
                                                                .layerBackdrop(buttonBackdrop)
                                                                .background(cardBrush, RoundedCornerShape(14.dp))
                                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.SpaceBetween,
                                                        ) {
                                                            metadata()
                                                            Box(
                                                                Modifier.fillMaxWidth().weight(1f),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                BasicText(
                                                                    "GLASS • UIKit",
                                                                    Modifier.offset(y = (-8).dp),
                                                                    style = TextStyle(
                                                                        Color.White.copy(alpha = 0.9f),
                                                                        11.sp,
                                                                        FontWeight.Bold,
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                        UIButton(
                                                            configuration = configuration,
                                                            onClick = {},
                                                            backdrop = buttonBackdrop,
                                                        )
                                                    }
                                                } else {
                                                    metadata()
                                                    UIButton(configuration = configuration, onClick = {})
                                                }
                                            }
                                        }
                                        repeat(3 - group.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ControlSection("08 · Button glass tint and content") {
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell(".filled() image:leading") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("Favorite", GlassIcons.Heart)
                                            .copy(imagePlacement = NSDirectionalRectEdge.Leading),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell(".filled() image:trailing") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("Favorite", GlassIcons.Heart)
                                            .copy(imagePlacement = NSDirectionalRectEdge.Trailing),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell(".filled() image:top") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("Favorite", GlassIcons.Heart)
                                            .copy(imagePlacement = NSDirectionalRectEdge.Top),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell(".filled() image:bottom") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("Favorite", GlassIcons.Heart)
                                            .copy(imagePlacement = NSDirectionalRectEdge.Bottom),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell(".bordered() titleAlignment:auto") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Continue")
                                            .copy(subtitle = "A second line"),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell(".bordered() titleAlignment:leading") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Continue")
                                            .copy(
                                                subtitle = "A second line",
                                                titleAlignment = UIButtonConfiguration.TitleAlignment.Leading,
                                            ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell(".bordered() titleAlignment:center") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Continue")
                                            .copy(
                                                subtitle = "A second line",
                                                titleAlignment = UIButtonConfiguration.TitleAlignment.Center,
                                            ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell(".bordered() titleAlignment:trailing") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Continue")
                                            .copy(
                                                subtitle = "A second line",
                                                titleAlignment = UIButtonConfiguration.TitleAlignment.Trailing,
                                            ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell("content:subtitle") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.tinted("Favorite")
                                            .copy(
                                                subtitle = "Saved",
                                                titleAlignment = UIButtonConfiguration.TitleAlignment.Leading,
                                            ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell("content:activityIndicator") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.tinted("Loading")
                                            .copy(showsActivityIndicator = true, subtitle = "Please wait"),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell("content:symbolOnly") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.tinted(image = GlassIcons.Heart),
                                        contentDescription = "Favorite",
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell("content:baseTints") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.tinted("Tinted", tintColor = Color(0xFFAF52DE)),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        val indicatorMenu = remember {
                            UIMenu(
                                children = listOf(
                                    UIAction("First"),
                                    UIAction("Second"),
                                ),
                            )
                        }
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell("indicator:automatic") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Indicator")
                                            .copy(indicator = UIButtonConfiguration.Indicator.Automatic),
                                        modifier = Modifier.fillMaxWidth(),
                                        menu = indicatorMenu,
                                        showsMenuAsPrimaryAction = true,
                                        changesSelectionAsPrimaryAction = true,
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell("indicator:none") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Indicator")
                                            .copy(indicator = UIButtonConfiguration.Indicator.None),
                                        modifier = Modifier.fillMaxWidth(),
                                        menu = indicatorMenu,
                                        showsMenuAsPrimaryAction = true,
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell("indicator:popup") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.bordered("Indicator")
                                            .copy(indicator = UIButtonConfiguration.Indicator.Popup),
                                        modifier = Modifier.fillMaxWidth(),
                                        menu = indicatorMenu,
                                        showsMenuAsPrimaryAction = true,
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell("state:normal · hold to highlight") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("State"),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                        )
                        ButtonDemoRow(
                            left = {
                                ButtonDemoCell("state:disabled") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.filled("State"),
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = false,
                                    )
                                }
                            },
                            right = {
                                ButtonDemoCell("state:selected") {
                                    UIButton(
                                        configuration = UIButtonConfiguration.tinted("State"),
                                        modifier = Modifier.fillMaxWidth(),
                                        isSelected = true,
                                    )
                                }
                            },
                        )
                    }

                    ControlSection("08 · Button roles and selection") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UIButton(
                                configuration = UIButtonConfiguration.glass("Primary")
                                    .copy(role = UIButtonConfiguration.Role.Primary),
                                modifier = Modifier.weight(1f),
                            )
                            UIButton(
                                configuration = UIButtonConfiguration.plain("Cancel")
                                    .copy(role = UIButtonConfiguration.Role.Cancel),
                                modifier = Modifier.weight(1f),
                            )
                            UIButton(
                                configuration = UIButtonConfiguration.plain("Delete")
                                    .copy(role = UIButtonConfiguration.Role.Destructive),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        UIButton(
                            configuration = UIButtonConfiguration.tinted("Favorite", GlassIcons.Heart),
                            isSelected = selectedToggle,
                            onSelectedChange = { selectedToggle = it },
                            changesSelectionAsPrimaryAction = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UIButton(
                                configuration = UIButtonConfiguration.plain(title = popupChoice, image = GlassIcons.ChevronUpDown)
                                    .copy(indicator = UIButtonConfiguration.Indicator.Popup),
                                menu = remember(popupChoice) {
                                    UIMenu(
                                        options = setOf(UIMenu.Option.SingleSelection),
                                        children = listOf(
                                            UIAction("First", state = if (popupChoice == "First") UIAction.State.On else UIAction.State.Off) { popupChoice = "First" },
                                            UIAction("Second", state = if (popupChoice == "Second") UIAction.State.On else UIAction.State.Off) { popupChoice = "Second" },
                                            UIAction("Third", state = if (popupChoice == "Third") UIAction.State.On else UIAction.State.Off) { popupChoice = "Third" },
                                        ),
                                    )
                                },
                                showsMenuAsPrimaryAction = true,
                                changesSelectionAsPrimaryAction = true,
                            )
                            UIButton(
                                title = "Pull-down · hold",
                                menu = remember {
                                    UIMenu(
                                        children = listOf(
                                            UIAction("Copy") { menuStatus = "Copied." },
                                            UIAction("Share") { menuStatus = "Ready to share." },
                                        ),
                                    )
                                },
                            )
                        }
                        BasicText(menuStatus, style = controlLabelStyle())
                    }

                    ControlSection("08 · Legacy system buttons") {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UISystemButton(UISystemButtonType.System, onClick = { menuStatus = "System" })
                            UISystemButton(UISystemButtonType.DetailDisclosure, onClick = { menuStatus = "Details" })
                            UISystemButton(UISystemButtonType.ContactAdd, onClick = { menuStatus = "Contact" })
                            UISystemButton(UISystemButtonType.Close, onClick = { menuStatus = "Close" })
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun UIPageControl(
    numberOfPages: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backgroundStyle: UIPageControlBackgroundStyle = UIPageControlBackgroundStyle.Automatic,
    preferredIndicatorImage: ImageVector? = null,
    preferredCurrentPageIndicatorImage: ImageVector? = null,
    indicatorImageForPage: ((Int) -> ImageVector?)? = null,
    progress: UIPageControlTimerProgress? = null,
) {
    UIKitUIPageControl(
        numberOfPages = numberOfPages,
        currentPage = currentPage,
        onPageChange = onPageChange,
        modifier = modifier,
        pageIndicatorTintColor = Color.White.copy(alpha = 0.55f),
        currentPageIndicatorTintColor = Color.White,
        backgroundStyle = backgroundStyle,
        preferredIndicatorImage = preferredIndicatorImage,
        preferredCurrentPageIndicatorImage = preferredCurrentPageIndicatorImage,
        indicatorImageForPage = indicatorImageForPage,
        progress = progress,
    )
}

@Composable
private fun ControlSection(
    title: String,
    gradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isGlassDark()
    val shape = RoundedCornerShape(22.dp)
    val fill = if (dark) Color(0xFF1C1C1E).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.78f)
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                if (gradient) {
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFF536D),
                            Color(0xFFFF9D45),
                            Color(0xFFE849B7),
                            Color(0xFF7E66F8),
                            Color(0xFF238DFF),
                            Color(0xFF24C7C5),
                        ),
                    )
                } else {
                    Brush.linearGradient(listOf(fill, fill))
                },
                shape,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = {
            BasicText(title, style = TextStyle(GlassColors.label(), 16.sp, FontWeight.SemiBold))
            content()
        },
    )
}

@Composable
private fun ControlLabel(text: String) {
    BasicText(text, style = controlLabelStyle())
}

@Composable
private fun ButtonDemoRow(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.weight(1f)) { left() }
        Box(Modifier.weight(1f)) { right() }
    }
}

@Composable
private fun ButtonDemoCell(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BasicText(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            style = controlLabelStyle().copy(textAlign = TextAlign.Center),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        content()
    }
}

@Composable
private fun controlLabelStyle() = TextStyle(GlassColors.secondaryLabel(), 12.sp)

@Composable
private fun controlBodyStyle() = TextStyle(GlassColors.label(), 14.sp)
