package com.lonx.lyrico.ui.components.song

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton

@Composable
fun SongListItemActions(
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onShowMenu: () -> Unit,
) {
    if (com.lonx.lyrico.ui.theme.LocalUiEngine.current == com.lonx.lyrico.data.settings.UiEngine.SALT) {
        com.lonx.lyrico.ui.components.library.SaltLibraryItemActions(
            isSelectionMode, isSelected, onToggleSelection, onShowMenu,
        )
        return
    }
    if (isSelectionMode) {
        Checkbox(
            state = if (isSelected) ToggleableState.On else ToggleableState.Off,
            onClick = onToggleSelection
        )
    } else {
        IconButton(onClick = onShowMenu) {
            Icon(
                imageVector = LucideIcons.EllipsisVertical,
                contentDescription = stringResource(R.string.cd_more_actions)
            )
        }
    }
}
