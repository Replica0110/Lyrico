package com.lonx.lyrico.ui.screens.playback

import android.text.format.DateUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.SaltTheme
import kotlin.math.abs
import kotlin.math.roundToLong
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class PlaybackProgress(private val playback: LyricsPreviewPlayback) {
    private var scrubMs by mutableStateOf<Long?>(null)
    val scrubbing by derivedStateOf { scrubMs != null }
    val position = { scrubMs ?: playback.positionMs }
    val fraction: Float
        get() = (position().toFloat() / playback.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

    fun preview(positionMs: Long) {
        scrubMs = positionMs
    }

    fun cancelPreview() {
        scrubMs = null
    }

    val replay = LyricReplay()

    fun seek(positionMs: Long) {
        replay.clear()
        playback.seekTo(positionMs)
    }
}

@Composable
internal fun PlaybackControls(
    playback: LyricsPreviewPlayback,
    progress: PlaybackProgress,
    colors: PlaybackColors,
    compact: Boolean,
    onFollow: (() -> Unit)?,
    onLyricsSettings: (() -> Unit)?,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val failed = playback.hasError
    val duration = playback.durationMs
    val label = when {
        failed -> R.string.action_retry
        playback.isPlaying -> R.string.lyrics_preview_pause
        else -> R.string.menu_play_music
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = PlaybackContentInset).padding(bottom = if (compact) 2.dp else 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (failed) {
            val errorColor = if (LocalUiEngine.current == UiEngine.SALT) SaltTheme.colors.error
                else MiuixTheme.colorScheme.error
            Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                BasicText(stringResource(R.string.lyrics_preview_playback_error),
                    style = TextStyle(color = errorColor, fontSize = 14.sp))
            }
        } else {
            PlaybackSlider(progress, duration, playback.canSeek && duration > 0L, colors)
        }
        PlaybackActionRow(
            leading = leading,
            left = {
                if (onFollow != null) PlaybackIconButton(
                    LucideIcons.LocateFixed, stringResource(R.string.playback_follow_line), colors.text, onClick = onFollow,
                )
            },
            center = {
                PlaybackButton(
                    playing = playback.isPlaying,
                    label = stringResource(label),
                    tint = colors.text,
                    compact = compact,
                    onClick = playback::togglePlayback,
                )
            },
            right = {
                if (onLyricsSettings != null) PlaybackIconButton(
                    LucideIcons.SlidersHorizontal, stringResource(R.string.playback_lyrics_settings), colors.text,
                    onClick = onLyricsSettings,
                )
            },
            trailing = trailing,
        )
    }
}

/** 偏移值与播放键共用中线，切换模式时其余操作也保持原位。 */
@Composable
internal fun PlaybackActionRow(
    leading: @Composable () -> Unit,
    left: @Composable () -> Unit,
    center: @Composable () -> Unit,
    right: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) { leading() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { left() }
        Box(Modifier.weight(1.2f), contentAlignment = Alignment.Center) { center() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { right() }
        Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) { trailing() }
    }
}

