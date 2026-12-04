package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LiquidSheetHeader
import com.kyant.backdrop.catalog.components.SheetDetent
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.catalog.components.rememberVideoPlayerState
import com.kyant.backdrop.uikit.AVPlayerViewController
import com.kyant.backdrop.uikit.UIAlertAction
import com.kyant.backdrop.uikit.UIAlertController
import com.kyant.backdrop.uikit.UIBarButtonItem
import com.kyant.backdrop.uikit.UIBlurEffect
import com.kyant.backdrop.uikit.UIButton
import com.kyant.backdrop.uikit.UIButtonConfiguration
import com.kyant.backdrop.uikit.UICornerConfiguration
import com.kyant.backdrop.uikit.UIGlassContainerEffect
import com.kyant.backdrop.uikit.UIGlassEffect
import com.kyant.backdrop.uikit.UIMenu
import com.kyant.backdrop.uikit.UINavigationScaffold
import com.kyant.backdrop.uikit.UIPageControl
import com.kyant.backdrop.uikit.UIProgressView
import com.kyant.backdrop.uikit.UISearchBar
import com.kyant.backdrop.uikit.UISegmentedControl
import com.kyant.backdrop.uikit.UISlider
import com.kyant.backdrop.uikit.UIStepper
import com.kyant.backdrop.uikit.UISwitch
import com.kyant.backdrop.uikit.UIReturnKeyType
import com.kyant.backdrop.uikit.UITabBar
import com.kyant.backdrop.uikit.UITableView
import com.kyant.backdrop.uikit.UITableViewCellAccessoryType
import com.kyant.backdrop.uikit.UITextField
import com.kyant.backdrop.uikit.UIVisualEffectView
import com.kyant.backdrop.uikit.uiAlertController
import com.kyant.backdrop.uikit.uiContextMenuInteraction
import com.kyant.shapes.RoundedRectangle
import glass.app.generated.resources.Res
import glass.app.generated.resources.wallpaper_light
import org.jetbrains.compose.resources.painterResource

