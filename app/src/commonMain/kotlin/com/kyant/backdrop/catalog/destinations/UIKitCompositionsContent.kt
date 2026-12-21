package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LiquidSheetHeader
import com.kyant.backdrop.catalog.components.LiquidSheetScope
import com.kyant.backdrop.catalog.components.LocalGlassDarkAppearance
import com.kyant.backdrop.catalog.components.SheetDetent
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.uikit.UIActivityIndicatorView
import com.kyant.backdrop.uikit.UIBarButtonItem
import com.kyant.backdrop.uikit.UIButton
import com.kyant.backdrop.uikit.UIButtonConfiguration
import com.kyant.backdrop.uikit.UIColorWell
import com.kyant.backdrop.uikit.UIDate
import com.kyant.backdrop.uikit.UIDatePicker
import com.kyant.backdrop.uikit.UIDatePickerMode
import com.kyant.backdrop.uikit.UIDatePickerStyle
import com.kyant.backdrop.uikit.UIGlassContainerEffect
import com.kyant.backdrop.uikit.UIGlassEffect
import com.kyant.backdrop.uikit.UIGlassHost
import com.kyant.backdrop.uikit.UINavigationBar
import com.kyant.backdrop.uikit.UITabBar
import com.kyant.backdrop.uikit.UIToolbar
import com.kyant.backdrop.uikit.UIViewController
import com.kyant.backdrop.uikit.UIPageControl
import com.kyant.backdrop.uikit.UIProgressView
import com.kyant.backdrop.uikit.UISearchBar
import com.kyant.backdrop.uikit.UISegmentedControl
import com.kyant.backdrop.uikit.UISlider
import com.kyant.backdrop.uikit.UIStepper
import com.kyant.backdrop.uikit.UISwitch
import com.kyant.backdrop.uikit.UITableView
import com.kyant.backdrop.uikit.UITableViewCellAccessoryType
import com.kyant.backdrop.uikit.UITableViewStyle
import com.kyant.backdrop.uikit.UITextField
import com.kyant.backdrop.uikit.UITextFieldViewMode
import com.kyant.backdrop.uikit.UIVisualEffectView
import com.kyant.backdrop.uikit.UIAlertAction
import com.kyant.backdrop.uikit.UIAlertController
import com.kyant.backdrop.uikit.UICornerConfiguration
import com.kyant.backdrop.uikit.UIMenu
import com.kyant.backdrop.uikit.UIReturnKeyType
import com.kyant.backdrop.uikit.rememberUIViewController
import com.kyant.backdrop.uikit.uiContextMenuInteraction
import com.kyant.backdrop.uikit.uiAlertController

