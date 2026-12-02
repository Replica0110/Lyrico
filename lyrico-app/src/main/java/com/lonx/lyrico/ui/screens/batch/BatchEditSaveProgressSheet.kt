package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.lonx.lyrico.ui.components.sheet.SheetStatisticsRow
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun BatchEditSaveProgressSheet(
    state: BatchEditUiState,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAbort: () -> Unit,
    onClose: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditSaveSaltSheet(state, onDismiss, onDismissFinished, onAbort, onClose)
    } else {
        BatchEditSaveMiuixSheet(state, onDismiss, onDismissFinished, onAbort, onClose)
    }
}
