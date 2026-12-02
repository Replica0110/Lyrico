@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.folder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemArrowType
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState


@Composable
internal fun SaltFolderItemRow(content: FolderItemContent) {
    val popup = rememberPopupState()
    RoundedColumn {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Item(
                text = content.name,
                sub = "${content.path}\n${content.status}",
                modifier = Modifier.weight(1f),
                enabled = content.enabled,
                onClick = content.onClick,
                arrowType = ItemArrowType.None,
            )
            Box(Modifier.padding(end = 8.dp)) {
                SaltIconButton(
                    LucideIcons.EllipsisVertical,
                    stringResource(R.string.cd_more_actions),
                    enabled = content.enabled,
                    onClick = popup::expend,
                )
                PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
                    content.actions.forEach { action ->
                        PopupMenuItem(
                            text = action.label,
                            onClick = {
                                popup.dismiss()
                                action.onClick()
                            },
                        )
                    }
                }
            }
        }
        AnimatedVisibility(content.isLoading) {
            AppLinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
