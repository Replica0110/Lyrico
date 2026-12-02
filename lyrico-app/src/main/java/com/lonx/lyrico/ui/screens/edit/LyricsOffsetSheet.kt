package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.EditorSheet
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetField
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun LyricsOffsetSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    lyricsText: String,
    currentOffset: Long,
    onOffsetChange: (Long) -> Unit,
) {
    EditorSheet(
        show = show,
        enableNestedScroll = false,
        title = stringResource(R.string.offset_adjust_hint),
        onDismissRequest = onDismissRequest,
    ) {
        if (LocalUiEngine.current == UiEngine.SALT) {
            LyricsOffsetContentSalt(lyricsText, currentOffset, onOffsetChange)
        } else {
            LyricsOffsetContentMiuix(lyricsText, currentOffset, onOffsetChange)
        }
    }
}
