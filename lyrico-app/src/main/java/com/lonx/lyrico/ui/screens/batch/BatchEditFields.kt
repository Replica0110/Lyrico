package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.EditorIconAction
import com.lonx.lyrico.ui.components.editor.EditorUndoAction
import com.lonx.lyrico.ui.components.editor.TagEditorField
import com.lonx.lyrico.ui.components.editor.TagEditorFieldDefaults
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine

/**
 * 单首歌的字段编辑控件：文本字段、自定义标签、封面、评级，以及承载它们的卡片。
 * 每项都自带 Salt 与 Miuix 两套实现，调用方只传状态与回调。
 */

/**
 * 单个标签编辑字段
 * value 为 "<keep>" 时表示不修改该字段
 */
@Composable
internal fun BatchEditFieldItem(
    field: BatchEditField,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    onSelectFromSongs: () -> Unit,
) {
    BatchTagEditorField(
        label = stringResource(field.labelResId),
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        value = value,
        onValueChange = onValueChange,
        onKeep = { onValueChange("<keep>") },
        onSelectFromSongs = onSelectFromSongs,
        textStyle = if (field == BatchEditField.LYRICS) TagEditorFieldDefaults.compactTextStyle() else null,
    )
}

@Composable
internal fun BatchEditCustomFieldItem(
    keyName: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    onKeep: () -> Unit,
    onSelectFromSongs: () -> Unit,
) {
    BatchTagEditorField(expanded, onExpandedChange, keyName, value, onValueChange, onKeep, onSelectFromSongs)
}

@Composable
private fun BatchTagEditorField(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onKeep: () -> Unit,
    onSelectFromSongs: () -> Unit,
    textStyle: TextStyle? = null,
) {
    val state = rememberEditorTextFieldState(value, onValueChange)
    val keep = value == "<keep>"
    var revertedValue by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(value) {
        if (!keep) revertedValue = null
    }
    TagEditorField(
        label = if (keep) stringResource(R.string.batch_edit_unchanged_field_label, label) else label,
        state = state,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        grouped = false,
        textStyle = textStyle,
    ) {
        EditorUndoAction(
            visible = !keep,
            onUndo = {
                revertedValue = value
                onKeep()
            },
            onCancelUndo = revertedValue?.takeIf { keep }?.let { previous ->
                {
                    revertedValue = null
                    onValueChange(previous)
                }
            },
        )
        EditorIconAction(LucideIcons.ListCheck,
            stringResource(R.string.batch_edit_select_from_selected_songs), onSelectFromSongs)
    }
}


/**
 * 封面编辑区
 */
@Composable
internal fun BatchEditCoverSection(
    coverUri: Any?,
    isRemoved: Boolean,
    onCoverClick: () -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditCoverSectionSalt(
            coverUri = coverUri,
            isRemoved = isRemoved,
            onCoverClick = onCoverClick,
        )
        UiEngine.MIUIX -> BatchEditCoverSectionMiuix(
            coverUri = coverUri,
            isRemoved = isRemoved,
            onCoverClick = onCoverClick,
        )
    }
}

@Composable
internal fun BatchEditRatingItem(
    rating: Int,
    isModified: Boolean,
    onRatingChange: (Int) -> Unit,
    onRevert: () -> Unit
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditRatingItemSalt(
            rating = rating,
            isModified = isModified,
            onRatingChange = onRatingChange,
            onRevert = onRevert,
        )
        UiEngine.MIUIX -> BatchEditRatingItemMiuix(
            rating = rating,
            isModified = isModified,
            onRatingChange = onRatingChange,
            onRevert = onRevert,
        )
    }
}

@Composable
internal fun BatchEditorGroup(content: @Composable ColumnScope.() -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditorGroupSalt(
            content = content,
        )
        UiEngine.MIUIX -> BatchEditorGroupMiuix(
            content = content,
        )
    }
}
