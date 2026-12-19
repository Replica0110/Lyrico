@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.ItemTip
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme


@Composable
internal fun ReplayGainTargetLoudnessSheetSalt(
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
    SaltConfirmDialog(
        show = show, dismissOnConfirm = false,
        title = stringResource(R.string.settings_replay_gain_target_loudness),
        cancelText = stringResource(R.string.cancel),
        confirmText = stringResource(R.string.confirm),
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
        content = {
            RoundedColumn(paddingValues = PaddingValues(0.dp)) {
                presets.forEachIndexed { index, preset ->
                    ItemCheck(
                        text = stringResource(presetLabels[index]),
                        state = !customSelected && selectedPreset == preset,
                        onChange = { onPresetSelected(preset) },
                    )
                }
                ItemCheck(
                    text = stringResource(R.string.replay_gain_target_preset_custom),
                    state = customSelected,
                    onChange = { onCustomSelected() },
                )
                if (customSelected) SaltTextInput(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        .then(dialogInputFocusModifier(customState, show && customSelected)),
                    backgroundColor = SaltTheme.colors.background,
                    state = customState,
                    inputTransformation = clearInputError,
                    hint = stringResource(R.string.replay_gain_target_custom_hint),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                    ),
                )
                if (invalid) ItemTip(stringResource(R.string.replay_gain_target_invalid))
            }
        },
    )
}
