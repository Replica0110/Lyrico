package com.lonx.lyrico.ui.components.update

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
fun UpdateDialog(
    show: Boolean,
    versionName: String,
    releaseNote: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    onDismissFinished: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    YesNoDialog(
        show = show,
        onConfirm = onConfirm,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        title = stringResource(
            id = R.string.dialog_title_update_available,
            versionName,
        ),
        confirmText = stringResource(R.string.dialog_action_go_update),
        content = {
            when (LocalUiEngine.current) {
                UiEngine.SALT -> UpdateReleaseNoteSalt(releaseNote, scrollState)
                UiEngine.MIUIX -> UpdateReleaseNoteMiuix(releaseNote, scrollState)
            }
        },
    )
}
