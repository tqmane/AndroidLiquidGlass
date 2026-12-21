package com.kyant.backdrop.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.GlassIcon
import com.kyant.backdrop.catalog.components.GlassIcons
import com.kyant.backdrop.catalog.components.LocalGlassAccent
import com.kyant.backdrop.catalog.components.LiquidAdaptiveTabScaffold
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.kyant.backdrop.catalog.components.LiquidButtonGroup
import com.kyant.backdrop.catalog.components.LiquidGlassEffectContainer
import com.kyant.backdrop.catalog.components.LiquidGlassStyle
import com.kyant.backdrop.catalog.components.LiquidGlassTextButton
import com.kyant.backdrop.catalog.components.LiquidGroupItem
import com.kyant.backdrop.catalog.components.LiquidIconButton
import com.kyant.backdrop.catalog.components.LiquidSidebarSection
import com.kyant.backdrop.catalog.components.LiquidTabItem
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.catalog.components.LocalLiquidGlassStyle
import com.kyant.backdrop.catalog.components.liquidMenuAnchor
import com.kyant.backdrop.catalog.components.rememberLiquidMenuAnchor
import com.kyant.shapes.Capsule

/**
 * iOS 26 `UIBarButtonItem`: represents an icon, text, system action, menu trigger, custom view, or flexible/fixed spacer
 * in a [UINavigationBar] or [UIToolbar].
 *
 * Consecutive [Style.Plain] icon items automatically coalesce into a shared Liquid Glass capsule group
 * (`LiquidButtonGroup`), while [Style.Prominent] items or spacer-separated items sit in distinct capsules
 * that bridge via `UIGlassContainerEffect`, matching UIKit's iOS 26 bar layout!
 */
@Immutable
sealed class UIBarButtonItem {

    enum class Style {
        Plain,
        Prominent,
    }

    enum class SystemItem {
        Done,
        Cancel,
        Close,
        Add,
        Edit,
        Share,
        Trash,
        Search,
        Compose,
        Bookmarks,
        More,
    }

    @Immutable
    data class Action(
        val title: String? = null,
        val image: ImageVector? = null,
        val contentDescription: String? = title,
        val style: Style = Style.Plain,
        val tintColor: Color = Color.Unspecified,
        val menu: UIMenu? = null,
        val onClick: () -> Unit = {},
    ) : UIBarButtonItem()

    @Immutable
    data class CustomView(
        val content: @Composable () -> Unit,
    ) : UIBarButtonItem()

    @Immutable
    data object FlexibleSpace : UIBarButtonItem()

    @Immutable
    data class FixedSpace(val width: Dp) : UIBarButtonItem()

    companion object {
        fun icon(
            image: ImageVector,
            contentDescription: String?,
            style: Style = Style.Plain,
            tintColor: Color = Color.Unspecified,
            menu: UIMenu? = null,
            onClick: () -> Unit = {},
        ): UIBarButtonItem = Action(
            image = image,
            contentDescription = contentDescription,
            style = style,
            tintColor = tintColor,
            menu = menu,
            onClick = onClick,
        )

        fun text(
            title: String,
            style: Style = Style.Plain,
            tintColor: Color = Color.Unspecified,
            menu: UIMenu? = null,
            onClick: () -> Unit = {},
        ): UIBarButtonItem = Action(
            title = title,
            contentDescription = title,
            style = style,
            tintColor = tintColor,
            menu = menu,
            onClick = onClick,
        )

        fun system(
            systemItem: SystemItem,
            menu: UIMenu? = null,
            onClick: () -> Unit = {},
        ): UIBarButtonItem = when (systemItem) {
            SystemItem.Done -> Action(
                image = GlassIcons.Check,
                contentDescription = "Done",
                style = Style.Prominent,
                menu = menu,
                onClick = onClick,
            )
            SystemItem.Cancel -> Action(title = "Cancel", style = Style.Plain, menu = menu, onClick = onClick)
            SystemItem.Close -> Action(image = GlassIcons.Close, contentDescription = "Close", menu = menu, onClick = onClick)
            SystemItem.Add -> Action(image = GlassIcons.Plus, contentDescription = "Add", menu = menu, onClick = onClick)
            SystemItem.Edit -> Action(title = "Edit", style = Style.Plain, menu = menu, onClick = onClick)
            SystemItem.Share -> Action(image = GlassIcons.Share, contentDescription = "Share", menu = menu, onClick = onClick)
            SystemItem.Trash -> Action(
                image = GlassIcons.Trash,
                contentDescription = "Delete",
                menu = menu,
                onClick = onClick,
            )
            SystemItem.Search -> Action(image = GlassIcons.Search, contentDescription = "Search", menu = menu, onClick = onClick)
            SystemItem.Compose -> Action(image = GlassIcons.Pencil, contentDescription = "Compose", menu = menu, onClick = onClick)
            SystemItem.Bookmarks -> Action(image = GlassIcons.Bookmark, contentDescription = "Bookmarks", menu = menu, onClick = onClick)
            SystemItem.More -> Action(image = GlassIcons.Ellipsis, contentDescription = "More", menu = menu, onClick = onClick)
        }

        fun flexibleSpace(): UIBarButtonItem = FlexibleSpace

        fun fixedSpace(width: Dp = 12.dp): UIBarButtonItem = FixedSpace(width)

        fun customView(content: @Composable () -> Unit): UIBarButtonItem = CustomView(content)
    }
}

