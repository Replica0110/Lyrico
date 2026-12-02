package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.data.editfield.EditFieldListItem
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.EditFieldSettingsUiState
import com.lonx.lyrico.ui.theme.LocalUiEngine
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState


internal fun EditFieldSettingsList(
    uiState: EditFieldSettingsUiState,
    reorderableState: ReorderableLazyListState,
    displayCodes: List<String>,
    blocksByKey: Map<String, EditFieldBlock>,
    itemsByCode: Map<String, EditFieldListItem>,
    onCheckedChange: (EditFieldBlock?, EditFieldListItem, Boolean) -> Unit,
    onOpenSongs: (EditFieldBlock?, EditFieldListItem) -> Unit,
    onEditCustomTag: (EditFieldListItem) -> Unit,
    onDelete: (EditFieldListItem) -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
    onManageComponent: (EditFieldBlock) -> Unit,
): LazyListScope.() -> Unit = {
    item(key = "hint") {
        EditFieldListHint(
            hint = stringResource(R.string.edit_field_settings_hint),
            countText = stringResource(R.string.edit_field_settings_enabled_count, uiState.enabledCount, uiState.items.size),
        )
    }
    itemsIndexed(items = displayCodes, key = { _, code -> code }) { index, code ->
        val block = blocksByKey[code] ?: return@itemsIndexed
        val item = block.fields.firstOrNull()?.let { itemsByCode[it.code] } ?: return@itemsIndexed
        val component = block.takeIf { it.isComposite }
        ReorderableItem(state = reorderableState, key = code) {
            EditFieldRow(
                item = item,
                checked = component?.let { uiState.componentOverrides[it.key] ?: true } ?: item.enabled,
                iconTone = PreferenceIconTone.at(index),
                onCheckedChange = { onCheckedChange(component, item, it) },
                onOpenSongs = { onOpenSongs(component, item) },
                onEditCustomTag = { onEditCustomTag(item) },
                onDelete = { onDelete(item) },
                dragHandleModifier = Modifier.longPressDraggableHandle(
                    onDragStarted = { onDragStarted() },
                    onDragStopped = { onDragStopped() },
                ),
                component = component,
                onManageComponent = { component?.let(onManageComponent) },
            )
        }
    }
}

@Composable
private fun EditFieldListHint(hint: String, countText: String) {
    if (LocalUiEngine.current == UiEngine.SALT) EditFieldListHintSalt(hint, countText)
    else EditFieldListHintMiuix(hint, countText)
}
