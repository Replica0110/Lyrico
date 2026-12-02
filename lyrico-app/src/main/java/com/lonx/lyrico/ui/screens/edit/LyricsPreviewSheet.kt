package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.EditorSheet
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.saltLyricsReadingStyle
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
