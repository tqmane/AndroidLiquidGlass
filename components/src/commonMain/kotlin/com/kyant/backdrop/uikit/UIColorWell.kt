package com.kyant.backdrop.uikit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LiquidSheetHeader
import com.kyant.backdrop.catalog.components.LiquidSheetScope
import com.kyant.backdrop.catalog.components.SheetDetent
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.shapes.RoundedRectangle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun UIColorWell(
    selectedColor: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Colors",
    supportsAlpha: Boolean = true,
) {
    val viewController = LocalUIViewController.current
    val ring = remember {
        Brush.sweepGradient(
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red,
            ),
        )
    }
    Box(
        modifier = modifier
            .size(28.dp)
            .clickable {
                viewController.presentColorPicker(
                    selectedColor = selectedColor,
                    onColorChange = onColorChange,
                    title = title,
                    supportsAlpha = supportsAlpha,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(ring, style = Stroke(width = 3.dp.toPx()))
        }
        Box(
            Modifier
                .size(17.dp)
                .clip(CircleShape)
                .background(selectedColor),
        )
    }
}

fun UIViewController.presentColorPicker(
    selectedColor: Color,
    onColorChange: (Color) -> Unit,
    title: String = "Colors",
    supportsAlpha: Boolean = true,
) {
    val controller = this
    presentSheet(
        title = title,
        detents = listOf(SheetDetent.Medium, SheetDetent.Large),
    ) {
        ColorPickerSheetContent(
            title = title,
            initialColor = selectedColor,
            onColorChange = onColorChange,
            supportsAlpha = supportsAlpha,
            onDismiss = controller::dismiss,
        )
    }
}

private enum class ColorPickerTab { Grid, Spectrum, Sliders }

