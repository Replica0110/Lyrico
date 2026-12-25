package com.lonx.lyrico.ui.components.sheet

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.export.ExportDestination
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun ExportDestinationBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (ExportDestination) -> Unit,
) {
    var destination by remember {
        mutableStateOf(ExportDestination.SELECTED_DIRECTORY)
    }

    YesNoBottomSheet(
        show = show,
        title = stringResource(R.string.export_destination_title),
        onDismissRequest = onDismissRequest,
        onDismissFinished = { destination = ExportDestination.SELECTED_DIRECTORY },
        onConfirm = { onConfirm(destination) },
        groupContent = false,
        content = {
            when (LocalUiEngine.current) {
                UiEngine.SALT -> ExportDestinationOptionsSalt(destination) { destination = it }
                UiEngine.MIUIX -> ExportDestinationOptionsMiuix(destination) { destination = it }
            }
        },
    )
}

@get:StringRes
internal val ExportDestination.titleRes: Int
    get() = when (this) {
        ExportDestination.SELECTED_DIRECTORY -> R.string.export_destination_selected_folder
        ExportDestination.AUDIO_DIRECTORY -> R.string.export_destination_audio_folder
    }

@get:StringRes
internal val ExportDestination.summaryRes: Int
    get() = when (this) {
        ExportDestination.SELECTED_DIRECTORY -> R.string.export_destination_selected_folder_summary
        ExportDestination.AUDIO_DIRECTORY -> R.string.export_destination_audio_folder_summary
    }
