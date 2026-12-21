package com.kyant.backdrop.uikit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UIKitListsTest {
    @Test
    fun fullSwipeThresholdIsSixtyPercentOfRowWidth() {
        assertEquals(60f, fullSwipeThreshold(100f))
        assertEquals(0f, fullSwipeThreshold(-10f))
    }

    @Test
    fun swipeOffsetUsesRubberBandResistancePastTheRevealLimit() {
        assertEquals(40f, rubberBandSwipeOffset(40f, revealLimitPx = 50f, rowWidthPx = 300f))
        assertEquals(62.5f, rubberBandSwipeOffset(100f, revealLimitPx = 50f, rowWidthPx = 300f))
        assertEquals(-62.5f, rubberBandSwipeOffset(-100f, revealLimitPx = 50f, rowWidthPx = 300f))
    }

    @Test
    fun reorderTargetClampsDestinationAndRejectsInvalidSource() {
        assertEquals(2, reorderIndexTarget(from = 0, to = 8, size = 3))
        assertEquals(0, reorderIndexTarget(from = 2, to = -2, size = 3))
        assertNull(reorderIndexTarget(from = 3, to = 1, size = 3))
        assertNull(reorderIndexTarget(from = 0, to = 1, size = 0))
    }

    @Test
    fun moveListItemPreservesOrderAndReturnsOriginalOnInvalidIndexes() {
        assertEquals(listOf("b", "c", "a"), moveListItem(listOf("a", "b", "c"), from = 0, to = 2))
        assertEquals(listOf("a", "b", "c"), moveListItem(listOf("a", "b", "c"), from = -1, to = 2))
    }

    @Test
    fun sectionIndexHitTestingMapsVerticalPositionToTitle() {
        assertEquals(0, sectionIndexHitTest(y = 0f, height = 260f, titleCount = 26))
        assertEquals(13, sectionIndexHitTest(y = 130f, height = 260f, titleCount = 26))
        assertEquals(25, sectionIndexHitTest(y = 300f, height = 260f, titleCount = 26))
        assertEquals(-1, sectionIndexHitTest(y = 20f, height = 100f, titleCount = 0))
    }

    @Test
    fun refreshControlDoesNotClaimUpwardDragAtZeroPullDistance() {
        assertEquals(false, shouldConsumeRefreshDrag(dragAmount = -1f, pullDistance = 0f))
        assertEquals(true, shouldConsumeRefreshDrag(dragAmount = 1f, pullDistance = 0f))
        assertEquals(true, shouldConsumeRefreshDrag(dragAmount = -1f, pullDistance = 1f))
    }
}