internal sealed interface BarCluster {
    data class IconGroup(val items: List<UIBarButtonItem.Action>) : BarCluster
    data class SingleItem(val item: UIBarButtonItem.Action) : BarCluster
    data class CustomView(val content: @Composable () -> Unit) : BarCluster
    data object Flex : BarCluster
    data class Fixed(val width: Dp) : BarCluster
}

/**
 * Groups consecutive plain icon-only [UIBarButtonItem.Action] items (with 2+ items) into a shared
 * [BarCluster.IconGroup], matching iOS 26's automatic toolbar/navbar pill coalescing.
 */
internal fun clusterBarButtonItems(items: List<UIBarButtonItem>): List<BarCluster> {
    val clusters = mutableListOf<BarCluster>()
    val pendingPlainIcons = mutableListOf<UIBarButtonItem.Action>()

    fun flushPending() {
        if (pendingPlainIcons.size >= 2) {
            clusters += BarCluster.IconGroup(pendingPlainIcons.toList())
        } else if (pendingPlainIcons.size == 1) {
            clusters += BarCluster.SingleItem(pendingPlainIcons.first())
        }
        pendingPlainIcons.clear()
    }

    for (item in items) {
        when (item) {
            is UIBarButtonItem.Action -> {
                val canCoalesce = item.style == UIBarButtonItem.Style.Plain &&
                    item.image != null &&
                    item.title.isNullOrEmpty() &&
                    !item.tintColor.isSpecified
                if (canCoalesce) {
                    pendingPlainIcons += item
                } else {
                    flushPending()
                    clusters += BarCluster.SingleItem(item)
                }
            }
            UIBarButtonItem.FlexibleSpace -> {
                flushPending()
                clusters += BarCluster.Flex
            }
            is UIBarButtonItem.FixedSpace -> {
                flushPending()
                clusters += BarCluster.Fixed(item.width)
            }
            is UIBarButtonItem.CustomView -> {
                flushPending()
                clusters += BarCluster.CustomView(item.content)
            }
        }
    }
    flushPending()
    return clusters
}

@Composable
private fun RenderBarCluster(
    cluster: BarCluster,
    backdrop: Backdrop,
) {
    val viewController = LocalUIViewController.current
    when (cluster) {
        is BarCluster.IconGroup -> {
            LiquidButtonGroup(backdrop = backdrop) {
                cluster.items.forEach { action ->
                    val anchor = rememberLiquidMenuAnchor()
                    LiquidGroupItem(
                        icon = action.image!!,
                        contentDescription = action.contentDescription,
                        onClick = {
                            if (action.menu != null) {
                                viewController.presentMenu(anchor, action.menu)
                            } else {
                                action.onClick()
                            }
                        },
                        color = GlassColors.accent(),
                        modifier = if (action.menu != null) Modifier.liquidMenuAnchor(anchor) else Modifier,
                    )
                }
            }
        }
        is BarCluster.SingleItem -> {
            val action = cluster.item
            val anchor = rememberLiquidMenuAnchor()
            val accent = GlassColors.accent()
            val tint = action.tintColor.takeIf { it.isSpecified }
                ?: if (action.style == UIBarButtonItem.Style.Plain) Color.Unspecified else accent
            val foregroundColor = action.tintColor.takeIf { it.isSpecified } ?: accent
            val trigger: () -> Unit = {
                if (action.menu != null) {
                    viewController.presentMenu(anchor, action.menu)
                } else {
                    action.onClick()
                }
            }
            val anchorMod = if (action.menu != null) Modifier.liquidMenuAnchor(anchor) else Modifier
            if (action.image != null && action.title.isNullOrEmpty()) {
                LiquidIconButton(
                    icon = action.image,
                    contentDescription = action.contentDescription,
                    onClick = trigger,
                    backdrop = backdrop,
                    modifier = anchorMod,
                    tint = tint,
                    iconColor = if (tint.isSpecified) Color.White else foregroundColor,
                )
            } else {
                LiquidGlassTextButton(
                    label = action.title.orEmpty(),
                    onClick = trigger,
                    backdrop = backdrop,
                    modifier = anchorMod,
                    tint = tint,
                    labelColor = if (tint.isSpecified) Color.White else foregroundColor,
                )
            }
        }
        is BarCluster.CustomView -> CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
            cluster.content()
        }
        BarCluster.Flex -> Unit
        is BarCluster.Fixed -> Spacer(Modifier.width(cluster.width))
    }
}

