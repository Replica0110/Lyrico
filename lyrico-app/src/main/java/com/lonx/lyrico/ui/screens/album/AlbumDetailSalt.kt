@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.album

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.AppIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState

@Composable
internal fun AlbumActionsMenuSalt(
    isCalculatingReplayGain: Boolean,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCalculateReplayGain: () -> Unit
) {
    val popup = rememberPopupState()
    Box {
        AppIconButton(
            icon = LucideIcons.EllipsisVertical,
            description = stringResource(R.string.album_action_more),
            onClick = popup::expend
        )
        PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
            PopupMenuItem(
                text = { Text(stringResource(R.string.menu_action_calculate_album_replay_gain)) },
                enabled = !isCalculatingReplayGain,
                onClick = {
                    popup.dismiss()
                    onCalculateReplayGain()
                },
            )
            PopupMenuItem(
                text = stringResource(R.string.menu_action_share_album),
                onClick = {
                    popup.dismiss()
                    onShare()
                }
            )
            PopupMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.menu_action_delete_album),
                        color = SaltTheme.colors.error,
                    )
                },
                onClick = {
                    popup.dismiss()
                    onDelete()
                }
            )
        }
    }
}
