package com.kyant.backdrop.uikit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidActionBottomSheet
import com.kyant.backdrop.catalog.components.LiquidActionSheet
import com.kyant.backdrop.catalog.components.LiquidAlert
import com.kyant.backdrop.catalog.components.LiquidAnchoredMenu
import com.kyant.backdrop.catalog.components.LiquidContextMenu
import com.kyant.backdrop.catalog.components.LiquidContextMenuState
import com.kyant.backdrop.catalog.components.LiquidGlassPopup
import com.kyant.backdrop.catalog.components.LiquidGlassStyle
import com.kyant.backdrop.catalog.components.LiquidMenuAnchor
import com.kyant.backdrop.catalog.components.LiquidMenuIcons
import com.kyant.backdrop.catalog.components.LiquidSheet
import com.kyant.backdrop.catalog.components.LiquidSheetScope
import com.kyant.backdrop.catalog.components.LocalGlassBackdrop
import com.kyant.backdrop.catalog.components.LocalLiquidGlassStyle
import com.kyant.backdrop.catalog.components.SheetDetent
import com.kyant.backdrop.catalog.components.liquidContextMenuSource
import com.kyant.backdrop.catalog.components.rememberLiquidContextMenuState
import kotlinx.coroutines.delay

internal sealed interface UIPresentedModal {
    val id: Int

    data class Alert(
        override val id: Int,
        val controller: UIAlertController,
        val sourceBounds: Rect? = null,
    ) : UIPresentedModal

    data class Sheet(
        override val id: Int,
        val title: String,
        val detents: List<SheetDetent>,
        val prefersGrabberVisible: Boolean,
        val formSheetMaxHeight: Dp,
        val content: @Composable LiquidSheetScope.() -> Unit,
    ) : UIPresentedModal

    data class AnchoredMenu(
        override val id: Int,
        val anchor: LiquidMenuAnchor,
        val menu: UIMenu,
        val width: Dp,
    ) : UIPresentedModal

    data class ContextMenu(
        override val id: Int,
        val state: LiquidContextMenuState,
        val menu: UIMenu,
        val previewSize: DpSize?,
        val preview: @Composable () -> Unit,
    ) : UIPresentedModal

    data class Popover(
        override val id: Int,
        val alignment: Alignment,
        val offset: DpOffset,
        val transformOrigin: TransformOrigin,
        val width: Dp,
        val content: @Composable ColumnScope.() -> Unit,
    ) : UIPresentedModal
}

/**
 * Imperative presentation controller modeled after Apple UIKit's `UIViewController`.
 *
 * Inside any [UIGlassScene], [UIGlassHost], or [UINavigationScaffold], retrieve `LocalUIViewController.current`
 * (or the scope's `viewController`; capture it in a local before nesting `Column`/`Row`, whose layout scopes hide the implicit receiver) and call `present(alertController)`, `presentSheet { ... }`, or `dismiss()`
 * directly from button handlers without managing manual `Boolean` states or root `BoxScope` overlays.
 */
@Stable
class UIViewController private constructor(private val isDetached: Boolean) {
    constructor() : this(isDetached = false)

    internal companion object {
        /** Default of [LocalUIViewController] when no `UIGlassScene` / `UIGlassHost` / `UINavigationScaffold` / `UITabBarController` is mounted. */
        val Detached = UIViewController(isDetached = true)
    }

    private var nextId by mutableIntStateOf(1)
    internal var activeModal by mutableStateOf<UIPresentedModal?>(null)
        private set
    internal var modalVisible by mutableStateOf(false)
        private set
    private val pendingQueue = ArrayDeque<UIPresentedModal>()

    val isPresenting: Boolean
        get() = activeModal != null && modalVisible

    /** Presents a [UIAlertController] (`.Alert`, `.ActionSheet`, or `.BottomSheet`), optionally anchored to [sourceBounds] on regular widths. */
    fun present(
        alertController: UIAlertController,
        sourceBounds: Rect? = null,
    ) {
        enqueueOrShow(UIPresentedModal.Alert(nextId++, alertController, sourceBounds))
    }

