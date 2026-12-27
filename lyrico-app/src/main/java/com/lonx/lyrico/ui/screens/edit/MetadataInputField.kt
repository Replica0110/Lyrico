package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.editor.EditorIconAction
import com.lonx.lyrico.ui.components.editor.EditorUndoAction
import com.lonx.lyrico.ui.components.editor.TagEditorField
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.theme.LocalUiEngine


@Composable
internal fun MetadataInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle? = null,
    inputTransformation: InputTransformation? = null,
    isModified: Boolean = false,
    onRevert: () -> Unit,
    onCancelUndo: (() -> Unit)? = null,
    actionButtons: @Composable RowScope.() -> Unit = {},
) {
    val fieldLabel = label + if (isModified) {
        "(" + stringResource(R.string.status_modified) + ")"
    } else ""
    TagEditorField(
        label = fieldLabel,
        state = rememberEditorTextFieldState(value, onValueChange, preferModelOnRestore = true),
        inputTransformation = inputTransformation,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier,
        textStyle = textStyle,
    ) {
        EditorUndoAction(visible = isModified, onUndo = onRevert, onCancelUndo = onCancelUndo)
        actionButtons()
    }
}

@Composable
internal fun RatingField(rating: Int?, onRatingChange: (Int) -> Unit) {
    if (LocalUiEngine.current == UiEngine.SALT) RatingFieldSalt(rating, onRatingChange)
    else RatingFieldMiuix(rating, onRatingChange)
}

@Composable
internal fun CustomMetadataFieldEditor(
    field: CustomTagField,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    label: String,
    isModified: Boolean,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit,
    onCancelUndo: (() -> Unit)? = null,
) {
    val fieldState = rememberEditorTextFieldState(field.value, onValueChange, preferModelOnRestore = true)
    TagEditorField(label = label, state = fieldState, expanded = expanded, onExpandedChange = onExpandedChange) {
        EditorUndoAction(visible = isModified, onUndo = onRevert, onCancelUndo = onCancelUndo)
        EditorIconAction(LucideIcons.Trash, stringResource(R.string.action_delete), onRemove)
    }
}
