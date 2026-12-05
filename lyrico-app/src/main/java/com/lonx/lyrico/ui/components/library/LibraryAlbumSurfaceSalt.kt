@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.CardDefaults

@Composable
internal fun LibraryAlbumSurfaceSalt(modifier: Modifier, onClick: () -> Unit, onLongPress: (() -> Unit)?, content: @Composable () -> Unit) {
    val shape = CardDefaults.shape
    Card(shape = shape, modifier = modifier.fillMaxWidth().clip(shape)
        .combinedClickable(onClick = onClick, onLongClick = onLongPress)) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) { content() }
    }
}
