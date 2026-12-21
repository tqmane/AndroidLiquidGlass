package com.kyant.backdrop.catalog.destinations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.backdrop.uikit.UIBarButtonItem
import com.kyant.backdrop.uikit.UIContentUnavailableConfiguration
import com.kyant.backdrop.uikit.UIContentUnavailableView
import com.kyant.backdrop.uikit.UIContextualAction
import com.kyant.backdrop.uikit.UICellAccessory
import com.kyant.backdrop.uikit.UIRefreshControl
import com.kyant.backdrop.uikit.UINavigationScaffold
import com.kyant.backdrop.uikit.UISwipeActionsConfiguration
import com.kyant.backdrop.uikit.UITableView
import com.kyant.backdrop.uikit.UITableViewCellAccessoryType
import com.kyant.backdrop.uikit.UITableViewCellStyle
import com.kyant.backdrop.uikit.UITableViewStyle
import kotlinx.coroutines.delay

@Composable
fun UIKitListsContent(onBack: () -> Unit = {}) {
    var isEditing by remember { mutableStateOf(false) }
    var selectedRows by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var multiselectRows by remember { mutableStateOf(listOf("Maya Chen", "Noah Williams", "Amara Patel")) }
    var expandedFavorites by remember { mutableStateOf(true) }
    var expandedNoah by remember { mutableStateOf(false) }
    var expandedArchive by remember { mutableStateOf(false) }
    var deleteRows by remember { mutableStateOf(listOf("Maya Chen", "Noah Williams", "Amara Patel")) }
    var reorderRows by remember { mutableStateOf(listOf("Morning routine", "Daily walk", "Team check-in")) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshStatus by remember { mutableStateOf("Updated just now") }

    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(2_400)
            refreshing = false
            refreshStatus = "Updated just now"
        }
    }

    val accentColor = GlassColors.accent()
    val trailingActions = remember(accentColor) {
        listOf(
            UIContextualAction(
                title = "Delete",
                image = GlassIcons.Trash,
                style = UIContextualAction.Style.Destructive,
                handler = { completion -> completion(true) },
            ),
            UIContextualAction(
                title = "Flag",
                image = GlassIcons.Star,
                backgroundColor = Color(0xFFFF9F0A),
                handler = { completion -> completion(true) },
            ),
            UIContextualAction(
                title = "More",
                image = GlassIcons.Ellipsis,
                backgroundColor = accentColor,
                handler = { completion -> completion(true) },
            ),
        )
    }
    val leadingActions = remember {
        UISwipeActionsConfiguration(
            actions = listOf(
                UIContextualAction(
                    title = "Archive",
                    image = GlassIcons.Folder,
                    backgroundColor = Color(0xFF34C759),
                    handler = { completion -> completion(true) },
                ),
                UIContextualAction(
                    title = "Flag",
                    image = GlassIcons.Star,
                    backgroundColor = Color(0xFFFF9F0A),
                    handler = { completion -> completion(true) },
                ),
            ),
            performsFirstActionWithFullSwipe = false,
        )
    }
    val toolbarItems = if (selectedRows.isNotEmpty()) {
        listOf(
            UIBarButtonItem.text(
                title = "Delete (${selectedRows.size})",
                tintColor = GlassColors.red(),
            ) {
                val deletedRows = selectedRows.filter { it.first == 0 }.map { it.second }.toSet()
                multiselectRows = multiselectRows.filterIndexed { index, _ -> index !in deletedRows }
                selectedRows = emptySet()
            },
        )
    } else {
        emptyList()
    }

    UINavigationScaffold(
        title = "UIKit Lists & Cells",
        onBack = onBack,
        trailingItems = listOf(
            UIBarButtonItem.text(if (isEditing) "Done" else "Edit") {
                if (isEditing) selectedRows = emptySet()
                isEditing = !isEditing
            },
        ),
        toolbarItems = toolbarItems,
        background = {
            Box(Modifier.fillMaxSize().background(if (isGlassDark()) Color.Black else Color.White))
        },
    ) { contentPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DemoHeading("UITableView styles")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "Favorites", footer = "Your most recent conversations") {
                    cell("Maya Chen")
                    cell("Noah Williams")
                    cell("Amara Patel")
                }
                section(header = "Recent", footer = "Older conversations") {
                    cell("Luca Martin")
                    cell("Sofia Kim")
                    cell("Ethan Rivera")
                }
            }
            UITableView(style = UITableViewStyle.Grouped) {
                section(header = "Favorites", footer = "Your most recent conversations") {
                    cell("Maya Chen")
                    cell("Noah Williams")
                    cell("Amara Patel")
                }
                section(header = "Recent", footer = "Older conversations") {
                    cell("Luca Martin")
                    cell("Sofia Kim")
                    cell("Ethan Rivera")
                }
            }
            UITableView(style = UITableViewStyle.InsetGrouped) {
                section(header = "Favorites", footer = "Your most recent conversations") {
                    cell("Maya Chen")
                    cell("Noah Williams")
                    cell("Amara Patel")
                }
                section(header = "Recent", footer = "Older conversations") {
                    cell("Luca Martin")
                    cell("Sofia Kim")
                    cell("Ethan Rivera")
                }
            }

            DemoHeading("Collection list · sidebar")
            UITableView(style = UITableViewStyle.Sidebar) {
                section {
                    cell(
                        "Favorites",
                        accessories = listOf(
                            UICellAccessory.OutlineDisclosure(expandedFavorites) {
                                expandedFavorites = !expandedFavorites
                            },
                        ),
                    )
                    if (expandedFavorites) {
                        cell(
                            "Maya Chen",
                            secondaryText = "Shared a photo · 9:41 AM",
                            image = GlassIcons.PersonCircleFill,
                            style = UITableViewCellStyle.Subtitle,
                        )
                        cell(
                            "Noah Williams",
                            secondaryText = "Are we still meeting today?",
                            image = GlassIcons.PersonCircleFill,
                            style = UITableViewCellStyle.Subtitle,
                        )
                    }
                    cell(
                        "Archive",
                        secondaryText = "2 conversations",
                        image = GlassIcons.PersonCircleFill,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(
                            UICellAccessory.OutlineDisclosure(expandedArchive) { expandedArchive = !expandedArchive },
                        ),
                    )
                    if (expandedArchive) {
                        cell("Morning routine", secondaryText = "Yesterday", image = GlassIcons.Bookmark)
                    }
                }
            }
            UITableView(style = UITableViewStyle.SidebarPlain) {
                section {
                    cell("Noah Williams", secondaryText = "Are we still meeting today?", image = GlassIcons.PersonCircleFill)
                    cell(
                        "Archive",
                        secondaryText = "2 conversations",
                        image = GlassIcons.PersonCircleFill,
                        style = UITableViewCellStyle.Subtitle,
                    )
                }
            }

            DemoHeading("Cell styles")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "UITableViewCellStyle") {
                    cell("UITableViewCell.CellStyle.default", image = GlassIcons.SunMax, style = UITableViewCellStyle.Default)
                    cell(
                        "UITableViewCell.CellStyle.subtitle",
                        secondaryText = "Trail conditions · Updated 9:41 AM",
                        image = GlassIcons.SunMax,
                        style = UITableViewCellStyle.Subtitle,
                    )
                    cell(
                        "UITableViewCell.CellStyle.value1",
                        secondaryText = "Trail conditions · Updated 9:41 AM",
                        image = GlassIcons.SunMax,
                        style = UITableViewCellStyle.Value1,
                    )
                    cell(
                        "Daily walk",
                        secondaryText = "Today",
                        image = GlassIcons.SunMax,
                        style = UITableViewCellStyle.Value2,
                    )
                }
            }

            DemoHeading("Accessory types")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "UITableViewCellAccessoryType") {
                    cell("UITableViewCell.AccessoryType.none", image = GlassIcons.Document)
                    cell(
                        "UITableViewCell.AccessoryType.disclosureIndicator",
                        image = GlassIcons.Document,
                        accessoryType = UITableViewCellAccessoryType.DisclosureIndicator,
                    )
                    cell(
                        "UITableViewCell.AccessoryType.detailDisclosureButton",
                        image = GlassIcons.Document,
                        accessoryType = UITableViewCellAccessoryType.DetailDisclosureButton,
                        onAccessoryButtonTap = { refreshStatus = "Detail button tapped" },
                    )
                    cell(
                        "UITableViewCell.AccessoryType.checkmark",
                        image = GlassIcons.Document,
                        accessoryType = UITableViewCellAccessoryType.Checkmark,
                    )
                    cell(
                        "UITableViewCell.AccessoryType.detailButton",
                        image = GlassIcons.Document,
                        accessoryType = UITableViewCellAccessoryType.DetailButton,
                        onAccessoryButtonTap = { refreshStatus = "Detail button tapped" },
                    )
                }
            }
            DemoHeading("UICellAccessory")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "Leading and trailing accessories") {
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · disclosureIndicator",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.DisclosureIndicator),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · outlineDisclosure",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.OutlineDisclosure(expandedNoah) { expandedNoah = !expandedNoah }),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · checkmark",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Checkmark),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · delete",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Delete { deleteRows = deleteRows.drop(1) }),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · insert",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Insert { refreshStatus = "Inserted" }),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · reorder",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Reorder),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · multiselectSelected",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Multiselect(selected = true)),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · label",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Label("3")),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · detail",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(UICellAccessory.Detail { refreshStatus = "Details opened" }),
                    )
                    cell(
                        "Accessory sample",
                        secondaryText = "UICellAccessory · customView",
                        image = GlassIcons.Document,
                        style = UITableViewCellStyle.Subtitle,
                        accessories = listOf(
                            UICellAccessory.CustomView {
                                BasicText("Custom", style = TextStyle(GlassColors.accent(), 13.sp, FontWeight.Medium))
                            },
                        ),
                    )
                }
            }

            DemoHeading("Cell states")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "Disabled · highlighted · selected") {
                    cell("Disabled", enabled = false)
                    cell("Highlighted", isHighlighted = true)
                    cell("Selected", isSelected = true, accessoryType = UITableViewCellAccessoryType.Checkmark)
                }
            }

            DemoHeading("Swipe actions")
            UITableView(style = UITableViewStyle.Plain) {
                section(header = "Trailing · 1 / 2 / 3 actions") {
                    cell(
                        "One action",
                        secondaryText = "Swipe left",
                        style = UITableViewCellStyle.Subtitle,
                        trailingSwipeActions = UISwipeActionsConfiguration(listOf(trailingActions[0])),
                    )
                    cell(
                        "Two actions",
                        secondaryText = "Swipe left",
                        style = UITableViewCellStyle.Subtitle,
                        trailingSwipeActions = UISwipeActionsConfiguration(trailingActions.take(2)),
                    )
                    cell(
                        "Three actions",
                        secondaryText = "Swipe left",
                        style = UITableViewCellStyle.Subtitle,
                        trailingSwipeActions = UISwipeActionsConfiguration(trailingActions),
                    )
                }
                section(header = "Leading actions") {
                    cell(
                        "Maya Chen",
                        secondaryText = "Swipe right",
                        image = GlassIcons.PersonCircle,
                        leadingSwipeActions = leadingActions,
                    )
                }
                section(header = "Full-swipe destructive") {
                    cell(
                        "Delete this row",
                        secondaryText = "Swipe past the threshold",
                        style = UITableViewCellStyle.Subtitle,
                        trailingSwipeActions = UISwipeActionsConfiguration(listOf(trailingActions.first())),
                    )
                }
            }

            DemoHeading("Editing")
            UITableView(
                style = UITableViewStyle.Plain,
                isEditing = isEditing,
                onDelete = { _, row -> deleteRows = deleteRows.filterIndexed { index, _ -> index != row } },
            ) {
                section(header = "Delete · tap the red minus") {
                    deleteRows.forEach { cell(it) }
                }
            }
            UITableView(
                style = UITableViewStyle.Plain,
                isEditing = isEditing,
                onMove = { from, to ->
                    if (from.first == to.first) {
                        val moved = reorderRows.toMutableList()
                        if (from.second in moved.indices && to.second in moved.indices) {
                            moved.add(to.second, moved.removeAt(from.second))
                            reorderRows = moved
                        }
                    }
                },
            ) {
                section(header = "Reorder · long-press ≡") {
                    reorderRows.forEach { cell(it) }
                }
            }
            UITableView(
                style = UITableViewStyle.Plain,
                isEditing = isEditing,
                allowsMultipleSelectionDuringEditing = true,
                selectedRows = selectedRows,
                onSelectionChange = { selectedRows = it },
            ) {
                section(header = "Multiselect · Delete (${selectedRows.size})") {
                    multiselectRows.forEach { cell(it) }
                }
            }

            DemoHeading("A–Z section index")
            UITableView(
                modifier = Modifier.fillMaxWidth().height(520.dp),
                style = UITableViewStyle.Plain,
                sectionIndexTitles = ('A'..'Z').map { it.toString() },
                sectionIndexColor = GlassColors.accent(),
            ) {
                ('A'..'Z').forEach { letter ->
                    section(header = letter.toString()) {
                        cell("$letter · Alpine")
                    }
                }
            }

            DemoHeading("Refresh control")
            UIRefreshControl(
                isRefreshing = refreshing,
                onRefresh = {
                    refreshing = true
                },
                modifier = Modifier.fillMaxWidth().height(560.dp),
                tintColor = GlassColors.secondaryLabel(),
                attributedTitle = refreshStatus,
            ) {
                UITableView(style = UITableViewStyle.Plain) {
                    section(header = "Recent") {
                        (1..12).forEach { cell("Daily note $it") }
                    }
                }
            }

            DemoHeading("Content unavailable")
            UnavailableExample("Empty") {
                UIContentUnavailableView(
                    UIContentUnavailableConfiguration.empty().copy(
                        text = "UIContentUnavailableConfiguration.empty()",
                        secondaryText = "Try again later.",
                    ),
                )
            }
            UnavailableExample("Loading") {
                UIContentUnavailableView(
                    UIContentUnavailableConfiguration.loading().copy(
                        text = "UIContentUnavailableConfiguration.loading()",
                        secondaryText = "Try again later.",
                    ),
                )
            }
            UnavailableExample("Search") {
                UIContentUnavailableView(
                    UIContentUnavailableConfiguration.search().copy(
                        text = "UIContentUnavailableConfiguration.search()",
                        secondaryText = "Try again later.",
                    ),
                )
            }
        }
    }
}

@Composable
private fun DemoHeading(text: String) {
    BasicText(
        text,
        Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
        style = TextStyle(GlassColors.accent(), 15.sp, FontWeight.SemiBold),
    )
}

@Composable
private fun UnavailableExample(label: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        BasicText(label, Modifier.padding(start = 8.dp, bottom = 6.dp), style = TextStyle(GlassColors.secondaryLabel(), 13.sp))
        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}
