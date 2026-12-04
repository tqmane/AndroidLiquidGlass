# iPhone and iPad layouts

The library switches between the iPhone (compact) and iPad (regular) layouts by itself. The breakpoint is **600 dp** (`RegularWidthBreakpoint`), measured from the component's own layout constraints, not from the device or display metrics. An Android tablet in split screen or a freeform window therefore gets the phone layout when its window is narrow, just like an iPad in Slide Over.

Do not write `if (isTablet)` yourself. Use the components below and test by resizing the window.

## App tabs: `UITabBarController`

The tab bar moves automatically: **bottom on iPhone, top on iPad.** This is SwiftUI `TabView` with `.sidebarAdaptable`.

| Width | Layout |
| --- | --- |
| < 600 dp | Bottom tab bar. A `search = true` tab is a separate glass circle; selecting it morphs the bar into a search field. |
| >= 600 dp | Floating tab bar at the top center with a sidebar toggle inside it. The toggle slides in a sidebar and fades the top bar out. |

```kotlin
val tabs = listOf(
    LiquidTabItem("home", "Home", GlassIcons.House),
    LiquidTabItem("saved", "Saved", GlassIcons.Bookmark),
    LiquidTabItem("settings", "Settings", GlassIcons.Gear),
    LiquidTabItem("search", "Search", GlassIcons.Search, search = true),
)
var selected by rememberSaveable { mutableStateOf("home") }
var query by rememberSaveable { mutableStateOf("") }

UITabBarController(
    tabs = tabs,
    selectedKey = selected,
    onSelect = { selected = it },
    // Optional: the iPad sidebar. The first, untitled section is normally the same tabs;
    // later sections are extra destinations only the sidebar shows.
    sidebarSections = listOf(
        LiquidSidebarSection(null, tabs),
        LiquidSidebarSection("Library", listOf(LiquidTabItem("recent", "Recent", GlassIcons.Clock))),
    ),
    searchQuery = query,
    onSearchQueryChange = { query = it },
) { contentPadding ->
    // Apply contentPadding: it already clears the bars, the sidebar and the system bars.
    when (selected) {
        "home" -> HomePage(contentPadding)
        "search" -> SearchResults(query, contentPadding)
        else -> OtherPage(selected, contentPadding)
    }
}
```

- `UITabBarController` is also a modal host: `LocalUIViewController.current.present(...)` works inside `content`.
- Do not wrap it in another host or backdrop scaffold; it records `content` into its own backdrop.
- `UITabBar` (standalone) is **always at the bottom** and never moves. Use it only for a tab bar inside a screen, not for app navigation.
- Lower-level equivalent: `LiquidAdaptiveTabScaffold` in `catalog.components` (same behavior, more knobs such as tab widths).

## Two columns: `UISplitViewController`

SwiftUI `NavigationSplitView`: a sidebar plus detail content.

```kotlin
UISplitViewController(
    sections = listOf(LiquidSidebarSection("Mail", listOf(LiquidTabItem("inbox", "Inbox", GlassIcons.Folder)))),
    selectedKey = selected,
    onSelect = { selected = it },
    title = "Mailboxes",
) { contentPadding -> Detail(selected, contentPadding) }
```

| Width | Sidebar |
| --- | --- |
| < 600 dp | Closed; a glass toggle at the top start opens it over the content. |
| 600-999 dp (iPad portrait) | Opens over dimmed content; tapping the dim closes it. |
| >= 1000 dp (iPad landscape) | Open by default, beside the content. |

## Sheets, action sheets and menus

These switch on their own too; you call the same API on both:

| Component | iPhone | iPad (>= 600 dp) |
| --- | --- | --- |
| `presentSheet` / `LiquidSheet` | Bottom sheet, full width, medium/large detents | Centered form sheet, 580 dp wide, all corners rounded |
| Sheet toolbar header | X and check glass icon buttons | Grey Cancel and blue Done capsules |
| Action sheet (`UIAlertController.Style.ActionSheet`) | Bottom panel with Cancel | Popover anchored to `sourceBounds`, Cancel hidden |
| Submenus (`UIMenu.submenu`) | Stacked over the parent | Cascade beside the parent (decided from the window width) |

Inside sheet content, read `isFormSheet` from `LiquidSheetScope` to pick header controls; never measure the screen yourself.

## Checklist

- Try a phone, a tablet in portrait and landscape, and a tablet in split screen.
- Keep selection in `rememberSaveable` (or declare `android:configChanges`) so rotation does not reset tabs or close sheets.
