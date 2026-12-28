package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.MiuixDialogButton
import com.lonx.lyrico.ui.components.dialog.MiuixDialogTextField
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LyricsOffsetFieldMiuix(
    safeOffset: Long,
    step: Long,
    enabled: Boolean,
    animated: Boolean,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onReset: () -> Unit,
    onInput: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val glass = LocalMiuixBackdrop.current != null
    val track = if (glass) GlassTextFieldDefaults.textFieldColors().backgroundColor else scheme.secondaryContainer
    val valueFill = if (glass) scheme.surface.copy(alpha = 0.78f) else scheme.surface
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // 分段步进器：一个容器里放两侧按钮与中间数值，避免三个控件各自为政。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(STEPPER_HEIGHT)
                .clip(RoundedCornerShape(STEPPER_HEIGHT / 2))
                .background(track)
                .semantics { contentDescription = formatLyricsOffset(safeOffset) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperSideButton(
                label = "-${step}ms",
                enabled = canDecrease,
                onClick = { onDecrease() }
            )

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(enabled = enabled) { onInput() },
                contentAlignment = Alignment.Center
            ) {
                // 数值是控件的信息锚点：比正文重一档、但不压过页面标题，胶囊底暗示可点击手动输入。
                // clip 必须打开：数值位数变化时靠裁剪保证只在胶囊内左右滚动，不会溢出。
                Box(
                    modifier = Modifier
                        .width(STEPPER_VALUE_WIDTH)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(valueFill)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = safeOffset,
                        transitionSpec = {
                            if (!animated) {
                                fadeIn() togetherWith fadeOut()
                            } else {
                                // 上下滚动：增大时向上滚出、新值从下进；减小时反向。
                                // 胶囊是固定宽度，纯垂直位移不会再出现横向漂移；
                                // 再叠一个很短的 fade 收掉连点时的重影。
                                val forward = targetState > initialState
                                val slide = spring<IntOffset>(dampingRatio = 0.85f, stiffness = 900f)
                                val enter = slideInVertically(animationSpec = slide) { height ->
                                    if (forward) height else -height
                                } + fadeIn(animationSpec = tween(durationMillis = 90))
                                val exit = slideOutVertically(animationSpec = slide) { height ->
                                    if (forward) -height else height
                                } + fadeOut(animationSpec = tween(durationMillis = 90))
                                enter togetherWith exit
                            }
                        },
                        label = "lyricsOffsetValue"
                    ) { value ->
                        Text(
                            text = formatLyricsOffset(value),
                            style = MiuixTheme.textStyles.body1.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            VerticalDivider(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )

            StepperSideButton(
                label = "+${step}ms",
                enabled = canIncrease,
                onClick = { onIncrease() }
            )
        }

        // 次要动作弱化为文字按钮，不再和步进器抢视觉。
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OffsetActionButton(
                text = stringResource(R.string.action_reset),
                onClick = onReset,
                modifier = Modifier.weight(1f),
                enabled = enabled && safeOffset != 0L
            )
            OffsetActionButton(
                text = stringResource(R.string.action_manual_input),
                onClick = onInput,
                modifier = Modifier.weight(1f),
                enabled = enabled
            )
        }
    }
}

@Composable
private fun OffsetActionButton(text: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean) {
    // 单曲调整在面板中，批量编辑在页面中，两处都保留原按钮的布局。
    if (LocalMiuixBackdrop.current != null) {
        GlassDialogButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            minHeight = ButtonDefaults.MinHeight,
            insideMargin = ButtonDefaults.InsideMargin,
        ) {
            Text(text, style = MiuixTheme.textStyles.button)
        }
    } else {
        TextButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
    }
}

@Composable
internal fun LyricsOffsetInputDialogMiuix(
    show: Boolean,
    negative: Boolean,
    magnitudeState: TextFieldState,
    isValid: Boolean,
    inputHint: String,
    onToggleSign: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier,
) {

    MiuixDialog(
        show = show,
        title = stringResource(R.string.label_lyrics_offset),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        val inputModifier = dialogInputFocusModifier(magnitudeState, show)
        Column(modifier = modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OffsetSignButton(negative, onToggleSign)
                Spacer(modifier = Modifier.width(10.dp))
                MiuixDialogTextField(
                    state = magnitudeState,
                    modifier = Modifier.weight(1f).then(inputModifier),
                    label = stringResource(R.string.label_lyrics_offset),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = inputHint,
                style = MiuixTheme.textStyles.footnote1,
                color = if (isValid) {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                } else {
                    MiuixTheme.colorScheme.error
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                MiuixDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                MiuixDialogButton(
                    text = stringResource(R.string.confirm),
                    onClick = { onConfirm() },
                    modifier = Modifier.weight(1f),
                    enabled = isValid,
                    primary = true
                )
            }
        }
    }
}

@Composable
private fun OffsetSignButton(negative: Boolean, onToggleSign: () -> Unit) {
    val sign = if (negative) "−" else "+"
    val style = MiuixTheme.textStyles.body1.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    val modifier = Modifier.size(44.dp)
    if (LocalMiuixBackdrop.current != null) {
        GlassDialogButton(
            onClick = onToggleSign,
            modifier = modifier,
            cornerRadius = 12.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Text(sign, style = style)
        }
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.secondaryContainer)
                .clickable(onClick = onToggleSign),
            contentAlignment = Alignment.Center,
        ) {
            Text(sign, style = style, color = MiuixTheme.colorScheme.onSecondaryContainer)
        }
    }
}

/** 步进器高度。 */
private val STEPPER_HEIGHT = 40.dp

/** 步进器左右按钮宽度。 */
private val STEPPER_BUTTON_WIDTH = 74.dp

/** 中间数值胶囊宽度：固定宽度，避免位数变化导致整个控件抖动。 */
private val STEPPER_VALUE_WIDTH = 86.dp

/** 步进器两侧的增减按钮。 */
@Composable
private fun StepperSideButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(STEPPER_BUTTON_WIDTH)
            .repeatOffset(enabled, onClick)
            .fillMaxHeight()
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (enabled) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            },
            maxLines = 1,
        )
    }
}
