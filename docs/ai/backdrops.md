# Backdrops: what the glass shows

Glass refracts and blurs **what was recorded behind it**. In this library that is a `Backdrop`. With the UIKit-style hosts you rarely touch one: the host records the background and page, and provides `LocalGlassBackdrop` to every control. Read this when you build custom chrome or a glass element shows the wrong thing.

## The three rules

1. **Glass is never inside the layer it samples.** Record content with `Modifier.layerBackdrop(backdrop)` on a sibling, then draw the glass above it. Glass that samples its own layer records itself; on Android this can crash the RenderThread.

   ```kotlin
   val backdrop = rememberLayerBackdrop()
   Box(Modifier.fillMaxSize()) {
       Box(Modifier.matchParentSize().layerBackdrop(backdrop)) { Wallpaper() } // recorded
       UIButton("Done", backdrop = backdrop) {}                                  // sibling above it
   }
   ```

2. **Glass on glass samples the glass below.** Sheets, alerts, menus and popovers export their own backdrop. Controls inside them must use that one (`LiquidSheetScope.backdrop`, or just `LocalGlassBackdrop.current`, which the panel already overrides). A control that samples the page instead shows the wallpaper through a white sheet.

3. **Accessories sample what is directly behind them.** A switch in a table cell must show the cell, not the wallpaper behind the table. `UITableView` does this by recording the cell background and combining it with the outer backdrop: `rememberCombinedBackdrop(LocalGlassBackdrop.current, cellBackdrop)`. Do the same for custom containers that draw an opaque or tinted surface under glass.

## Building blocks

| API | Use |
| --- | --- |
| `rememberLayerBackdrop()` + `Modifier.layerBackdrop(b)` | Record content into a backdrop |
| `rememberCombinedBackdrop(a, b)` | Sample several layers (outer page + local surface) |
| `emptyBackdrop()` | Default of `LocalGlassBackdrop` outside a host; glass then only shows its tint |
| `CompositionLocalProvider(LocalGlassBackdrop provides b)` | Give a subtree a different backdrop |
| `UIGlassHost(background, pageContent, overlay)` | Records `background` + `pageContent`; glass goes in `overlay` |
| `UIGlassScene(background) { ... }` | Records `background` only; content is glass over it |
| `UIVisualEffectView(UIGlassEffect.regular())` | A glass surface that also exports its own backdrop to its children |

Video and image surfaces are backdrops too: `AVPlayerViewController` records its frame, so the controls refract the video.

More detail: [implementation guide §1-2](../IMPLEMENTATION_GUIDE.md#1-core-model-who-samples-what).
