package com.lonx.lyrico.ui.screens.album

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon

@Composable
internal fun AlbumActionsMenuMiuix(
    isCalculatingReplayGain: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCalculateReplayGain: () -> Unit,
) {
    MiuixMenuButton(
        entries = listOf(
            albumActionsDropdownEntry(isCalculatingReplayGain, onShare, onDelete, onCalculateReplayGain)
        )
    ) {
        Icon(
            imageVector = LucideIcons.EllipsisVertical,
            contentDescription = stringResource(R.string.album_action_more)
        )
    }
}

@Composable
private fun albumActionsDropdownEntry(
    isCalculatingReplayGain: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCalculateReplayGain: () -> Unit
): DropdownEntry {
    return DropdownEntry(
        items = listOf(
            DropdownItem(
                text = stringResource(R.string.menu_action_calculate_album_replay_gain),
                enabled = !isCalculatingReplayGain,
                onClick = {
                    if (!isCalculatingReplayGain) {
                        onCalculateReplayGain()
                    }
                }
            ),
            DropdownItem(
                text = stringResource(R.string.menu_action_share_album),
                onClick = onShare
            ),
            DropdownItem(
                text = stringResource(R.string.menu_action_delete_album),
                onClick = onDelete
            )
        )
    )
}
