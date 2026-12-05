package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LibraryAlbumSurfaceMiuix(modifier: Modifier, onClick: () -> Unit, onLongPress: (() -> Unit)?, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(), onClick = onClick, onLongPress = onLongPress,
    ) {
        BasicComponent(
            modifier = Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surfaceVariant),
            insideMargin = PaddingValues(8.dp),
        ) { content() }
    }
}
