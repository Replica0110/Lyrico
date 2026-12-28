package com.lonx.lyrico.ui.screens.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.ui.screens.playback.lyrics.LyricPressPadding
import com.lonx.lyrico.ui.screens.playback.lyrics.SyncedLyrics
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class PlaybackColors(val background: Color, val text: Color, val secondary: Color) {
    val dark = background.luminance() < 0.5f
    val lyricHighlight = if (dark) Color.White else Color(0xFF202020)
    val played = if (dark) Color.White else Color.Black
}

@Composable
internal fun MusicPreviewScreen(
    song: PreviewSong,
    cover: ImageBitmap?,
    playback: LyricsPreviewPlayback,
    timeline: LyricsPreviewTimeline?,
    lyricsFailed: Boolean,
    initialStyle: PlaybackLyricsStyle,
    onStyleChange: (PlaybackLyricsStyle) -> Unit,
    onClose: () -> Unit,
) {
    val salt = LocalUiEngine.current == UiEngine.SALT
    val colors = if (salt) {
        val theme = SaltTheme.colors
        PlaybackColors(background = theme.background, text = theme.text, secondary = theme.subText)
    } else {
        val theme = MiuixTheme.colorScheme
        PlaybackColors(background = theme.background, text = theme.onSurface, secondary = theme.onSurfaceVariantActions)
    }
    val body = if (salt) SaltTheme.textStyles.main else MiuixTheme.textStyles.body1
    // 外观设置异步加载。用户开始编辑后，以本地预览为准，避免较早的保存回调覆盖新选择。
    var editedStyle by remember(song) { mutableStateOf<PlaybackLyricsStyle?>(null) }
    val style = editedStyle ?: initialStyle
    var showLyricsSettings by rememberSaveable(song.uri) { mutableStateOf(false) }
    var showGainSettings by rememberSaveable(song.uri) { mutableStateOf(false) }
    val progress = remember(playback) { PlaybackProgress(playback) }
    val hasLyrics = timeline?.hasLyrics == true
    var followRequest by remember(timeline) { mutableIntStateOf(0) }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            // 试听覆盖宿主，空白处的触摸也不应落到歌曲列表。
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 450.dp
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            PlaybackHeader(
                song = song, cover = cover, body = body, colors = colors, compact = compact,
                onLyricsSettings = if (hasLyrics) ({ showLyricsSettings = true }) else null,
                onFollow = if (timeline?.hasTiming == true) ({ followRequest++ }) else null,
                onGainSettings = if (playback.gain != null) ({ showGainSettings = true }) else null,
                onClose = onClose,
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    timeline != null && hasLyrics -> LyricsContent(timeline, style, body, colors, playback, progress, followRequest)
                    lyricsFailed || timeline != null -> BasicText(
                        text = stringResource(if (lyricsFailed) R.string.playback_lyrics_failed else R.string.lyrics_empty),
                        style = body.copy(color = colors.secondary),
                    )
                }
            }
            PlaybackControls(playback, progress, colors, compact)
        }
    }
    playback.gain?.let { gain ->
        PlaybackGainSheet(showGainSettings, gain, playback.selectedGain, playback::selectGain) { showGainSettings = false }
    }
    if (timeline != null && hasLyrics) {
        LyricsSettingsSheet(
            show = showLyricsSettings, timeline = timeline, style = style, body = body,
            onPreviewSize = { editedStyle = style.copy(sizeSp = it) },
            onSizeChangeFinished = { editedStyle?.let(onStyleChange) },
            onCommit = {
                editedStyle = it
                onStyleChange(it)
            },
            onClose = { showLyricsSettings = false },
        )
    }
}

@Composable
private fun LyricsContent(
    timeline: LyricsPreviewTimeline,
    style: PlaybackLyricsStyle,
    body: TextStyle,
    colors: PlaybackColors,
    playback: LyricsPreviewPlayback,
    progress: PlaybackProgress,
    followRequest: Int,
) {
    val font = style.sizeSp.sp
    val textStyle = body.withLyricsFont(style.font, style.bold).copy(
        fontSize = font, lineHeight = font * 1.24f, color = colors.text, letterSpacing = 0.025.em,
    )
    // 从原有边距中给按压反馈留出空间，正文仍与封面和进度条对齐。
    val inset = if (timeline.lines.isEmpty()) 26.dp else 26.dp - LyricPressPadding
    val modifier = Modifier.fillMaxSize().padding(horizontal = inset)
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val edge = (26.dp.toPx() / size.height.coerceAtLeast(1f)).coerceAtMost(0.12f)
            val mask = Brush.verticalGradient(
                0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent,
            )
            onDrawWithContent {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
        }
    if (timeline.lines.isEmpty()) {
        val plain = remember(timeline, style.romanization, style.translation) {
            timeline.plainText(style.romanization, style.translation)
        }
        BasicText(
            plain, modifier.verticalScroll(rememberScrollState()).padding(vertical = 28.dp),
            style = textStyle.copy(lineHeight = font * 1.45f),
        )
        return
    }
    val secondarySize = (style.sizeSp * 0.82f).coerceAtLeast(14f).sp
    SyncedLyrics(
        timeline = timeline, positionMs = progress.position,
        isPlaying = playback.isAdvancing, isScrubbing = progress.scrubbing,
        onSeek = if (playback.canSeek && timeline.hasTiming) playback::playFrom else null,
        showRuby = style.ruby, showRomanization = style.romanization, showTranslation = style.translation,
        textStyle = textStyle,
        secondaryStyle = textStyle.copy(fontSize = secondarySize, lineHeight = secondarySize * 1.24f),
        textColor = colors.text,
        activeColor = colors.lyricHighlight,
        followRequest = followRequest,
        modifier = modifier,
    )
}
