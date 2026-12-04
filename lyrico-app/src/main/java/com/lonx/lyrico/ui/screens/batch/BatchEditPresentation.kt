package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetField

internal fun LazyListScope.BatchEditFieldBlocks(
    fieldBlocks: List<EditFieldBlock>,
    collapsedFields: Set<String>,
    onFieldExpandedChange: (String, Boolean) -> Unit,
    uiState: BatchEditUiState,
    onCustomValueChange: (String, String) -> Unit,
    onKeepCustomField: (String) -> Unit,
    onSelectCustomValues: (String) -> Unit,
    onCoverClick: () -> Unit,
    onRatingChange: (Int) -> Unit,
    onResetRating: () -> Unit,
    onOffsetChange: (Long) -> Unit,
    onFieldValueChange: (BatchEditField, String) -> Unit,
    onSelectFieldValues: (BatchEditField) -> Unit
) {
    fieldBlocks.forEach { block ->
        val field = block.fields.first()
        val fieldCode = field.code
        if (field.custom) {
            val key = EditFieldRegistry.customTagKeyOf(fieldCode)
            if (key != null) {
                item(key = fieldCode) {
                    BatchEditorGroup {
                        Column {
                            BatchEditCustomFieldItem(
                                expanded = fieldCode !in collapsedFields,
                                onExpandedChange = { onFieldExpandedChange(fieldCode, it) },
                                keyName = field.customTagTitle,
                                value = uiState.customFields.firstOrNull { it.key == key }?.value ?: "<keep>",
                                onValueChange = { value -> onCustomValueChange(key, value) },
                                onKeep = { onKeepCustomField(key) },
                                onSelectFromSongs = { onSelectCustomValues(key) }
                            )
                        }
                    }
                }
            }
            return@forEach
        }
        item(key = block.key) {
            BatchEditorGroup {
                Column {
                    block.fields.forEach { member ->
                        val editField = BatchEditField.entries.firstOrNull { it.target == member.target }
                        when (member.code) {
                            "picture" -> BatchEditCoverSection(
                                coverUri = uiState.coverUri,
                                isRemoved = uiState.removeCover,
                                onCoverClick = onCoverClick
                            )
                            "rating" -> BatchEditRatingItem(
                                rating = uiState.rating,
                                isModified = uiState.ratingModified,
                                onRatingChange = onRatingChange,
                                onRevert = onResetRating
                            )
                            "lyrics_offset" -> LyricsOffsetField(
                                offset = uiState.lyricsOffset,
                                onOffsetChange = onOffsetChange,
                                enabled = !uiState.isSaving,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            else -> {
                                val item = requireNotNull(editField)
                                BatchEditFieldItem(
                                    field = item,
                                    expanded = member.code !in collapsedFields,
                                    onExpandedChange = { onFieldExpandedChange(member.code, it) },
                                    value = item.readDraftValue(uiState),
                                    onValueChange = { newValue -> onFieldValueChange(item, newValue) },
                                    onSelectFromSongs = { onSelectFieldValues(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
