package com.kyant.backdrop.uikit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalWindowInfo
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Clock

@androidx.compose.runtime.Immutable
data class UIDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int = 0,
    val minute: Int = 0,
) {
    val dayOfWeek: Int
        get() = floorMod(daysFromCivil(year, month, day) + 4L, 7L).toInt()

    fun plusDays(n: Int): UIDate {
        val date = civilFromDays(daysFromCivil(year, month, day) + n)
        return copy(year = date.year, month = date.month, day = date.day)
    }

    fun plusMonths(n: Int): UIDate {
        val months = year.toLong() * 12L + month - 1L + n
        val targetYear = floorDiv(months, 12L)
        val targetMonth = (months - targetYear * 12L + 1L).toInt()
        require(targetYear in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            "Resulting year is outside the supported range"
        }
        val year = targetYear.toInt()
        return copy(
            year = year,
            month = targetMonth,
            day = minOf(day, daysInMonth(year, targetMonth)),
        )
    }

    companion object {
        fun daysInMonth(year: Int, month: Int): Int {
            require(month in 1..12) { "Month must be between 1 and 12" }
            return when (month) {
                2 -> if (isLeapYear(year)) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }
        }
    }
}

enum class UIDatePickerMode { Time, Date, DateAndTime, CountDownTimer }

enum class UIDatePickerStyle { Automatic, Compact, Inline, Wheels }

@Composable
fun UIDatePicker(
    date: UIDate,
    onDateChange: (UIDate) -> Unit,
    modifier: Modifier = Modifier,
    datePickerMode: UIDatePickerMode = UIDatePickerMode.DateAndTime,
    preferredDatePickerStyle: UIDatePickerStyle = UIDatePickerStyle.Automatic,
    minuteInterval: Int = 1,
    minimumDate: UIDate? = null,
    maximumDate: UIDate? = null,
    enabled: Boolean = true,
    firstWeekday: Int = 1,
    tintColor: Color = Color.Unspecified,
) {
    val style = if (preferredDatePickerStyle == UIDatePickerStyle.Automatic) {
        UIDatePickerStyle.Compact
    } else {
        preferredDatePickerStyle
    }
    val interval = minuteInterval.coerceIn(1, 60)

    CompositionLocalProvider(
        LocalGlassAccent provides (tintColor.takeIf { it.isSpecified } ?: LocalGlassAccent.current),
    ) {
        when {
            datePickerMode == UIDatePickerMode.CountDownTimer || style == UIDatePickerStyle.Wheels -> {
                when (datePickerMode) {
                    UIDatePickerMode.Time -> TimeWheels(date, onDateChange, interval, modifier, enabled)
                    UIDatePickerMode.Date -> DateWheels(date, onDateChange, modifier, enabled)
                    UIDatePickerMode.DateAndTime -> DateAndTimeWheels(date, onDateChange, interval, modifier, enabled)
                    UIDatePickerMode.CountDownTimer -> CountdownWheels(
                        durationSeconds = date.hour * 3600 + date.minute * 60,
                        onDurationChange = { seconds ->
                            onDateChange(date.copy(hour = seconds / 3600, minute = seconds % 3600 / 60))
                        },
                        minuteInterval = interval,
                        modifier = modifier,
                        enabled = enabled,
                    )
                }
            }

            style == UIDatePickerStyle.Inline && datePickerMode != UIDatePickerMode.Time -> {
                InlineDatePicker(
                    date = date,
                    onDateChange = onDateChange,
                    modifier = modifier,
                    dateAndTime = datePickerMode == UIDatePickerMode.DateAndTime,
                    minuteInterval = interval,
                    minimumDate = minimumDate,
                    maximumDate = maximumDate,
                    enabled = enabled,
                    firstWeekday = firstWeekday,
                )
            }

            else -> {
                CompactDatePicker(
                    date = date,
                    onDateChange = onDateChange,
                    modifier = modifier,
                    mode = datePickerMode,
                    minuteInterval = interval,
                    minimumDate = minimumDate,
                    maximumDate = maximumDate,
                    enabled = enabled,
                    firstWeekday = firstWeekday,
                )
            }
        }
    }
}

