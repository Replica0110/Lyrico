package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AlbumEntity
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue

@Composable
internal fun AlbumActionBottomSheet(
    album: AlbumEntity?,
    isCalculatingReplayGain: Boolean,
    onDismissRequest: () -> Unit,
    onShare: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onCalculateReplayGain: (Long) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<AlbumEntity?>(null) }
    val albumName = rememberSheetValue(album != null, album?.name.orEmpty())

    fun select(action: (AlbumEntity) -> Unit) {
        val selected = album ?: return
        onDismissRequest()
        action(selected)
    }

    ItemMenuBottomSheet(
        show = album != null,
        label = albumName.ifBlank { stringResource(R.string.album_detail_title) },
        onDismissRequest = onDismissRequest,
    ) {
        ItemMenuAction(
            icon = LucideIcons.Volume2, tone = PreferenceIconTone.Appearance,
            title = stringResource(R.string.menu_action_calculate_album_replay_gain),
            enabled = !isCalculatingReplayGain,
            onClick = {
                if (!isCalculatingReplayGain) {
                    select { onCalculateReplayGain(it.id) }
                }
            }
        )
        ItemMenuAction(
            icon = LucideIcons.Share2, tone = PreferenceIconTone.Tools,
            title = stringResource(R.string.menu_action_share_album),
            onClick = { select { onShare(it.id) } },
        )
        ItemMenuAction(
            icon = LucideIcons.Trash, tone = PreferenceIconTone.Danger,
            title = stringResource(R.string.menu_action_delete_album),
            summary = stringResource(R.string.menu_action_delete_album_sub),
            onClick = { select { pendingDelete = it } },
        )
    }

    YesNoDialog(
        show = pendingDelete != null,
        title = stringResource(R.string.dialog_delete_album_title),
        summary = pendingDelete?.let { stringResource(R.string.dialog_delete_album_content, it.songCount, it.name) },
        onDismissRequest = { pendingDelete = null },
        onConfirm = {
            pendingDelete?.let { target ->
                pendingDelete = null
                onDelete(target.id)
            }
        },
    )
}
