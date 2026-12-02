package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.moriafly.salt.ui.RoundedColumn
@Composable
internal fun EditorMenuGroupSalt(content: @Composable ColumnScope.() -> Unit) {
    RoundedColumn(content = content)
}
