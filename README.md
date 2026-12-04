# Liquid Glass (Backdrop)

![frontPhoto](artworks/banner.jpg)

A customizable Liquid Glass effect library for Compose Multiplatform.

## Docs

[![Maven Central](https://img.shields.io/maven-central/v/io.github.kyant0/backdrop)](https://central.sonatype.com/artifact/io.github.kyant0/backdrop)

[Documentation](https://kyant.gitbook.io/backdrop)

## JitPack

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// build.gradle.kts
dependencies {
    // iOS 26 Liquid Glass components (also pulls in :backdrop)
    implementation("com.github.tqmane.AndroidLiquidGlass:components:<tag or commit>")
    // or only the low-level backdrop / glass effects
    implementation("com.github.tqmane.AndroidLiquidGlass:backdrop:<tag or commit>")
}
```

[![JitPack](https://jitpack.io/v/tqmane/AndroidLiquidGlass.svg)](https://jitpack.io/#tqmane/AndroidLiquidGlass)

## Quick Start (UIKit-Style API)

Use the `com.kyant.backdrop.uikit` layer to build iOS 26 Liquid Glass screens just like Apple's UIKit — with **zero manual `Backdrop` plumbing**, value-based controls, `UIButtonConfiguration`, `UIVisualEffectView(UIGlassEffect)`, and imperative `viewController.present(...)` modals:

```kotlin
import com.kyant.backdrop.uikit.*

@Composable
fun LibraryScreen() {
    var filterIndex by remember { mutableIntStateOf(0) }
    var notificationsOn by remember { mutableStateOf(true) }

    val sortMenu = UIMenu.build("Sort By") {
        section {
            action("Date Added", checked = true) {}
            action("Title") {}
        }
        action("Clear History", destructive = true) {}
    }

    UINavigationScaffold(
        title = "Library",
        trailingItems = listOf(
            UIBarButtonItem.icon(GlassIcons.Heart, "Favorites"),
            UIBarButtonItem.icon(GlassIcons.Ellipsis, "More", menu = sortMenu),
        ),
        toolbarItems = listOf(
            UIBarButtonItem.system(UIBarButtonItem.SystemItem.Share),
            UIBarButtonItem.flexibleSpace(),
            UIBarButtonItem.system(UIBarButtonItem.SystemItem.Compose),
        ),
        // Glass controls in the page refract this layer.
        background = { Image(painterResource(Res.drawable.wallpaper_light), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) },
    ) { contentPadding ->
        val controller = viewController // nested layout scopes hide the scope's implicit receiver
        Column(Modifier.padding(contentPadding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            UISegmentedControl(
                items = listOf("All", "Albums", "Favorites"),
                selectedSegmentIndex = filterIndex,
                onSegmentSelected = { filterIndex = it },
            )
            UISwitch(isOn = notificationsOn, onValueChange = { notificationsOn = it })

            UIButton(
                configuration = UIButtonConfiguration.prominentGlass(title = "New Folder", image = GlassIcons.Plus),
                onClick = {
                    controller.present(
                        uiAlertController("New Folder", "Enter a name for this folder.") {
                            addTextField { placeholder = "Folder name" }
                            addAction("Cancel", UIAlertAction.Style.Cancel)
                            addAction("Create", UIAlertAction.Style.Preferred) {}
                        }
                    )
                },
            )
        }
    }
}
```

Every catalog component has a UIKit-style entry point: `UIButton`, `UISwitch`, `UISlider`, `UISegmentedControl`, `UIStepper`, `UIPageControl`, `UIProgressView`, `UIActivityIndicatorView`, `UICircularGauge`, `UISearchBar`, `UITextField`, `UITableView` (`.insetGrouped` sections with cells, accessories, pop-up menus and text fields), `UIVisualEffectView`, `UINavigationBar` / `UIToolbar` / `UINavigationScaffold`, `UITabBar` / `UITabBarController`, `UISplitViewController`, `AVPlayerViewController`, and `viewController.present(...)` / `presentSheet` / `presentMenu` / `presentPopover` / `Modifier.uiContextMenuInteraction`. The Dynamic Island has no UIKit counterpart (it is ActivityKit on iOS) and stays `LiquidDynamicIsland`.

Android XML / imperative `ViewGroup` apps can also mount `UIGlassSceneAndroidView`, `UIVisualEffectAndroidView`, and `UIButtonAndroidView` directly via `addView(...)`.

## Components

Integrating the library with an AI coding agent (or by hand)? Start with the short task-based docs in [docs/ai](docs/ai/README.md): setup, UIKit components, iPhone/iPad layouts, backdrops and pitfalls.

See the [implementation guide](docs/IMPLEMENTATION_GUIDE.md) for the architecture, every iOS 26 component in the catalog (segmented control, sheets, alerts, menus, video player, ...), and common pitfalls.

The library does not include any high-level components; you will need to create your own.
Below are some example components:

- [LiquidButton](/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidButton.kt)
- [LiquidToggle](/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidToggle.kt)
- [LiquidSlider](/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidSlider.kt)
- [LiquidBottomTabs](/app/src/commonMain/kotlin/com/kyant/backdrop/catalog/components/LiquidBottomTabs.kt)

## Comparison with iOS 26

Screenshots of the iOS 26 simulator next to the [catalog app](#demo) on an Android emulator. Each image shows iOS on the left and Android on the right, in light and dark mode.

### Buttons

![Buttons: iOS 26 vs Android](docs/images/compare/buttons.jpg)

### Segmented control

![Segmented control: iOS 26 vs Android](docs/images/compare/seg.jpg)

### Stepper

![Stepper: iOS 26 vs Android](docs/images/compare/stepper.jpg)

### Page control

![Page control: iOS 26 vs Android](docs/images/compare/pagecontrol.jpg)

### Progress and activity indicators

![Progress and activity indicators: iOS 26 vs Android](docs/images/compare/progress.jpg)

### Search bar

![Search bar: iOS 26 vs Android](docs/images/compare/search.jpg)

### Toolbar and navigation bar

![Toolbar and navigation bar: iOS 26 vs Android](docs/images/compare/toolbar.jpg)

### Menu

![Menu: iOS 26 vs Android](docs/images/compare/menu.jpg)

### Context menu

![Context menu: iOS 26 vs Android](docs/images/compare/context-menu.jpg)

### Popover

![Popover: iOS 26 vs Android](docs/images/compare/popover.jpg)

### Sheet (medium detent)

![Sheet (medium detent): iOS 26 vs Android](docs/images/compare/sheet-medium.jpg)

### Sheet (large detent)

![Sheet (large detent): iOS 26 vs Android](docs/images/compare/sheet-large.jpg)

### Alert (two buttons)

![Alert (two buttons): iOS 26 vs Android](docs/images/compare/alert-two.jpg)

### Alert (three buttons)

![Alert (three buttons): iOS 26 vs Android](docs/images/compare/alert-three.jpg)

### Materials

![Materials: iOS 26 vs Android](docs/images/compare/materials.jpg)

### Bottom tab bar

![Bottom tab bar: iOS 26 vs Android](docs/images/compare/bottom-tabs.jpg)

### iPad top tab bar

| iOS 26 (iPad) | Android (tablet) |
| --- | --- |
| ![iPad tab bar light](docs/images/compare/ios-ipad-floating-tab-bar-landscape-light.jpg) | ![Tablet tab bar light](docs/images/compare/android-ipad-tabs-light.jpg) |
| ![iPad tab bar dark](docs/images/compare/ios-ipad-floating-tab-bar-landscape-dark.jpg) | ![Tablet tab bar dark](docs/images/compare/android-ipad-tabs-dark.jpg) |

## Motion comparison with iOS 26

The animations were matched frame by frame against slow-motion iOS 26 simulator recordings. In each strip, the top row is iOS and the bottom row is Android, sampled at the same timestamps. Click a strip to view it at full size.

### Segmented control tap

![Segmented control tap: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/segmented.jpg)

### Glass button press

![Glass button press: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/glass-circle-press.jpg)

### Sheet present

![Sheet present: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/sheet-present.jpg)

### Sheet detent expand

![Sheet detent expand: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/sheet-expand.jpg)

### Sheet dismiss

![Sheet dismiss: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/sheet-btn-dismiss.jpg)

### Alert present

![Alert present: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/alert-present.jpg)

### Action sheet present

![Action sheet present: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/action-sheet.jpg)

### Search open (tab bar morph)

![Search open (tab bar morph): iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/search-open.jpg)

### Search cancel

![Search cancel: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/search-cancel.jpg)

### Search return to Home

![Search return to Home: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/search-return.jpg)

### iPad popover dialog

![iPad popover dialog: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/ipad-dialog-present.jpg)

### iPad sheet present

![iPad sheet present: iOS 26 (top) vs Android (bottom)](docs/images/compare/motion/ipad-sheet-present.jpg)

## Demo

- [Backdrop Catalog](./androidApp/release/androidApp-release.apk)

![Screenshots of Backdrop Catalog](artworks/catalog_app.jpg)
