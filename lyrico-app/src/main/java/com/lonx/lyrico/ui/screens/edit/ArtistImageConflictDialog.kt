package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.audiotag.model.AudioPicture
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.SaltBasicDialog
import com.lonx.lyrico.ui.components.dialog.SaltDialogButton
import com.lonx.lyrico.ui.components.dialog.SaltDialogTitle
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
    if (pending == null) return
    if (LocalUiEngine.current == UiEngine.SALT) {
        ArtistImageConflictDialogSalt(pending, onDismissRequest, onSwap, onReplace)
    } else {
        ArtistImageConflictDialogMiuix(pending, onDismissRequest, onSwap, onReplace)
    }
}
