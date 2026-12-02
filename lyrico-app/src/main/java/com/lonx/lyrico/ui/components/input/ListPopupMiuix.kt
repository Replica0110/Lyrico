package com.lonx.lyrico.ui.components.input

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.effect.LocalMiuixMenuWindowHost
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.glassSurface
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowCascadingListPopup

/** Native popup positioning, dismissal and rows, with the native glass material. */
@JvmName("MiuixListPopupItems")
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
) {
    MiuixListPopup(
        show = show,
        entries = listOf(DropdownEntry(items)),
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        renderInRootScaffold = renderInRootScaffold,
        alignment = alignment,
        collapseOnSelection = collapseOnSelection,
        useWindowHost = useWindowHost,
    )
}

@Composable
internal fun MiuixListPopup(
    show: Boolean,
    entries: List<DropdownEntry>,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    renderInRootScaffold: Boolean = true,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.End,
    collapseOnSelection: Boolean = true,
    useWindowHost: Boolean = LocalMiuixMenuWindowHost.current,
) {
    // A window host must receive a source recorded by that same window's owner.
    val backdrop = LocalMiuixBackdrop.current
    val surface = if (backdrop == null) null else glassSurface(backdrop, GlassPopupDefaults.visuals())
    val dropdownColors = DropdownDefaults.dropdownColors(
        containerColor = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
        selectedContainerColor = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surfaceContainer,
    )
    if (useWindowHost) {
        WindowCascadingListPopup(
            show = show,
            entries = entries,
            surface = surface,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            alignment = alignment,
            collapseOnSelection = collapseOnSelection,
            dropdownColors = dropdownColors,
        )
        return
    }
    OverlayCascadingListPopup(
        show = show,
        entries = entries,
        surface = surface,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        popupPositionProvider = ListPopupDefaults.DropdownPositionProvider,
        alignment = alignment,
        collapseOnSelection = collapseOnSelection,
        renderInRootScaffold = renderInRootScaffold,
        dropdownColors = dropdownColors,
    )
}