    /** Presents an iOS 26 `UISheetPresentationController` modal sheet. */
    fun presentSheet(
        title: String = "Sheet",
        detents: List<SheetDetent> = listOf(SheetDetent.Medium, SheetDetent.Large),
        prefersGrabberVisible: Boolean = true,
        formSheetMaxHeight: Dp = 635.dp,
        content: @Composable LiquidSheetScope.() -> Unit,
    ) {
        enqueueOrShow(
            UIPresentedModal.Sheet(
                id = nextId++,
                title = title,
                detents = detents,
                prefersGrabberVisible = prefersGrabberVisible,
                formSheetMaxHeight = formSheetMaxHeight,
                content = content,
            )
        )
    }

    /** Presents an anchored [UIMenu] from [anchor] (used automatically by `UIButton(menu = ...)` and `UIBarButtonItem(menu = ...)`). */
    fun presentMenu(
        anchor: LiquidMenuAnchor,
        menu: UIMenu,
        width: Dp = 250.dp,
    ) {
        enqueueOrShow(UIPresentedModal.AnchoredMenu(nextId++, anchor, menu, width))
    }

    /** Presents a lifted-preview context menu (`UIContextMenuInteraction`). */
    fun presentContextMenu(
        state: LiquidContextMenuState,
        menu: UIMenu,
        previewSize: DpSize? = null,
        preview: @Composable () -> Unit,
    ) {
        enqueueOrShow(UIPresentedModal.ContextMenu(nextId++, state, menu, previewSize, preview))
    }

    /** Presents a Liquid Glass popover panel (`UIPopoverPresentationController`). */
    fun presentPopover(
        alignment: Alignment = Alignment.TopEnd,
        offset: DpOffset = DpOffset((-16).dp, 64.dp),
        transformOrigin: TransformOrigin = TransformOrigin(0.9f, 0f),
        width: Dp = 280.dp,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        enqueueOrShow(UIPresentedModal.Popover(nextId++, alignment, offset, transformOrigin, width, content))
    }

    /** Dismisses the currently presented modal with iOS spring physics, advancing to any queued presentation afterward. */
    fun dismiss() {
        modalVisible = false
    }

    /** Clears both the active presentation and any queued presentations. */
    fun dismissAll() {
        pendingQueue.clear()
        modalVisible = false
    }

    private fun enqueueOrShow(modal: UIPresentedModal) {
        check(!isDetached) {
            "No UIViewController host: present from inside UIGlassScene, UIGlassHost, UINavigationScaffold, or UITabBarController."
        }
        if (activeModal == null) {
            activeModal = modal
            modalVisible = true
        } else if (!modalVisible) {
            pendingQueue.addLast(modal)
        } else {
            pendingQueue.addLast(modal)
            modalVisible = false
        }
    }

    internal suspend fun settleDismissalIfNeeded() {
        if (!modalVisible && activeModal != null) {
            // Allow exit spring animation (~220 ms) to finish before unmounting or showing the next modal.
            delay(230)
            if (!modalVisible) {
                val next = pendingQueue.removeFirstOrNull()
                activeModal = next
                if (next != null) {
                    modalVisible = true
                }
            }
        }
    }
}

@Composable
fun rememberUIViewController(): UIViewController = remember { UIViewController() }

val LocalUIViewController = compositionLocalOf { UIViewController.Detached }

/**
 * Receiver scope inside [UIGlassScene] and [UIGlassHost], giving direct access to [viewController], [backdrop], and [BoxScope].
 */
