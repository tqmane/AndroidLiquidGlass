package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.SheetDetent
import com.kyant.backdrop.uikit.LocalUIAccessibilityContrast
import com.kyant.backdrop.uikit.LocalUIUserInterfaceLevel
import com.kyant.backdrop.uikit.LocalUIUserInterfaceStyle
import com.kyant.backdrop.uikit.UIButton
import com.kyant.backdrop.uikit.UIButtonConfiguration
import com.kyant.backdrop.uikit.UIColor
import com.kyant.backdrop.uikit.UIColorWell
import com.kyant.backdrop.uikit.UIProgressView
import com.kyant.backdrop.uikit.UISegmentedControl
import com.kyant.backdrop.uikit.UISlider
import com.kyant.backdrop.uikit.UISwitch
import com.kyant.backdrop.uikit.UITextField
import com.kyant.backdrop.uikit.UIUserInterfaceLevel
import com.kyant.backdrop.uikit.UIUserInterfaceStyle
import com.kyant.backdrop.uikit.UIView
import com.kyant.backdrop.uikit.UIViewTintAdjustmentMode
import com.kyant.backdrop.uikit.UINavigationScaffold
import com.kyant.backdrop.uikit.UIAlertAction
import com.kyant.backdrop.uikit.uiAlertController

@Composable
fun UIKitColorsTintContent(
    onBack: () -> Unit = {},
    globalTintColor: Color?,
    onGlobalTintColorChange: (Color?) -> Unit,
) {
    var highContrast by remember { mutableStateOf(false) }
    var levelIndex by remember { mutableIntStateOf(0) }
    var buttonTint by remember { mutableStateOf(Color(0xFFFF2D55)) }
    var switchTint by remember { mutableStateOf(Color(0xFF34C759)) }
    var sliderTint by remember { mutableStateOf(Color(0xFFAF52DE)) }
    var fieldTint by remember { mutableStateOf(Color(0xFFFF9500)) }
    val level = if (levelIndex == 0) UIUserInterfaceLevel.Base else UIUserInterfaceLevel.Elevated
    val selectedGlobalTint = globalTintColor ?: UIColor.tintColor

    CompositionLocalProvider(
        LocalUIAccessibilityContrast provides highContrast,
        LocalUIUserInterfaceLevel provides level,
        LocalGlassAccent provides selectedGlobalTint,
    ) {
        UINavigationScaffold(
            title = "UIKit: colors & tint",
            onBack = onBack,
            tintColor = selectedGlobalTint,
        ) { contentPadding ->
            val controllerScope = this
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                ColorSection("Global tint") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText("Whole-app tint", style = TextStyle(UIColor.label, 17.sp, FontWeight.Medium))
                        Spacer(Modifier.weight(1f))
                        UIColorWell(
                            selectedColor = selectedGlobalTint,
                            onColorChange = onGlobalTintColorChange,
                            title = "Global tint",
                        )
                        BasicText(
                            if (globalTintColor == null) "System" else "Custom",
                            style = TextStyle(UIColor.secondaryLabel, 13.sp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TintPreset("Blue", UIColor.systemBlue) { onGlobalTintColorChange(null) }
                        TintPreset("Orange", Color(0xFFFF9500)) { onGlobalTintColorChange(it) }
                        TintPreset("Pink", Color(0xFFFF2D55)) { onGlobalTintColorChange(it) }
                        TintPreset("Green", Color(0xFF34C759)) { onGlobalTintColorChange(it) }
                        TintPreset("Reset", UIColor.systemBlue) { onGlobalTintColorChange(null) }
                    }
                    TintableControls()
                }

                ColorSection("Color traits") {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BasicText("Increased contrast", Modifier.weight(1f), style = TextStyle(UIColor.label, 15.sp))
                        UISwitch(isOn = highContrast, onValueChange = { highContrast = it })
                    }
                    UISegmentedControl(
                        items = listOf("Base", "Elevated"),
                        selectedSegmentIndex = levelIndex,
                        onSegmentSelected = { levelIndex = it },
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        CompositionLocalProvider(LocalUIUserInterfaceStyle provides UIUserInterfaceStyle.Light) {
                            ColorSwatchColumn("Light", highContrast, level, Modifier.weight(1f))
                        }
                        CompositionLocalProvider(LocalUIUserInterfaceStyle provides UIUserInterfaceStyle.Dark) {
                            ColorSwatchColumn("Dark", highContrast, level, Modifier.weight(1f))
                        }
                    }
                }

                ColorSection("Tint adjustment") {
                    TintModeSample("Automatic", UIViewTintAdjustmentMode.Automatic, selectedGlobalTint)
                    TintModeSample("Normal", UIViewTintAdjustmentMode.Normal, selectedGlobalTint)
                    TintModeSample("Dimmed", UIViewTintAdjustmentMode.Dimmed, selectedGlobalTint)
                    UIButton(
                        configuration = UIButtonConfiguration.glass(title = "Present automatic tint sheet"),
                        onClick = {
                            controllerScope.presentSheet(
                                title = "Automatic tint",
                                detents = listOf(SheetDetent.Medium, SheetDetent.Large),
                                containerOpacity = 0.99f,
                            ) {
                                Column(
                                    Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    UIButton(
                                        configuration = UIButtonConfiguration.plain(title = "Close"),
                                        onClick = controllerScope::dismiss,
                                    )
                                    BasicText(
                                        "The presenting view uses automatic tint adjustment",
                                        style = TextStyle(UIColor.label, 15.sp, textAlign = TextAlign.Center),
                                    )
                                }
                            }
                        },
                    )
                    UIButton(
                        configuration = UIButtonConfiguration.glass(title = "Present automatic tint alert"),
                        onClick = {
                            controllerScope.present(
                                uiAlertController("Automatic tint", "The background tint dims beneath this alert.") {
                                    addAction("OK", UIAlertAction.Style.Preferred)
                                },
                            )
                        },
                    )
                }

                ColorSection("Per-control colors") {
                    ColorControlRow("Button foreground", buttonTint, { buttonTint = it }) {
                        UIButton(
                            configuration = UIButtonConfiguration.glass(title = "Button")
                                .copy(baseForegroundColor = buttonTint),
                        )
                    }
                    ColorControlRow("Switch on tint", switchTint, { switchTint = it }) {
                        UISwitch(isOn = true, onValueChange = {}, onTintColor = switchTint)
                    }
                    ColorControlRow("Slider tint", sliderTint, { sliderTint = it }) {
                        UISlider(value = 0.68f, onValueChange = {}, minimumTrackTintColor = sliderTint)
                    }
                    ColorControlRow("Text cursor", fieldTint, { fieldTint = it }) {
                        var value by remember { mutableStateOf("Text insertion color") }
                        UITextField(
                            text = value,
                            onTextChange = { value = it },
                            placeholder = "Text insertion color",
                            tintColor = fieldTint,
                            textColor = UIColor.label,
                            placeholderTextColor = UIColor.placeholderText,
                        )
                    }
                }

                ColorSection("Dynamic UIColor") {
                    val dynamic = remember {
                        UIColor.dynamic(
                            light = Color(0xFF005BBB),
                            dark = Color(0xFF8CC8FF),
                            lightHighContrast = Color(0xFF003C82),
                            darkHighContrast = Color(0xFFB8DDFF),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ColorChip(dynamic.resolve())
                        BasicText(
                            "UIColor.dynamic(light, dark, lightHighContrast, darkHighContrast).resolve()",
                            style = TextStyle(UIColor.label, 14.sp),
                        )
                    }
                    BasicText(
                        "The color updates with appearance and increased-contrast traits.",
                        style = TextStyle(UIColor.secondaryLabel, 13.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TintableControls() {
    var isOn by remember { mutableStateOf(true) }
    var value by remember { mutableFloatStateOf(0.64f) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText("Inherited tint", style = TextStyle(UIColor.secondaryLabel, 13.sp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UISwitch(isOn = isOn, onValueChange = { isOn = it })
            UISlider(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.weight(1f),
            )
            BasicText("Link", style = TextStyle(UIColor.link, 15.sp, FontWeight.Medium))
        }
        UIProgressView(progress = value, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun TintModeSample(
    title: String,
    mode: UIViewTintAdjustmentMode,
    tint: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(title, style = TextStyle(UIColor.secondaryLabel, 13.sp, FontWeight.Medium))
        UIView(tintColor = tint, tintAdjustmentMode = mode) {
            TintableControls()
        }
    }
}

@Composable
private fun ColorControlRow(
    title: String,
    color: Color,
    onColorChange: (Color) -> Unit,
    control: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(title, Modifier.weight(1f), style = TextStyle(UIColor.label, 15.sp))
            UIColorWell(selectedColor = color, onColorChange = onColorChange, title = title)
        }
        control()
    }
}

@Composable
private fun ColorSwatchColumn(
    title: String,
    highContrast: Boolean,
    level: UIUserInterfaceLevel,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(
        LocalUIAccessibilityContrast provides highContrast,
        LocalUIUserInterfaceLevel provides level,
    ) {
        Column(
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(UIColor.systemBackground)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(title, style = TextStyle(UIColor.label, 15.sp, FontWeight.SemiBold))
            UIColor.colorNames.forEach { name ->
                ColorSwatch(name, UIColor.color(name))
            }
        }
    }
}

@Composable
private fun ColorSwatch(name: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ColorChip(color)
        BasicText(
            name,
            style = TextStyle(UIColor.label, 10.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ColorChip(color: Color) {
    Box(
        Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color)
            .border(0.5.dp, UIColor.tertiaryLabel, RoundedCornerShape(5.dp)),
    )
}

@Composable
private fun ColorSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(title, style = TextStyle(GlassColors.accent(), 17.sp, FontWeight.SemiBold))
        content()
    }
}

@Composable
private fun TintPreset(
    label: String,
    color: Color,
    onClick: (Color) -> Unit,
) {
    BasicText(
        label,
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clickable { onClick(color) }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        style = TextStyle(Color.White, 12.sp, FontWeight.Medium),
    )
}
