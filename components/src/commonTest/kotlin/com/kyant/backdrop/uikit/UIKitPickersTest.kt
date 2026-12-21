package com.kyant.backdrop.uikit

import kotlin.test.Test
import kotlin.test.assertEquals

class UIKitPickersTest {
    @Test
    fun dayOfWeekUsesSundayAsZero() {
        assertEquals(1, UIDate(2026, 12, 21).dayOfWeek)
        assertEquals(4, UIDate(2024, 2, 29).dayOfWeek)
        assertEquals(0, UIDate(2026, 12, 20).dayOfWeek)
    }

    @Test
    fun daysInMonthHandlesLeapAndCommonYears() {
        assertEquals(29, UIDate.daysInMonth(2024, 2))
        assertEquals(28, UIDate.daysInMonth(2026, 2))
    }

    @Test
    fun plusMonthsClampsToTheLastDayOfTheTargetMonth() {
        assertEquals(UIDate(2026, 2, 28, 14, 28), UIDate(2026, 1, 31, 14, 28).plusMonths(1))
        assertEquals(UIDate(2024, 2, 29), UIDate(2024, 1, 31).plusMonths(1))
    }

    @Test
    fun plusDaysCrossesYearBoundaries() {
        assertEquals(UIDate(2027, 1, 1), UIDate(2026, 12, 31).plusDays(1))
        assertEquals(UIDate(2026, 12, 31), UIDate(2027, 1, 1).plusDays(-1))
    }
}
