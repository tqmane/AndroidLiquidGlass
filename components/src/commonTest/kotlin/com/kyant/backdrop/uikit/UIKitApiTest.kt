package com.kyant.backdrop.uikit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.catalog.components.AlertAction
import com.kyant.backdrop.catalog.components.AlertActionStyle
import com.kyant.backdrop.catalog.components.CheckmarkPlacement
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.MenuEntry
import com.kyant.backdrop.catalog.components.SegmentSizing
import com.kyant.backdrop.catalog.components.VideoPlayerState
import com.kyant.backdrop.catalog.components.apportionSegmentWidths
import com.kyant.backdrop.catalog.components.interpolatedSegmentWidth
import com.kyant.backdrop.catalog.components.nearestEnabledSegmentIndex
import com.kyant.backdrop.catalog.components.safeSliderTrackWidth
import com.kyant.backdrop.catalog.components.scrubberFraction
import com.kyant.backdrop.catalog.components.scrubberPositionForX
import com.kyant.backdrop.catalog.components.segmentCenterFractions
import com.kyant.backdrop.catalog.components.shouldUseFormSheet
import com.kyant.backdrop.catalog.components.sliderActiveTrackWidth
import com.kyant.backdrop.catalog.components.sliderThumbTranslationX
import com.kyant.backdrop.catalog.components.splitScrollableAndFooterActions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UIKitApiTest {

    @Test
    fun uiMenuFlattensInlineSectionsAndPreservesSubmenus() {
        val menu = UIMenu.build("Options") {
            section("Sort Order") {
                action("Recent", image = GlassIcons.Clock, checked = true)
                action("Favorites", image = GlassIcons.Heart)
            }
            submenu("Share As", image = GlassIcons.Share) {
                action("Copy Link", image = GlassIcons.Copy)
            }
            section {
                action("Delete", image = GlassIcons.Trash, destructive = true)
            }
        }

        val entries = menu.toMenuEntries()
        assertEquals(MenuEntry.Section("Sort Order"), entries.first())
        assertTrue(entries.any { it is MenuEntry.Submenu && it.title == "Share As" })
        val last = entries.last() as MenuEntry.Action
        assertTrue(last.destructive)
        assertEquals(CheckmarkPlacement.Gutter, menu.resolvedCheckmarkPlacement())
    }

    @Test
    fun barButtonItemsCoalesceAdjacentPlainIconsAndSeparateProminentItems() {
        val clusters = clusterBarButtonItems(
            listOf(
                UIBarButtonItem.icon(GlassIcons.Share, "Share"),
                UIBarButtonItem.icon(GlassIcons.Bookmark, "Bookmark"),
                UIBarButtonItem.flexibleSpace(),
                UIBarButtonItem.customView {},
                UIBarButtonItem.system(UIBarButtonItem.SystemItem.Done),
            )
        )
        assertEquals(4, clusters.size)
        assertTrue(clusters[0] is BarCluster.IconGroup)
        assertTrue(clusters[2] is BarCluster.CustomView)
        assertEquals(2, (clusters[0] as BarCluster.IconGroup).items.size)
        assertEquals(BarCluster.Flex, clusters[1])
        assertTrue(clusters[3] is BarCluster.SingleItem)
    }

    @Test
    fun uiAlertControllerPromotesPreferredActionAndUpdatesTextFields() {
        var submitted = ""
        val controller = uiAlertController("Rename", "Enter a new title") {
            val field = addTextField { placeholder = "Title" }
            field.updateText("Summer Trip")
            addAction("Cancel", UIAlertAction.Style.Cancel)
            val save = addAction("Save") { submitted = field.text }
            preferredAction = save
        }

        val actions = controller.resolvedActions()
        assertEquals(2, actions.size)
        assertEquals(AlertActionStyle.Cancel, actions[0].style)
        assertEquals(AlertActionStyle.Preferred, actions[1].style)
        actions[1].onClick()
        assertEquals("Summer Trip", submitted)
    }

    @Test
    fun uiAlertControllerSupportsCheckedEnabledDismissAndReactiveMutation() {
        val controller = UIAlertController(
            title = "Select Resolution",
            message = "Applies to this download only",
            preferredStyle = UIAlertController.Style.ActionSheet,
        )
        controller.setActions(
            listOf(
                UIAlertAction("1080 × 1440", checked = true, dismissOnClick = false),
                UIAlertAction("360 × 480", enabled = false, dismissOnClick = false),
                UIAlertAction("Done", style = UIAlertAction.Style.Preferred),
            )
        )
        val resolved = controller.resolvedActions()
        assertEquals(3, resolved.size)
        assertTrue(resolved[0].checked)
        assertFalse(resolved[0].dismissOnClick)
        assertFalse(resolved[1].enabled)
        assertTrue(resolved[2].dismissOnClick)

        controller.title = "Updated"
        controller.message = "Loaded"
        assertEquals("Updated", controller.title)
        assertEquals("Loaded", controller.message)
    }

    @Test
    fun splitScrollableAndFooterActionsPinsTrailingCompletionAndCancelButtons() {
        val actions = (1..12).map { AlertAction("Slide $it") } + listOf(
            AlertAction("Max All", AlertActionStyle.Default),
            AlertAction("Done", AlertActionStyle.Preferred),
        )
        val (scrollable, footer) = splitScrollableAndFooterActions(actions)
        assertEquals(13, scrollable.size)
        assertEquals(listOf("Done"), footer.map { it.title })

        val twoButtonFooter = (1..8).map { AlertAction("Item $it", checked = it == 1, dismissOnClick = false) } + listOf(
            AlertAction("Cancel", AlertActionStyle.Cancel),
            AlertAction("Save", AlertActionStyle.Preferred),
        )
        val (multiScrollable, multiFooter) = splitScrollableAndFooterActions(twoButtonFooter)
        assertEquals(8, multiScrollable.size)
        assertEquals(listOf("Cancel", "Save"), multiFooter.map { it.title })
    }

    @Test
    fun segmentedControlBoundsAndWidthInterpolationKeepThumbInsideTrack() {
        val widths = apportionSegmentWidths(300f, listOf(60f, 90f, 150f), SegmentSizing.ByContent)
        assertEquals(listOf(60f, 90f, 150f), widths)
        val centers = segmentCenterFractions(widths)
        assertEquals(0.1f, centers.first(), 0.0001f)
        assertEquals(0.75f, centers.last(), 0.0001f)
        assertEquals(60f, interpolatedSegmentWidth(centers.first(), centers, widths, 100f), 0.001f)
        assertEquals(150f, interpolatedSegmentWidth(centers.last(), centers, widths, 100f), 0.001f)
        assertEquals(1, nearestEnabledSegmentIndex(0.8f, centers, listOf(true, true, false)))
    }

    @Test
    fun uiButtonConfigurationsExposeExpectedMaterialProperties() {
        val glass = UIButtonConfiguration.glass(title = "Edit")
        assertTrue(glass.usesGlass)
        assertFalse(glass.isProminent)
        assertFalse(glass.isClearGlass)

        val prominentClear = UIButtonConfiguration.prominentClearGlass(
            title = "Play",
            tintColor = Color(0xFFFF9F0A),
        )
        assertTrue(prominentClear.usesGlass)
        assertTrue(prominentClear.isProminent)
        assertTrue(prominentClear.isClearGlass)

        val bordered = UIButtonConfiguration.bordered(title = "More")
        assertFalse(bordered.usesGlass)
    }

    @Test
    fun uiViewControllerTracksPresentationLifecycle() {
        val vc = UIViewController()
        assertFalse(vc.isPresenting)
        val alert = uiAlertController("Hello") {
            addAction("OK", UIAlertAction.Style.Preferred)
        }
        vc.present(alert)
        assertTrue(vc.isPresenting)
        vc.dismiss()
        assertFalse(vc.isPresenting)
    }

    @Test
    fun uiViewControllerStacksPresentationsAndDismissesOnlyTheTop() {
        val vc = UIViewController()
        vc.present(uiAlertController("First") { addAction("OK", UIAlertAction.Style.Preferred) })
        val lower = vc.modalStack.single()
        vc.present(uiAlertController("Second") { addAction("OK", UIAlertAction.Style.Preferred) })
        val top = vc.modalStack.last()

        assertTrue(lower.visible.value)
        assertTrue(top.visible.value)
        assertTrue(vc.isPresenting)

        vc.dismiss()

        assertFalse(top.visible.value)
        assertTrue(lower.visible.value)
        assertTrue(vc.isPresenting)
        assertTrue(vc.popDismissedTop(top))
        assertTrue(vc.modalStack.single() === lower)
    }

    @Test
    fun uiViewControllerDismissAllClearsTheStackFromTopToBottom() {
        val vc = UIViewController()
        vc.present(uiAlertController("First") { addAction("OK", UIAlertAction.Style.Preferred) })
        val lower = vc.modalStack.single()
        vc.present(uiAlertController("Second") { addAction("OK", UIAlertAction.Style.Preferred) })
        val top = vc.modalStack.last()

        vc.dismissAll()

        assertFalse(top.visible.value)
        assertTrue(lower.visible.value)
        assertTrue(vc.isPresenting)
        assertTrue(vc.popDismissedTop(top))
        assertFalse(lower.visible.value)
        assertFalse(vc.isPresenting)
        assertTrue(vc.popDismissedTop(lower))
        assertTrue(vc.modalStack.isEmpty())
    }

    @Test
    fun presentingWithoutHostFailsFast() {
        val alert = uiAlertController("Hello") {
            addAction("OK", UIAlertAction.Style.Preferred)
        }
        assertFailsWith<IllegalStateException> { UIViewController.Detached.present(alert) }
        assertFalse(UIViewController.Detached.isPresenting)
    }

    @Test
    fun cornerConfigurationFactoriesConstructExpectedVariants() {
        assertTrue(UICornerConfiguration.capsule() is UICornerConfiguration.CapsuleShape)
        assertEquals(20.dp, (UICornerConfiguration.corners(20.dp) as UICornerConfiguration.UniformCorners).radius)
        assertEquals(
            14.dp,
            (UICornerConfiguration.containerConcentric(minimum = 14.dp, inset = 8.dp) as UICornerConfiguration.ContainerConcentric).minimum,
        )
    }

    @Test
    fun liquidSliderLayoutHelpersStayBoundedOnInfinityOrZeroWidth() {
        val unbounded = safeSliderTrackWidth(maxWidth = Int.MAX_VALUE, hasBoundedWidth = false, placeableWidth = 0)
        assertEquals(0, unbounded)
        assertEquals(0, sliderActiveTrackWidth(unbounded, 0.5f))
        assertEquals(0, sliderActiveTrackWidth(600, Float.NaN))
        assertEquals(600, sliderActiveTrackWidth(600, 3.5f))
        assertEquals(0, sliderActiveTrackWidth(600, -1f))
        assertTrue(sliderThumbTranslationX(trackWidth = 0, thumbWidth = 94f, progress = 0.25f, isLtr = true).isFinite())
    }

    @Test
    fun videoScrubberAndStateSeekHandleInvalidRangesAndRtlSafely() {
        val player = VideoPlayerState(duration = -1f)
        player.seek(5f)
        assertEquals(0f, player.position)
        player.duration = 5f
        player.seek(Float.NaN)
        assertEquals(0f, player.position)
        assertEquals(0f, scrubberPositionForX(100f, width = 0, duration = 5f, isRtl = false))
        assertEquals(2.5f, scrubberPositionForX(100f, width = 200, duration = 5f, isRtl = false), 0.001f)
        assertEquals(1.25f, scrubberPositionForX(150f, width = 200, duration = 5f, isRtl = true), 0.001f)
        assertEquals(0.5f, scrubberFraction(2.5f, 5f), 0.001f)
        assertEquals(0f, scrubberFraction(1f, 0f))
    }

    @Test
    fun liquidSheetRespectsAllowFormSheetFlag() {
        assertFalse(shouldUseFormSheet(allowFormSheet = true, maxWidth = 599.dp))
        assertTrue(shouldUseFormSheet(allowFormSheet = true, maxWidth = 600.dp))
        assertFalse(shouldUseFormSheet(allowFormSheet = false, maxWidth = 1000.dp))

        val controller = UIViewController()
        controller.presentSheet(title = "Actions", allowFormSheet = false, isUndimmed = true) {}
        val modal = controller.modalStack.single().modal as UIPresentedModal.Sheet
        assertFalse(modal.allowFormSheet)
        assertTrue(modal.isUndimmed)
    }
}
