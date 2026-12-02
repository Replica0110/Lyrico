package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.RatingStars
import com.lonx.lyrico.ui.components.editor.SaltEditorField
import com.lonx.lyrico.ui.components.editor.SaltEditorUndoAction
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun RatingFieldSalt(rating: Int?, onRatingChange: (Int) -> Unit) {
    RoundedColumn {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.label_rating),
                style = SaltTheme.textStyles.sub.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = SaltTheme.colors.subText,
            )
            RatingStars(rating, onRatingChange)
        }
    }
}

@Composable
internal fun MetadataInputFieldSalt(
    fieldLabel: String,
    state: TextFieldState,
    modifier: Modifier,
    isModified: Boolean,
    onRevert: () -> Unit,
    isMultiline: Boolean,
    limitMultilineLines: Boolean,
    actionButtons: @Composable RowScope.() -> Unit,
) {
    SaltEditorField(
        label = fieldLabel,
        state = state,
        modifier = modifier,
        lineLimits = if (isMultiline) TextFieldLineLimits.MultiLine(
            minHeightInLines = 10,
            maxHeightInLines = if (limitMultilineLines) LIMITED_LYRICS_INPUT_MAX_LINES else Int.MAX_VALUE,
        ) else TextFieldLineLimits.SingleLine,
        actions = {
            SaltEditorUndoAction(visible = isModified, onUndo = onRevert)
            actionButtons()
        },
    )
}

@Composable
internal fun CustomMetadataFieldEditorSalt(
    fieldState: TextFieldState,
    label: String,
    isModified: Boolean,
    onRemove: () -> Unit,
    onRevert: () -> Unit,
) {
    SaltEditorField(label = label, state = fieldState, actions = {
        SaltEditorUndoAction(visible = isModified, onUndo = onRevert)
        SaltIconButton(
            icon = LucideIcons.Trash,
            label = stringResource(R.string.action_delete),
            onClick = onRemove,
            tint = SaltTheme.colors.error,
            size = 32.dp,
            iconSize = 18.dp,
        )
    })
}
