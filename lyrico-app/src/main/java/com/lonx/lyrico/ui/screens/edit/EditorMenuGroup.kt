package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine
@Composable
internal fun EditorMenuGroup(content: @Composable ColumnScope.() -> Unit) {
    if (LocalUiEngine.current == UiEngine.SALT) EditorMenuGroupSalt(content)
    else EditorMenuGroupMiuix(content)
}
