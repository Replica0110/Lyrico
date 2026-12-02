package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun LyricsPreviewPane(
    lyricsText: String?,
    isLoading: Boolean,
    error: UiMessage?,
    loadingText: String,
    failedText: String,
    emptyText: String,
    onCopyLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    showCopyAction: Boolean = true,
    /**
     * 正文自带的内边距。放进 RoundedColumn / groupContent 卡片时由调用方指定与相邻 Item
     * 对齐的值，避免和外壳的内边距叠加。
     */
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsPreviewPaneSalt(lyricsText, isLoading, error, loadingText, failedText, emptyText, onCopyLyrics, modifier, showCopyAction, contentPadding)
        UiEngine.MIUIX -> LyricsPreviewPaneMiuix(lyricsText, isLoading, error, loadingText, failedText, emptyText, onCopyLyrics, modifier, showCopyAction, contentPadding)
    }
}