@Stable
class UIViewControllerScope internal constructor(
    boxScope: BoxScope,
    val viewController: UIViewController,
    val backdrop: Backdrop,
) : BoxScope by boxScope {

    fun present(alertController: UIAlertController, sourceBounds: Rect? = null) =
        viewController.present(alertController, sourceBounds)

    fun presentSheet(
        title: String = "Sheet",
        detents: List<SheetDetent> = listOf(SheetDetent.Medium, SheetDetent.Large),
        prefersGrabberVisible: Boolean = true,
        formSheetMaxHeight: Dp = 635.dp,
        content: @Composable LiquidSheetScope.() -> Unit,
    ) = viewController.presentSheet(title, detents, prefersGrabberVisible, formSheetMaxHeight, content)

    fun dismiss() = viewController.dismiss()
}

/**
 * Root UIKit-style Liquid Glass scene with an explicit [background] layer (wallpaper, camera feed, map, photo)
 * recorded automatically into [LocalGlassBackdrop] and a built-in [UIViewController] modal presentation host.
 *
 * Glass controls placed inside [content] require **zero** manual `Backdrop` parameters.
 */
@Composable
fun UIGlassScene(
    modifier: Modifier = Modifier,
    viewController: UIViewController = rememberUIViewController(),
    glassStyle: LiquidGlassStyle = LocalLiquidGlassStyle.current,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable UIViewControllerScope.() -> Unit,
) {
    val rootBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(
        LocalLiquidGlassStyle provides glassStyle,
        LocalGlassBackdrop provides rootBackdrop,
        LocalUIViewController provides viewController,
    ) {
        Box(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .matchParentSize()
                    .layerBackdrop(rootBackdrop),
                content = background,
            )
            val scope = remember(this, viewController, rootBackdrop) {
                UIViewControllerScope(this, viewController, rootBackdrop)
            }
            scope.content()
            UIModalHost(viewController = viewController, backdrop = rootBackdrop)
        }
    }
}

/**
 * Root UIKit-style Liquid Glass host where [background] and [pageContent] (such as a scrolling list, grid, or feed)
 * are recorded so floating bars (`UINavigationBar`, `UIToolbar`, `UITabBar`) and
 * modal presentations (`UIAlertController`, sheets, menus) refract the live scrolling page underneath.
 *
 * Glass controls inside [pageContent] get [background] as their [LocalGlassBackdrop]: a control cannot sample
 * the page layer it is drawn into. Put wallpapers/images there, scrolling content in [pageContent], and floating
 * glass chrome/controls in [overlay].
 */
@Composable
fun UIGlassHost(
    modifier: Modifier = Modifier,
    viewController: UIViewController = rememberUIViewController(),
    glassStyle: LiquidGlassStyle = LocalLiquidGlassStyle.current,
    background: @Composable BoxScope.() -> Unit = {},
    pageContent: @Composable BoxScope.() -> Unit,
    overlay: @Composable UIViewControllerScope.() -> Unit = {},
) {
    val pageBackdrop = rememberLayerBackdrop()
    val backgroundBackdrop = rememberLayerBackdrop()
    CompositionLocalProvider(
        LocalLiquidGlassStyle provides glassStyle,
        LocalGlassBackdrop provides pageBackdrop,
        LocalUIViewController provides viewController,
    ) {
        Box(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .matchParentSize()
                    .layerBackdrop(pageBackdrop),
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .layerBackdrop(backgroundBackdrop),
                    content = background,
                )
                CompositionLocalProvider(LocalGlassBackdrop provides backgroundBackdrop) {
                    pageContent()
                }
            }
            val scope = remember(this, viewController, pageBackdrop) {
                UIViewControllerScope(this, viewController, pageBackdrop)
            }
            scope.overlay()
            UIModalHost(viewController = viewController, backdrop = pageBackdrop)
        }
    }
}

