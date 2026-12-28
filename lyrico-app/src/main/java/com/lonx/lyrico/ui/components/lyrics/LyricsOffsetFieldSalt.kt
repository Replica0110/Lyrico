@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.ControlSize
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun LyricsOffsetFieldSalt(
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                text = "−${step}ms", onClick = { onDecrease() },
                enabled = canDecrease, modifier = Modifier.weight(1f).repeatOffset(canDecrease, onDecrease),
                size = ControlSize.Small, appearance = ButtonAppearance.Subtle,
            )
            Button(
                onClick = { onInput() }, enabled = enabled,
                modifier = Modifier.weight(1.2f), size = ControlSize.Small,
                appearance = ButtonAppearance.Plain,
            ) {
                AnimatedContent(
                    targetState = safeOffset,
                    contentAlignment = Alignment.Center,
                    transitionSpec = {
                        val forward = targetState > initialState
                        if (animated) ((slideInVertically { if (forward) it else -it } + fadeIn()) togetherWith
                            (slideOutVertically { if (forward) -it else it } + fadeOut())).using(null)
                        else (fadeIn() togetherWith fadeOut()).using(null)
                    }, label = "saltLyricsOffsetValue",
                ) { value ->
                    SaltText(formatLyricsOffset(value),
                        style = SaltTheme.textStyles.main, maxLines = 1)
                }
            }
            Button(
                text = "+${step}ms", onClick = { onIncrease() },
                enabled = canIncrease, modifier = Modifier.weight(1f).repeatOffset(canIncrease, onIncrease),
                size = ControlSize.Small, appearance = ButtonAppearance.Subtle,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                text = stringResource(R.string.action_reset), onClick = { onReset() },
                enabled = enabled && safeOffset != 0L, modifier = Modifier.weight(1f),
                size = ControlSize.Small, appearance = ButtonAppearance.Plain,
            )
            Button(
                text = stringResource(R.string.action_manual_input), onClick = { onInput() },
                enabled = enabled, modifier = Modifier.weight(1f),
                size = ControlSize.Small, appearance = ButtonAppearance.Plain,
            )
        }
    }

}

@Composable
internal fun LyricsOffsetInputDialogSalt(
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
    SaltConfirmDialog(
        show = show, title = stringResource(R.string.label_lyrics_offset),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        onConfirm = onConfirm,
        cancelText = stringResource(R.string.cancel), confirmText = stringResource(R.string.confirm),
        confirmEnabled = isValid, dismissOnConfirm = false,
    ) {
        val inputModifier = dialogInputFocusModifier(magnitudeState, show)
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    text = if (negative) "−" else "+", onClick = { onToggleSign() },
                    appearance = ButtonAppearance.Plain,
                )
                SaltTextInput(
                    state = magnitudeState,
                    modifier = Modifier.weight(1f).then(inputModifier),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        }
        SaltText(
            text = inputHint,
            style = SaltTheme.textStyles.sub,
            color = if (isValid) SaltTheme.colors.subText
                else SaltTheme.colors.error,
        )
    }
}
