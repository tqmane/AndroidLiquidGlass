package com.kyant.backdrop.uikit

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class UIColorTest {
    @Test
    fun dimTintUsesLinearLuminanceAndPreservesAlpha() {
        val dimmed = dimTintColor(Color(1f, 0f, 0f, 0.37f))

        assertEquals(0.498f, dimmed.red, 0.003f)
        assertEquals(dimmed.red, dimmed.green, 0f)
        assertEquals(dimmed.red, dimmed.blue, 0f)
        assertEquals(0.37f, dimmed.alpha, 1f / 255f)
    }

    @Test
    fun dynamicColorResolvesEachAppearanceAndContrastVariant() {
        val light = Color(0xFF112233)
        val dark = Color(0xFF445566)
        val lightHighContrast = Color(0xFF778899)
        val darkHighContrast = Color(0xFFAABBCC)
        val dynamic = UIDynamicColor(light, dark, lightHighContrast, darkHighContrast)

        assertEquals(light, dynamic.resolveForTraits(isDark = false, highContrast = false))
        assertEquals(dark, dynamic.resolveForTraits(isDark = true, highContrast = false))
        assertEquals(lightHighContrast, dynamic.resolveForTraits(isDark = false, highContrast = true))
        assertEquals(darkHighContrast, dynamic.resolveForTraits(isDark = true, highContrast = true))
    }

    @Test
    fun colorTableContainsAllUIKitKeys() {
        assertEquals(59, UIColor.colorNames.size)
        assertEquals("systemBlue", UIColor.colorNames[22])
        assertEquals("UIView.resolvedDefaultTintColor", UIColor.colorNames.last())
    }
}
