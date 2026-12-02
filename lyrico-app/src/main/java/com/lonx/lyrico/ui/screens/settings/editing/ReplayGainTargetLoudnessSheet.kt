package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.screens.settings.*
import com.lonx.lyrico.ui.theme.LocalUiEngine


private fun formatLoudnessNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        "%.0f".format(java.util.Locale.US, value)
    } else {
        "%.2f".format(java.util.Locale.US, value)
    }
}

internal fun formatLoudnessValue(value: Double): String = "${formatLoudnessNumber(value)} LUFS"

@Composable
internal fun ReplayGainTargetLoudnessSheet(
    show: Boolean,
    currentLoudness: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    val presets = remember { listOf(-23.0, -18.0, -14.0) }
    val presetLabels = listOf(
        R.string.replay_gain_target_preset_ebu,
        R.string.replay_gain_target_preset_default,
        R.string.replay_gain_target_preset_streaming,
    )
    var selectedPreset by remember(show, currentLoudness) {
        mutableDoubleStateOf(if (currentLoudness in presets) currentLoudness else presets.first())
    }
    var customSelected by remember(show, currentLoudness) { mutableStateOf(currentLoudness !in presets) }
    val customState = remember(show, currentLoudness) {
        TextFieldState(if (currentLoudness in presets) "" else formatLoudnessNumber(currentLoudness))
    }
    var invalid by remember(show) { mutableStateOf(false) }
    val clearInputError = InputTransformation { invalid = false }
    val onPresetSelected: (Double) -> Unit = { selectedPreset = it; customSelected = false; invalid = false }
    val onCustomSelected: () -> Unit = { customSelected = true; invalid = false }

    val onConfirm: () -> Unit = {
        if (customSelected) {
            val customValue = customState.text.toString().trim().toDoubleOrNull()
            if (customValue != null && customValue in -60.0..0.0) {
                onSave(customValue)
                onDismiss()
            } else invalid = true
        } else {
            onSave(selectedPreset)
            onDismiss()
        }
    }

    if (LocalUiEngine.current == UiEngine.SALT) {
        ReplayGainTargetLoudnessSheetSalt(
            show, presets, presetLabels, selectedPreset, customSelected, customState, invalid, clearInputError,
            onDismiss, onPresetSelected, onCustomSelected, onConfirm,
        )
    } else {
        ReplayGainTargetLoudnessSheetMiuix(
            show, presets, presetLabels, selectedPreset, customSelected, customState, invalid, clearInputError,
            onDismiss, onPresetSelected, onCustomSelected,
            onConfirm = onConfirm,
        )
    }
}
