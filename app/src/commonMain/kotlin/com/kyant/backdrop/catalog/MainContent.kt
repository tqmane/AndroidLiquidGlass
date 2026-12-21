package com.kyant.backdrop.catalog

import com.kyant.backdrop.catalog.destinations.VideoPlayerContent
import com.kyant.backdrop.catalog.destinations.TabsSidebarContent
import com.kyant.backdrop.catalog.destinations.GlassSettingsContent
import com.kyant.backdrop.catalog.components.LocalLiquidGlassStyle
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.LiquidGlassStyle
import androidx.compose.runtime.remember
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.catalog.destinations.AdaptiveLuminanceGlassContent
import com.kyant.backdrop.catalog.destinations.BottomTabsContent
import com.kyant.backdrop.catalog.destinations.ButtonsContent
import com.kyant.backdrop.catalog.destinations.ControlCenterContent
import com.kyant.backdrop.catalog.destinations.CustomGlassContent
import com.kyant.backdrop.catalog.destinations.UIKitCatalogContent
import com.kyant.backdrop.catalog.destinations.UIKitCompositionsContent
import com.kyant.backdrop.catalog.destinations.UIKitControlsContent
import com.kyant.backdrop.catalog.destinations.UIKitColorsTintContent
import com.kyant.backdrop.catalog.destinations.UIKitListsContent
import com.kyant.backdrop.catalog.destinations.UIKitPickersContent
import com.kyant.backdrop.catalog.destinations.DialogContent
import com.kyant.backdrop.catalog.destinations.SegmentedControlContent
import com.kyant.backdrop.catalog.destinations.StepperContent
import com.kyant.backdrop.catalog.destinations.PageControlContent
import com.kyant.backdrop.catalog.destinations.ProgressContent
import com.kyant.backdrop.catalog.destinations.SheetContent
import com.kyant.backdrop.catalog.destinations.AlertContent
import com.kyant.backdrop.catalog.destinations.MenuContent
import com.kyant.backdrop.catalog.destinations.ToolbarContent
import com.kyant.backdrop.catalog.destinations.SearchContent
import com.kyant.backdrop.catalog.destinations.GlassMaterialsContent
import com.kyant.backdrop.catalog.destinations.GlassPlaygroundContent
import com.kyant.backdrop.catalog.destinations.HomeContent
import com.kyant.backdrop.catalog.destinations.LazyScrollContainerContent
import com.kyant.backdrop.catalog.destinations.LockScreenContent
import com.kyant.backdrop.catalog.destinations.DynamicIslandContent
import com.kyant.backdrop.catalog.destinations.MagnifierContent
import com.kyant.backdrop.catalog.destinations.ProgressiveBlurContent
import com.kyant.backdrop.catalog.destinations.ScrollContainerContent
import com.kyant.backdrop.catalog.destinations.SliderContent
import com.kyant.backdrop.catalog.destinations.ToggleContent
import com.kyant.backdrop.catalog.utils.BackHandler

@Composable
fun MainContent() {
    val isLightTheme = !isSystemInDarkTheme()
    val glassStyle = remember { LiquidGlassStyle() }
    var globalTintColor by remember { mutableStateOf<Color?>(null) }

    CompositionLocalProvider(
        LocalIndication provides ripple(color = if (isLightTheme) Color.Black else Color.White),
        LocalLiquidGlassStyle provides glassStyle,
        LocalGlassAccent provides globalTintColor,
    ) {
        var destination by rememberSaveable { mutableStateOf(CatalogDestination.Home) }

        when (destination) {
            CatalogDestination.Home -> HomeContent(onNavigate = { destination = it })

            CatalogDestination.Buttons -> ButtonsContent()
            CatalogDestination.Toggle -> ToggleContent()
            CatalogDestination.Slider -> SliderContent()
            CatalogDestination.BottomTabs -> BottomTabsContent()
            CatalogDestination.Dialog -> DialogContent()
            CatalogDestination.SegmentedControl -> SegmentedControlContent()
            CatalogDestination.Stepper -> StepperContent()
            CatalogDestination.PageControl -> PageControlContent()
            CatalogDestination.Progress -> ProgressContent()
            CatalogDestination.Sheet -> SheetContent()
            CatalogDestination.Alert -> AlertContent()
            CatalogDestination.Menu -> MenuContent()
            CatalogDestination.Toolbar -> ToolbarContent()
            CatalogDestination.Search -> SearchContent()
            CatalogDestination.GlassMaterials -> GlassMaterialsContent()
            CatalogDestination.GlassSettings -> GlassSettingsContent()
            CatalogDestination.VideoPlayer -> VideoPlayerContent()
            CatalogDestination.TabsSidebar -> TabsSidebarContent()
            CatalogDestination.CustomGlass -> CustomGlassContent()
            CatalogDestination.UIKit -> UIKitCatalogContent()
            CatalogDestination.UIKitPickers -> UIKitPickersContent(onBack = { destination = CatalogDestination.Home })
            CatalogDestination.UIKitLists -> UIKitListsContent(onBack = { destination = CatalogDestination.Home })
            CatalogDestination.UIKitCompositions -> UIKitCompositionsContent(onBack = { destination = CatalogDestination.Home })
            CatalogDestination.UIKitControls -> UIKitControlsContent(onBack = { destination = CatalogDestination.Home })
            CatalogDestination.UIKitColorsTint -> UIKitColorsTintContent(
                onBack = { destination = CatalogDestination.Home },
                globalTintColor = globalTintColor,
                onGlobalTintColorChange = { globalTintColor = it },
            )

            CatalogDestination.LockScreen -> LockScreenContent()
            CatalogDestination.DynamicIsland -> DynamicIslandContent()
            CatalogDestination.ControlCenter -> ControlCenterContent()
            CatalogDestination.Magnifier -> MagnifierContent()

            CatalogDestination.GlassPlayground -> GlassPlaygroundContent()
            CatalogDestination.AdaptiveLuminanceGlass -> AdaptiveLuminanceGlassContent()
            CatalogDestination.ProgressiveBlur -> ProgressiveBlurContent()
            CatalogDestination.ScrollContainer -> ScrollContainerContent()
            CatalogDestination.LazyScrollContainer -> LazyScrollContainerContent()
        }

        BackHandler(destination != CatalogDestination.Home) {
            destination = CatalogDestination.Home
        }
    }
}
