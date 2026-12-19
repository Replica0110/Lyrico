package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ReplayGainTargetLoudnessSheetMiuix(
    show: Boolean,
    presets: List<Double>,
    presetLabels: List<Int>,
    selectedPreset: Double,
    customSelected: Boolean,
    customState: TextFieldState,
    invalid: Boolean,
    clearInputError: InputTransformation,
    onDismiss: () -> Unit,
    onPresetSelected: (Double) -> Unit,
    onCustomSelected: () -> Unit,
    onConfirm: () -> Unit,
) {
    YesNoBottomSheet(
        show = show,
        title = stringResource(R.string.settings_replay_gain_target_loudness),
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
        content = {
            Column {
                Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
                    presets.forEachIndexed { index, preset ->
                        RadioButtonPreference(
                            title = stringResource(presetLabels[index]),
                            selected = !customSelected && selectedPreset == preset,
                            onClick = { onPresetSelected(preset) },
                        )
                    }
                    RadioButtonPreference(
                        title = stringResource(R.string.replay_gain_target_preset_custom),
                        selected = customSelected,
                        onClick = onCustomSelected,
                    )
                }
                Spacer(Modifier.height(12.dp))
                AnimatedVisibility(visible = customSelected) {
                    Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
                        TextField(
                            state = customState,
                            inputTransformation = clearInputError,
                            label = stringResource(R.string.replay_gain_target_custom_hint),
                            useLabelAsPlaceholder = true,
                            modifier = Modifier.fillMaxWidth()
                                .then(dialogInputFocusModifier(customState, show && customSelected)),
                            lineLimits = TextFieldLineLimits.SingleLine,
                        )
                        if (invalid) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.replay_gain_target_invalid),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        },
    )
}
