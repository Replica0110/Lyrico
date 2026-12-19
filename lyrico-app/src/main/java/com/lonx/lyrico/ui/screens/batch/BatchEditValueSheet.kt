package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun BatchEditValueSheet(
    show: Boolean,
    title: String,
    loading: Boolean,
    options: List<BatchEditSelectableValue>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableValue) -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditValueSaltSheet(show, title, loading, options, onDismiss, onPick)
    } else {
        BatchEditValueMiuixSheet(show, title, loading, options, onDismiss, onPick)
    }
}
