package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable

/** The existing song item menu layout, shared by artist and poster file menus. */
@Composable
fun ItemMenuBottomSheet(
    show: Boolean,
    label: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit = {},
    enableNestedScroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    if (com.lonx.lyrico.ui.theme.LocalUiEngine.current == com.lonx.lyrico.data.settings.UiEngine.SALT) {
        SaltMenuBottomSheet(
            show = show,
            label = label,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            content = content,
        )
        return
    }
    MiuixBottomSheet(show = show, title = label,
        enableNestedScroll = enableNestedScroll,
        scrollContent = true,
        onDismissRequest = onDismissRequest, onDismissFinished = onDismissFinished) {
        MiuixSheetCard {
            content()
        }
    }
}
