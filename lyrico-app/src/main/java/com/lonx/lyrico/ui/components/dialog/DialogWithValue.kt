package com.lonx.lyrico.ui.components.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * A null value starts dismissal. Keep the last content mounted until the dialog finishes hiding.
 * Use a stable [contentKey] when updates to the displayed value belong to the same dialog.
 */
@Composable
internal fun <T : Any> DialogWithValue(
    value: T?,
    contentKey: (T) -> Any = { it },
    content: @Composable (value: T, show: Boolean, onDismissFinished: () -> Unit) -> Unit,
) {
    var retained by remember { mutableStateOf<T?>(null) }
    if (value != null) SideEffect { retained = value }
    val displayed = value ?: retained ?: return
    key(contentKey(displayed)) {
        content(displayed, value != null) { retained = null }
    }
}
