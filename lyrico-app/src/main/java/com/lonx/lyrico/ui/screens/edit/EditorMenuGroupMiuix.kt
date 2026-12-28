package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
@Composable
internal fun EditorMenuGroupMiuix(content: @Composable ColumnScope.() -> Unit) {
    MiuixSheetCard(content = content)
}
