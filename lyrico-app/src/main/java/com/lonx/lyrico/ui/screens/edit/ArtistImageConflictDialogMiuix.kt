package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.audiotag.model.AudioPicture
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.DialogWithValue
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ArtistImageConflictDialogMiuix(
    pending: PendingRebind?,
    onDismissRequest: () -> Unit,
    onSwap: (AudioPicture, String) -> Unit,
    onReplace: (AudioPicture, String) -> Unit,
) {
    fun resolve(action: (AudioPicture, String) -> Unit) {
        if (pending == null) return
        onDismissRequest()
        action(pending.target, pending.artistName)
    }

    DialogWithValue(pending?.artistName) { artistName, show, finish ->
        MiuixDialog(
            show = show,
            title = stringResource(R.string.label_artist_image_conflict_title, artistName),
            onDismissRequest = onDismissRequest,
            onDismissFinished = finish,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.label_artist_image_conflict_message),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        text = stringResource(R.string.label_artist_image_swap),
                        onClick = { resolve(onSwap) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(20.dp))
                    TextButton(
                        text = stringResource(R.string.label_artist_image_replace),
                        onClick = { resolve(onReplace) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