@Composable
private fun LiquidSheetScope.ColorPickerSheetContent(
    title: String,
    initialColor: Color,
    onColorChange: (Color) -> Unit,
    supportsAlpha: Boolean,
    onDismiss: () -> Unit,
) {
    val sheetBackdrop = backdrop
    var color by remember(initialColor) {
        mutableStateOf(if (supportsAlpha) initialColor else initialColor.copy(alpha = 1f))
    }
    var tab by remember { mutableStateOf(ColorPickerTab.Grid) }
    var savedColors by remember {
        mutableStateOf(
            listOf(Color.Black, Color(0xFF0A84FF), Color(0xFF34C759), Color(0xFFFFCC00), Color(0xFFFF3B30)),
        )
    }
    var spectrumPosition by remember(color) {
        val hsv = color.toHsvComponents()
        mutableStateOf(Offset(hsv[0] / 360f, 1f - hsv[2]))
    }

    fun selectColor(value: Color) {
        color = if (supportsAlpha) value else value.copy(alpha = 1f)
        onColorChange(color)
    }

    LiquidSheetHeader(
        title = title,
        leading = {
            Box(
                Modifier.size(36.dp).clickable { },
                contentAlignment = Alignment.Center,
            ) {
                    GlassIcon(GlassIcons.Eyedropper, GlassColors.accent(), Modifier.size(18.dp))
            }
        },
        trailing = {
            Box(
                Modifier.size(36.dp).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                GlassIcon(GlassIcons.Close, GlassColors.label(), Modifier.size(18.dp))
            }
        },
    )

    Column(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        UISegmentedControl(
            items = listOf("Grid", "Spectrum", "Sliders"),
            selectedSegmentIndex = tab.ordinal,
            onSegmentSelected = { tab = ColorPickerTab.entries[it] },
            modifier = Modifier.fillMaxWidth(),
            backdrop = sheetBackdrop,
        )

        when (tab) {
            ColorPickerTab.Grid -> ColorGrid(color, ::selectColor)
            ColorPickerTab.Spectrum -> ColorSpectrum(
                color = color,
                position = spectrumPosition,
                onPositionChange = { position ->
                    spectrumPosition = position
                    selectColor(hsvToColor(position.x * 360f, 1f, 1f - position.y, color.alpha))
                },
            )

            ColorPickerTab.Sliders -> ColorSliders(
                color = color,
                onColorChange = ::selectColor,
            )
        }

        if (supportsAlpha) {
            OpacitySlider(color = color, onColorChange = ::selectColor)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GlassColors.separator()),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedRectangle(12.dp))
                    .background(color),
            )
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                savedColors.forEach { saved ->
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(saved)
                            .clickable { selectColor(saved) },
                    )
                }
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE5E5EA))
                        .clickable { savedColors = savedColors + color },
                    contentAlignment = Alignment.Center,
                ) {
                    GlassIcon(GlassIcons.Plus, Color(0xFF636366), Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

private val colorGridPalette = listOf(
    listOf(Color(0xFFFFFFFF), Color(0xFFEBEBEB), Color(0xFFD6D6D6), Color(0xFFC2C2C2), Color(0xFFADADAD), Color(0xFF999999), Color(0xFF858585), Color(0xFF707070), Color(0xFF5C5C5C), Color(0xFF474747), Color(0xFF333333), Color(0xFF000000)),
    listOf(Color(0xFF00374A), Color(0xFF011D57), Color(0xFF11053B), Color(0xFF2E063D), Color(0xFF3C071B), Color(0xFF5C0701), Color(0xFF5A1C00), Color(0xFF583300), Color(0xFF563D00), Color(0xFF666100), Color(0xFF4F5504), Color(0xFF263E0F)),
    listOf(Color(0xFF004D65), Color(0xFF012F7B), Color(0xFF1A0A52), Color(0xFF450D59), Color(0xFF551029), Color(0xFF831100), Color(0xFF7B2900), Color(0xFF7A4A00), Color(0xFF785800), Color(0xFF8D8602), Color(0xFF6F760A), Color(0xFF38571A)),
    listOf(Color(0xFF016E8F), Color(0xFF0042A9), Color(0xFF2C0977), Color(0xFF61187C), Color(0xFF791A3D), Color(0xFFB51A00), Color(0xFFAD3E00), Color(0xFFA96800), Color(0xFFA67B01), Color(0xFFC4BC00), Color(0xFF9BA50E), Color(0xFF4E7A27)),
    listOf(Color(0xFF008CB4), Color(0xFF0056D6), Color(0xFF371A94), Color(0xFF7A219E), Color(0xFF99244F), Color(0xFFE22400), Color(0xFFDA5100), Color(0xFFD38301), Color(0xFFD19D01), Color(0xFFF5EC00), Color(0xFFC3D117), Color(0xFF669D34)),
    listOf(Color(0xFF00A1D8), Color(0xFF0061FE), Color(0xFF4D22B2), Color(0xFF982ABC), Color(0xFFB92D5D), Color(0xFFFF4015), Color(0xFFFF6A00), Color(0xFFFFAB01), Color(0xFFFDC700), Color(0xFFFEFB41), Color(0xFFD9EC37), Color(0xFF76BB40)),
    listOf(Color(0xFF01C7FC), Color(0xFF3A87FE), Color(0xFF5E30EB), Color(0xFFBE38F3), Color(0xFFE63B7A), Color(0xFFFF6250), Color(0xFFFF8648), Color(0xFFFEB43F), Color(0xFFFECB3E), Color(0xFFFFF76B), Color(0xFFE4EF65), Color(0xFF96D35F)),
    listOf(Color(0xFF52D6FC), Color(0xFF74A7FF), Color(0xFF864FFE), Color(0xFFD357FE), Color(0xFFEE719E), Color(0xFFFF8C82), Color(0xFFFFA57D), Color(0xFFFFC777), Color(0xFFFFD977), Color(0xFFFFF994), Color(0xFFEAF28F), Color(0xFFB1DD8B)),
    listOf(Color(0xFF93E3FD), Color(0xFFA7C6FF), Color(0xFFB18CFE), Color(0xFFE292FE), Color(0xFFF4A4C0), Color(0xFFFFB5AF), Color(0xFFFFC5AB), Color(0xFFFFD9A8), Color(0xFFFEE4A8), Color(0xFFFFFBB9), Color(0xFFF2F7B7), Color(0xFFCDE8B5)),
    listOf(Color(0xFFCBF0FF), Color(0xFFD3E2FF), Color(0xFFD9C9FE), Color(0xFFEFCAFF), Color(0xFFF9D3E0), Color(0xFFFFDBD8), Color(0xFFFFE2D6), Color(0xFFFFECD4), Color(0xFFFFF2D5), Color(0xFFFEFCDD), Color(0xFFF7FADB), Color(0xFFDFEED4)),
)

@Composable
private fun ColorGrid(color: Color, onColorChange: (Color) -> Unit) {
    val selectedIndex = colorGridPalette.flatten().indices.minByOrNull { index ->
        val candidate = colorGridPalette[index / 12][index % 12]
        val red = color.red - candidate.red
        val green = color.green - candidate.green
        val blue = color.blue - candidate.blue
        red * red + green * green + blue * blue
    } ?: 0
    Column(
        Modifier.fillMaxWidth().height(238.dp).clip(RoundedRectangle(10.dp)),
    ) {
        repeat(10) { row ->
            Row(Modifier.weight(1f)) {
                repeat(12) { column ->
                    val cellColor = colorGridPalette[row][column].copy(alpha = color.alpha)
                    val selected = selectedIndex == row * 12 + column
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(cellColor)
                            .then(
                                if (selected) Modifier
                                    .padding(2.dp)
                                    .clip(RoundedRectangle(5.dp))
                                    .background(Color.Transparent)
                                    .borderStroke(Color.White)
                                else Modifier
                            )
                            .clickable { onColorChange(cellColor) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSpectrum(
    color: Color,
    position: Offset,
    onPositionChange: (Offset) -> Unit,
) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(188.dp)
            .clip(RoundedRectangle(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { point ->
                    onPositionChange(Offset((point.x / size.width).coerceIn(0f, 1f), (point.y / size.height).coerceIn(0f, 1f)))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { point ->
                        onPositionChange(Offset((point.x / size.width).coerceIn(0f, 1f), (point.y / size.height).coerceIn(0f, 1f)))
                    },
                ) { change, _ ->
                    change.consume()
                    onPositionChange(Offset((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f)))
                }
            },
    ) {
        val hueSteps = 180
        repeat(hueSteps) { index ->
            val left = size.width * index / hueSteps
            val right = size.width * (index + 1) / hueSteps
            drawRect(
                hsvToColor(index * 360f / (hueSteps - 1), 1f, 1f, 1f),
                Offset(left, 0f),
                Size(right - left, size.height),
            )
        }

        val shadeSteps = 128
        repeat(shadeSteps) { index ->
            val top = size.height * index / shadeSteps
            val bottom = size.height * (index + 1) / shadeSteps
            drawRect(
                Color.Black.copy(alpha = index.toFloat() / (shadeSteps - 1)),
                Offset(0f, top),
                Size(size.width, bottom - top),
            )
        }

        val center = Offset(position.x * size.width, position.y * size.height)
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = 13.dp.toPx(), center = center)
        drawCircle(color, radius = 10.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
        drawCircle(Color.White, radius = 11.dp.toPx(), center = center, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun ColorSliders(color: Color, onColorChange: (Color) -> Unit) {
    var hexText by remember(color) { mutableStateOf(color.toHexString()) }
    val channels = listOf(
        Triple("R", color.red, Color.Red),
        Triple("G", color.green, Color.Green),
        Triple("B", color.blue, Color.Blue),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        channels.forEachIndexed { index, (label, value, _) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(label, style = TextStyle(GlassColors.secondaryLabel(), 13.sp, FontWeight.SemiBold))
                ColorChannelSlider(
                    color = color,
                    channel = index,
                    value = value,
                    modifier = Modifier.weight(1f),
                    onValueChange = { newValue ->
                        onColorChange(
                            when (index) {
                                0 -> color.copy(red = newValue)
                                1 -> color.copy(green = newValue)
                                else -> color.copy(blue = newValue)
                            },
                        )
                    },
                )
                BasicText(value.toPercentString(), style = TextStyle(GlassColors.label(), 12.sp))
            }
        }
        BasicText(
            "Display P3 Hex Colour #",
            style = TextStyle(GlassColors.secondaryLabel(), 11.sp, FontWeight.SemiBold),
        )
        UITextField(
            text = hexText,
            onTextChange = { text ->
                hexText = text
                val digits = text.removePrefix("#")
                val parsed = digits.toLongOrNull(16)
                if (parsed != null && digits.length == 6) {
                    onColorChange(
                        Color(
                            red = ((parsed shr 16) and 0xFF).toInt() / 255f,
                            green = ((parsed shr 8) and 0xFF).toInt() / 255f,
                            blue = (parsed and 0xFF).toInt() / 255f,
                            alpha = color.alpha,
                        ),
                    )
                }
            },
            placeholder = "#RRGGBB",
            modifier = Modifier.fillMaxWidth(),
            borderStyle = UITextFieldBorderStyle.Line,
        )
    }
}

@Composable
private fun ColorChannelSlider(
    color: Color,
    channel: Int,
    value: Float,
    modifier: Modifier,
    onValueChange: (Float) -> Unit,
) {
    val separator = GlassColors.separator()
    val start = when (channel) {
        0 -> color.copy(red = 0f)
        1 -> color.copy(green = 0f)
        else -> color.copy(blue = 0f)
    }
    val end = when (channel) {
        0 -> color.copy(red = 1f)
        1 -> color.copy(green = 1f)
        else -> color.copy(blue = 1f)
    }
    val currentOnValueChange = rememberUpdatedState(onValueChange)
    Canvas(
        modifier
            .height(32.dp)
            .pointerInput(channel) {
                detectTapGestures { currentOnValueChange.value((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(channel) {
                detectDragGestures(
                    onDragStart = { currentOnValueChange.value((it.x / size.width).coerceIn(0f, 1f)) },
                ) { change, _ ->
                    change.consume()
                    currentOnValueChange.value((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val trackHeight = 5.dp.toPx()
        drawLine(Brush.horizontalGradient(listOf(start, end)), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), trackHeight)
        val x = value.coerceIn(0f, 1f) * size.width
        drawCircle(Color.White, 8.dp.toPx(), Offset(x, size.height / 2f))
        drawCircle(separator, 8.dp.toPx(), Offset(x, size.height / 2f), style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun OpacitySlider(color: Color, onColorChange: (Color) -> Unit) {
    val alpha = color.alpha
    var percentText by remember(alpha) { mutableStateOf((alpha * 100f).roundToInt().toString()) }
    val darkAppearance = isGlassDark()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BasicText("OPACITY", style = TextStyle(GlassColors.secondaryLabel(), 12.sp, FontWeight.SemiBold))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(
                Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(CircleShape)
                    .pointerInput(color) {
                        detectTapGestures {
                            val radius = 9.dp.toPx()
                            onColorChange(color.copy(alpha = ((it.x - radius) / (size.width - radius * 2)).coerceIn(0f, 1f)))
                        }
                    }
                    .pointerInput(color) {
                        detectDragGestures(
                            onDragStart = {
                                val radius = 9.dp.toPx()
                                onColorChange(color.copy(alpha = ((it.x - radius) / (size.width - radius * 2)).coerceIn(0f, 1f)))
                            },
                        ) { change, _ ->
                            change.consume()
                            val radius = 9.dp.toPx()
                            onColorChange(
                                color.copy(alpha = ((change.position.x - radius) / (size.width - radius * 2)).coerceIn(0f, 1f)),
                            )
                        }
                    },
            ) {
                val checker = 7.dp.toPx()
                val checkerLight = if (darkAppearance) Color(0xFF555557) else Color.White
                val checkerDark = if (darkAppearance) Color(0xFF2C2C2E) else Color(0xFFBBBBBB)
                var x = 0f
                var column = 0
                while (x < size.width) {
                    var y = 0f
                    var row = 0
                    while (y < size.height) {
                        drawRect(
                            if ((column + row) % 2 == 0) checkerLight else checkerDark,
                            topLeft = Offset(x, y),
                            size = Size(min(checker, size.width - x), min(checker, size.height - y)),
                        )
                        y += checker
                        row++
                    }
                    x += checker
                    column++
                }
                drawRoundRect(
                    Brush.horizontalGradient(listOf(color.copy(alpha = 0f), color)),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
                )
                val thumbRadius = 8.dp.toPx()
                val thumbX = thumbRadius + alpha * (size.width - thumbRadius * 2)
                drawCircle(color, thumbRadius, Offset(thumbX, size.height / 2f))
                drawCircle(Color.White, thumbRadius, Offset(thumbX, size.height / 2f), style = Stroke(2.dp.toPx()))
            }
            Row(
                modifier = Modifier
                    .width(64.dp)
                    .height(36.dp)
                    .clip(RoundedRectangle(6.dp))
                    .background(if (darkAppearance) Color(0xFF2C2C2E) else Color.White)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                BasicTextField(
                    value = percentText,
                    onValueChange = { value ->
                        percentText = value.filter(Char::isDigit).take(3)
                        percentText.toIntOrNull()?.let { onColorChange(color.copy(alpha = it.coerceIn(0, 100) / 100f)) }
                    },
                    modifier = Modifier.width(30.dp),
                    singleLine = true,
                    textStyle = TextStyle(GlassColors.label(), 14.sp, textAlign = TextAlign.End),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                BasicText("%", style = TextStyle(GlassColors.label(), 14.sp))
            }
        }
    }
}

private fun Modifier.borderStroke(color: Color): Modifier = this.then(
    Modifier.drawBehind {
        drawRoundRect(
            color,
            cornerRadius = CornerRadius(5.dp.toPx()),
            style = Stroke(width = 3.dp.toPx()),
        )
    },
)

private fun Color.toHsvComponents(): FloatArray {
    val max = max(red, max(green, blue))
    val min = min(red, min(green, blue))
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == red -> 60f * (((green - blue) / delta) % 6f)
        max == green -> 60f * ((blue - red) / delta + 2f)
        else -> 60f * ((red - green) / delta + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val saturation = if (max == 0f) 0f else delta / max
    return floatArrayOf(hue, saturation, max)
}

private fun hsvToColor(hue: Float, saturation: Float, value: Float, alpha: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val chroma = value * saturation
    val x = chroma * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = value - chroma
    val (r, g, b) = when {
        h < 60f -> Triple(chroma, x, 0f)
        h < 120f -> Triple(x, chroma, 0f)
        h < 180f -> Triple(0f, chroma, x)
        h < 240f -> Triple(0f, x, chroma)
        h < 300f -> Triple(x, 0f, chroma)
        else -> Triple(chroma, 0f, x)
    }
    return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f), alpha.coerceIn(0f, 1f))
}

private fun Color.toHexString(): String {
    fun channel(value: Float) = value.times(255f).roundToInt().coerceIn(0, 255).toString(16).uppercase().padStart(2, '0')
    return "#${channel(red)}${channel(green)}${channel(blue)}"
}

private fun Float.toPercentString(): String = "${(coerceIn(0f, 1f) * 100f).roundToInt()}%"
