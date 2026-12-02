package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.audiotag.model.AudioPicture
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltBasicDialog
import com.lonx.lyrico.ui.components.dialog.SaltDialogButton
import com.lonx.lyrico.ui.components.dialog.SaltDialogTitle
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArtistImageConflictDialogSalt(
    pending: PendingRebind,
    onDismissRequest: () -> Unit,
    onSwap: (AudioPicture, String) -> Unit,
    onReplace: (AudioPicture, String) -> Unit,
) {
    SaltBasicDialog(onDismissRequest = onDismissRequest) {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            ) {
                SaltDialogTitle(stringResource(R.string.label_artist_image_conflict_title, pending.artistName))
                Text(
                    stringResource(R.string.label_artist_image_conflict_message),
                    style = SaltTheme.textStyles.main,
                    color = SaltTheme.colors.text,
                )
            }
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = if (LocalDensity.current.fontScale >= 1.3f) 1 else 2,
            ) {
                SaltDialogButton(
                    text = stringResource(R.string.label_artist_image_swap),
                    modifier = Modifier.weight(1f),
                    appearance = ButtonAppearance.Subtle,
                    onClick = { onDismissRequest(); onSwap(pending.target, pending.artistName) },
                )
                SaltDialogButton(
                    text = stringResource(R.string.label_artist_image_replace),
                    modifier = Modifier.weight(1f),
                    onClick = { onDismissRequest(); onReplace(pending.target, pending.artistName) },
                )
            }
        }
    }
}