@Composable
fun UIKitCompositionsContent(onBack: () -> Unit) {
    val viewController = rememberUIViewController()
    var navigationSegment by remember { mutableIntStateOf(0) }
    var toolbarValue by remember { mutableFloatStateOf(0.62f) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Ready") }
    var showLineReceiptDemo by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalGlassDarkAppearance provides if (showLineReceiptDemo) false else isGlassDark(),
    ) {
        UIGlassHost(
            viewController = viewController,
            background = {
                if (showLineReceiptDemo) {
                    LineChatWallpaper()
                } else {
                    CompositionsWallpaper()
                }
            },
            pageContent = {
                Box(Modifier.fillMaxSize()) {
                    if (!showLineReceiptDemo) {
                        Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 112.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CompositionPanel("Presentations") {
                    BasicText(
                        "Stack sheets, alerts, menus, popovers, and context menus without replacing the page.",
                        style = TextStyle(GlassColors.secondaryLabel(), 14.sp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UIButton(
                            title = "Sheet detents",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                viewController.presentSheet(
                                    title = "Detents",
                                    detents = listOf(SheetDetent.Fraction(0.3f), SheetDetent.Medium, SheetDetent.Large),
                                ) {
                                    StandardSheetContent(viewController, onStatus = { status = it })
                                }
                            },
                        )
                        UIButton(
                            title = "Undimmed cover",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                viewController.presentSheet(
                                    title = "Full Screen",
                                    detents = listOf(SheetDetent.Large),
                                    prefersGrabberVisible = false,
                                    allowFormSheet = false,
                                    isUndimmed = true,
                                ) {
                                    CoverSheetContent(viewController)
                                }
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UIButton(
                            title = "Alert with text field",
                            modifier = Modifier.weight(1f),
                            onClick = { viewController.present(nameAlert { status = it }) },
                        )
                        UIButton(
                            title = "Action sheet",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                viewController.present(
                                    uiAlertController(
                                        title = "Export",
                                        message = "Choose a format.",
                                        preferredStyle = UIAlertController.Style.ActionSheet,
                                    ) {
                                        addAction("Save as JPEG") { status = "Saved JPEG" }
                                        addAction("Save as HEIF") { status = "Saved HEIF" }
                                        addAction("Cancel", UIAlertAction.Style.Cancel)
                                    },
                                )
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UIButton(
                            title = "Popover → alert",
                            modifier = Modifier.weight(1f),
                            onClick = { presentAlertPopover(viewController, onStatus = { status = it }) },
                        )
                        UIButton(
                            title = "Sheet → sheet",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                viewController.presentSheet(
                                    title = "Large Sheet",
                                    detents = listOf(SheetDetent.Large),
                                ) {
                                    LargeStackingSheet(viewController)
                                }
                            },
                        )
                    }
                    BasicText(status, style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
                }

                ControlGallery(viewController, onStatus = { status = it })

                CompositionPanel("Inset-grouped table cells") {
                    UITableView(style = UITableViewStyle.InsetGrouped) {
                        section(header = "Controls", footer = "Accessory controls stay inside the cell backdrop.") {
                            cell("Notifications", accessoryView = {
                                var enabled by remember { mutableStateOf(true) }
                                UISwitch(enabled, onValueChange = { enabled = it })
                            })
                            cell("Brightness", accessoryView = {
                                var value by remember { mutableFloatStateOf(0.68f) }
                                UISlider(value, onValueChange = { value = it }, modifier = Modifier.width(108.dp))
                            })
                            cell(
                                "More settings",
                                image = GlassIcons.Document,
                                accessoryType = UITableViewCellAccessoryType.DisclosureIndicator,
                                onSelect = { status = "Opened table cell" },
                            )
                        }
                    }
                }

                CompositionPanel("Sidebar rows") {
                    UITableView(style = UITableViewStyle.Sidebar) {
                        section(header = "Library") {
                            cell("Favorites", image = GlassIcons.Heart, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator)
                            cell("Recent", image = GlassIcons.Clock, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator)
                            cell("Documents", image = GlassIcons.Document, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator)
                        }
                    }
                }

                CompositionPanel("Glass panel") {
                    UIVisualEffectView(
                        effect = UIGlassEffect.regular(),
                        cornerConfiguration = UICornerConfiguration.corners(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UIButton(configuration = UIButtonConfiguration.glass(title = "Glass", image = GlassIcons.Heart))
                            UISwitch(isOn = true, onValueChange = {})
                            BasicText("Panel controls", style = TextStyle(GlassColors.label(), 14.sp))
                        }
                    }
                }

                CompositionPanel("UIGlassContainerEffect group") {
                    UIVisualEffectView(
                        effect = UIGlassContainerEffect(spacing = 12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UIButton(icon = GlassIcons.Play, contentDescription = "Play") { status = "Playing" }
                            UIButton(icon = GlassIcons.Heart, contentDescription = "Favorite") { status = "Favorited" }
                            UIButton(icon = GlassIcons.Share, contentDescription = "Share") { status = "Shared" }
                        }
                    }
                }

                CompositionPanel("Tab bar bottom accessory") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF485F68)),
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BasicText("Now Playing", style = TextStyle(Color.White, 17.sp, FontWeight.SemiBold))
                            BasicText("Floating accessory above the tab bar", style = TextStyle(Color.White.copy(alpha = 0.72f), 13.sp))
                        }
                        Row(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            UIButton(icon = GlassIcons.SpeakerSlash, contentDescription = "Mute") { status = "Muted" }
                            UIButton(icon = GlassIcons.Play, contentDescription = "Play") { status = "Playing" }
                            UIButton(icon = GlassIcons.Ellipsis, contentDescription = "More") { status = "More options" }
                        }
                        UITabBar(
                            items = listOf(
                                GlassIcons.Document to "Library",
                                GlassIcons.Search to "Search",
                                GlassIcons.PersonCircleFill to "Profile",
                            ),
                            selectedIndex = selectedTab,
                            onTabSelected = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }

                CompositionPanel("Controls over scrolling content") {
                    BasicText(
                        "Scroll this list beneath the navigation bar, toolbar, and floating glass actions.",
                        style = TextStyle(GlassColors.secondaryLabel(), 14.sp),
                    )
                    Box(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxWidth().padding(end = 104.dp, bottom = 52.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            repeat(5) { index ->
                                BasicText(
                                    "Map and photo content item ${index + 1}",
                                    style = TextStyle(GlassColors.label(), 15.sp),
                                )
                            }
                        }
                        Row(
                            Modifier.align(Alignment.BottomEnd).padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UIButton(icon = GlassIcons.Pencil, contentDescription = "Edit") {
                                status = "Edit floating content"
                            }
                            UIButton(icon = GlassIcons.Heart, contentDescription = "Favorite") {
                                status = "Favorite floating content"
                            }
                        }
                    }
                }

                    LineReceiptDemo(onOpen = { showLineReceiptDemo = true })
                }
                    }
                if (showLineReceiptDemo) {
                    LineReceiptChatDemo(
                        onBack = { showLineReceiptDemo = false },
                    )
                }
            }
            },
            overlay = {
                if (showLineReceiptDemo) {
                    UIButton(
                        title = "既読者を表示",
                        prominent = true,
                        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(14.dp),
                        onClick = {
                            viewController.presentSheet(
                                title = "既読者",
                                detents = listOf(SheetDetent.Medium),
                                isUndimmed = true,
                            ) {
                                LineReceiptSheet(viewController)
                            }
                        },
                    )
                } else {
                    UINavigationBar(
                        title = "UIKit: compositions",
                        onBack = onBack,
                        trailingItems = listOf(
                            UIBarButtonItem.icon(GlassIcons.Ellipsis, "Present popover") {
                                viewController.presentPopover(
                                    alignment = Alignment.TopEnd,
                                    offset = DpOffset((-16).dp, 60.dp),
                                    width = 300.dp,
                                ) {
                                    NavigationPopoverContent(viewController)
                                }
                            },
                        ),
                        titleView = {
                            UISegmentedControl(
                                items = listOf("Library", "Controls"),
                                selectedSegmentIndex = navigationSegment,
                                onSegmentSelected = { navigationSegment = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                    )
                    UIToolbar(
                        items = listOf(
                            UIBarButtonItem.icon(GlassIcons.Share, "Share") { status = "Toolbar share" },
                            UIBarButtonItem.customView {
                                UISlider(
                                    value = toolbarValue,
                                    onValueChange = { toolbarValue = it },
                                    modifier = Modifier.width(160.dp),
                                )
                            },
                            UIBarButtonItem.icon(GlassIcons.Bookmark, "Bookmark") { status = "Toolbar bookmark" },
                        ),
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                    )
                }
            },
        )
    }
}

@Composable
private fun ControlGallery(
    viewController: UIViewController,
    onStatus: (String) -> Unit,
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    var switchOn by remember { mutableStateOf(true) }
    var sliderValue by remember { mutableFloatStateOf(0.52f) }
    var stepperValue by remember { mutableIntStateOf(4) }
    var page by remember { mutableIntStateOf(1) }
    var fieldText by remember { mutableStateOf("Liquid glass") }
    var searchText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(UIDate(2027, 1, 18, 9, 41)) }
    var color by remember { mutableStateOf(Color(0xFF0A84FF)) }
    val menu = remember {
        UIMenu.build("Sort") {
            action("Recent") { onStatus("Sorted by recent") }
            action("Name") { onStatus("Sorted by name") }
            action("Favorites") { onStatus("Showing favorites") }
        }
    }

    CompositionPanel("All UIKit control styles") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UIButton(
                configuration = UIButtonConfiguration.glass(title = "Glass"),
                modifier = Modifier.weight(1f),
                onClick = { onStatus("Glass button") },
            )
            UIButton(
                configuration = UIButtonConfiguration.prominentGlass(title = "Prominent"),
                modifier = Modifier.weight(1f),
                onClick = { onStatus("Prominent button") },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UIButton(
                configuration = UIButtonConfiguration.clearGlass(title = "Clear"),
                modifier = Modifier.weight(1f),
                onClick = { onStatus("Clear glass button") },
            )
            UIButton(
                configuration = UIButtonConfiguration.prominentClearGlass(title = "Prominent clear"),
                modifier = Modifier.weight(1f),
                onClick = { onStatus("Prominent clear button") },
            )
            UIButton(
                configuration = UIButtonConfiguration.bordered(title = "Bordered"),
                modifier = Modifier.weight(1f),
                onClick = { onStatus("Bordered button") },
            )
        }
        UISegmentedControl(
            items = listOf("One", "Two", "Three"),
            selectedSegmentIndex = selectedSegment,
            onSegmentSelected = { selectedSegment = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UISwitch(switchOn, onValueChange = { switchOn = it })
            UIStepper(stepperValue, onValueChange = { stepperValue = it }, range = 0..10)
            BasicText("$stepperValue", style = TextStyle(GlassColors.label(), 15.sp))
        }
        UISlider(value = sliderValue, onValueChange = { sliderValue = it }, modifier = Modifier.fillMaxWidth())
        UIPageControl(numberOfPages = 5, currentPage = page, onPageChange = { page = it })
        UITextField(
            text = fieldText,
            onTextChange = { fieldText = it },
            placeholder = "Text field",
            clearButtonMode = UITextFieldViewMode.WhileEditing,
        )
        UISearchBar(text = searchText, onTextChange = { searchText = it }, placeholder = "Search this catalog")
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UIDatePicker(
                date = date,
                onDateChange = { date = it },
                datePickerMode = UIDatePickerMode.Date,
                preferredDatePickerStyle = UIDatePickerStyle.Compact,
            )
            UIColorWell(selectedColor = color, onColorChange = { color = it })
            UIActivityIndicatorView()
        }
        UIProgressView(progress = sliderValue, modifier = Modifier.fillMaxWidth())
        UIButton(
            configuration = UIButtonConfiguration.glass(title = "Pull-down menu", image = GlassIcons.ChevronDown),
            menu = menu,
            showsMenuAsPrimaryAction = true,
            onClick = {},
        )
    }
}

