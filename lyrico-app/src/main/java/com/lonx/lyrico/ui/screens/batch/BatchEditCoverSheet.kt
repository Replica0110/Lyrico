package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun BatchEditCoverMenuSheet(
    show: Boolean,
    canRevert: Boolean,
    onDismiss: () -> Unit,
    onChangeCover: () -> Unit,
    onPickFromSongs: () -> Unit,
    onSameAlbum: () -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditCoverSaltMenu(show, canRevert, onDismiss, onChangeCover, onPickFromSongs, onSameAlbum, onRemove, onRevert)
    } else {
        BatchEditCoverMiuixMenu(show, canRevert, onDismiss, onChangeCover, onPickFromSongs, onSameAlbum, onRemove, onRevert)
    }
}

@Composable
internal fun BatchEditCoverPickerSheet(
    show: Boolean,
    loading: Boolean,
    covers: List<BatchEditSelectableCover>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableCover) -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditCoverSaltPicker(show, loading, covers, onDismiss, onPick)
    } else {
        BatchEditCoverMiuixPicker(show, loading, covers, onDismiss, onPick)
    }
}