@Composable
internal fun BoxScope.UIModalHost(
    viewController: UIViewController,
    backdrop: Backdrop,
) {
    val modal = viewController.activeModal
    val visible = viewController.modalVisible
    LaunchedEffect(visible, modal?.id) {
        viewController.settleDismissalIfNeeded()
    }
    if (modal == null) return

    when (modal) {
        is UIPresentedModal.Alert -> {
            val ctrl = modal.controller
            when (ctrl.preferredStyle) {
                UIAlertController.Style.Alert -> {
                    LiquidAlert(
                        visible = visible,
                        onDismissRequest = viewController::dismiss,
                        backdrop = backdrop,
                        title = ctrl.title.orEmpty(),
                        message = ctrl.message,
                        actions = ctrl.resolvedActions(),
                        textFields = ctrl.resolvedTextFields(),
                        cancelable = ctrl.isCancelable,
                        content = ctrl.customContent,
                    )
                }
                UIAlertController.Style.ActionSheet -> {
                    LiquidActionSheet(
                        visible = visible,
                        onDismissRequest = viewController::dismiss,
                        backdrop = backdrop,
                        title = ctrl.title,
                        message = ctrl.message,
                        actions = ctrl.resolvedActions(),
                        anchorBounds = modal.sourceBounds,
                        cancelable = ctrl.isCancelable,
                    )
                }
                UIAlertController.Style.BottomSheet -> {
                    LiquidActionBottomSheet(
                        visible = visible,
                        onDismissRequest = viewController::dismiss,
                        backdrop = backdrop,
                        title = ctrl.title,
                        message = ctrl.message,
                        actions = ctrl.resolvedActions(),
                        cancelable = ctrl.isCancelable,
                    )
                }
            }
        }
        is UIPresentedModal.Sheet -> {
            LiquidSheet(
                visible = visible,
                onDismissRequest = viewController::dismiss,
                backdrop = backdrop,
                detents = modal.detents,
                showGrabber = modal.prefersGrabberVisible,
                title = modal.title,
                formSheetMaxHeight = modal.formSheetMaxHeight,
                content = { CompositionLocalProvider(LocalUISheetScope provides this) { modal.content(this) } },
            )
        }
        is UIPresentedModal.AnchoredMenu -> {
            LiquidAnchoredMenu(
                expanded = visible,
                onDismissRequest = viewController::dismiss,
                backdrop = backdrop,
                anchor = modal.anchor,
                entries = modal.menu.toMenuEntries(),
                width = modal.width,
                checkmarkPlacement = modal.menu.resolvedCheckmarkPlacement(),
            )
        }
        is UIPresentedModal.ContextMenu -> {
            LiquidContextMenu(
                expanded = visible,
                onDismissRequest = viewController::dismiss,
                backdrop = backdrop,
                anchorBounds = modal.state.bounds,
                entries = modal.menu.toMenuEntries(),
                state = modal.state,
                icons = LiquidMenuIcons(),
                checkmarkPlacement = modal.menu.resolvedCheckmarkPlacement(),
                previewSize = modal.previewSize,
                preview = modal.preview,
            )
        }
        is UIPresentedModal.Popover -> {
            LiquidGlassPopup(
                visible = visible,
                onDismissRequest = viewController::dismiss,
                backdrop = backdrop,
                alignment = modal.alignment,
                modifier = Modifier.width(modal.width),
                offset = modal.offset,
                transformOrigin = modal.transformOrigin,
                dim = false,
                paneTitle = "Popover",
            ) {
                Box(Modifier.padding(16.dp)) {
                    this@LiquidGlassPopup.apply { modal.content(this) }
                }
            }
        }
    }
}

/**
 * UIKit `UIContextMenuInteraction` as a single Modifier: swells on hold, dims the page, lifts [preview],
 * and presents [menu] via the ambient [LocalUIViewController] with zero boilerplate.
 */
fun Modifier.uiContextMenuInteraction(
    menu: UIMenu,
    previewSize: DpSize? = null,
    onClick: (() -> Unit)? = null,
    preview: @Composable () -> Unit,
): Modifier = composed {
    val controller = LocalUIViewController.current
    val state = rememberLiquidContextMenuState()
    this.liquidContextMenuSource(
        state = state,
        onLongPress = {
            controller.presentContextMenu(
                state = state,
                menu = menu,
                previewSize = previewSize,
                preview = preview,
            )
        },
        onClick = onClick,
    )
}