@Composable
private fun PlaybackSlider(
    progress: PlaybackProgress,
    duration: Long,
    enabled: Boolean,
    colors: PlaybackColors,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val seconds by remember(progress) { derivedStateOf { progress.position() / 1_000L } }
    val elapsed = remember(seconds) { DateUtils.formatElapsedTime(seconds) }
    val total = remember(duration) { if (duration > 0) DateUtils.formatElapsedTime(duration / 1_000L) else "--:--" }
    val description = stringResource(R.string.lyrics_preview_position)
    val announced by remember(progress, duration) {
        // 仅在跨过 1% 或一秒时更新无障碍进度。轨道仍按每帧的位置绘制。
        val step = (duration / 100).coerceIn(1L, 1_000L)
        derivedStateOf {
            val now = progress.position()
            when {
                duration <= 0 -> 0f
                now >= duration -> 1f
                else -> (now / step * step).toFloat() / duration
            }
        }
    }
    var pressed by remember(progress) { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val expansion = animateFloatAsState(
        if (pressed || focused) 1f else 0f,
        spring(dampingRatio = 0.82f, stiffness = 550f), label = "seek-expansion",
    )
    val muted = lerp(colors.background, colors.text, if (colors.dark) 0.71f else 0.61f)
    val track = lerp(colors.background, colors.text, if (colors.dark) 0.34f else 0.18f)
    val timeStyle = TextStyle(color = muted, fontSize = 13.sp, lineHeight = 17.sp, fontFeatureSettings = "tnum")
    // 触摸区固定为 48dp。时间紧靠轨道下缘，按压只改变绘制，不推移时间和播放键。
    Box(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier.fillMaxWidth().height(48.dp)
                .semantics {
                    contentDescription = description
                    stateDescription = if (duration > 0) "$elapsed / $total" else elapsed
                    progressBarRangeInfo = ProgressBarRangeInfo(announced, 0f..1f)
                    if (!enabled) disabled()
                    else setProgress { value ->
                        if (!value.isFinite()) return@setProgress false
                        progress.seek((value.coerceIn(0f, 1f).toDouble() * duration).roundToLong())
                        true
                    }
                }
                .onFocusChanged { focused = it.isFocused }
                .onKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val step = (duration / 100).coerceIn(1_000L, 10_000L)
                    val right = if (rtl) -step else step
                    val now = progress.position()
                    val target = when (event.key) {
                        Key.DirectionLeft -> now - right
                        Key.DirectionRight -> now + right
                        Key.DirectionDown -> now - step
                        Key.DirectionUp -> now + step
                        Key.MoveHome -> 0L
                        Key.MoveEnd -> duration
                        else -> return@onKeyEvent false
                    }
                    progress.seek(target.coerceIn(0, duration))
                    true
                }
                .focusable(enabled)
                .pointerInput(progress, enabled, duration, rtl) {
                    if (enabled) scrubGestures(progress, duration, rtl) { pressed = it }
                }
                .graphicsLayer(),
        ) {
            val thickness = (6.dp.toPx() * (1f + expansion.value)).coerceIn(0f, size.width)
            val corner = CornerRadius(thickness / 2f)
            val y = (size.height - thickness) / 2f
            drawRoundRect(track, Offset(0f, y), Size(size.width, thickness), corner)
            if (duration > 0L) {
                // 圆头沿轨道连续移动，零点和终点都保留完整圆角。拖动时不对位置做二次缓动。
                val width = thickness + (size.width - thickness) * progress.fraction
                drawRoundRect(colors.played, Offset(if (rtl) size.width - width else 0f, y), Size(width, thickness), corner)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 33.dp)) {
            BasicText(elapsed, Modifier.weight(1f), style = timeStyle, maxLines = 1)
            BasicText(
                total, Modifier.weight(1f), style = timeStyle.copy(textAlign = TextAlign.End),
                maxLines = 1,
            )
        }
    }
}

/** 点按按绝对位置跳转。横拖以按下瞬间的播放位置为起点，在轨道任意位置都能微调。 */
private suspend fun PointerInputScope.scrubGestures(
    progress: PlaybackProgress,
    duration: Long,
    rtl: Boolean,
    onPress: (Boolean) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val width = size.width.toDouble()
        if (width <= 0) return@awaitEachGesture
        val start = progress.position()
        val direction = if (rtl) -1 else 1
        val slop = viewConfiguration.touchSlop
        var dragging = false
        down.consume()
        onPress(true)
        try {
            while (true) {
                val change = awaitPointerEvent().changes.singleOrNull() ?: break
                if (change.id != down.id || change.isConsumed) break
                val distance = change.position - down.position
                if (!dragging) {
                    if (abs(distance.y) >= slop && abs(distance.y) > abs(distance.x)) break
                    dragging = abs(distance.x) >= slop
                }
                change.consume()
                if (dragging) {
                    val offset = direction * (distance.x / width) * duration
                    val target = (start + offset).roundToLong().coerceIn(0L, duration)
                    if (change.pressed) progress.preview(target) else progress.seek(target)
                } else if (!change.pressed && change.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                    val fraction = (down.position.x / width).coerceIn(0.0, 1.0)
                    progress.seek(((if (rtl) 1.0 - fraction else fraction) * duration).roundToLong())
                }
                if (!change.pressed) break
            }
        } finally {
            progress.cancelPreview()
            onPress(false)
        }
    }
}
