@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.SaltEditorField
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun BatchEditFieldItemSalt(
    field: BatchEditField,
    value: String,
    onValueChange: (String) -> Unit,
    onSelectFromSongs: () -> Unit,
    isMultiline: Boolean = false,
    fieldState: TextFieldState,
) {
    SaltBatchField(
        stringResource(field.labelResId),
        fieldState,
        onKeep = { onValueChange("<keep>") },
        onSelectFromSongs,
        isMultiline
    )
}

@Composable
internal fun BatchEditCustomFieldItemSalt(
    keyName: String,
    value: String,
    onValueChange: (String) -> Unit,
    onKeep: () -> Unit,
    onSelectFromSongs: () -> Unit,
    fieldState: TextFieldState,
) {
    SaltBatchField(keyName, fieldState, onKeep, onSelectFromSongs)
}

@Composable
internal fun BatchEditCoverSectionSalt(
    coverUri: Any?,
    isRemoved: Boolean,
    onCoverClick: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onCoverClick).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (coverUri != null && !isRemoved) PreviewableImage(coverUri, null, onClick = onCoverClick,
            modifier = Modifier.size(128.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Fit)
        else SaltIcon(rememberVectorPainter(LucideIcons.Image),
            null, modifier = Modifier.size(40.dp), tint = SaltTheme.colors.subText)
        SaltText(
            stringResource(if (isRemoved) R.string.batch_edit_cover_remove else R.string.batch_edit_cover_hint),
            style = SaltTheme.textStyles.sub,
            color = if (isRemoved) SaltTheme.colors.error else SaltTheme.colors.subText
        )
    }
}

@Composable
internal fun BatchEditRatingItemSalt(
    rating: Int,
    isModified: Boolean,
    onRatingChange: (Int) -> Unit,
    onRevert: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f)) {
            (1..5).forEach { value ->
                SaltIconButton(
                    LucideIcons.Star, "$value",
                    { onRatingChange(if (rating == value) 0 else value) },
                    tint = if (value <= rating) SaltTheme.colors.highlight else SaltTheme.colors.subText,
                    size = 36.dp, iconSize = 24.dp
                )
            }
        }
        if (isModified) SaltIconButton(LucideIcons.Undo, stringResource(R.string.action_undo_changes), onRevert, size = 36.dp)
        else SaltText("<keep>", style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
    }
}

@Composable
internal fun BatchEditorGroupSalt(content: @Composable ColumnScope.() -> Unit) {
    RoundedColumn(content = content)
}

@Composable
private fun SaltBatchField(
    label: String, state: TextFieldState,
    onKeep: () -> Unit, onSelect: () -> Unit, multiline: Boolean = false,
) {
    val keep = state.text.toString() == "<keep>"
    val fieldLabel = if (keep) stringResource(R.string.batch_edit_unchanged_field_label, label) else label
    SaltEditorField(
        label = fieldLabel,
        state = state,
        lineLimits = if (multiline) {
            TextFieldLineLimits.MultiLine(minHeightInLines = 6, maxHeightInLines = 12)
        } else TextFieldLineLimits.SingleLine,
        grouped = false,
    ) {
        SaltIconButton(
            if (keep) LucideIcons.Close else LucideIcons.Undo,
            stringResource(if (keep) R.string.action_delete else R.string.action_undo_changes),
            { if (keep) state.setTextAndPlaceCursorAtEnd("") else onKeep() },
            tint = if (keep) SaltTheme.colors.highlight else SaltTheme.colors.error,
            size = 32.dp, iconSize = 18.dp
        )
        SaltIconButton(
            LucideIcons.ListCheck,
            stringResource(R.string.batch_edit_select_from_selected_songs), onSelect,
            size = 32.dp, iconSize = 18.dp
        )
    }
}