@Composable
fun UIDatePicker(
    countDownDuration: Int,
    onCountDownDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minuteInterval: Int = 1,
    tintColor: Color = Color.Unspecified,
) {
    CompositionLocalProvider(
        LocalGlassAccent provides (tintColor.takeIf { it.isSpecified } ?: LocalGlassAccent.current),
    ) {
        CountdownWheels(
            durationSeconds = countDownDuration,
            onDurationChange = onCountDownDurationChange,
            minuteInterval = minuteInterval.coerceIn(1, 60),
            modifier = modifier,
        )
    }
}

@Composable
fun UIPickerView(
    components: List<List<String>>,
    selectedRows: List<Int>,
    onSelectRow: (component: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier,
    componentWidths: List<Dp>? = null,
    tintColor: Color = Color.Unspecified,
) {
    CompositionLocalProvider(
        LocalGlassAccent provides (tintColor.takeIf { it.isSpecified } ?: LocalGlassAccent.current),
    ) {
        MultiWheelPicker(
            components = components,
            selectedRows = selectedRows,
            onSelectRow = onSelectRow,
            modifier = modifier,
            componentWidths = componentWidths,
            loopingComponents = emptySet(),
        )
    }
}

@Composable
fun UICalendarView(
    selection: UICalendarSelection,
    onSelectionChange: (UICalendarSelection) -> Unit,
    modifier: Modifier = Modifier,
    visibleMonth: UIDate,
    onVisibleMonthChange: (UIDate) -> Unit,
    today: UIDate? = null,
    decorations: (UIDate) -> UICalendarDecoration? = { null },
    tintColor: Color = Color.Unspecified,
    firstWeekday: Int = 1,
) {
    CalendarContent(
        selection = selection,
        onSelectionChange = onSelectionChange,
        modifier = modifier,
        visibleMonth = visibleMonth,
        onVisibleMonthChange = onVisibleMonthChange,
        today = today,
        decorations = decorations,
        tintColor = tintColor,
        minimumDate = null,
        maximumDate = null,
        enabled = true,
        firstWeekday = firstWeekday,
    )
}

sealed interface UICalendarSelection {
    data class SingleDate(val date: UIDate?) : UICalendarSelection
    data class MultiDate(val dates: Set<UIDate>) : UICalendarSelection
}

sealed interface UICalendarDecoration {
    data class Default(
        val color: Color = Color.Unspecified,
        val size: Size = Size.Medium,
    ) : UICalendarDecoration

    data class Image(
        val image: ImageVector,
        val color: Color = Color.Unspecified,
    ) : UICalendarDecoration

    enum class Size { Small, Medium, Large }
}

private enum class PickerPopover { Date, Time }

@Composable
private fun CompactDatePicker(
    date: UIDate,
    onDateChange: (UIDate) -> Unit,
    modifier: Modifier,
    mode: UIDatePickerMode,
    minuteInterval: Int,
    minimumDate: UIDate?,
    maximumDate: UIDate?,
    enabled: Boolean,
    firstWeekday: Int,
) {
    val viewController = LocalUIViewController.current
    val density = LocalDensity.current
    var dateAnchor by remember { mutableStateOf(Rect.Zero) }
    var timeAnchor by remember { mutableStateOf(Rect.Zero) }
    var openPopover by remember { mutableStateOf<PickerPopover?>(null) }
    val currentDate = rememberUpdatedState(date)
    val currentOnDateChange = rememberUpdatedState(onDateChange)
    val accent = GlassColors.accent()
    val chipTextColor = if (viewController.isPresenting) accent else GlassColors.label()
    val windowWidth = LocalWindowInfo.current.containerSize.width

    LaunchedEffect(viewController.isPresenting) {
        if (!viewController.isPresenting) openPopover = null
    }

    BoxWithConstraints(modifier) {
        val windowWidthDp = if (windowWidth > 0) with(density) { windowWidth.toDp() } else maxWidth
        val maxPopoverX = (windowWidthDp - 328.dp).coerceAtLeast(8.dp)

        fun anchorOffset(bounds: Rect): DpOffset {
            val safeBounds = if (bounds == Rect.Zero) {
                with(density) { Rect(16.dp.toPx(), 160.dp.toPx(), 160.dp.toPx(), 200.dp.toPx()) }
            } else {
                bounds
            }
            return with(density) {
                val anchorCenter = (safeBounds.left + safeBounds.right).toDp() / 2
                DpOffset((anchorCenter - 160.dp).coerceIn(8.dp, maxPopoverX), safeBounds.bottom.toDp())
            }
        }

        fun showDatePopover() {
            openPopover = PickerPopover.Date
            viewController.presentPopover(
                alignment = Alignment.TopStart,
                offset = anchorOffset(dateAnchor),
                transformOrigin = TransformOrigin(0.5f, 0f),
                width = 320.dp,
            ) {
                Box(Modifier.width(288.dp).padding(10.dp)) {
                    UIDatePicker(
                        date = currentDate.value,
                        onDateChange = { changed ->
                            currentOnDateChange.value(
                                changed.copy(hour = currentDate.value.hour, minute = currentDate.value.minute),
                            )
                        },
                        datePickerMode = UIDatePickerMode.Date,
                        preferredDatePickerStyle = UIDatePickerStyle.Inline,
                        minimumDate = minimumDate,
                        maximumDate = maximumDate,
                        enabled = enabled,
                        firstWeekday = firstWeekday,
                    )
                }
            }
        }

        fun showTimePopover() {
            openPopover = PickerPopover.Time
            viewController.presentPopover(
                alignment = Alignment.TopStart,
                offset = anchorOffset(timeAnchor),
                transformOrigin = TransformOrigin(0.5f, 0f),
                width = 320.dp,
            ) {
                Box(Modifier.width(288.dp).padding(10.dp)) {
                    TimeWheels(
                        date = currentDate.value,
                        onDateChange = { changed -> currentOnDateChange.value(changed) },
                        minuteInterval = minuteInterval,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (mode == UIDatePickerMode.Date || mode == UIDatePickerMode.DateAndTime) {
                PickerChip(
                    text = formatCompactDate(date),
                    textColor = if (openPopover == PickerPopover.Date) accent else chipTextColor,
                    enabled = enabled,
                    modifier = Modifier.onGloballyPositioned { dateAnchor = it.boundsInRoot() },
                    onClick = ::showDatePopover,
                )
            }
            if (mode == UIDatePickerMode.Time || mode == UIDatePickerMode.DateAndTime) {
                PickerChip(
                    text = formatTime(date.hour, date.minute),
                    textColor = if (openPopover == PickerPopover.Time) accent else chipTextColor,
                    enabled = enabled,
                    modifier = Modifier.onGloballyPositioned { timeAnchor = it.boundsInRoot() },
                    onClick = ::showTimePopover,
                )
            }
        }
    }
}

@Composable
private fun PickerChip(
    text: String,
    textColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    BasicText(
        text = text,
        modifier = modifier
            .clip(CircleShape)
            .background(GlassColors.tertiaryFill())
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        style = TextStyle(textColor, 17.sp),
        maxLines = 1,
    )
}

@Composable
private fun InlineDatePicker(
    date: UIDate,
    onDateChange: (UIDate) -> Unit,
    modifier: Modifier,
    dateAndTime: Boolean,
    minuteInterval: Int,
    minimumDate: UIDate?,
    maximumDate: UIDate?,
    enabled: Boolean,
    firstWeekday: Int,
) {
    var visibleMonth by remember { mutableStateOf(date.copy(day = 1)) }
    var showingMonthYearPicker by remember { mutableStateOf(false) }
    var showingTimePicker by remember { mutableStateOf(false) }
    val today = remember { currentDate() }

    LaunchedEffect(date.year, date.month) {
        visibleMonth = date.copy(day = 1)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CalendarContent(
            selection = UICalendarSelection.SingleDate(date),
            onSelectionChange = { selection ->
                val selected = (selection as? UICalendarSelection.SingleDate)?.date ?: return@CalendarContent
                onDateChange(selected.copy(hour = date.hour, minute = date.minute))
            },
            visibleMonth = visibleMonth,
            onVisibleMonthChange = { visibleMonth = it.copy(day = 1) },
            today = today,
            decorations = { null },
            tintColor = GlassColors.accent(),
            minimumDate = minimumDate,
            maximumDate = maximumDate,
            enabled = enabled,
            firstWeekday = firstWeekday,
            inlineSelectionStyle = true,
            headerPickerVisible = showingMonthYearPicker,
            onHeaderPickerVisibleChange = { showingMonthYearPicker = it },
        )
        if (dateAndTime) {
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(GlassColors.separator()))
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText("Time", style = TextStyle(GlassColors.label(), 17.sp))
                PickerChip(
                    text = formatTime(date.hour, date.minute),
                    textColor = if (showingTimePicker) GlassColors.accent() else GlassColors.label(),
                    enabled = enabled,
                    onClick = { showingTimePicker = !showingTimePicker },
                )
            }
            if (showingTimePicker) {
                TimeWheels(
                    date = date,
                    onDateChange = onDateChange,
                    minuteInterval = minuteInterval,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                )
            }
        }
    }
}

@Composable
private fun CalendarContent(
    selection: UICalendarSelection,
    onSelectionChange: (UICalendarSelection) -> Unit,
    modifier: Modifier = Modifier,
    visibleMonth: UIDate,
    onVisibleMonthChange: (UIDate) -> Unit,
    today: UIDate?,
    decorations: (UIDate) -> UICalendarDecoration?,
    tintColor: Color,
    minimumDate: UIDate?,
    maximumDate: UIDate?,
    enabled: Boolean,
    firstWeekday: Int = 1,
    inlineSelectionStyle: Boolean = false,
    headerPickerVisible: Boolean = false,
    onHeaderPickerVisibleChange: (Boolean) -> Unit = {},
) {
    val accent = if (tintColor.isUnspecified) GlassColors.accent() else tintColor
    val tintedSelection = inlineSelectionStyle || selection is UICalendarSelection.MultiDate
    val weekStartDay = ((firstWeekday % 7) + 7) % 7
    val weekdayNames = (0..6).map { calendarWeekdayNames[(weekStartDay + it) % 7] }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.clickable(enabled = enabled) {
                    onHeaderPickerVisibleChange(!headerPickerVisible)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BasicText(
                    "${monthNames[visibleMonth.month - 1]} ${visibleMonth.year}",
                    style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                )
                BasicText("›", style = TextStyle(accent, 20.sp, FontWeight.SemiBold))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(
                    "‹",
                    Modifier
                        .size(34.dp)
                        .clickable(enabled = enabled) { onVisibleMonthChange(visibleMonth.plusMonths(-1).copy(day = 1)) },
                    style = TextStyle(accent, 28.sp, textAlign = TextAlign.Center),
                )
                BasicText(
                    "›",
                    Modifier
                        .size(34.dp)
                        .clickable(enabled = enabled) { onVisibleMonthChange(visibleMonth.plusMonths(1).copy(day = 1)) },
                    style = TextStyle(accent, 28.sp, textAlign = TextAlign.Center),
                )
            }
        }

        if (headerPickerVisible) {
            val years = remember(visibleMonth.year) {
                val start = (visibleMonth.year - 100).coerceAtLeast(Int.MIN_VALUE + 100)
                (start..(start + 200)).map(Int::toString)
            }
            UIPickerView(
                components = listOf(monthNames, years),
                selectedRows = listOf(visibleMonth.month - 1, visibleMonth.year - years.first().toInt()),
                onSelectRow = { component, row ->
                    val month = if (component == 0) row + 1 else visibleMonth.month
                    val year = if (component == 1) years[row].toInt() else visibleMonth.year
                    onVisibleMonthChange(
                        visibleMonth.copy(
                            year = year,
                            month = month,
                            day = minOf(visibleMonth.day, UIDate.daysInMonth(year, month)),
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(216.dp),
            )
        }

        Row(Modifier.fillMaxWidth()) {
            weekdayNames.forEach { weekday ->
                BasicText(
                    weekday,
                    Modifier.weight(1f),
                    style = TextStyle(GlassColors.secondaryLabel(), 13.sp, FontWeight.SemiBold, textAlign = TextAlign.Center),
                )
            }
        }

        val firstDayOffset = (visibleMonth.copy(day = 1).dayOfWeek - weekStartDay + 7) % 7
        val daysInMonth = UIDate.daysInMonth(visibleMonth.year, visibleMonth.month)
        val weekCount = (firstDayOffset + daysInMonth + 6) / 7
        repeat(weekCount) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - firstDayOffset + 1
                    if (day in 1..daysInMonth) {
                        val itemDate = visibleMonth.copy(day = day)
                        CalendarDay(
                            date = itemDate,
                            selected = selectionContains(selection, itemDate),
                            today = sameCalendarDay(itemDate, today),
                            decoration = decorations(itemDate),
                            accent = accent,
                            tintedSelection = tintedSelection,
                            enabled = enabled && withinDateRange(itemDate, minimumDate, maximumDate),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                when (selection) {
                                    is UICalendarSelection.SingleDate -> onSelectionChange(
                                        UICalendarSelection.SingleDate(itemDate),
                                    )

                                    is UICalendarSelection.MultiDate -> {
                                        val selected = selection.dates.toMutableSet()
                                        val existing = selected.firstOrNull { sameCalendarDay(it, itemDate) }
                                        if (existing != null) selected.remove(existing) else selected.add(itemDate)
                                        onSelectionChange(UICalendarSelection.MultiDate(selected))
                                    }
                                }
                            },
                        )
                    } else {
                        Spacer(Modifier.weight(1f).height(42.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    date: UIDate,
    selected: Boolean,
    today: Boolean,
    decoration: UICalendarDecoration?,
    accent: Color,
    tintedSelection: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val labelColor = when {
        !enabled -> GlassColors.secondaryLabel().copy(alpha = 0.45f)
        selected && !tintedSelection -> Color.White
        selected || today -> accent
        else -> GlassColors.label()
    }
    Box(
        modifier = modifier
            .height(42.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (tintedSelection) accent.copy(alpha = 0.15f) else accent),
            )
        }
        BasicText(
            date.day.toString(),
            style = TextStyle(labelColor, 17.sp, if (selected || today) FontWeight.SemiBold else FontWeight.Normal),
        )
        when (decoration) {
            is UICalendarDecoration.Default -> {
                val diameter = when (decoration.size) {
                    UICalendarDecoration.Size.Small -> 3.dp
                    UICalendarDecoration.Size.Medium -> 5.dp
                    UICalendarDecoration.Size.Large -> 8.dp
                }
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .size(diameter)
                        .clip(CircleShape)
                        .background(if (decoration.color.isUnspecified) accent else decoration.color),
                )
            }

            is UICalendarDecoration.Image -> {
                GlassIcon(
                    decoration.image,
                    if (decoration.color.isUnspecified) accent else decoration.color,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(10.dp),
                )
            }

            null -> Unit
        }
    }
}

@Composable
private fun MultiWheelPicker(
    components: List<List<String>>,
    selectedRows: List<Int>,
    onSelectRow: (Int, Int) -> Unit,
    modifier: Modifier,
    componentWidths: List<Dp>?,
    loopingComponents: Set<Int>,
    fixedLabels: List<String> = emptyList(),
    enabled: Boolean = true,
) {
    Box(modifier.height(216.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedRectangle(14.dp))
                .background(GlassColors.tertiaryFill()),
        )
        Row(
            modifier = if (componentWidths == null) Modifier.fillMaxWidth() else Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            components.forEachIndexed { componentIndex, rows ->
                val width = componentWidths?.getOrNull(componentIndex)
                WheelColumn(
                    rows = rows,
                    selectedRow = selectedRows.getOrElse(componentIndex) { 0 },
                    onSelectRow = { onSelectRow(componentIndex, it) },
                    looping = componentIndex in loopingComponents,
                    enabled = enabled,
                    modifier = if (width != null) Modifier.width(width) else Modifier.weight(1f),
                )
                fixedLabels.getOrNull(componentIndex)?.let { label ->
                    BasicText(
                        label,
                        style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WheelColumn(
    rows: List<String>,
    selectedRow: Int,
    onSelectRow: (Int) -> Unit,
    looping: Boolean,
    enabled: Boolean,
    modifier: Modifier,
) {
    if (rows.isEmpty()) {
        Spacer(modifier.height(216.dp))
        return
    }

    val currentOnSelectRow by rememberUpdatedState(onSelectRow)
    val currentSelectedRow by rememberUpdatedState(selectedRow)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = if (looping) rows.size * 50 + selectedRow.coerceIn(rows.indices) else selectedRow.coerceIn(rows.indices),
    )
    val baseIndex = rows.size * 50
    val selectedItem by remember(listState, rows.size, looping) {
        derivedStateOf {
            val viewportCenter = (listState.layoutInfo.viewportStartOffset + listState.layoutInfo.viewportEndOffset) / 2
            listState.layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs(item.offset + item.size / 2 - viewportCenter)
            }?.index
        }
    }

    LaunchedEffect(listState, looping, rows.size, enabled) {
        snapshotFlow { listState.isScrollInProgress to selectedItem }
            .collectLatest { (scrolling, index) ->
                if (enabled && !scrolling && index != null) {
                    val row = if (looping) index % rows.size else index.coerceIn(rows.indices)
                    if (row != currentSelectedRow.coerceIn(rows.indices)) currentOnSelectRow(row)
                }
            }
    }

    LaunchedEffect(selectedRow, rows.size, looping) {
        val row = selectedRow.coerceIn(rows.indices)
        val centeredRow = selectedItem?.let { if (looping) it % rows.size else it.coerceIn(rows.indices) }
        if (!listState.isScrollInProgress && centeredRow != null && centeredRow != row) {
            val target = if (looping) baseIndex + row else row
            listState.scrollToItem(target)
        }
    }

    Box(modifier.height(216.dp)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 92.dp),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
            userScrollEnabled = enabled,
        ) {
            val itemCount = if (looping) Int.MAX_VALUE else rows.size
            items(itemCount) { index ->
                val row = if (looping) index % rows.size else index
                val distance = selectedItem?.let { abs(it - index) } ?: abs(selectedRow - row)
                val scale = lerp(1f, 0.68f, (distance / 3f).coerceIn(0f, 1f))
                val alpha = lerp(1f, 0.18f, (distance / 3f).coerceIn(0f, 1f))
                val rotation = (index - (selectedItem ?: selectedRow)).coerceIn(-3, 3) * 14f
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .graphicsLayer {
                            scaleY = scale
                            this.alpha = alpha
                            rotationX = rotation
                            cameraDistance = 24f * density
                        }
                        .clickable(enabled = enabled) {
                            val target = if (looping) {
                                val cycle = index / rows.size
                                cycle * rows.size + row
                            } else {
                                row
                            }
                            // A click on a distant looped row is snapped by the same list state.
                            listState.requestScrollToItem(target)
                            onSelectRow(row)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        rows[row],
                        style = TextStyle(GlassColors.label(), 17.sp, textAlign = TextAlign.Center),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateWheels(date: UIDate, onDateChange: (UIDate) -> Unit, modifier: Modifier, enabled: Boolean) {
    val years = remember { (1900..2100).toList() }
    UIPickerViewInternal(
        components = listOf(
            monthNames,
            (1..31).map(Int::toString),
            years.map(Int::toString),
        ),
        selectedRows = listOf(date.month - 1, date.day - 1, (date.year - 1900).coerceIn(0, 200)),
        onSelectRow = { component, row ->
            val month = if (component == 0) row + 1 else date.month
            val day = if (component == 1) row + 1 else date.day
            val year = if (component == 2) years[row] else date.year
            onDateChange(date.copy(year = year, month = month, day = minOf(day, UIDate.daysInMonth(year, month))))
        },
        modifier = modifier.fillMaxWidth().height(216.dp),
        componentWidths = listOf(118.dp, 56.dp, 78.dp),
        loopingComponents = emptySet(),
        enabled = enabled,
    )
}

@Composable
private fun TimeWheels(
    date: UIDate,
    onDateChange: (UIDate) -> Unit,
    minuteInterval: Int,
    modifier: Modifier,
    enabled: Boolean = true,
) {
    val interval = minuteInterval.coerceIn(1, 60)
    val minuteValues = (0 until 60 step interval).toList()
    val hours = (1..12).map(Int::toString)
    val minutes = minuteValues.map { it.toString().padStart(2, '0') }
    val isPm = date.hour >= 12
    val hour12 = (date.hour % 12).let { if (it == 0) 12 else it }
    UIPickerViewInternal(
        components = listOf(hours, minutes, listOf("AM", "PM")),
        selectedRows = listOf(hour12 - 1, nearestMinuteIndex(minuteValues, date.minute), if (isPm) 1 else 0),
        onSelectRow = { component, row ->
            val hour = when (component) {
                0 -> (row + 1) % 12 + if (isPm) 12 else 0
                2 -> hour12 % 12 + if (row == 1) 12 else 0
                else -> date.hour
            }
            val minute = if (component == 1) minuteValues[row] else date.minute
            onDateChange(date.copy(hour = hour, minute = minute))
        },
        modifier = modifier.fillMaxWidth().height(216.dp),
        componentWidths = listOf(88.dp, 76.dp, 64.dp),
        loopingComponents = setOf(0, 1),
        enabled = enabled,
    )
}

@Composable
private fun DateAndTimeWheels(
    date: UIDate,
    onDateChange: (UIDate) -> Unit,
    minuteInterval: Int,
    modifier: Modifier,
    enabled: Boolean,
) {
    val dates = remember {
        buildList {
            for (year in 1900..2100) {
                for (month in 1..12) {
                    for (day in 1..UIDate.daysInMonth(year, month)) add(UIDate(year, month, day))
                }
            }
        }
    }
    val selectedDateIndex = dates.indexOfFirst { sameCalendarDay(it, date) }.coerceAtLeast(0)
    val today = remember { currentDate() }
    val dateColumn = remember(dates, today) {
        dates.map {
            if (sameCalendarDay(it, today)) {
                "Today"
            } else {
                "${weekdayNamesShort[it.dayOfWeek]} ${it.day} ${monthNamesShort[it.month - 1]}"
            }
        }
    }
    val minutes = (0 until 60 step minuteInterval.coerceIn(1, 60)).toList()
    val hour12 = (date.hour % 12).let { if (it == 0) 12 else it }
    val minuteIndex = nearestMinuteIndex(minutes, date.minute)
    UIPickerViewInternal(
        components = listOf(dateColumn, (1..12).map(Int::toString), minutes.map { it.toString().padStart(2, '0') }, listOf("AM", "PM")),
        selectedRows = listOf(selectedDateIndex, hour12 - 1, minuteIndex, if (date.hour >= 12) 1 else 0),
        onSelectRow = { component, row ->
            val selected = dates[selectedDateIndex]
            val isPm = date.hour >= 12
            val next = when (component) {
                0 -> dates[row].copy(hour = date.hour, minute = date.minute)
                1 -> date.copy(hour = (row + 1) % 12 + if (isPm) 12 else 0)
                2 -> date.copy(minute = minutes[row])
                else -> date.copy(hour = hour12 % 12 + if (row == 1) 12 else 0)
            }
            onDateChange(if (component == 0) next else selected.copy(hour = next.hour, minute = next.minute))
        },
        modifier = modifier.fillMaxWidth().height(216.dp),
        componentWidths = listOf(158.dp, 58.dp, 56.dp, 50.dp),
        loopingComponents = setOf(1, 2),
        enabled = enabled,
    )
}

@Composable
private fun CountdownWheels(
    durationSeconds: Int,
    onDurationChange: (Int) -> Unit,
    minuteInterval: Int,
    modifier: Modifier,
    enabled: Boolean = true,
) {
    val interval = minuteInterval.coerceIn(1, 60)
    val minutes = (0 until 60 step interval).toList()
    val safeDuration = durationSeconds.coerceIn(0, 23 * 3600 + 59 * 60)
    val hoursValue = safeDuration / 3600
    val minuteValue = safeDuration % 3600 / 60
    UIPickerViewInternal(
        components = listOf((0..23).map(Int::toString), minutes.map(Int::toString)),
        selectedRows = listOf(hoursValue, nearestMinuteIndex(minutes, minuteValue)),
        onSelectRow = { component, row ->
            val hours = if (component == 0) row else hoursValue
            val minute = if (component == 1) minutes[row] else minuteValue
            onDurationChange(hours * 3600 + minute * 60)
        },
        modifier = modifier.fillMaxWidth().height(216.dp),
        componentWidths = listOf(44.dp, 44.dp),
        loopingComponents = setOf(0, 1),
        fixedLabels = listOf("hours", "min"),
        enabled = enabled,
    )
}

@Composable
private fun UIPickerViewInternal(
    components: List<List<String>>,
    selectedRows: List<Int>,
    onSelectRow: (Int, Int) -> Unit,
    modifier: Modifier,
    componentWidths: List<Dp>,
    loopingComponents: Set<Int>,
    fixedLabels: List<String> = emptyList(),
    enabled: Boolean = true,
) {
    MultiWheelPicker(
        components = components,
        selectedRows = selectedRows,
        onSelectRow = onSelectRow,
        modifier = modifier,
        componentWidths = componentWidths,
        loopingComponents = loopingComponents,
        fixedLabels = fixedLabels,
        enabled = enabled,
    )
}

private val monthNames = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)
private val monthNamesShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)
private val weekdayNamesShort = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val calendarWeekdayNames = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

private fun formatCompactDate(date: UIDate): String = "${monthNamesShort[date.month - 1]} ${date.day}, ${date.year}"

private fun currentDate(): UIDate =
    civilFromDays(floorDiv(Clock.System.now().toEpochMilliseconds(), 86_400_000L))

private fun formatTime(hour: Int, minute: Int): String {
    val hour12 = (hour % 12).let { if (it == 0) 12 else it }
    return "$hour12:${minute.coerceIn(0, 59).toString().padStart(2, '0')} ${if (hour >= 12) "PM" else "AM"}"
}

private fun nearestMinuteIndex(minutes: List<Int>, minute: Int): Int =
    minutes.indices.minByOrNull { abs(minutes[it] - minute) } ?: 0

private fun selectionContains(selection: UICalendarSelection, date: UIDate): Boolean = when (selection) {
    is UICalendarSelection.SingleDate -> selection.date?.let { sameCalendarDay(it, date) } == true
    is UICalendarSelection.MultiDate -> selection.dates.any { sameCalendarDay(it, date) }
}

private fun sameCalendarDay(first: UIDate, second: UIDate?): Boolean =
    second != null && first.year == second.year && first.month == second.month && first.day == second.day

private fun withinDateRange(date: UIDate, minimumDate: UIDate?, maximumDate: UIDate?): Boolean {
    val current = daysFromCivil(date.year, date.month, date.day)
    val minimum = minimumDate?.let { daysFromCivil(it.year, it.month, it.day) }
    val maximum = maximumDate?.let { daysFromCivil(it.year, it.month, it.day) }
    return (minimum == null || current >= minimum) && (maximum == null || current <= maximum)
}

private fun isLeapYear(year: Int): Boolean =
    year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    var adjustedYear = year.toLong()
    if (month <= 2) adjustedYear -= 1
    val era = floorDiv(adjustedYear, 400L)
    val yearOfEra = adjustedYear - era * 400L
    val monthPrime = month + if (month > 2) -3 else 9
    val dayOfYear = (153L * monthPrime + 2L) / 5L + day - 1L
    val dayOfEra = yearOfEra * 365L + yearOfEra / 4L - yearOfEra / 100L + dayOfYear
    return era * 146097L + dayOfEra - 719468L
}

private fun civilFromDays(daysSinceEpoch: Long): UIDate {
    val days = daysSinceEpoch + 719468L
    val era = floorDiv(days, 146097L)
    val dayOfEra = days - era * 146097L
    val yearOfEra = (dayOfEra - dayOfEra / 1460L + dayOfEra / 36524L - dayOfEra / 146096L) / 365L
    var year = yearOfEra + era * 400L
    val dayOfYear = dayOfEra - (365L * yearOfEra + yearOfEra / 4L - yearOfEra / 100L)
    val monthPrime = (5L * dayOfYear + 2L) / 153L
    val day = dayOfYear - (153L * monthPrime + 2L) / 5L + 1L
    val month = monthPrime + if (monthPrime < 10L) 3L else -9L
    if (month <= 2L) year += 1L
    return UIDate(
        year = year.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt(),
        month = month.toInt(),
        day = day.toInt(),
    )
}

private fun floorDiv(value: Long, divisor: Long): Long {
    val quotient = value / divisor
    val remainder = value % divisor
    return if (remainder != 0L && value < 0L) quotient - 1L else quotient
}

private fun floorMod(value: Long, divisor: Long): Long = value - floorDiv(value, divisor) * divisor
