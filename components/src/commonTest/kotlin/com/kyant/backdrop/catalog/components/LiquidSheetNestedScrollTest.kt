package com.kyant.backdrop.catalog.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.test.Test
import kotlin.test.assertEquals

class LiquidSheetNestedScrollTest {
    @Test
    fun scrolledContentConsumesDownwardDragBeforeSheet() {
        var sheetTop = 100f
        var contentScrollOffset = 24f
        val connection = connection(currentTop = { sheetTop }, dragTo = { sheetTop = it })
        val drag = 12f

        val preScroll = connection.onPreScroll(Offset(0f, drag), NestedScrollSource.UserInput)
        val remainingAfterPreScroll = drag - preScroll.y
        val consumedByContent = minOf(contentScrollOffset, remainingAfterPreScroll)
        contentScrollOffset -= consumedByContent
        val availableAfterContent = remainingAfterPreScroll - consumedByContent
        val postScroll = connection.onPostScroll(
            consumed = Offset(0f, consumedByContent),
            available = Offset(0f, availableAfterContent),
            source = NestedScrollSource.UserInput,
        )

        assertEquals(12f, contentScrollOffset, 0.0001f)
        assertEquals(0f, postScroll.y, 0.0001f)
        assertEquals(100f, sheetTop, 0.0001f)
    }

    @Test
    fun downwardDragAtContentTopMovesSheet() {
        var sheetTop = 100f
        val connection = connection(currentTop = { sheetTop }, dragTo = { sheetTop = it })
        val drag = 20f

        val preScroll = connection.onPreScroll(Offset(0f, drag), NestedScrollSource.UserInput)
        val postScroll = connection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, drag - preScroll.y),
            source = NestedScrollSource.UserInput,
        )

        assertEquals(20f, postScroll.y, 0.0001f)
        assertEquals(120f, sheetTop, 0.0001f)
    }

    @Test
    fun upwardDragAtSmallerDetentExpandsSheetBeforeContentScroll() {
        var sheetTop = 40f
        val connection = connection(currentTop = { sheetTop }, dragTo = { sheetTop = it })
        val drag = -24f

        val preScroll = connection.onPreScroll(Offset(0f, drag), NestedScrollSource.UserInput)
        val remainingForContent = drag - preScroll.y

        assertEquals(-24f, preScroll.y, 0.0001f)
        assertEquals(0f, remainingForContent, 0.0001f)
        assertEquals(16f, sheetTop, 0.0001f)
    }

    private fun connection(
        currentTop: () -> Float,
        dragTo: (Float) -> Unit,
    ) = LiquidSheetNestedScrollConnection(
        currentTop = currentTop,
        highestTop = 0f,
        dragTo = dragTo,
        handlePreFling = { Velocity.Zero },
    )
}
