package com.lonx.lyrico.ui.components.input

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowDim
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout
import top.yukonga.miuix.kmp.window.WindowCascadingListPopup

/** 玻璃菜单必须在采样层外绘制，独立窗口则由窗口自己的 Scaffold 承载。 */
@Composable
internal fun MiuixGlassPopupHost(
    show: Boolean,
    renderInRootScaffold: Boolean,
    onDismissFinished: (() -> Unit)?,
    content: @Composable BoxScope.(Modifier) -> Unit,
) {
    // rc06 的公开菜单没有退出完成回调，面板移出组合后再释放全屏宿主。
    var panelAttached by remember { mutableStateOf(false) }
    val onClosed by rememberUpdatedState(if (show) null else onDismissFinished)
    if (!show && !panelAttached) return
    DisposableEffect(Unit) {
        onDispose { onClosed?.invoke() }
    }
    val mounted = remember { mutableStateOf(true) }
    PopupLayout(
        visible = mounted,
        enableWindowDim = false,
        enableBackHandler = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        renderInRootScaffold = renderInRootScaffold,
    ) {
        Box(Modifier.fillMaxSize()) {
            content(Modifier.composed {
                DisposableEffect(Unit) {
                    panelAttached = true
                    onDispose { panelAttached = false }
                }
                Modifier
            })
        }
    }
}

/** 文字、图标和偏好行使用各自的锚点，选项和展开状态仍由调用方控制。 */
@Composable
internal fun MiuixListPopup(
    show: Boolean,
    items: List<DropdownItem>,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    renderInRootScaffold: Boolean = true,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.End,
    collapseOnSelection: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
    valueAnchor: GlassPopupAnchor? = null,
) {
    val backdrop = LocalMiuixBackdrop.current
    if (backdrop == null) {
        MiuixCascadingListPopup(
            show = show,
            entries = listOf(DropdownEntry(items)),
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            renderInRootScaffold = renderInRootScaffold,
            alignment = alignment,
            collapseOnSelection = collapseOnSelection,
            useWindowHost = useWindowHost,
        )
        return
    }

    // 展开时跟踪触发容器的窗口坐标，退场时保留最后的位置。
    var bounds by remember(backdrop, useWindowHost) { mutableStateOf(Rect.Zero) }
    if (show) {
        Spacer(Modifier.onGloballyPositioned { coordinates ->
            bounds = coordinates.parentLayoutCoordinates?.boundsInWindow(clipBounds = false) ?: Rect.Zero
        })
    }
    val visible = show && !bounds.isEmpty
    MiuixGlassPopupHost(
        show = visible,
        renderInRootScaffold = renderInRootScaffold && !useWindowHost,
        onDismissFinished = onDismissFinished,
    ) { panel ->
        val onItemClick: (DropdownItem) -> Unit = { item ->
            if (visible && item.enabled) {
                item.onClick?.invoke()
                if (collapseOnSelection) onDismissRequest()
            }
        }
        if (valueAnchor != null) {
            GlassDropdownPopup(
                show = visible,
                onDismissRequest = onDismissRequest,
                anchorBounds = bounds,
                anchor = valueAnchor,
                backdrop = backdrop,
                modifier = panel,
            ) {
                // rc06 的 GlassPopupItem 将标题和摘要限制为单行。用可换行的原生下拉行，让玻璃面板负责底色和首尾留白。
                val colors = DropdownDefaults.dropdownColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = Color.Transparent,
                    summaryColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    selectedSummaryColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                )
                items.forEachIndexed { index, item ->
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) {
                        DropdownImpl(
                            item = item,
                            optionSize = items.size,
                            isSelected = item.selected,
                            index = index,
                            dropdownColors = colors,
                            isFirst = false,
                            isLast = false,
                            onSelectedIndexChange = { onItemClick(item) },
                        )
                    }
                }
            }
        } else {
            // GlassPopup 首次组合时以传入值为动画起点。
            var opened by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { opened = true }
            val alignStart = alignment == PopupPositionProvider.Align.Start ||
                alignment == PopupPositionProvider.Align.TopStart || alignment == PopupPositionProvider.Align.BottomStart
            GlassPopup(
                show = opened && visible,
                onDismissRequest = onDismissRequest,
                anchorBounds = bounds,
                backdrop = backdrop,
                modifier = panel,
                horizontalAlignment = if (alignStart) Alignment.Start else Alignment.End,
            ) {
                items.forEach { item ->
                    GlassPopupItem(
                        text = item.text,
                        summary = item.summary,
                        selected = item.selected,
                        enabled = item.enabled,
                        onClick = { onItemClick(item) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiuixCascadingListPopup(
    show: Boolean,
    entries: List<DropdownEntry>,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    renderInRootScaffold: Boolean = true,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.End,
    collapseOnSelection: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
) {
    if (useWindowHost) {
        WindowCascadingListPopup(
            show = show,
            entries = entries,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            alignment = alignment,
            collapseOnSelection = collapseOnSelection,
            enableWindowDim = LocalMiuixMenuWindowDim.current,
        )
    } else {
        OverlayCascadingListPopup(
            show = show,
            entries = entries,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            alignment = alignment,
            collapseOnSelection = collapseOnSelection,
            renderInRootScaffold = renderInRootScaffold,
        )
    }
}
