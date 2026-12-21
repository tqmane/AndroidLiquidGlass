# UIKit-style components

Everything below is in `com.kyant.backdrop.uikit`, takes plain values (not `() -> T` lambdas), and reads `LocalGlassBackdrop` from the host, so `backdrop` is optional. Open the catalog app's **UIKit** page to see each one running.

## Controls

| API | Signature (main parameters) |
| --- | --- |
| `UIButton` | `UIButton(configuration = UIButtonConfiguration.glass(...) / prominentGlass / clearGlass / prominentClearGlass / plain / gray / tinted / filled / bordered / borderedTinted / borderedProminent, menu, changesSelectionAsPrimaryAction, isSelected, onClick)`; shorthands `UIButton(title, image, prominent)` and `UIButton(icon, contentDescription, prominent)`; legacy variants use `UISystemButton(type, onClick)` |
| `UISwitch` | `UISwitch(isOn, onValueChange, onTintColor = Unspecified, enabled = true)` |
| `UISlider` | `UISlider(value, onValueChange, range = 0f..1f, minimumValueImage, maximumValueImage, minimumTrackTintColor, maximumTrackTintColor, thumbTintColor, sliderStyle, trackConfiguration, enabled)` |
| `UISegmentedControl` | `UISegmentedControl(items: List<String>, selectedSegmentIndex: Int?, onSegmentSelected, enabledSegments, selectedSegmentTintColor)`; icon and mixed-content variants are also available |
| `UIStepper` | `UIStepper(value: Int, onValueChange, range = 0..100, stepValue = 1, wraps = false, enabled, autorepeat, isContinuous)` |
| `UIPageControl` | `UIPageControl(numberOfPages, currentPage, onPageChange, backgroundStyle, deprecated `backgroundStyleProminent` alias, preferredIndicatorImage, preferredCurrentPageIndicatorImage, progress)` |
| `UIProgressView` / `UIActivityIndicatorView` / `UICircularGauge` | `UIProgressView(progress, progressViewStyle)`, `UIActivityIndicatorView()`, `UICircularGauge(progress)` |
| `UISearchBar` | `UISearchBar(text, onTextChange, placeholder = "Search", style = Prominent / Minimal, onSearchButtonClicked)` |
| `UITextField` | `UITextField(text, onTextChange, placeholder, isSecureTextEntry, keyboardType, returnKeyType = Done)` — the `.roundedRect` field outside a table |
| `UIVisualEffectView` | `UIVisualEffectView(effect = UIGlassEffect.regular() / .clear() / .prominent() / UIGlassContainerEffect(spacing) / UIBlurEffect(...), cornerConfiguration = UICornerConfiguration.capsule() / containerConcentric() / ..., onClick) { content }` |

## Lists and forms: `UITableView`

`.insetGrouped` sections; separators, accessories and cell colors (translucent in a medium sheet, opaque in a large one) are handled for you.

```kotlin
UITableView {
    section(header = "General", footer = "Shown under the section.") {
        cell("Settings", secondaryText = "General", image = GlassIcons.Gear,
            accessoryType = UITableViewCellAccessoryType.DisclosureIndicator) { /* onSelect */ }
        cell("Notifications", accessoryView = { UISwitch(isOn = on, onValueChange = { on = it }) })
        menu("Sort By", selection = "Recent", menu = sortMenu) // pop-up button cell
        cell("Show Previews", accessoryType = UITableViewCellAccessoryType.Checkmark)
        textField(name, { name = it }, "Name", returnKeyType = UIReturnKeyType.Next)
        note("Plain text row")
        custom { /* any composable row */ }
    }
}
```

Glass accessories in a cell (a `UISwitch`, a `UIButton`) sample the cell, not the wallpaper behind the table.

## Bars

