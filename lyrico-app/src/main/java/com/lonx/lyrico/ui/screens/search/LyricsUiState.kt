package com.lonx.lyrico.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.lyrics.LyricsResult
import com.lonx.lyrico.data.metadata.StandardPluginField
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.domain.lyrics.LyricsRenderer
import com.lonx.lyrico.ui.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * 歌词 UI 状态
 */
data class LyricsUiState(
    val song: SongSearchResult? = null,
    val lyricsResult: LyricsResult? = null,
    val songLanguage: String? = null,
    val content: String? = null,
    val isLoading: Boolean = false,
    val error: UiMessage? = null
)

internal fun LyricsUiState.renderPreview(config: LyricsRenderConfig, readings: LyricsReadingProvider): LyricsUiState {
    val language = songLanguage?.takeIf { it.isNotBlank() } ?: song?.fields?.get("language")
    val rendered = try {
        when {
            isLoading -> null
            lyricsResult != null -> LyricsRenderer.render(lyricsResult, config, readings = readings, songLanguage = language)
            else -> song?.fields?.get(StandardPluginField.LYRICS.key)?.let {
                LyricsRenderer.renderText(it, config, readings = readings, songLanguage = language)
            }
        }
    } catch (failure: Exception) {
        if (failure is CancellationException) throw failure
        return copy(content = null, error = UiMessage.StringResource(R.string.fetch_lyrics_failed))
    }
    return copy(content = rendered, error = error.takeIf { rendered.isNullOrBlank() })
}

/** 候选或配置变化时同步清空旧文本，两个搜索入口的复制和应用只消费本次预览。 */
@Composable
internal fun rememberLyricsPreview(
    source: LyricsUiState,
    config: LyricsRenderConfig?,
    readings: LyricsReadingProvider = koinInject(),
): LyricsUiState {
    if (source.song == null || source.isLoading) return source
    var preview by remember(source, config) { mutableStateOf(source.copy(content = null, isLoading = true)) }
    LaunchedEffect(source, config) {
        if (config != null) {
            preview = withContext(Dispatchers.Default) { source.renderPreview(config, readings) }
        }
    }
    return preview
}