@Composable
private fun LiquidSheetScope.StandardSheetContent(
    viewController: UIViewController,
    onStatus: (String) -> Unit,
) {
    var selectedSegment by remember { mutableIntStateOf(1) }
    var switchOn by remember { mutableStateOf(true) }
    var sliderValue by remember { mutableFloatStateOf(0.72f) }
    var stepperValue by remember { mutableIntStateOf(2) }
    var page by remember { mutableIntStateOf(0) }
    var fieldText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(UIDate(2027, 1, 18, 9, 41)) }
    var color by remember { mutableStateOf(Color(0xFF0A84FF)) }
    val pullDownMenu = remember {
        UIMenu.build("Sheet actions") {
            action("Mark as read") { onStatus("Marked as read") }
            action("Move to Favorites") { onStatus("Moved to Favorites") }
            action("Sort by Date") { onStatus("Sorted by Date") }
        }
    }
    val contextMenu = remember {
        UIMenu.build("Row actions") {
            action("Reply") { onStatus("Reply") }
            action("Mark as unread") { onStatus("Marked unread") }
        }
    }

    LiquidSheetHeader(
        title = "Controls",
        leading = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                UIButton(icon = GlassIcons.ChevronLeft, contentDescription = "Back")
                UIButton(icon = GlassIcons.Share, contentDescription = "Share")
            }
        },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                UIButton(
                    configuration = UIButtonConfiguration.glass(title = "Menu", image = GlassIcons.ChevronDown),
                    menu = pullDownMenu,
                    showsMenuAsPrimaryAction = true,
                )
                UIButton(icon = GlassIcons.Close, contentDescription = "Close") { viewController.dismiss() }
            }
        },
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UIButton(
                title = "Alert over sheet",
                modifier = Modifier.weight(1f),
                onClick = { viewController.present(nameAlert(onStatus)) },
            )
            UIButton(
                title = "Popover",
                modifier = Modifier.weight(1f),
                onClick = { presentAlertPopover(viewController, onStatus) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UIButton(
                title = "Second sheet",
                modifier = Modifier.weight(1f),
                onClick = {
                    viewController.presentSheet(
                        title = "Second sheet",
                        detents = listOf(SheetDetent.Medium, SheetDetent.Large),
                    ) {
                        LiquidSheetHeader(
                            title = "Second sheet",
                            trailing = {
                                UIButton(icon = GlassIcons.Close, contentDescription = "Close") { viewController.dismiss() }
                            },
                        )
                        BasicText(
                            "This sheet is stacked above the controls sheet.",
                            Modifier.padding(20.dp),
                            style = TextStyle(GlassColors.label(), 16.sp),
                        )
                    }
                },
            )
            UIButton(
                title = "Action sheet",
                modifier = Modifier.weight(1f),
                onClick = {
                    viewController.present(
                        uiAlertController(
                            title = "Choose an action",
                            preferredStyle = UIAlertController.Style.ActionSheet,
                        ) {
                            addAction("Copy") { onStatus("Copied") }
                            addAction("Delete", UIAlertAction.Style.Destructive) { onStatus("Deleted") }
                            addAction("Cancel", UIAlertAction.Style.Cancel)
                        },
                    )
                },
            )
        }
        UISegmentedControl(
            items = listOf("Overview", "Details", "More"),
            selectedSegmentIndex = selectedSegment,
            onSegmentSelected = { selectedSegment = it },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UISwitch(switchOn, onValueChange = { switchOn = it })
            UIStepper(stepperValue, onValueChange = { stepperValue = it }, range = 0..9)
            BasicText("$stepperValue", style = TextStyle(GlassColors.label(), 15.sp))
        }
        UISlider(value = sliderValue, onValueChange = { sliderValue = it }, modifier = Modifier.fillMaxWidth())
        UIPageControl(numberOfPages = 4, currentPage = page, onPageChange = { page = it })
        UITextField(
            text = fieldText,
            onTextChange = { fieldText = it },
            placeholder = "Name",
            returnKeyType = UIReturnKeyType.Done,
        )
        UISearchBar(text = searchText, onTextChange = { searchText = it }, placeholder = "Search")
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("Date", style = TextStyle(GlassColors.secondaryLabel(), 14.sp))
            UIDatePicker(
                date = date,
                onDateChange = { date = it },
                datePickerMode = UIDatePickerMode.Date,
                preferredDatePickerStyle = UIDatePickerStyle.Compact,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UIColorWell(selectedColor = color, onColorChange = { color = it })
            UIProgressView(progress = sliderValue, modifier = Modifier.weight(1f))
            UIActivityIndicatorView()
        }
        UIVisualEffectView(
            effect = UIGlassContainerEffect(spacing = 10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UIButton(icon = GlassIcons.Play, contentDescription = "Play")
                UIButton(icon = GlassIcons.Heart, contentDescription = "Favorite")
                UIButton(icon = GlassIcons.Share, contentDescription = "Share")
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .uiContextMenuInteraction(
                    menu = contextMenu,
                    preview = {
                        UIVisualEffectView(
                            effect = UIGlassEffect.regular(),
                            modifier = Modifier.size(width = 220.dp, height = 92.dp),
                        ) {
                            BasicText("Message preview", style = TextStyle(GlassColors.label(), 16.sp))
                        }
                    },
                )
                .clip(CircleShape)
                .background(GlassColors.fill())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIcon(GlassIcons.PersonCircleFill, GlassColors.accent(), Modifier.size(34.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                BasicText("Context menu row", style = TextStyle(GlassColors.label(), 16.sp, FontWeight.Medium))
                BasicText("Long press for actions", style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
            }
            GlassIcon(GlassIcons.ChevronRight, GlassColors.secondaryLabel(), Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LiquidSheetScope.LargeStackingSheet(viewController: UIViewController) {
    LiquidSheetHeader(
        title = "Large sheet",
        trailing = {
            UIButton(icon = GlassIcons.Close, contentDescription = "Close") { viewController.dismiss() }
        },
    )
    Column(
        Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText(
            "Present a second sheet to see the lower large sheet recede.",
            style = TextStyle(GlassColors.secondaryLabel(), 15.sp),
        )
        UIButton(
            title = "Present second sheet",
            prominent = true,
            onClick = {
                viewController.presentSheet(
                    title = "Top sheet",
                    detents = listOf(SheetDetent.Medium, SheetDetent.Large),
                ) {
                    LiquidSheetHeader(
                        title = "Top sheet",
                        trailing = {
                            UIButton(icon = GlassIcons.Close, contentDescription = "Close") { viewController.dismiss() }
                        },
                    )
                    BasicText(
                        "The first sheet remains underneath.",
                        Modifier.padding(20.dp),
                        style = TextStyle(GlassColors.label(), 16.sp),
                    )
                }
            },
        )
    }
}

@Composable
private fun LiquidSheetScope.CoverSheetContent(viewController: UIViewController) {
    LiquidSheetHeader(
        title = "Full-screen cover",
        trailing = {
            UIButton(icon = GlassIcons.Close, contentDescription = "Close") { viewController.dismiss() }
        },
    )
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BasicText(
            "Large-only and undimmed. Swipe down or close to return.",
            style = TextStyle(GlassColors.secondaryLabel(), 16.sp),
        )
        UIButton(
            title = "Dismiss cover",
            prominent = true,
            onClick = viewController::dismiss,
        )
    }
}

@Composable
private fun NavigationPopoverContent(viewController: UIViewController) {
    var selected by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UISegmentedControl(
            items = listOf("Recent", "Shared"),
            selectedSegmentIndex = selected,
            onSegmentSelected = { selected = it },
            modifier = Modifier.fillMaxWidth(),
        )
        UITableView(style = UITableViewStyle.InsetGrouped) {
            section(header = "Collections") {
                cell("Documents", image = GlassIcons.Document, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator)
                cell("Favorites", image = GlassIcons.Heart, accessoryType = UITableViewCellAccessoryType.DisclosureIndicator)
            }
        }
        UIButton(
            title = "Present alert",
            onClick = { viewController.present(nameAlert {}) },
        )
    }
}

@Composable
private fun LineReceiptDemo(onOpen: () -> Unit) {
    CompositionPanel("LINE read receipts") {
        Box(
            Modifier
                .fillMaxWidth()
                .height(294.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF2B292A)),
        ) {
            Column(
                Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText("Clock Angel", style = TextStyle(Color.White, 16.sp, FontWeight.SemiBold))
                LineBubble("今日はありがとう", incoming = true)
                LineBubble("あ", incoming = false)
                LineBubble("雪", incoming = false)
                Spacer(Modifier.weight(1f))
                UIButton(
                    title = "Open LINE chat",
                    prominent = true,
                    modifier = Modifier.align(Alignment.End),
                    onClick = onOpen,
                )
            }
        }
    }
}

@Composable
private fun LineReceiptChatDemo(
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(36.dp).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassIcon(GlassIcons.ChevronLeft, Color.White, Modifier.size(22.dp))
                }
                BasicText(
                    "99+  Clock Angel",
                    Modifier.weight(1f),
                    style = TextStyle(Color.White, 18.sp, FontWeight.SemiBold),
                )
                GlassIcon(GlassIcons.Search, Color.White, Modifier.size(21.dp))
                GlassIcon(GlassIcons.Ellipsis, Color.White, Modifier.size(22.dp))
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF161516))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BasicText("▱", style = TextStyle(Color.White.copy(alpha = 0.72f), 16.sp))
                BasicText("あ", style = TextStyle(Color.White, 15.sp))
                Spacer(Modifier.weight(1f))
                BasicText("⌄", style = TextStyle(Color.White.copy(alpha = 0.72f), 16.sp))
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                horizontalAlignment = Alignment.End,
            ) {
                LineChatMessage("15:02", "ありがとう", incoming = true)
                LineChatMessage("15:04", "雪")
                LineChatMessage("15:16", "あ、雪")
                LineChatMessage("15:16", "あ")
                LineChatMessage("15:16", "あ")
                LineChatMessage("15:16", "雪")
                LineChatMessage("15:16", "あ")
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText("＋", style = TextStyle(Color.White, 22.sp))
                BasicText(
                    "メッセージを入力",
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF3E3C3D))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    style = TextStyle(Color.White.copy(alpha = 0.62f), 14.sp),
                )
                BasicText("⌕", style = TextStyle(Color.White, 20.sp))
            }
        }
    }
}

