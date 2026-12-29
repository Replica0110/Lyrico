package com.lonx.lyrico.ui.screens.playback

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.asAndroidBitmap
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
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.PreviewSong
import com.lonx.lyrico.ui.screens.playback.lyrics.LyricPressPadding
import com.lonx.lyrico.ui.screens.playback.lyrics.SyncedLyrics
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val PlaybackContentInset = 26.dp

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
    val session = song.audition
    val candidate = session as? LyricsAudition.Candidate
    val editableSession = session.takeUnless { candidate?.canEditLyrics == false }
    val adjustment = rememberOffsetAdjustment(editableSession, onClose)
    val editing = adjustment.value != null
    val preview = adjustment.exact ?: session?.lyrics
    val original = preview?.originalTimeline?.takeIf { editing && adjustment.value != preview.offsetMs }
    val displayed = original ?: preview?.timeline ?: timeline
    val writtenOffset = if (original != null) 0L else preview?.offsetMs ?: 0L
    val offset = (adjustment.value ?: writtenOffset) - writtenOffset
    val hasLyrics = displayed?.hasLyrics == true
    val canAdjust = editableSession != null && timeline?.hasTiming == true
    val startAdjustment = { adjustment.change(session?.lyrics?.offsetMs ?: 0L) }
    LaunchedEffect(timeline) { progress.replay.clear() }
    var followRequest by remember(timeline) { mutableIntStateOf(0) }
    val ambientColor = remember(cover) { cover?.sampleAmbientColor() }
    val backdropModifier = if (ambientColor != null) {
        Modifier.background(colors.background).drawWithCache {
            val tint = ambientColor.copy(alpha = if (colors.dark) 0.18f else 0.09f)
            val brush = Brush.verticalGradient(
                0f to tint,
                0.45f to Color.Transparent,
            )
            onDrawBehind { drawRect(brush) }
        }
    } else {
        Modifier.background(colors.background)
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
            // 试听覆盖宿主，空白处的触摸也不应落到歌曲列表。
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
            .then(backdropModifier)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 450.dp
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            PlaybackHeader(
                song = song, cover = cover, body = body, colors = colors, compact = compact, editing = editing,
                onGainSettings = if (playback.gain != null) ({ showGainSettings = true }) else null,
                onClose = onClose,
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    displayed != null && hasLyrics -> key(candidate?.selected?.resultKey) {
                        LyricsContent(
                            displayed, style, body, colors, playback, progress, followRequest, offset, writtenOffset,
                        )
                    }
                    lyricsFailed || timeline != null -> BasicText(
                        text = stringResource(if (lyricsFailed) R.string.playback_lyrics_failed else R.string.lyrics_empty),
                        style = body.copy(color = colors.secondary),
                    )
                }
            }
            AnimatedVisibility(visible = editing && displayed?.hasTiming == true) {
                PlaybackLyricsOffset(
                    adjustment, colors, playback.canSeek && !playback.hasError,
                    onReplay = {
                        if (displayed?.hasTiming == true) {
                            followRequest++
                            playback.playFrom(progress.replay.target(
                                displayed, progress.position(), offset, SystemClock.elapsedRealtime(), writtenOffset, style,
                            ))
                        }
                    },
                )
            }
            PlaybackControls(
                playback, progress, colors, compact,
                onFollow = if (displayed?.hasTiming == true) ({ followRequest++ }) else null,
                onLyricsSettings = if (hasLyrics) ({ showLyricsSettings = true }) else null,
                leading = {
                    if (editing) {
                        PlaybackIconButton(LucideIcons.Close, stringResource(R.string.cancel), colors.text) {
                            if (session is LyricsAudition.Editor && session.fromSheet) onClose()
                            else adjustment.change(null)
                        }
                    } else if (canAdjust) {
                        PlaybackIconButton(
                            LucideIcons.Clock, stringResource(R.string.offset_adjust_hint), colors.text,
                            enabled = candidate?.pending == null, onClick = startAdjustment,
                        )
                    }
                },
                trailing = {
                    if (editing) {
                        PlaybackIconButton(
                            LucideIcons.Check, stringResource(if (candidate != null) R.string.audition_done else R.string.apply_action),
                            colors.text, enabled = !adjustment.applying,
                        ) { adjustment.applying = true }
                    } else if (session != null || song.draftLyrics != null) {
                        val apply = candidate?.canApplyLyrics == true
                        PlaybackIconButton(
                            if (apply) LucideIcons.CircleCheck else LucideIcons.Close,
                            stringResource(if (apply) R.string.apply_lyrics_only_action else R.string.playback_end),
                            colors.text, enabled = !apply || candidate.pending == null && hasLyrics,
                        ) {
                            if (apply) candidate.requestApplyLyrics()
                            onClose()
                        }
                    }
                },
            )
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
    offset: Long,
    writtenOffset: Long,
) {
    val font = style.sizeSp.sp
    val textStyle = body.withLyricsFont(style.font, style.bold).copy(
        fontSize = font, lineHeight = font * 1.24f, color = colors.text, letterSpacing = 0.025.em,
    )
    // 从原有边距中给按压反馈留出空间，正文仍与封面和进度条对齐。
    val inset = if (timeline.lines.isEmpty()) PlaybackContentInset else PlaybackContentInset - LyricPressPadding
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
        timeline = timeline, positionMs = { lyricPosition(progress.position(), offset) },
        isPlaying = playback.isAdvancing, isScrubbing = progress.scrubbing,
        onSeek = if (playback.canSeek && timeline.hasTiming) { start ->
            progress.replay.select(timeline, start, SystemClock.elapsedRealtime(), writtenOffset)
            playback.playFrom(audioPosition(start, offset))
        } else null,
        showRuby = style.ruby, showRomanization = style.romanization, showTranslation = style.translation,
        textStyle = textStyle,
        secondaryStyle = textStyle.copy(fontSize = secondarySize, lineHeight = secondarySize * 1.24f),
        textColor = colors.text,
        activeColor = colors.lyricHighlight,
        followRequest = followRequest,
        modifier = modifier,
    )
}

private fun ImageBitmap.sampleAmbientColor(): Color? {
    val bitmap = asAndroidBitmap()
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    var r = 0L
    var g = 0L
    var b = 0L
    var count = 0
    for (xi in 1..4) {
        val x = (w * xi / 5).coerceIn(0, w - 1)
        for (yi in 1..4) {
            val y = (h * yi / 5).coerceIn(0, h - 1)
            val pixel = bitmap.getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) < 128) continue
            r += android.graphics.Color.red(pixel)
            g += android.graphics.Color.green(pixel)
            b += android.graphics.Color.blue(pixel)
            count++
        }
    }
    if (count == 0) return null
    return Color((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
}
