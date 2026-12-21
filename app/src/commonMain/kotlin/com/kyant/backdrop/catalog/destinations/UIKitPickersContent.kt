package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.uikit.UICalendarDecoration
import com.kyant.backdrop.uikit.UICalendarSelection
import com.kyant.backdrop.uikit.UICalendarView
import com.kyant.backdrop.uikit.UIDate
import com.kyant.backdrop.uikit.UIDatePicker
import com.kyant.backdrop.uikit.UIDatePickerMode
import com.kyant.backdrop.uikit.UIDatePickerStyle
import com.kyant.backdrop.uikit.UIColorWell
import com.kyant.backdrop.uikit.UINavigationScaffold
import com.kyant.backdrop.uikit.UIPickerView
import com.kyant.backdrop.uikit.UITableView
import com.kyant.backdrop.uikit.UITextField
import com.kyant.backdrop.uikit.UITextFieldBorderStyle
import com.kyant.backdrop.uikit.UITextFieldViewMode
import com.kyant.backdrop.uikit.UITextView
import glass.app.generated.resources.Res
import glass.app.generated.resources.wallpaper_light
import org.jetbrains.compose.resources.painterResource

@Composable
fun UIKitPickersContent(onBack: () -> Unit = {}) {
    val initialDate = UIDate(2026, 12, 21, 14, 28)
    val accentColor = GlassColors.accent()
    val redColor = GlassColors.red()
    var date by remember { mutableStateOf(initialDate) }
    var dateOnly by remember { mutableStateOf(initialDate) }
    var timeOnly by remember { mutableStateOf(initialDate) }
    var countdown by remember { mutableStateOf(2 * 3600 + 28 * 60) }
    var oneComponentRow by remember { mutableStateOf(1) }
    var twoComponentRows by remember { mutableStateOf(listOf(11, 0)) }
    var threeComponentRows by remember { mutableStateOf(listOf(11, 20, 126)) }
    var visibleMonth by remember { mutableStateOf(UIDate(2026, 12, 1)) }
    var singleSelection by remember { mutableStateOf<UICalendarSelection>(UICalendarSelection.SingleDate(UIDate(2026, 12, 21))) }
    var multiSelection by remember {
        mutableStateOf<UICalendarSelection>(
            UICalendarSelection.MultiDate(setOf(UIDate(2026, 12, 18), UIDate(2026, 12, 22))),
        )
    }
    var selectedColor by remember { mutableStateOf(Color(0xFF0A84FF)) }
    var selectedColorWithoutAlpha by remember { mutableStateOf(Color(0xFF34C759)) }
    var note by remember { mutableStateOf("") }
    var clearNever by remember { mutableStateOf("Never") }
    var fieldText by remember { mutableStateOf("Clear while editing") }
    var clearUnless by remember { mutableStateOf("Unless editing") }
    var clearAlways by remember { mutableStateOf("Always visible") }
    var leftIconText by remember { mutableStateOf("Search") }
    var rightIconText by remember { mutableStateOf("") }
    var passwordText by remember { mutableStateOf("Secret text") }
    var disabledText by remember { mutableStateOf("Disabled field") }

    UINavigationScaffold(
        title = "UIKit Pickers",
        onBack = onBack,
        background = {
            Image(
                painter = painterResource(Res.drawable.wallpaper_light),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (isGlassDark()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
            }
        },
    ) { contentPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UITableView {
                section(header = "UIDatePicker · .compact · .dateAndTime") {
                    cell(
                        "Date/time",
                        accessoryView = {
                            UIDatePicker(
                                date = date,
                                onDateChange = { date = it },
                                datePickerMode = UIDatePickerMode.DateAndTime,
                                preferredDatePickerStyle = UIDatePickerStyle.Compact,
                            )
                        },
                    )
                }
                section(header = "UIDatePicker · .compact · .date") {
                    cell(
                        "Date",
                        accessoryView = {
                            UIDatePicker(
                                date = dateOnly,
                                onDateChange = { dateOnly = it },
                                datePickerMode = UIDatePickerMode.Date,
                                preferredDatePickerStyle = UIDatePickerStyle.Compact,
                            )
                        },
                    )
                }
                section(header = "UIDatePicker · .compact · .time") {
                    cell(
                        "Time",
                        accessoryView = {
                            UIDatePicker(
                                date = timeOnly,
                                onDateChange = { timeOnly = it },
                                datePickerMode = UIDatePickerMode.Time,
                                preferredDatePickerStyle = UIDatePickerStyle.Compact,
                            )
                        },
                    )
                }

                section(header = "UIDatePicker · .inline · .date") {
                    custom {
                        PickerDemoBlock("Inline Date") {
                            UIDatePicker(
                                date = dateOnly,
                                onDateChange = { dateOnly = it },
                                datePickerMode = UIDatePickerMode.Date,
                                preferredDatePickerStyle = UIDatePickerStyle.Inline,
                                minimumDate = UIDate(2026, 12, 4),
                                maximumDate = UIDate(2027, 1, 15),
                            )
                        }
                    }
                }
                section(header = "UIDatePicker · .inline · .dateAndTime") {
                    custom {
                        PickerDemoBlock("Inline Date & Time") {
                            UIDatePicker(
                                date = date,
                                onDateChange = { date = it },
                                datePickerMode = UIDatePickerMode.DateAndTime,
                                preferredDatePickerStyle = UIDatePickerStyle.Inline,
                            )
                        }
                    }
                }

                section(header = "UIDatePicker · .wheels · .date") {
                    custom {
                        PickerDemoBlock("Date — Month / Day / Year") {
                            UIDatePicker(
                                date = dateOnly,
                                onDateChange = { dateOnly = it },
                                datePickerMode = UIDatePickerMode.Date,
                                preferredDatePickerStyle = UIDatePickerStyle.Wheels,
                            )
                        }
                    }
                }
                section(header = "UIDatePicker · .wheels · .time") {
                    custom {
                        PickerDemoBlock("Time — Hour / Minute / AM–PM") {
                            UIDatePicker(
                                date = timeOnly,
                                onDateChange = { timeOnly = it },
                                datePickerMode = UIDatePickerMode.Time,
                                preferredDatePickerStyle = UIDatePickerStyle.Wheels,
                                minuteInterval = 5,
                            )
                        }
                    }
                }
                section(header = "UIDatePicker · .wheels · .dateAndTime") {
                    custom {
                        PickerDemoBlock("Date & Time") {
                            UIDatePicker(
                                date = date,
                                onDateChange = { date = it },
                                datePickerMode = UIDatePickerMode.DateAndTime,
                                preferredDatePickerStyle = UIDatePickerStyle.Wheels,
                                minuteInterval = 5,
                            )
                        }
                    }
                }

                section(header = "UIDatePicker · .countDownTimer") {
                    custom {
                        PickerDemoBlock("Duration") {
                            UIDatePicker(
                                countDownDuration = countdown,
                                onCountDownDurationChange = { countdown = it },
                                minuteInterval = 5,
                            )
                        }
                    }
                }

                section(header = "UIPickerView · 1 / 2 / 3 components") {
                    custom {
                        PickerDemoBlock("One component") {
                            UIPickerView(
                                components = listOf(listOf("Red", "Orange", "Yellow", "Green", "Blue", "Violet")),
                                selectedRows = listOf(oneComponentRow),
                                onSelectRow = { _, row -> oneComponentRow = row },
                            )
                        }
                    }
                    custom {
                        PickerDemoBlock("Two components") {
                            UIPickerView(
                                components = listOf(
                                    listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
                                    listOf("2025", "2026", "2027", "2028"),
                                ),
                                selectedRows = twoComponentRows,
                                onSelectRow = { component, row ->
                                    twoComponentRows = twoComponentRows.toMutableList().also { it[component] = row }
                                },
                            )
                        }
                    }
                    custom {
                        PickerDemoBlock("Three components") {
                            UIPickerView(
                                components = listOf(
                                    listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
                                    (1..31).map(Int::toString),
                                    (1900..2100).map(Int::toString),
                                ),
                                selectedRows = threeComponentRows,
                                onSelectRow = { component, row ->
                                    threeComponentRows = threeComponentRows.toMutableList().also { it[component] = row }
                                },
                            )
                        }
                    }
                }

                section(header = "UICalendarView · single selection") {
                    custom {
                        UICalendarView(
                            selection = singleSelection,
                            onSelectionChange = { singleSelection = it },
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            visibleMonth = visibleMonth,
                            onVisibleMonthChange = { visibleMonth = it },
                            today = UIDate(2026, 12, 15),
                            tintColor = accentColor,
                        )
                    }
                }

                section(header = "UICalendarView · multi selection") {
                    custom {
                        UICalendarView(
                            selection = multiSelection,
                            onSelectionChange = { multiSelection = it },
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            visibleMonth = visibleMonth,
                            onVisibleMonthChange = { visibleMonth = it },
                            today = UIDate(2026, 12, 15),
                        )
                    }
                }

                section(header = "UICalendarView · decorations") {
                    custom {
                        UICalendarView(
                            selection = UICalendarSelection.SingleDate(UIDate(2026, 12, 21)),
                            onSelectionChange = {},
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            visibleMonth = visibleMonth,
                            onVisibleMonthChange = { visibleMonth = it },
                            today = UIDate(2026, 12, 15),
                            decorations = { day ->
                                when (day.day) {
                                    3 -> UICalendarDecoration.Default()
                                    9 -> UICalendarDecoration.Default(
                                        color = redColor,
                                        size = UICalendarDecoration.Size.Large,
                                    )
                                    16 -> UICalendarDecoration.Image(GlassIcons.Star, accentColor)
                                    else -> null
                                }
                            },
                        )
                    }
                }

                section(header = "UIColorWell") {
                    cell(
                        "Supports alpha",
                        accessoryView = {
                            UIColorWell(
                                selectedColor = selectedColor,
                                onColorChange = { selectedColor = it },
                            )
                        },
                    )
                    cell(
                        "Opaque colors only",
                        accessoryView = {
                            UIColorWell(
                                selectedColor = selectedColorWithoutAlpha,
                                onColorChange = { selectedColorWithoutAlpha = it },
                                supportsAlpha = false,
                            )
                        },
                    )
                }

                section(header = "UITextView") {
                    custom {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            BasicText(
                                "Editable multi-line text with a placeholder",
                                style = TextStyle(GlassColors.secondaryLabel(), 13.sp),
                            )
                            Spacer(Modifier.size(8.dp))
                            UITextView(
                                text = note,
                                onTextChange = { note = it },
                                placeholder = "Write a note…",
                                minHeight = 140.dp,
                            )
                        }
                    }
                }

                section(header = "UITextField · borderStyle") {
                    custom {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UITextField("", {}, "None", borderStyle = UITextFieldBorderStyle.None)
                            UITextField("", {}, "Line", borderStyle = UITextFieldBorderStyle.Line)
                            UITextField("", {}, "Bezel", borderStyle = UITextFieldBorderStyle.Bezel)
                            UITextField("", {}, "Rounded Rect")
                        }
                    }
                }

                section(header = "UITextField · clearButtonMode") {
                    custom {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UITextField(
                                clearNever,
                                { clearNever = it },
                                "Never",
                                clearButtonMode = UITextFieldViewMode.Never,
                            )
                            UITextField(
                                fieldText,
                                { fieldText = it },
                                "While editing",
                                clearButtonMode = UITextFieldViewMode.WhileEditing,
                            )
                            UITextField(
                                clearUnless,
                                { clearUnless = it },
                                "Unless editing",
                                clearButtonMode = UITextFieldViewMode.UnlessEditing,
                            )
                            UITextField(
                                clearAlways,
                                { clearAlways = it },
                                "Always",
                                clearButtonMode = UITextFieldViewMode.Always,
                            )
                        }
                    }
                }

                section(header = "UITextField · secure / leftView / rightView / disabled") {
                    custom {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UITextField(
                                passwordText,
                                { passwordText = it },
                                "Password",
                                isSecureTextEntry = true,
                            )
                            UITextField(leftIconText, { leftIconText = it }, "Search", leftView = GlassIcons.Search)
                            UITextField(
                                rightIconText,
                                { rightIconText = it },
                                "Right view",
                                rightView = GlassIcons.XmarkCircleFill,
                            )
                            UITextField(disabledText, { disabledText = it }, "Disabled", enabled = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerDemoBlock(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicText(title, style = TextStyle(GlassColors.secondaryLabel(), 13.sp, FontWeight.Medium))
        content()
    }
}