@Composable
private fun LineChatMessage(
    time: String,
    text: String,
    incoming: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = if (incoming) Arrangement.Start else Arrangement.End,
    ) {
        if (!incoming) {
            BasicText(time, style = TextStyle(Color.White.copy(alpha = 0.46f), 11.sp))
            Spacer(Modifier.width(8.dp))
        }
        BasicText(
            text,
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(if (incoming) Color(0xFFE3E0D8) else Color(0xFF665B3A))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            style = TextStyle(if (incoming) Color(0xFF302D2B) else Color.White, 15.sp),
        )
        if (incoming) {
            Spacer(Modifier.width(8.dp))
            BasicText(time, style = TextStyle(Color.White.copy(alpha = 0.46f), 11.sp))
        }
    }
}

@Composable
private fun LineBubble(text: String, incoming: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (incoming) Arrangement.Start else Arrangement.End,
    ) {
        BasicText(
            text,
            Modifier
                .clip(CircleShape)
                .background(if (incoming) Color(0xFF4A4643) else Color(0xFF665B3A))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            style = TextStyle(Color.White, 15.sp),
        )
    }
}

@Composable
private fun LiquidSheetScope.LineReceiptSheet(viewController: UIViewController) {
    var selected by remember { mutableIntStateOf(1) }
    LiquidSheetHeader(
        titleView = {
            UISegmentedControl(
                items = listOf("既読者 0", "未読者 1"),
                selectedSegmentIndex = selected,
                onSegmentSelected = { selected = it },
                modifier = Modifier.width(220.dp),
                selectedSegmentTintColor = Color(0xFFC8C8CA),
            )
        },
        trailing = {
            UIButton(
                configuration = UIButtonConfiguration.prominentGlass(title = "閉じる"),
                onClick = viewController::dismiss,
            )
        },
    )
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 36.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(Color(0xFF606064).copy(alpha = 0.10f)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(84.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(50.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("!", style = TextStyle(Color(0xFFFF3B30), 24.sp, FontWeight.Bold))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText("Clock Angel", style = TextStyle(GlassColors.label(), 17.sp, FontWeight.Bold))
                BasicText("未読", style = TextStyle(GlassColors.secondaryLabel(), 14.sp))
            }
            GlassIcon(GlassIcons.ChevronRight, GlassColors.secondaryLabel(), Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LineChatWallpaper() {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF242223)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val frameColor = Color(0xFFB9A89C).copy(alpha = 0.2f)
            val ornamentColor = Color(0xFFD8C5A7).copy(alpha = 0.14f)
            val stroke = Stroke(1.5.dp.toPx())
            val left = 8.dp.toPx()
            val center = size.width * 0.36f
            val right = size.width * 0.7f
            val frames = listOf(
                Triple(Offset(left, size.height * 0.27f), Size(118.dp.toPx(), 220.dp.toPx()), 5.dp.toPx()),
                Triple(Offset(center, size.height * 0.31f), Size(150.dp.toPx(), 245.dp.toPx()), 5.dp.toPx()),
                Triple(Offset(right, size.height * 0.39f), Size(104.dp.toPx(), 162.dp.toPx()), 4.dp.toPx()),
            )
            frames.forEach { (topLeft, frameSize, radius) ->
                drawRoundRect(frameColor, topLeft, frameSize, CornerRadius(radius), style = stroke)
                drawRoundRect(
                    ornamentColor,
                    topLeft + Offset(5.dp.toPx(), 5.dp.toPx()),
                    Size(frameSize.width - 10.dp.toPx(), frameSize.height - 10.dp.toPx()),
                    CornerRadius((radius - 1.dp.toPx()).coerceAtLeast(1f)),
                    style = stroke,
                )
                val corner = 16.dp.toPx()
                drawLine(ornamentColor, topLeft, topLeft + Offset(corner, 0f), 2.dp.toPx())
                drawLine(ornamentColor, topLeft, topLeft + Offset(0f, corner), 2.dp.toPx())
            }
        }
    }
}

@Composable
private fun CompositionPanel(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    UIVisualEffectView(
        effect = UIGlassEffect.regular(),
        cornerConfiguration = UICornerConfiguration.corners(26.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BasicText(title, style = TextStyle(GlassColors.label(), 18.sp, FontWeight.SemiBold))
            content()
        }
    }
}

@Composable
private fun BoxScope.CompositionsWallpaper() {
    val dark = isGlassDark()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                if (dark) {
                    Brush.verticalGradient(listOf(Color(0xFF18222B), Color(0xFF2B2A2D), Color(0xFF142B39)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF9AC9D0), Color(0xFFE5D5B6), Color(0xFF7F9A83)))
                },
            ),
    )
    Canvas(Modifier.fillMaxSize()) {
        val roads = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.44f)
        drawLine(
            color = roads,
            start = Offset(size.width * 0.12f, size.height * 0.18f),
            end = Offset(size.width * 0.88f, size.height * 0.36f),
            strokeWidth = 46f,
        )
        drawLine(
            color = roads,
            start = Offset(size.width * 0.28f, size.height * 0.02f),
            end = Offset(size.width * 0.58f, size.height * 0.98f),
            strokeWidth = 34f,
        )
        drawLine(
            color = if (dark) Color(0xFF76B7D2) else Color(0xFF3B83C2),
            start = Offset(size.width * 0.06f, size.height * 0.72f),
            end = Offset(size.width * 0.42f, size.height * 0.52f),
            strokeWidth = 6f,
        )
    }
    Box(
        Modifier
            .offset(x = 206.dp, y = 190.dp)
            .size(240.dp)
            .clip(CircleShape)
            .background(if (dark) Color(0xFF526479).copy(alpha = 0.32f) else Color(0xFFEEA96D).copy(alpha = 0.48f)),
    )
    Box(
        Modifier
            .offset(x = (-96).dp, y = 560.dp)
            .size(310.dp)
            .clip(CircleShape)
            .background(if (dark) Color(0xFF3D6470).copy(alpha = 0.34f) else Color(0xFF668D83).copy(alpha = 0.48f)),
    )
}

private fun presentAlertPopover(
    viewController: UIViewController,
    onStatus: (String) -> Unit,
) {
    viewController.presentPopover(
        alignment = Alignment.Center,
        offset = DpOffset(0.dp, 0.dp),
        width = 290.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText("Popover actions", style = TextStyle(GlassColors.label(), 17.sp, FontWeight.SemiBold))
            UIButton(
                title = "Alert from popover",
                onClick = { viewController.present(nameAlert(onStatus)) },
            )
        }
    }
}

private fun nameAlert(onStatus: (String) -> Unit): UIAlertController =
    uiAlertController(title = "Rename item", message = "Enter a new name.") {
        val field = addTextField { placeholder = "Name" }
        addAction("Cancel", UIAlertAction.Style.Cancel)
        addAction("Save", UIAlertAction.Style.Preferred) { onStatus("Saved ${field.text}") }
    }
