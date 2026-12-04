# Setup

## Dependency (JitPack)

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// build.gradle.kts (Android or a Compose Multiplatform commonMain source set)
dependencies {
    implementation("com.github.tqmane.AndroidLiquidGlass:components:<tag>") // brings :backdrop with it
}
```

Use the latest `vX.Y.Z` tag from the [releases](https://github.com/tqmane/AndroidLiquidGlass/releases). Each release also attaches the catalog APK, which shows every component.

Packages:

- `com.kyant.backdrop.uikit` — UIKit-style API. Start here.
- `com.kyant.backdrop.catalog.components` — the underlying `Liquid*` components, `GlassIcons`, `GlassColors`, `LocalGlassBackdrop`.
- `com.kyant.backdrop` / `com.kyant.backdrop.backdrops` — low-level backdrops and `drawBackdrop` effects.

## First screen

```kotlin
import com.kyant.backdrop.uikit.*
import com.kyant.backdrop.catalog.components.GlassIcons

@Composable
fun SettingsScreen() {
    var airplane by remember { mutableStateOf(true) }
    UINavigationScaffold(
        title = "Settings",
        prefersLargeTitles = true,
        trailingItems = listOf(UIBarButtonItem.system(UIBarButtonItem.SystemItem.Done) { /* close */ }),
        // What the glass refracts: a wallpaper, a photo, your page background.
        background = { Box(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) },
    ) { contentPadding ->
        val controller = viewController
        Column(Modifier.verticalScroll(rememberScrollState()).padding(contentPadding)) {
            UITableView {
                section(header = "Network") {
                    cell("Airplane Mode", image = GlassIcons.Airplane, accessoryView = {
                        UISwitch(isOn = airplane, onValueChange = { airplane = it })
                    })
                    cell("About", accessoryType = UITableViewCellAccessoryType.DisclosureIndicator) {
                        controller.presentSheet(title = "About") { /* sheet content */ }
                    }
                }
            }
        }
    }
}
```

What the host does for you:

- Records `background` and the scrolling page so the bars, toolbar and modals refract them.
- Provides `LocalGlassBackdrop`, so controls need no `backdrop` argument.
- Provides a `UIViewController` (`viewController` in the content scope, or `LocalUIViewController.current`) for `present`, `presentSheet`, `presentMenu`, `presentPopover` and `dismiss`.

Pick the host by the screen's shape:

| Screen | Host |
| --- | --- |
| Title bar + optional bottom toolbar | `UINavigationScaffold` |
| App-level tabs (bottom on iPhone, top bar + sidebar on iPad) | `UITabBarController` |
| Two columns (sidebar + detail) | `UISplitViewController` |
| Custom chrome over a background | `UIGlassScene(background = { ... }) { ... }` |
| Custom chrome over a scrolling page you draw yourself | `UIGlassHost(background, pageContent, overlay)` |

## Android View / XML apps

Mount `UIGlassSceneAndroidView`, `UIVisualEffectAndroidView` or `UIButtonAndroidView` with `addView(...)`. To use menus, put a Compose `UIButton` inside a `UIGlassSceneAndroidView`; a standalone `UIButtonAndroidView` ignores its menu.

## Dark mode and global intensity

Glass colors follow `isGlassDark()` (system theme by default). Provide `LocalGlassDarkAppearance` to force one appearance for a subtree. Scale all glass with `LocalLiquidGlassStyle` (`refraction`, `blur`, `opacity`; presets `LiquidGlassStyle.Clear` and `LiquidGlassStyle.Tinted`), or pass `glassStyle` to a host.
