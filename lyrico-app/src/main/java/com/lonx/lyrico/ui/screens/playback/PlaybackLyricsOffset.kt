package com.lonx.lyrico.ui.screens.playback

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.PlaybackLyricsStyle
import com.lonx.lyrico.domain.lyrics.LyricsPreviewTimeline
import com.lonx.lyrico.domain.lyrics.LyricsTimestamp
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.LYRICS_OFFSET_MAX_MS
import com.lonx.lyrico.ui.components.lyrics.LYRICS_OFFSET_MIN_MS
import com.lonx.lyrico.ui.components.lyrics.LYRICS_OFFSET_STEP_MS
import com.lonx.lyrico.ui.components.lyrics.formatLyricsOffset
import com.lonx.lyrico.ui.components.lyrics.repeatOffset
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.playback.LyricsAudition
import com.lonx.lyrico.ui.playback.OffsetAdjustment
import kotlinx.coroutines.delay

/** 列表的时间允许早于零点，只在跳转到音频时截断。 */
internal fun lyricPosition(audioMs: Long, offset: Long) = audioMs - offset
internal fun audioPosition(lyricMs: Long, offset: Long) = LyricsTimestamp.shift(lyricMs, offset)

internal class LyricReplay {
    private var anchor: Long? = null
    private var selectedAt = 0L

    fun clear() { anchor = null }

    // 保存相对于原文的位置。提前后的精确时间轴替换了预览时钟时，重播目标也要一起平移。
    fun select(timeline: LyricsPreviewTimeline, start: Long, now: Long, writtenOffset: Long = 0L) {
        // 提前时多句可能被截到同一个零点，无法反推原句起点。下次重播按当时的高亮重新定位。
        anchor = if (writtenOffset < 0 && start == timeline.timestampOriginMs) null else start - writtenOffset
        selectedAt = now
    }

    fun target(
        timeline: LyricsPreviewTimeline,
        audioMs: Long,
        offset: Long,
        now: Long,
        writtenOffset: Long = 0L,
        style: PlaybackLyricsStyle = PlaybackLyricsStyle(),
    ): Long {
        // 仅在回退到句首之前时保留目标。进入后续短句后，重播应跟随当前高亮行。
        val position = lyricPosition(audioMs, offset)
        val start = anchor?.plus(writtenOffset)?.takeIf { position < it && now - selectedAt < 5_000L }
            ?: timeline.replayStartMs(position, style)
        select(timeline, start, now, writtenOffset)
        return audioPosition(start, offset - 1_500L)
    }

    private fun LyricsPreviewTimeline.replayStartMs(position: Long, style: PlaybackLyricsStyle): Long {
        // 重叠声部中优先重播最近开唱且仍高亮的行，前奏和尾奏沿用首句和末句。
        val active = lines.indices.reversed().firstOrNull { index ->
            isMainActive(index, position) || lines[index].details.any {
                it.isVisible(style.romanization, style.translation) && it.isActive(position)
            }
        }
        return lines[active ?: lineIndex(position).coerceAtLeast(0)].startMs
    }
}

@Composable
internal fun rememberOffsetAdjustment(session: LyricsAudition?, onClose: () -> Unit): OffsetAdjustment {
    if (session == null) return remember { OffsetAdjustment() }
    val manual = (session as? LyricsAudition.Editor)?.takeIf { it.fromSheet }
    val adjustment = session.adjustment
    val amount = adjustment.value
    val messages = LocalTopMessages.current
    val failure = stringResource(R.string.audition_offset_failed)
    val changed = stringResource(R.string.audition_stale)
    val base = session.lyrics
    val applying = adjustment.applying
    LaunchedEffect(session, base, amount, applying) {
        if (amount == null || !session.listening) return@LaunchedEffect
        // 连点时只平移查询时钟。提前可能截断零点附近的词，停下后再按实际写出结果校正。
        if (!applying) {
            if (amount >= 0L || amount == base.offsetMs) return@LaunchedEffect
            delay(220)
        }
        val result = adjustment.exact ?: base.withOffset(amount)
        if (!session.listening || adjustment.value != amount) return@LaunchedEffect
        if (result == null) {
            adjustment.applying = false
            messages.show(failure, MessageKind.Error)
        } else if (!applying) {
            adjustment.exact = result
        } else {
            val accepted = session.confirm(result)
            if (!accepted) messages.show(changed, MessageKind.Error)
            adjustment.change(null)
            if (manual != null || !accepted) onClose()
        }
    }
    BackHandler(enabled = session.listening && amount != null) {
        if (manual != null) onClose() else adjustment.change(null)
    }
    return adjustment
}

@Composable
internal fun PlaybackLyricsOffset(
    adjustment: OffsetAdjustment,
    colors: PlaybackColors,
    canReplay: Boolean,
    onReplay: () -> Unit,
) {
    val value = rememberSheetValue(adjustment.value != null, adjustment.value) ?: return
    val active = adjustment.value != null && !adjustment.applying
    val haptics = LocalHapticFeedback.current
    fun step(amount: Long) {
        val current = adjustment.value ?: return
        val next = (current + amount).coerceIn(LYRICS_OFFSET_MIN_MS, LYRICS_OFFSET_MAX_MS)
        if (current != next && !adjustment.applying) {
            adjustment.change(next)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val earlier = active && value > LYRICS_OFFSET_MIN_MS
    val later = active && value < LYRICS_OFFSET_MAX_MS
    val decrease = { step(-LYRICS_OFFSET_STEP_MS) }
    val increase = { step(LYRICS_OFFSET_STEP_MS) }
    val pillBackground = lerp(colors.background, colors.text, if (colors.dark) 0.08f else 0.05f)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = PlaybackContentInset, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(24.dp))
                .background(pillBackground)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            PlaybackActionRow(
                leading = {
                    PlaybackIconButton(
                        LucideIcons.RotateCcw, stringResource(R.string.action_reset), colors.text,
                        enabled = active && value != 0L,
                    ) { adjustment.change(0L) }
                },
                left = {
                    PlaybackIconButton(
                        LucideIcons.Minus, stringResource(R.string.audition_earlier, LYRICS_OFFSET_STEP_MS), colors.text,
                        Modifier.repeatOffset(earlier, decrease), enabled = earlier, onClick = decrease,
                    )
                },
                center = {
                    BasicText(
                        formatLyricsOffset(value), Modifier.fillMaxWidth(),
                        style = TextStyle(
                            color = colors.text, fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center, fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp),
                    )
                },
                right = {
                    PlaybackIconButton(
                        LucideIcons.Plus, stringResource(R.string.audition_later, LYRICS_OFFSET_STEP_MS), colors.text,
                        Modifier.repeatOffset(later, increase), enabled = later, onClick = increase,
                    )
                },
                trailing = {
                    PlaybackIconButton(
                        LucideIcons.Repeat1, stringResource(R.string.audition_replay), colors.text,
                        enabled = canReplay && active, onClick = onReplay,
                    )
                },
            )
        }
    }
}
