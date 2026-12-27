package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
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
    // 弹层直接观察本次打开的结果，离场时仍保留最后的正文。
    val preview = remember(show, raw) { mutableStateOf<String?>(null) }
    if (show) LaunchedEffect(preview) {
        val timeline = withContext(Dispatchers.Default) { LyricsPreviewTimeline.parse(raw) }
        snapshotFlow { showRomanization to showTranslation }.collectLatest { (romanization, translation) ->
            preview.value = withContext(Dispatchers.Default) { timeline.plainText(romanization, translation) }
        }
    }
    val displayed = rememberSheetValue(show, preview)
    EditorSheet(
        show = show,
        enableNestedScroll = false,
        tools = {
            val copy: () -> Unit = { preview.value?.takeIf { it.isNotEmpty() }?.let(onCopyLyrics) }
            if (LocalUiEngine.current == UiEngine.SALT) LyricsCopyActionSalt(copy)
            else LyricsCopyActionMiuix(copy)
        },
        title = stringResource(R.string.label_plain_lyrics),
        onDismissRequest = onDismissRequest,
    ) {
        val plainLyrics = when (val text = displayed.value) {
            null -> stringResource(R.string.lyrics_loading)
            "" -> null
            else -> text
        }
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
