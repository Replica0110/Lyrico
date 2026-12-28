package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.EditorSheet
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
        contentHandlesBottomInsets = true,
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
