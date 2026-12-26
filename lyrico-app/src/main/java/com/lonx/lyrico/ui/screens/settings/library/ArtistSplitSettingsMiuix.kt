package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsUiState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField


@Composable
internal fun ArtistSplitSeparatorChips(
    chips: List<ArtistSplitChipItem>,
    onEdit: (String) -> Unit,
    onDelete: (ArtistSplitChipItem) -> Unit,
) {
    ChipGrid(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        chips.forEach { chip ->
            ManagedChip(
                text = chip.text,
                onDelete = { onDelete(chip) },
                onClick = if (chip.isBuiltin) null else { { onEdit(chip.id) } },
            )
        }
    }
}

@Composable
internal fun ArtistNoSplitChips(
    uiState: ArtistSplitSettingsUiState,
    onEdit: (String) -> Unit,
    onDelete: (String, String) -> Unit,
) {
    if (uiState.config.customNoSplitArtists.isNotEmpty()) {
        ChipGrid(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            uiState.config.customNoSplitArtists.forEach { artist ->
                ManagedChip(text = artist.name, onDelete = { onDelete(artist.id, artist.name) }, onClick = { onEdit(artist.id) })
            }
        }
    }
}

@Composable
internal fun ArtistSplitRuleDialogMiuix(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    hint: String,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    MiuixDialog(show = show, title = title, onDismissRequest = onDismiss, onDismissFinished = onDismissFinished) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = inputState,
                modifier = dialogInputFocusModifier(inputState, show),
                label = hint,
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                if (onDelete != null) {
                    TextButton(stringResource(R.string.common_delete), onDelete, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                }
                TextButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                TextButton(stringResource(R.string.confirm), onSave, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
