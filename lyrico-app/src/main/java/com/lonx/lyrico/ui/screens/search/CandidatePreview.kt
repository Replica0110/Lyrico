package com.lonx.lyrico.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.LyricsPreviewSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** 两个搜索页各自持有。进入试听仅隐藏详情窗口，真正关闭详情才丢弃试调结果。 */
internal class CandidatePreview(private val owner: CoroutineScope? = null, canEditLyrics: Boolean = true) {
    // 独立搜索允许只读试听。详情和播放器共用同一份字段可见性。
    private val editable = mutableStateOf(canEditLyrics)
    var canEditLyrics by editable
    var visible by mutableStateOf(false)
    private var initial by mutableStateOf<SongSearchResult?>(null)
    private var settings by mutableStateOf<LyricsRenderConfig?>(null)
    var session by mutableStateOf<LyricsAudition.Candidate?>(null)
        private set
    val selected get() = session?.selected ?: initial
    val listening get() = session?.listening == true

    fun open(song: SongSearchResult) {
        session = null
        initial = song
        visible = true
    }

    fun clear() {
        if (visible) return
        session = null
        initial = null
        settings = null
    }

    fun prepareAudition(
        song: SongSearchResult,
        text: String,
        config: LyricsRenderConfig,
        sources: List<SearchSourceUiModel>,
        choices: List<SongSearchResult>? = null,
    ): LyricsAudition.Candidate {
        session?.let { active ->
            if (choices != null) active.updateChoices(choices)
            return active
        }
        settings = config
        return LyricsAudition.Candidate(
            song, text, choices, sourceIcons = sources.associate { it.id to it.iconPath }, editable = editable,
            isCurrent = { owner?.isActive != false && visible && session === it },
        ).also { session = it }
    }

    @Composable
    fun preview(
        input: LyricsUiState,
        config: LyricsRenderConfig?,
        readings: LyricsReadingProvider = koinInject(),
    ): LyricsUiState {
        val active = session
        if (active != null && (active.listening || active.applyRequested || config == settings)) {
            return LyricsUiState(song = active.selected, content = active.lyrics.text)
        }
        val rendered = rememberLyricsPreview(input, config, readings)
        if (active == null || rendered.content.isNullOrBlank()) return rendered

        // 新配置的原文不能直接用于复制或回填，等已确认的偏移重新应用后再开放操作。
        var failed by remember(active, config, rendered) { mutableStateOf(false) }
        LaunchedEffect(active, config, rendered) {
            if (active.refreshLyrics(rendered.content)) settings = config else failed = true
        }
        return rendered.copy(
            content = null, isLoading = !failed,
            error = if (failed) UiMessage.StringResource(R.string.audition_offset_failed) else null,
        )
    }
}

/** 仅加载点选的候选。搜索页继续负责取词和渲染，播放器只接收已解析成功的结果。 */
@Composable
internal fun CandidateSwitchEffect(
    session: LyricsAudition.Candidate?,
    load: suspend (SongSearchResult) -> LyricsSearchCandidateUi?,
    config: LyricsRenderConfig?,
    songLanguage: String?,
    readings: LyricsReadingProvider = koinInject(),
) {
    val requested = session?.pending ?: return
    val messages = LocalTopMessages.current
    val failure = stringResource(R.string.fetch_lyrics_failed)
    LaunchedEffect(session, requested, config) {
        if (config == null) return@LaunchedEffect
        val loaded = load(requested)
        val song = loaded?.song ?: requested
        val text = loaded?.lyrics?.let { lyrics ->
            withContext(Dispatchers.Default) {
                LyricsUiState(song, lyrics, songLanguage).renderPreview(config, readings).content
            }
        }
        val result = text?.takeIf { it.isNotBlank() }?.let {
            LyricsPreviewSnapshot(it).withOffset(session.offsetFor(song))
        }
        if (!session.listening || session.pending !== requested) return@LaunchedEffect
        if (!session.completeCandidateLoad(requested, song, result)) {
            messages.show(failure, MessageKind.Error)
        }
    }
}