| API | Use |
| --- | --- |
| `UINavigationBar(title, titleView, subtitle, prefersLargeTitles, onBack, leadingItems, trailingItems)` | Top bar only |
| `UIToolbar(items)` | Bottom toolbar; `UIBarButtonItem.customView { ... }` embeds controls |
| `UINavigationScaffold(...)` | Both bars + page + modal host (see [setup.md](setup.md)) |
| `UITabBar(items: List<Pair<ImageVector, String>>, selectedIndex, onTabSelected, tintColor)` | A standalone bottom tab bar. It is **always at the bottom**; use `UITabBarController` for app tabs that move to the top on iPad (see [adaptive-layout.md](adaptive-layout.md)) |
| `UITabBarController(...)` / `UISplitViewController(...)` | App-level navigation; see [adaptive-layout.md](adaptive-layout.md) |

Bar items: `UIBarButtonItem.icon(image, contentDescription, style, tintColor, menu, onClick)`, `.text(title, ...)`, `.system(SystemItem.Done / Cancel / Close / Add / Edit / Share / Trash / Search / Compose / Bookmarks / More, menu, onClick)`, `.flexibleSpace()`, `.fixedSpace(width)`. Adjacent plain icon items are merged into one glass capsule automatically, like iOS 26.

## Menus, alerts, sheets, popovers

```kotlin
val menu = UIMenu.build("Sort By") {
    section {
        action("Date Added", checked = true) {}
        action("Title") {}
    }
    submenu("More") { action("Archive") {} }
    action("Delete", destructive = true) {}
}

UIButton(GlassIcons.Ellipsis, "More", menu = menu)                // menu on a button
Modifier.uiContextMenuInteraction(menu) { Preview() }             // long-press lifted preview + menu

val controller = LocalUIViewController.current                     // or `viewController` in a host scope
controller.present(uiAlertController("Delete?", "This cannot be undone.") {
    addAction("Cancel", UIAlertAction.Style.Cancel)
    addAction("Delete", UIAlertAction.Style.Destructive) { delete() }
    // Optional leading icon, tinted like the title:
    // addAction("Share", image = shareIcon) { share() }
})
controller.present(uiAlertController(preferredStyle = UIAlertController.Style.ActionSheet) { ... }, sourceBounds = rect)
controller.presentSheet(title = "Edit", detents = listOf(SheetDetent.Medium, SheetDetent.Large)) {
    // LiquidSheetScope: `backdrop` here is the sheet's own; LocalGlassBackdrop already points at it.
    LiquidSheetHeader(
        titleView = {
            UISegmentedControl(
                items = listOf("Read", "Unread"),
                selectedSegmentIndex = 0,
                onSegmentSelected = {},
            )
        },
        leading = {
            Row {
                UIButton(icon = GlassIcons.ChevronLeft, contentDescription = "Back")
                UIButton(icon = GlassIcons.Share, contentDescription = "Share")
            }
        },
        trailing = {
            UIButton(icon = GlassIcons.Close, contentDescription = "Close") { controller.dismiss() }
        },
    )
}
controller.presentPopover { /* ColumnScope */ }
controller.dismiss()
```

`LiquidSheetHeader(titleView = ...)` replaces its text title with a centered composable. Leading and trailing slots accept composite content; the center keeps equal space reserved for both sides, and text titles ellipsize when the available width is constrained.
Pass `isUndimmed = true` to `presentSheet` for an undimmed cover-style presentation.

`present(...)` throws outside a host. Check the icon names you use exist in `GlassIcons`.

## Video

`AVPlayerViewController(player = rememberVideoPlayerState(duration), showsPlaybackControls, allowsPictureInPicturePlayback, showsFullscreenButton, onDismiss, onRoutePicker, isExternalPlaybackActive) { VideoSurface() }`. The controls only change `VideoPlayerState`; connect it to your real player (ExoPlayer, AVPlayer) both ways.

The AirPlay button appears only when you pass `onRoutePicker` (`onAirPlay` on `LiquidVideoPlayer`). Open your route or Google Cast device picker there, and set `isExternalPlaybackActive` (`airPlayActive`) while casting to tint the icon with the accent color (`routeActiveTintColor` / `airPlayActiveColor`).

## Not UIKit

The Dynamic Island is ActivityKit on iOS, so it stays `BoxScope.LiquidDynamicIsland(presentation, onPresentationChange, compactLeading, compactTrailing, minimal, expanded...)` in `catalog.components`.
