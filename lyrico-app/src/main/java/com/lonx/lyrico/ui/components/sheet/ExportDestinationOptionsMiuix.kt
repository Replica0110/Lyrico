package com.lonx.lyrico.ui.components.sheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.data.export.ExportDestination
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

@Composable
internal fun ExportDestinationOptionsMiuix(
    destination: ExportDestination,
    onSelect: (ExportDestination) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MiuixSheetCard {
            for (option in ExportDestination.entries) {
                RadioButtonPreference(
                    startAction = {
                        when (option) {
                            ExportDestination.SELECTED_DIRECTORY ->
                                PreferenceIcon(LucideIcons.Folder, PreferenceIconTone.Appearance)
                            ExportDestination.AUDIO_DIRECTORY ->
                                PreferenceIcon(LucideIcons.FileMusic, PreferenceIconTone.Tools)
                        }
                    },
                    title = stringResource(option.titleRes),
                    summary = stringResource(option.summaryRes),
                    selected = destination == option,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}
