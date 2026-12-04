# Pitfalls

| Symptom | Cause | Fix |
| --- | --- | --- |
| `present(...)` throws or nothing appears | Called outside a host | Put the screen inside `UINavigationScaffold`, `UITabBarController`, `UISplitViewController`, `UIGlassScene` or `UIGlassHost`. |
| Glass shows nothing but a flat tint | `LocalGlassBackdrop` is `emptyBackdrop()` (no host) | Use a host, or record a backdrop and pass it. See [backdrops.md](backdrops.md). |
| RenderThread crash, flicker, or glass shows itself | Glass samples the layer it is drawn in | Record on a sibling; never put glass inside its own `layerBackdrop`. |
| A button in a sheet or a switch in a cell shows the wallpaper | Sampled the page instead of the panel or cell | Use `LocalGlassBackdrop.current` / `LiquidSheetScope.backdrop`; for custom cells combine backdrops like `UITableView`. |
| Tabs stay at the bottom on a tablet | Used `UITabBar` | Use `UITabBarController`; `UITabBar` is bottom-only. See [adaptive-layout.md](adaptive-layout.md). |
| Phone layout on a large tablet | Window is < 600 dp (split screen, freeform) | Expected: layouts follow the window, like iPad multitasking. |
| Content under the bars | Ignored the host's `PaddingValues` | Apply `contentPadding` from the host's content lambda. |
| Tab selection does not change (`Liquid*` components) | Passed an `Int` where `() -> Int` is expected | Pass `{ selectedTab }`. The `UI*` layer takes plain values. |
| Sheet does not scroll, or the drag fights the list | Scroll modifier missing or wrong | `Modifier.weight(1f, fill = false).verticalScroll(...)` inside the sheet. |
| Rotation closes a sheet or resets tabs | Activity recreated | `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize"` or `rememberSaveable`. |
| Glass looks light over a video in light mode | Colors follow the system theme | `CompositionLocalProvider(LocalGlassDarkAppearance provides true)` (the video player already does). |
| Back leaves the page instead of closing an overlay | Custom overlay without a handler | Use the provided overlays; they register `BackHandler(visible)`. |
| Negative padding crash | `Modifier.padding((-16).dp)` | Never use negative padding; use `offset` or a parameter. |
| Unknown `GlassIcons.X` | Icon does not exist | Check `GlassIcons.kt`, or pass your own `ImageVector`. |

Contributor-level pitfalls (drawing, lenses, build setup): [implementation guide §7-8](../IMPLEMENTATION_GUIDE.md#7-pitfalls-that-already-caused-bugs).
