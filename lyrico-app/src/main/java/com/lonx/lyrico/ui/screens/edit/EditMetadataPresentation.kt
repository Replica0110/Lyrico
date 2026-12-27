package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.data.editfield.EditFieldDefinition
import com.lonx.lyrico.data.editfield.EditFieldKind
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.ui.components.editor.EditorIconAction
import com.lonx.lyrico.ui.components.editor.TagEditorFieldDefaults
import com.lonx.lyrico.ui.components.icons.LucideIcons


internal class EditMetadataFieldsState(
    val uiState: EditMetadataUiState,
    val collapsedFields: Set<String>,
    val editingTagData: AudioTagData?,
    val originalTagData: AudioTagData?,
    val fieldBlocks: List<EditFieldBlock>,
    val simpleTextFields: Map<String, SimpleTextField>,
    val lyricsState: TextFieldState,
    val trackNumberState: TextFieldState,
    val discNumberState: TextFieldState,
    val picturePages: List<PicturePagerItem>,
    val externalPosterBytes: ByteArray?,
    val coverPagerState: PagerState,
    val fieldUndo: EditMetadataUndoState,
)

internal class EditMetadataFieldsActions(
    val onFieldExpandedChange: (String, Boolean) -> Unit,
    val onCustomValueChange: (String, String) -> Unit,
    val onCustomRemove: (String) -> Unit,
    val onCustomRevert: (String, CustomTagField?, String) -> Unit,
    val onRatingChange: (Int) -> Unit,
    val onLyricsRevert: () -> Unit,
    val onTrackRevert: () -> Unit,
    val onDiscRevert: () -> Unit,
    val onSimpleRevert: (EditFieldDefinition, SimpleTextField) -> Unit,
    val onShowLyricsOptions: () -> Unit,
)

internal fun LazyListScope.editMetadataFieldItems(
    state: EditMetadataFieldsState,
    actions: EditMetadataFieldsActions,
    replayGainHeader: @Composable () -> Unit,
) {
    state.fieldBlocks.forEach { block ->
        item(key = block.key) {
            Column {
                if (block.kind == EditFieldKind.ReplayGain) replayGainHeader()
                EditMetadataFieldBlock(state, actions, block)
            }
        }
    }
}

@Composable
private fun EditMetadataFieldBlock(
    state: EditMetadataFieldsState,
    actions: EditMetadataFieldsActions,
    block: EditFieldBlock,
) {
    val uiState = state.uiState
    val editingTagData = state.editingTagData
    val originalTagData = state.originalTagData
    val definition = block.fields.first()
    when {
        definition.custom -> {
            val key = requireNotNull(EditFieldRegistry.customTagKeyOf(definition.code))
            val field = editingTagData?.customFields.orEmpty()
                .firstOrNull { it.key.equals(key, ignoreCase = true) }?.copy(key = key)
                ?: CustomTagField(key = key, value = "")
            val originalField = originalTagData?.customFields.orEmpty()
                .firstOrNull { it.key.equals(key, ignoreCase = true) }?.copy(key = key)
            val previousField = editingTagData?.customFields.orEmpty()
                .firstOrNull { it.key.equals(key, ignoreCase = true) }?.copy(key = key)
            CustomMetadataFieldEditor(
                field = field,
                expanded = definition.code !in state.collapsedFields,
                onExpandedChange = { actions.onFieldExpandedChange(definition.code, it) },
                label = definition.customTagTitle,
                isModified = originalField?.let { field != it } ?: field.value.isNotEmpty(),
                onValueChange = { newValue -> actions.onCustomValueChange(key, newValue) },
                onRemove = { actions.onCustomRemove(key) },
                onRevert = { actions.onCustomRevert(key, previousField, definition.code) },
                onCancelUndo = state.fieldUndo.restoreAction(definition.code),
            )
        }
        block.kind == EditFieldKind.Cover -> CoverSection(
            coverUri = uiState.coverUri,
            title = editingTagData?.title
                ?: uiState.songInfo?.tagData?.fileName?.substringBeforeLast(".") ?: "",
            artist = editingTagData?.artist ?: "",
            pages = state.picturePages,
            externalPosterBytes = state.externalPosterBytes,
            pagerState = state.coverPagerState,
        )
        definition.code == "rating" -> RatingField(
            rating = editingTagData?.rating,
            onRatingChange = actions.onRatingChange,
        )
        definition.code == "lyrics" -> MetadataInputField(
            expanded = definition.code !in state.collapsedFields,
            onExpandedChange = { actions.onFieldExpandedChange(definition.code, it) },
            label = stringResource(R.string.label_lyrics),
            state = state.lyricsState,
            textStyle = TagEditorFieldDefaults.compactTextStyle(),
            isModified = !editingTagData?.lyrics.isEqualIgnoringBlank(originalTagData?.lyrics),
            onRevert = actions.onLyricsRevert,
            onCancelUndo = state.fieldUndo.restoreAction(definition.code),
            actionButtons = {
                EditorIconAction(
                    LucideIcons.EllipsisVertical,
                    stringResource(R.string.action_lyrics_options),
                    actions.onShowLyricsOptions,
                )
            },
        )
        definition.code == "track_number" -> MetadataInputField(
            expanded = definition.code !in state.collapsedFields,
            onExpandedChange = { actions.onFieldExpandedChange(definition.code, it) },
            label = stringResource(R.string.label_track_number),
            state = state.trackNumberState,
            isModified = !editingTagData?.trackNumber.isEqualIgnoringBlank(originalTagData?.trackNumber),
            onRevert = actions.onTrackRevert,
            onCancelUndo = state.fieldUndo.restoreAction(definition.code),
        )
        definition.code == "disc_number" -> MetadataInputField(
            expanded = definition.code !in state.collapsedFields,
            onExpandedChange = { actions.onFieldExpandedChange(definition.code, it) },
            label = stringResource(R.string.label_disc_number),
            state = state.discNumberState,
            inputTransformation = {
                // Only an empty field means delete. Invalid input must not become null.
                val text = asCharSequence().toString()
                if (text.isNotEmpty() && (text.toIntOrNull() ?: -1) < 0) revertAllChanges()
            },
            isModified = editingTagData?.discNumber != originalTagData?.discNumber,
            onRevert = actions.onDiscRevert,
            onCancelUndo = state.fieldUndo.restoreAction(definition.code),
        )
        definition.simpleTextInput -> block.fields.forEach { textDefinition ->
            val field = state.simpleTextFields.getValue(textDefinition.code)
            MetadataInputField(
                expanded = textDefinition.code !in state.collapsedFields,
                onExpandedChange = { actions.onFieldExpandedChange(textDefinition.code, it) },
                label = stringResource(textDefinition.titleRes),
                state = field.state,
                isModified = !editedValue(editingTagData, field)
                    .isEqualIgnoringBlank(editedValue(originalTagData, field)),
                onRevert = { actions.onSimpleRevert(textDefinition, field) },
                onCancelUndo = state.fieldUndo.restoreAction(textDefinition.code),
            )
        }
    }
}
