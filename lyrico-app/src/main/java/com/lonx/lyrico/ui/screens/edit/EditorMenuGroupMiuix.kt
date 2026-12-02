package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
@Composable
internal fun EditorMenuGroupMiuix(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
        Column(content = content)
    }
}