@Immutable
data class UINavigationBarAppearance(
    val backgroundColor: Color = Color.Unspecified,
    val shadowColor: Color = Color.Unspecified,
    val titleTextColor: Color = Color.Unspecified,
    val subtitleTextColor: Color = Color.Unspecified,
    val largeTitleTextColor: Color = Color.Unspecified,
)

@Immutable
data class UIToolbarAppearance(
    val backgroundColor: Color = Color.Unspecified,
    val shadowColor: Color = Color.Unspecified,
)

@Immutable
data class UITabBarAppearance(
    val backgroundColor: Color = Color.Unspecified,
    val shadowColor: Color = Color.Unspecified,
    val selectedItemTintColor: Color = Color.Unspecified,
    val unselectedItemTintColor: Color = Color.Unspecified,
)

/**
 * iOS 26 `UINavigationBar`: floating Liquid Glass navigation bar with optional back button,
 * centered inline title + subtitle (or large title below), and automatically grouped leading/trailing
 * [UIBarButtonItem] capsules that bridge smoothly when pressed.
 */
@Composable
fun UINavigationBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    prefersLargeTitles: Boolean = false,
    onBack: (() -> Unit)? = null,
    leadingItems: List<UIBarButtonItem> = emptyList(),
    trailingItems: List<UIBarButtonItem> = emptyList(),
    backdrop: Backdrop = LocalGlassBackdrop.current,
    tintColor: Color = Color.Unspecified,
    appearance: UINavigationBarAppearance = UINavigationBarAppearance(),
    titleView: (@Composable () -> Unit)? = null,
) {
    val tintMode = LocalUIViewTintAdjustmentMode.current
    val shouldDimInheritedTint = when (tintMode) {
        UIViewTintAdjustmentMode.Automatic ->
            LocalUIViewAutomaticTintDimmed.current || LocalUIViewController.current.dimsAutomaticTint()
        UIViewTintAdjustmentMode.Normal -> false
        UIViewTintAdjustmentMode.Dimmed -> true
    }
    val inheritedTint = tintColor.takeIf { it.isSpecified }
        ?: LocalUIViewBaseTint.current
        ?: LocalGlassAccent.current
        ?: UIColor.systemBlue
    val resolvedTintColor = if (shouldDimInheritedTint) dimTintColor(inheritedTint) else inheritedTint
    val resolvedTitleColor = appearance.titleTextColor.takeIf { it.isSpecified } ?: GlassColors.label()
    val resolvedSubtitleColor = appearance.subtitleTextColor.takeIf { it.isSpecified } ?: GlassColors.secondaryLabel()
    val resolvedLargeTitleColor = appearance.largeTitleTextColor.takeIf { it.isSpecified } ?: resolvedTitleColor
    val allLeading = remember(onBack, leadingItems) {
        buildList {
            if (onBack != null) {
                add(UIBarButtonItem.icon(GlassIcons.ChevronLeft, "Back", onClick = onBack))
            }
            addAll(leadingItems)
        }
    }
    val leadingClusters = remember(allLeading) { clusterBarButtonItems(allLeading) }
    val trailingClusters = remember(trailingItems) { clusterBarButtonItems(trailingItems) }

    CompositionLocalProvider(LocalGlassAccent provides resolvedTintColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (appearance.backgroundColor.isSpecified) {
                        Modifier.background(appearance.backgroundColor)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            if (leadingClusters.isNotEmpty()) {
                LiquidGlassEffectContainer(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.CenterStart),
                    spacing = 12.dp,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        leadingClusters.forEach { RenderBarCluster(it, backdrop) }
                    }
                }
            }

            if (!prefersLargeTitles && (title.isNotEmpty() || titleView != null)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (titleView != null) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { titleView() }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BasicText(
                                text = title,
                                style = TextStyle(
                                    color = resolvedTitleColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrEmpty()) {
                                BasicText(
                                    text = subtitle,
                                    style = TextStyle(
                                        color = resolvedSubtitleColor,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (trailingClusters.isNotEmpty()) {
                LiquidGlassEffectContainer(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    spacing = 12.dp,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        trailingClusters.forEach { RenderBarCluster(it, backdrop) }
                    }
                }
            }
        }

        if (prefersLargeTitles && title.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = title,
                modifier = Modifier.padding(horizontal = 4.dp),
                style = TextStyle(
                    color = resolvedLargeTitleColor,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrEmpty()) {
                BasicText(
                    text = subtitle,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    style = TextStyle(
                        color = resolvedSubtitleColor,
                        fontSize = 15.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (appearance.shadowColor.isSpecified) {
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(appearance.shadowColor))
        }
    }
}
}

/**
 * iOS 26 `UIToolbar`: bottom floating Liquid Glass toolbar supporting [UIBarButtonItem.flexibleSpace],
 * [UIBarButtonItem.fixedSpace], automatic plain-icon grouping, and prominent action buttons.
 */
@Composable
fun UIToolbar(
    items: List<UIBarButtonItem>,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    tintColor: Color = Color.Unspecified,
    appearance: UIToolbarAppearance = UIToolbarAppearance(),
) {
    val clusters = remember(items) { clusterBarButtonItems(items) }
    val hasFlexibleSpace = remember(clusters) { clusters.any { it is BarCluster.Flex } }
    val resolvedTintColor = tintColor.takeIf { it.isSpecified } ?: GlassColors.accent()
    val barModifier = modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .then(
            if (appearance.backgroundColor.isSpecified) {
                Modifier.background(appearance.backgroundColor, Capsule())
            } else {
                Modifier
            },
        )
        .then(
            if (appearance.shadowColor.isSpecified) {
                Modifier.border(0.5.dp, appearance.shadowColor, Capsule())
            } else {
                Modifier
            },
        )

    CompositionLocalProvider(LocalGlassAccent provides resolvedTintColor) {
        LiquidGlassEffectContainer(
            backdrop = backdrop,
            modifier = barModifier,
            spacing = 12.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (hasFlexibleSpace) Arrangement.Start else Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                clusters.forEachIndexed { idx, cluster ->
                    when (cluster) {
                        BarCluster.Flex -> Spacer(Modifier.weight(1f))
                        is BarCluster.Fixed -> Spacer(Modifier.width(cluster.width))
                        else -> {
                            if (hasFlexibleSpace && idx > 0 && clusters[idx - 1] !is BarCluster.Flex && clusters[idx - 1] !is BarCluster.Fixed) {
                                Spacer(Modifier.width(8.dp))
                            }
                            RenderBarCluster(cluster, backdrop)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Complete UIKit `UINavigationController`-style screen scaffold:
 * - Glass controls in [content] refract [background]; [background] and [content] are recorded so the floating [UINavigationBar],
 *   optional [toolbarItems] (`UIToolbar`), and [UIViewController] modals refract the live page underneath.
 * - Supplies safe content `PaddingValues` so scroll views clear the floating bars cleanly while still scrolling underneath them!
 */
@Composable
fun UINavigationScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    prefersLargeTitles: Boolean = false,
    onBack: (() -> Unit)? = null,
    leadingItems: List<UIBarButtonItem> = emptyList(),
    trailingItems: List<UIBarButtonItem> = emptyList(),
    toolbarItems: List<UIBarButtonItem> = emptyList(),
    viewController: UIViewController = rememberUIViewController(),
    glassStyle: LiquidGlassStyle = LocalLiquidGlassStyle.current,
    titleView: (@Composable () -> Unit)? = null,
    background: @Composable BoxScope.() -> Unit = {},
    tintColor: Color = Color.Unspecified,
    content: @Composable UIViewControllerScope.(contentPadding: PaddingValues) -> Unit,
) {
    val inheritedTintColor = tintColor.takeIf { it.isSpecified }
        ?: LocalUIViewBaseTint.current
        ?: LocalGlassAccent.current
        ?: UIColor.systemBlue
    val sysBars = WindowInsets.systemBars.asPaddingValues()
    val topBarHeight = if (prefersLargeTitles) 108.dp else 60.dp
    val bottomBarHeight = if (toolbarItems.isNotEmpty()) 68.dp else 0.dp
    val innerPadding = PaddingValues(
        top = sysBars.calculateTopPadding() + topBarHeight,
        bottom = sysBars.calculateBottomPadding() + bottomBarHeight,
    )

    UIGlassHost(
        modifier = modifier,
        viewController = viewController,
        glassStyle = glassStyle,
        background = background,
        pageContent = {
            val activeBackdrop = LocalGlassBackdrop.current
            val scope = remember(this, viewController, activeBackdrop) {
                UIViewControllerScope(this, viewController, activeBackdrop)
            }
            scope.content(innerPadding)
        },
        overlay = {
            UINavigationBar(
                title = title,
                subtitle = subtitle,
                prefersLargeTitles = prefersLargeTitles,
                onBack = onBack,
                leadingItems = leadingItems,
                trailingItems = trailingItems,
                backdrop = backdrop,
                tintColor = inheritedTintColor,
                titleView = titleView,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
            )
            if (toolbarItems.isNotEmpty()) {
                UIToolbar(
                    items = toolbarItems,
                    backdrop = backdrop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding(),
                )
            }
        },
    )
}

/**
 * Value-based (`selectedIndex: Int`) iOS 26 `UITabBar` that eliminates the `() -> Int` lambda pitfall
 * and samples [LocalGlassBackdrop] automatically.
 */
@Composable
fun UITabBar(
    items: List<Pair<ImageVector, String>>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tintColor: Color = GlassColors.accent(),
    backdrop: Backdrop? = LocalGlassBackdrop.current,
    appearance: UITabBarAppearance = UITabBarAppearance(),
) {
    val currentSelected by rememberUpdatedState(selectedIndex)
    val readSelected = remember { { currentSelected } }
    val selectedTintColor = appearance.selectedItemTintColor.takeIf { it.isSpecified } ?: tintColor
    val unselectedTintColor = appearance.unselectedItemTintColor.takeIf { it.isSpecified } ?: UIColor.secondaryLabel
    val tabModifier = modifier
        .then(
            if (appearance.backgroundColor.isSpecified) {
                Modifier.background(appearance.backgroundColor, Capsule())
            } else {
                Modifier
            },
        )
        .then(
            if (appearance.shadowColor.isSpecified) {
                Modifier.border(0.5.dp, appearance.shadowColor, Capsule())
            } else {
                Modifier
            },
        )
    CompositionLocalProvider(LocalGlassAccent provides selectedTintColor) {
        LiquidBottomTabs(
            selectedTabIndex = readSelected,
            onTabSelected = onTabSelected,
            backdrop = backdrop,
            tabsCount = items.size,
            modifier = tabModifier,
            accentColor = selectedTintColor,
        ) {
            items.forEachIndexed { index, (icon, label) ->
                val itemTintColor = if (index == selectedIndex) selectedTintColor else unselectedTintColor
                LiquidBottomTab(onClick = { onTabSelected(index) }, modifier = Modifier.semantics { selected = index == selectedIndex }) {
                    GlassIcon(icon, itemTintColor, Modifier.size(24.dp))
                    BasicText(label, style = TextStyle(itemTintColor, 10.sp, FontWeight.Medium))
                }
            }
        }
    }
}

/**
 * Adaptive iOS 26 / iPadOS 26 `UITabBarController` with built-in [UIViewController] modal presentation host.
 */
@Composable
fun UITabBarController(
    tabs: List<LiquidTabItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    sidebarSections: List<LiquidSidebarSection> = listOf(LiquidSidebarSection(null, tabs)),
    tintColor: Color = GlassColors.accent(),
    searchQuery: String? = null,
    onSearchQueryChange: (String) -> Unit = {},
    searchPlaceholder: String = "Search",
    viewController: UIViewController = rememberUIViewController(),
    appearance: UITabBarAppearance = UITabBarAppearance(),
    content: @Composable (PaddingValues) -> Unit,
) {
    val selectedTintColor = appearance.selectedItemTintColor.takeIf { it.isSpecified } ?: tintColor
    val modalBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(
        LocalUIViewController provides viewController,
        LocalGlassAccent provides selectedTintColor,
    ) {
        Box(modifier.fillMaxSize()) {
            UIViewControllerTintScope(viewController) {
                Box(
                    Modifier
                        .matchParentSize()
                        .layerBackdrop(modalBackdrop)
                ) {
                    LiquidAdaptiveTabScaffold(
                        tabs = tabs,
                        selectedKey = selectedKey,
                        onSelect = onSelect,
                        sidebarSections = sidebarSections,
                        selectedColor = selectedTintColor,
                        unselectedColor = appearance.unselectedItemTintColor.takeIf { it.isSpecified }
                            ?: UIColor.secondaryLabel,
                        tabBarBackgroundColor = appearance.backgroundColor,
                        tabBarShadowColor = appearance.shadowColor,
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        searchPlaceholder = searchPlaceholder,
                        content = content,
                    )
                }
            }
            UIModalHost(viewController = viewController, backdrop = modalBackdrop)
        }
    }
}