@Composable
fun UIKitCatalogContent() {
    var sortIndex by remember { mutableIntStateOf(0) }
    var glassEffectEnabled by remember { mutableStateOf(true) }
    var clearGlassMode by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.68f) }
    var quantity by remember { mutableIntStateOf(3) }
    var searchQuery by remember { mutableStateOf("") }
    var currentPage by remember { mutableIntStateOf(1) }
    var statusBanner by remember { mutableStateOf("Ready — zero manual Backdrop parameters") }
    var notificationsOn by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var routeActive by remember { mutableStateOf(false) }
    var showPreviews by remember { mutableStateOf(true) }
    var userName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val player = rememberVideoPlayerState()

    val sortOptions = listOf("Recent", "Favorites", "Shared")

    val moreMenu = remember(sortIndex) {
        UIMenu.build(title = "Options") {
            section("Sort Order") {
                sortOptions.forEachIndexed { idx, label ->
                    action(
                        title = label,
                        image = GlassIcons.Star,
                        checked = sortIndex == idx,
                    ) {
                        sortIndex = idx
                        statusBanner = "Sorted by $label"
                    }
                }
            }
            submenu("Share As", image = GlassIcons.Share) {
                action("Copy Link", image = GlassIcons.Copy) { statusBanner = "Copied link" }
                action("Save Archive", image = GlassIcons.Folder) { statusBanner = "Saved archive" }
            }
            section {
                action("Reset Demo", image = GlassIcons.Trash, destructive = true) {
                    sortIndex = 0
                    volume = 0.68f
                    quantity = 3
                    statusBanner = "Reset all controls"
                }
            }
        }
    }

    val sortMenu = remember(sortIndex) {
        UIMenu.build {
            sortOptions.forEachIndexed { idx, label ->
                action(title = label, checked = sortIndex == idx) { sortIndex = idx }
            }
        }
    }

    UINavigationScaffold(
        title = "UIKit Liquid Glass",
        subtitle = statusBanner,
        trailingItems = listOf(
            UIBarButtonItem.icon(GlassIcons.Heart, "Favorite") { statusBanner = "Favorited" },
            UIBarButtonItem.icon(GlassIcons.Ellipsis, "More", menu = moreMenu),
        ),
        toolbarItems = listOf(
            UIBarButtonItem.icon(GlassIcons.Share, "Share") { statusBanner = "Toolbar: Share" },
            UIBarButtonItem.icon(GlassIcons.Bookmark, "Bookmark") { statusBanner = "Toolbar: Bookmark" },
            UIBarButtonItem.flexibleSpace(),
            UIBarButtonItem.system(UIBarButtonItem.SystemItem.Compose) { statusBanner = "Toolbar: Compose" },
        ),
        background = {
            Image(
                painter = painterResource(Res.drawable.wallpaper_light),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (isGlassDark()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
            }
        },
    ) { contentPadding ->
        val vc = viewController
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                UISearchBar(
                    text = searchQuery,
                    onTextChange = { searchQuery = it },
                    placeholder = "UISearchBar (auto backdrop)",
                )

                // 1. UIVisualEffectView + UIGlassEffect + UICornerConfiguration
                UIVisualEffectView(
                    effect = UIBlurEffect(UIBlurEffect.Style.SystemThinMaterial),
                    cornerConfiguration = UICornerConfiguration.corners(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            "UIVisualEffectView & UIGlassEffect",
                            style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("Animate effect (Regular ↔ Identity)", style = TextStyle(GlassColors.label(), 15.sp))
                            UISwitch(isOn = glassEffectEnabled, onValueChange = { glassEffectEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("Clear Glass style (.clear)", style = TextStyle(GlassColors.label(), 15.sp))
                            UISwitch(isOn = clearGlassMode, onValueChange = { clearGlassMode = it })
                        }
                        UIVisualEffectView(
                            effect = when {
                                !glassEffectEnabled -> UIGlassEffect(UIGlassEffect.Style.Identity)
                                clearGlassMode -> UIGlassEffect.clear(isInteractive = true)
                                else -> UIGlassEffect.regular(isInteractive = true)
                            },
                            cornerConfiguration = UICornerConfiguration.containerConcentric(minimum = 14.dp, inset = 10.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) {
                            BasicText(
                                if (glassEffectEnabled) "Hold & drag this nested concentric UIGlassEffect" else "UIGlassEffect.Style.Identity (off)",
                                style = TextStyle(GlassColors.label(), 14.sp, FontWeight.Medium),
                            )
                        }
                    }
                }

                // 2. UIButtonConfiguration & UIGlassContainerEffect
                UIVisualEffectView(
                    effect = UIBlurEffect(UIBlurEffect.Style.SystemThinMaterial),
                    cornerConfiguration = UICornerConfiguration.corners(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            "UIButton.Configuration & UIGlassContainerEffect",
                            style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UIButton(
                                configuration = UIButtonConfiguration.glass(title = ".glass()", image = GlassIcons.Star),
                                onClick = { statusBanner = "Tapped .glass()" },
                            )
                            UIButton(
                                configuration = UIButtonConfiguration.prominentGlass(title = ".prominentGlass()", image = GlassIcons.Check),
                                onClick = { statusBanner = "Tapped .prominentGlass()" },
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UIButton(
                                configuration = UIButtonConfiguration.clearGlass(title = ".clearGlass()"),
                                onClick = { statusBanner = "Tapped .clearGlass()" },
                            )
                            UIButton(
                                title = "Pull-Down UIMenu",
                                image = GlassIcons.ChevronDown,
                                menu = moreMenu,
                                showsMenuAsPrimaryAction = true,
                            )
                        }
                        BasicText(
                            "UIGlassContainerEffect(spacing = 18.dp):",
                            style = TextStyle(GlassColors.secondaryLabel(), 13.sp),
                        )
                        UIVisualEffectView(effect = UIGlassContainerEffect(spacing = 18.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UIButton(icon = GlassIcons.Play, contentDescription = "Play") { statusBanner = "Play" }
                                UIButton(icon = GlassIcons.Heart, contentDescription = "Like") { statusBanner = "Liked" }
                                UIButton(icon = GlassIcons.Share, contentDescription = "Share") { statusBanner = "Shared" }
                            }
                        }
                    }
                }

                // 3. Imperative UIViewController.present(...)
                UIVisualEffectView(
                    effect = UIBlurEffect(UIBlurEffect.Style.SystemThinMaterial),
                    cornerConfiguration = UICornerConfiguration.corners(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BasicText(
                            "UIViewController.present(...) — Imperative Modals",
                            style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            UIButton("Present Alert", prominent = true, onClick = {
                                val alert = uiAlertController(
                                    title = "Rename Collection",
                                    message = "Presented via viewController.present(alert) with zero boolean state.",
                                ) {
                                    val field = addTextField {
                                        placeholder = "Collection title"
                                    }
                                    addAction("Cancel", UIAlertAction.Style.Cancel)
                                    val save = addAction("Save", UIAlertAction.Style.Preferred) {
                                        statusBanner = "Saved '${field.text.ifEmpty { "Untitled" }}'"
                                    }
                                    preferredAction = save
                                }
                                vc.present(alert)
                            })
                            UIButton("Action Sheet", onClick = {
                                vc.present(
                                    uiAlertController(
                                        title = "Export Photo",
                                        message = "Choose a destination format.",
                                        preferredStyle = UIAlertController.Style.ActionSheet,
                                    ) {
                                        addAction("Save as HEIC") { statusBanner = "Exported HEIC" }
                                        addAction("Share ProRAW") { statusBanner = "Exported ProRAW" }
                                        addAction("Delete Original", UIAlertAction.Style.Destructive) { statusBanner = "Deleted" }
                                        addAction("Cancel", UIAlertAction.Style.Cancel)
                                    }
                                )
                            })
                        }
                        UIButton(
                            title = "Present Sheet (auto nested backdrop)",
                            image = GlassIcons.Rows,
                            onClick = {
                                vc.presentSheet(
                                    title = "Inspector",
                                    detents = listOf(SheetDetent.Medium, SheetDetent.Large),
                                ) {
                                    LiquidSheetHeader(
                                        title = "Inspector",
                                        trailing = {
                                            // Inside the sheet, UIButton automatically samples sheet.backdrop!
                                            UIButton(icon = GlassIcons.Check, contentDescription = "Done", prominent = true, onClick = { vc.dismiss() })
                                        },
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        BasicText(
                                            "Controls inside presentSheet automatically sample the sheet's own backdrop via LocalGlassBackdrop.",
                                            style = TextStyle(GlassColors.secondaryLabel(), 14.sp),
                                        )
                                        UISegmentedControl(
                                            items = sortOptions,
                                            selectedSegmentIndex = sortIndex,
                                            onSegmentSelected = { sortIndex = it },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        UISlider(value = volume, onValueChange = { volume = it })
                                    }
                                }
                            },
                        )
                    }
                }

                // 4. Value-based UIKit Controls & UIContextMenuInteraction
                UIVisualEffectView(
                    effect = UIBlurEffect(UIBlurEffect.Style.SystemThinMaterial),
                    cornerConfiguration = UICornerConfiguration.corners(28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BasicText(
                            "Value-Based Controls & Context Menu",
                            style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold),
                        )
                        UISegmentedControl(
                            items = sortOptions,
                            selectedSegmentIndex = sortIndex,
                            onSegmentSelected = { sortIndex = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UISlider(
                            value = volume,
                            onValueChange = { volume = it },
                            minimumValueImage = GlassIcons.Minus,
                            maximumValueImage = GlassIcons.Plus,
                        )
                        UIProgressView(progress = volume)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("UIStepper: $quantity items", style = TextStyle(GlassColors.label(), 15.sp))
                            UIStepper(value = quantity, onValueChange = { quantity = it }, range = 1..20)
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            UIPageControl(
                                numberOfPages = 5,
                                currentPage = currentPage,
                                onPageChange = { currentPage = it },
                                backgroundStyleProminent = true,
                            )
                        }

                        val cardPreview: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(RoundedRectangle(20.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6))))
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    GlassIcon(GlassIcons.Star, Color.White, Modifier.size(24.dp))
                                    Column {
                                        BasicText("UIContextMenuInteraction", style = TextStyle(Color.White, 16.sp, FontWeight.SemiBold))
                                        BasicText("Long-press this card to lift & open UIMenu", style = TextStyle(Color.White.copy(alpha = 0.8f), 13.sp))
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .uiContextMenuInteraction(
                                    menu = moreMenu,
                                    onClick = { statusBanner = "Tapped context-menu card" },
                                    preview = cardPreview,
                                )
                        ) {
                            cardPreview()
                        }
                    }
                }

                UITableView {
                    section(header = "UITableView", footer = "Cells, accessories, pop-up menus and text fields, with separators placed for you.") {
                        cell("Settings", secondaryText = "General", image = GlassIcons.Gear, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator) {
                            statusBanner = "Selected Settings"
                        }
                        cell("Notifications", image = GlassIcons.Airplane, accessoryView = {
                            UISwitch(isOn = notificationsOn, onValueChange = { notificationsOn = it })
                        })
                        menu("Sort By", selection = sortOptions[sortIndex], menu = sortMenu)
                        cell(
                            "Show Previews",
                            accessoryType = if (showPreviews) UITableViewCellAccessoryType.Checkmark else UITableViewCellAccessoryType.None,
                        ) { showPreviews = !showPreviews }
                    }
                    section(header = "UITextField") {
                        textField(userName, { userName = it }, "Name")
                        textField(password, { password = it }, "Password", isSecureTextEntry = true, returnKeyType = UIReturnKeyType.Done)
                    }
                }

                UITextField(note, { note = it }, "UITextField (.roundedRect)")

                BasicText("UITabBar", Modifier.padding(start = 16.dp), style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
                UITabBar(
                    items = listOf(GlassIcons.House to "Home", GlassIcons.Search to "Search", GlassIcons.Bookmark to "Saved", GlassIcons.Gear to "Settings"),
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                )

                AVPlayerViewController(
                    player = player,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedRectangle(20.dp)),
                    showsFullscreenButton = false,
                    onRoutePicker = { routeActive = !routeActive },
                    isExternalPlaybackActive = routeActive,
                ) {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF1C1C1E), Color(0xFFFF375F)))))
                }
            }
        }
    }
}
