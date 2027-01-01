package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn

@Composable
internal fun SheetItemGroup(content: @Composable ColumnScope.() -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> RoundedColumn(content = content)
        UiEngine.MIUIX -> MiuixSheetCard(content = content)
    }
}
