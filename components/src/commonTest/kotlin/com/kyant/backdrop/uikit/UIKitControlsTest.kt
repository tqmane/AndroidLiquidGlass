package com.kyant.backdrop.uikit

import com.kyant.backdrop.catalog.components.snapSliderValueToTick
import com.kyant.backdrop.catalog.components.accumulateSliderDragValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class UIKitControlsTest {
    @Test
    fun sliderValuesSnapToConfiguredTicksAndClampToTheRange() {
        val range = 0f..1f
        assertEquals(0.25f, snapSliderValueToTick(0.34f, range, 5), 0.0001f)
        assertEquals(0.5f, snapSliderValueToTick(0.62f, range, 5), 0.0001f)
        assertEquals(1f, snapSliderValueToTick(1.4f, range, 5), 0.0001f)
        assertEquals(0f, snapSliderValueToTick(-0.2f, range, 5), 0.0001f)
    }

    @Test
    fun tickedSliderAccumulatesSmallDragDeltasBeforeSnapping() {
        val range = 0f..1f
        var rawValue = 0f
        repeat(20) {
            rawValue = accumulateSliderDragValue(rawValue, 0.0125f, range)
        }
        assertEquals(0.25f, snapSliderValueToTick(rawValue, range, 5), 0.0001f)
    }

    @Test
    fun sliderTrackConfigurationDefaultsToTickSnapping() {
        val configuration = UISliderTrackConfiguration()
        assertEquals(0, configuration.numberOfTicks)
        assertEquals(null, configuration.neutralValue)
        assertTrue(configuration.allowsTickValuesOnly)
        assertEquals(null, configuration.enabledRange)
    }

    @Test
    fun borderedTintedButtonAndPageControlExposeNewConfiguration() {
        val button = UIButtonConfiguration.borderedTinted(title = "Add")
        assertEquals(UIButtonConfiguration.Material.BorderedTinted, button.material)
        assertEquals(UIButtonConfiguration.TitleAlignment.Automatic, button.titleAlignment)
        assertEquals(UIButtonConfiguration.Indicator.Automatic, button.indicator)
        assertEquals(UIButtonConfiguration.Role.Normal, button.role)

        assertEquals(UIPageControlBackgroundStyle.Automatic, UIPageControlBackgroundStyle.valueOf("Automatic"))
        val timer = UIPageControlTimerProgress(preferredDuration = 4.seconds)
        assertFalse(timer.isPaused)
        timer.isPaused = true
        assertTrue(timer.isPaused)
    }
}
