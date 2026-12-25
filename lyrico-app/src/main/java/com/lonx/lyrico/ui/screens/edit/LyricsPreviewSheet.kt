package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.domain.lyrics.LyricsParser
import com.lonx.lyrico.domain.lyrics.LyricsRenderer
import com.lonx.lyrico.ui.components.editor.EditorSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

@Composable
internal fun LyricsPreviewSheet(
    show: Boolean,
    raw: String,
    onDismissRequest: () -> Unit,
    onCopyLyrics: (String) -> Unit,
) {
    var showRomanization by remember { mutableStateOf(true) }
    var showTranslation by remember { mutableStateOf(true) }
    // Only an open preview owns the parsed song. Changing display options reuses it.
    val preview = if (show) key(raw) {
        val text by produceState<String?>(null) {
            val lyrics = withContext(Dispatchers.Default) { LyricsParser.parseOrNull(raw) }
            if (lyrics == null || lyrics.original.isEmpty()) {
                value = ""
                return@produceState
            }
            snapshotFlow { showRomanization to showTranslation }.collectLatest { (romanization, translation) ->
                value = withContext(Dispatchers.Default) {
                    val config = LyricsRenderConfig(
                        format = LyricsFormat.PLAIN_LRC,
                        conversionMode = ConversionMode.NONE,
                        showTranslation = translation && lyrics.translated != null,
                        showRomanization = romanization && lyrics.romanization != null,
                        removeEmptyLines = true,
                        onlyTranslationIfAvailable = false
                    )
                    LyricsRenderer.renderPlainText(lyrics, config)
                }
            }
        }
        text
    } else null
    val displayed = rememberSheetValue(show, preview)
    val plainLyrics = when (displayed) {
        null -> stringResource(R.string.lyrics_loading)
        "" -> null
        else -> displayed
    }
    EditorSheet(
        show = show,
        enableNestedScroll = false,
        tools = {
            val copy = { if (!preview.isNullOrEmpty()) onCopyLyrics(preview) }
            if (LocalUiEngine.current == UiEngine.SALT) LyricsCopyActionSalt(copy)
            else LyricsCopyActionMiuix(copy)
        },
        title = stringResource(R.string.label_plain_lyrics),
        onDismissRequest = onDismissRequest,
    ) {
        if (LocalUiEngine.current == UiEngine.SALT) {
            LyricsPreviewContentSalt(
                plainLyrics, showRomanization, { showRomanization = it },
                showTranslation, { showTranslation = it },
            )
        } else {
            LyricsPreviewContentMiuix(
                plainLyrics, showRomanization, { showRomanization = it },
                showTranslation, { showTranslation = it },
            )
        }
    }
}
