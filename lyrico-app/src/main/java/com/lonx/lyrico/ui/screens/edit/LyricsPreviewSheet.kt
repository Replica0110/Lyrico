package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.EditorSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun LyricsPreviewSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    plainLyrics: String?,
    showRomanization: Boolean,
    onShowRomanizationChange: (Boolean) -> Unit,
    showTranslation: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
    onCopyLyrics: () -> Unit,
) {
    EditorSheet(
        show = show,
        enableNestedScroll = false,
        tools = {
            if (LocalUiEngine.current == UiEngine.SALT) LyricsCopyActionSalt(onCopyLyrics)
            else LyricsCopyActionMiuix(onCopyLyrics)
        },
        title = stringResource(R.string.label_plain_lyrics),
        onDismissRequest = onDismissRequest,
    ) {
        if (LocalUiEngine.current == UiEngine.SALT) {
            LyricsPreviewContentSalt(
                plainLyrics, showRomanization, onShowRomanizationChange,
                showTranslation, onShowTranslationChange,
            )
        } else {
            LyricsPreviewContentMiuix(
                plainLyrics, showRomanization, onShowRomanizationChange,
                showTranslation, onShowTranslationChange,
            )
        }
    }
}
