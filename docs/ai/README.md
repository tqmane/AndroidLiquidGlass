# Using AndroidLiquidGlass from an AI coding agent

Short, task-sized docs for agents (and people) who add this library to an app. Read the one that matches the task; each is self-contained.

| Task | Read |
| --- | --- |
| Add the dependency and build the first glass screen | [setup.md](setup.md) |
| Pick the UIKit-style API for a control, bar, list, menu, alert or sheet | [uikit-components.md](uikit-components.md) |
| Tabs, sidebars and sheets that switch between iPhone and iPad layouts | [adaptive-layout.md](adaptive-layout.md) |
| Decide which backdrop a glass element samples (and avoid crashes) | [backdrops.md](backdrops.md) |
| Something looks or behaves wrong | [pitfalls.md](pitfalls.md) |

Rules that hold everywhere:

1. Prefer the UIKit-style layer (`com.kyant.backdrop.uikit`). It wires backdrops, modal hosts and adaptive layouts for you.
2. Put the whole screen inside one host: `UINavigationScaffold`, `UITabBarController`, `UISplitViewController`, `UIGlassScene` or `UIGlassHost`. Controls and `viewController.present(...)` only work inside a host.
3. Never pass a backdrop to glass that is drawn inside that same backdrop's layer (see [backdrops.md](backdrops.md)).
4. Let the components decide iPhone vs iPad from their own width; never branch on the device or screen size yourself (see [adaptive-layout.md](adaptive-layout.md)).
5. Contributing a new component to this repository instead? Read the [implementation guide](../IMPLEMENTATION_GUIDE.md).
