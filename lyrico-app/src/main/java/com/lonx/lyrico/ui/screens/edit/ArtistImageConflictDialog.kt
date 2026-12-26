package com.lonx.lyrico.ui.screens.edit

import androidx.compose.runtime.Composable
import com.lonx.audiotag.model.AudioPicture
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


/** 等待用户决定「交换归属」还是「直接替换」的一次重新绑定。 */
internal data class PendingRebind(val target: AudioPicture, val artistName: String)

@Composable
internal fun ArtistImageConflictDialog(
    pending: PendingRebind?,
    onDismissRequest: () -> Unit,
    onSwap: (target: AudioPicture, artistName: String) -> Unit,
    onReplace: (target: AudioPicture, artistName: String) -> Unit,
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        if (pending == null) return
        ArtistImageConflictDialogSalt(pending, onDismissRequest, onSwap, onReplace)
    } else {
        ArtistImageConflictDialogMiuix(pending, onDismissRequest, onSwap, onReplace)
    }
}
