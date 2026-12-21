package com.kyant.backdrop.uikit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UIViewControllerTest {
    @Test
    fun onlyExpandedSheetsCoveredByAnotherSheetRecede() {
        assertFalse(shouldRecedeSheet(coveredByAnotherSheet = false, expansion = 1f))
        assertFalse(shouldRecedeSheet(coveredByAnotherSheet = true, expansion = 0.949f))
        assertTrue(shouldRecedeSheet(coveredByAnotherSheet = true, expansion = 0.95f))
    }

    @Test
    fun dismissClosesOnlyTheTopModalAndDismissAllUnwindsInOrder() {
        val controller = UIViewController()
        controller.presentSheet(title = "First") {}
        controller.presentPopover { }

        val first = controller.modalStack[0]
        val second = controller.modalStack[1]
        assertTrue(controller.isPresenting)

        controller.dismiss()

        assertFalse(second.visible.value)
        assertTrue(first.visible.value)
        assertTrue(controller.popDismissedTop(second))
        assertEquals(1, controller.modalStack.size)

        controller.dismissAll()

        assertFalse(first.visible.value)
        assertTrue(controller.popDismissedTop(first))
        assertTrue(controller.modalStack.isEmpty())
        assertFalse(controller.isPresenting)
    }
}
