package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.theme.LocalUiEngine

/** 歌词偏移单次调整步长（毫秒）。 */
const val LYRICS_OFFSET_STEP_MS: Long = 100L

/** 歌词偏移允许的下限（毫秒）。 */
const val LYRICS_OFFSET_MIN_MS: Long = -10_000L

/** 歌词偏移允许的上限（毫秒）。 */
const val LYRICS_OFFSET_MAX_MS: Long = 10_000L

/**
 * 歌词偏移调整控件。
 *
 * 采用「步进器 + 数值锚点」布局，而不是多个等重按钮平铺：
 * - 第一行是一个整体分段步进器：`−100ms` | 大号偏移值 | `+100ms`，两侧按钮触碰区域独立、视觉同属一个控件；
 * - 第二行是两个弱化的文字按钮：重置、手动输入，不参与主视觉竞争。
 *
 * 偏移值本身也可点击，直接打开手动输入弹窗。
 *
 * @param offset 当前偏移值（毫秒），正数表示歌词整体延后。
 * @param onOffsetChange 偏移值变化回调，传入的是调整后的绝对值。
 * @param modifier 外层修饰符。
 * @param minOffset 允许的最小偏移值。
 * @param maxOffset 允许的最大偏移值。
 * @param step 单次增减步长（毫秒）。
 * @param enabled 是否允许交互。
 * @param animated 数值变化时是否播放滚动动画。
 */
@Composable
fun LyricsOffsetField(
    offset: Long,
    onOffsetChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    minOffset: Long = LYRICS_OFFSET_MIN_MS,
    maxOffset: Long = LYRICS_OFFSET_MAX_MS,
    step: Long = LYRICS_OFFSET_STEP_MS,
    enabled: Boolean = true,
    animated: Boolean = true,
) {
    var showInputDialog by remember { mutableStateOf(false) }
    val safeOffset = offset.coerceIn(minOffset, maxOffset)
    val haptics = LocalHapticFeedback.current
    val canDecrease = enabled && safeOffset > minOffset
    val canIncrease = enabled && safeOffset < maxOffset

    fun stepBy(delta: Long) {
        val next = (safeOffset + delta).coerceIn(minOffset, maxOffset)
        if (next == safeOffset) return
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onOffsetChange(next)
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> LyricsOffsetFieldSalt(
            safeOffset = safeOffset,
            step = step,
            enabled = enabled,
            animated = animated,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            onDecrease = { stepBy(-step) },
            onIncrease = { stepBy(step) },
            onReset = { onOffsetChange(0L) },
            onInput = { showInputDialog = true },
            modifier = modifier,
        )
        UiEngine.MIUIX -> LyricsOffsetFieldMiuix(
            safeOffset = safeOffset,
            step = step,
            enabled = enabled,
            animated = animated,
            canDecrease = canDecrease,
            canIncrease = canIncrease,
            onDecrease = { stepBy(-step) },
            onIncrease = { stepBy(step) },
            onReset = { onOffsetChange(0L) },
            onInput = { showInputDialog = true },
            modifier = modifier,
        )
    }

    LyricsOffsetInputDialog(
        show = showInputDialog,
        initialValue = safeOffset,
        minOffset = minOffset,
        maxOffset = maxOffset,
        onDismiss = { showInputDialog = false },
        onConfirm = { value ->
            showInputDialog = false
            onOffsetChange(value)
        }
    )
}

/**
 * 手动输入歌词偏移值的对话框。
 *
 * 数字键盘多数不提供负号，因此输入框只接受绝对值，正负号由左侧的符号按钮切换。
 */
@Composable
fun LyricsOffsetInputDialog(
    show: Boolean,
    initialValue: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    modifier: Modifier = Modifier,
    minOffset: Long = LYRICS_OFFSET_MIN_MS,
    maxOffset: Long = LYRICS_OFFSET_MAX_MS,
) {
    DialogWithValue(initialValue.takeIf { show }) { initial, visible, finish ->
        var negative by remember { mutableStateOf(initial < 0L) }
        val magnitudeState = remember {
            TextFieldState(kotlin.math.abs(initial).toString())
        }
        val magnitudeInput = magnitudeState.text.toString()
        val magnitude = magnitudeInput.trim().toLongOrNull()
        val value = magnitude?.let { if (negative) -it else it }
        val isValid = value != null && value in minOffset..maxOffset
        val rangeHint = stringResource(R.string.lyrics_offset_input_hint, minOffset, maxOffset)

        val inputHint = when {
            magnitude == null -> stringResource(R.string.lyrics_offset_input_invalid)
            !isValid -> stringResource(R.string.lyrics_offset_input_out_of_range, rangeHint)
            else -> rangeHint
        }
        when (LocalUiEngine.current) {
            UiEngine.SALT -> LyricsOffsetInputDialogSalt(
                show = visible,
                negative = negative,
                magnitudeState = magnitudeState,
                isValid = isValid,
                inputHint = inputHint,
                onToggleSign = { negative = !negative },
                onDismiss = onDismiss,
                onDismissFinished = finish,
                onConfirm = { if (visible) value?.let(onConfirm) },
                modifier = modifier,
            )
            UiEngine.MIUIX -> LyricsOffsetInputDialogMiuix(
                show = visible,
                negative = negative,
                magnitudeState = magnitudeState,
                isValid = isValid,
                inputHint = inputHint,
                onToggleSign = { negative = !negative },
                onDismiss = onDismiss,
                onDismissFinished = finish,
                onConfirm = { if (visible) value?.let(onConfirm) },
                modifier = modifier,
            )
        }
    }
}

/** 短按交给主题按钮，开始连调后消费抬手事件，避免松开时再走一步。 */
@Composable
internal fun Modifier.repeatOffset(enabled: Boolean, onStep: () -> Unit): Modifier {
    val step by rememberUpdatedState(onStep)
    if (!enabled) return this
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var timeout = viewConfiguration.longPressTimeoutMillis
            var repeating = false
            while (true) {
                val finished = withTimeoutOrNull(timeout) {
                    val up = waitForUpOrCancellation(PointerEventPass.Initial)
                    if (repeating) up?.consume()
                    true
                }
                if (finished == true) break
                step()
                repeating = true
                timeout = 110L
            }
        }
    }
}

/** 把偏移值格式化为带符号的展示文本，例如 `+100ms`、`-100ms`、`0ms`。 */
fun formatLyricsOffset(offset: Long): String {
    return when {
        offset > 0L -> "+${offset}ms"
        else -> "${offset}ms"
    }
}
