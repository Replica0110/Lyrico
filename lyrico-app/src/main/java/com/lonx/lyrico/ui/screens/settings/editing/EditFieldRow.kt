package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.data.editfield.EditFieldListItem
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.theme.LocalUiEngine


/** 「编辑字段」列表的一行：字段或组件名称、类型标记、操作菜单与显隐开关。 */
@Composable
internal fun EditFieldRow(
    item: EditFieldListItem,
    checked: Boolean,
    iconTone: PreferenceIconTone,
    onCheckedChange: (Boolean) -> Unit,
    onOpenSongs: () -> Unit,
    onDelete: () -> Unit,
    dragHandleModifier: Modifier,
    component: EditFieldBlock? = null,
    onManageComponent: () -> Unit = {},
    onEditCustomTag: () -> Unit = {},
    inSheet: Boolean = false,
) {
    val field = item.field
    val title = if (component != null) component.displayTitle() else field.displayTitle()
    val icon = if (component != null) LucideIcons.Volume2 else field.settingsIcon()
    val tag = when {
        component != null -> stringResource(R.string.edit_field_component_short_tag)
        field.custom -> stringResource(R.string.edit_field_custom_short_tag)
        else -> null
    }
    val actions = buildList {
        if (component != null) {
            add(EditFieldRowAction(stringResource(R.string.edit_field_manage_members), onClick = onManageComponent))
        }
        add(EditFieldRowAction(stringResource(R.string.edit_field_view_songs), onClick = onOpenSongs))
        if (field.custom) {
            add(EditFieldRowAction(stringResource(R.string.custom_tag_edit_name), onClick = onEditCustomTag))
            add(EditFieldRowAction(stringResource(R.string.common_delete), destructive = true, onClick = onDelete))
        }
    }
    if (LocalUiEngine.current == UiEngine.SALT) {
        EditFieldRowSalt(title, icon, iconTone, tag, actions, checked, onCheckedChange, dragHandleModifier, inSheet)
    } else {
        EditFieldRowMiuix(title, icon, iconTone, tag, actions, checked, onCheckedChange, dragHandleModifier, inSheet)
    }
}

/** 行内操作；[destructive] 决定是否使用错误色。 */
internal class EditFieldRowAction(
    val label: String,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)
