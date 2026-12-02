package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import com.lonx.audiotag.model.AudioTagData
import com.lonx.audiotag.model.CustomTagField
import com.lonx.lyrico.R
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.data.editfield.EditFieldDefinition
import com.lonx.lyrico.data.editfield.EditFieldKind
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.theme.LocalUiEngine


internal class EditMetadataFieldsState(
    val uiState: EditMetadataUiState,
    val editingTagData: AudioTagData?,
    val originalTagData: AudioTagData?,
    val fieldBlocks: List<EditFieldBlock>,
    val simpleTextFields: Map<String, SimpleTextField>,
    val lyricsState: TextFieldState,
    val trackNumberState: TextFieldState,
    val discNumberState: TextFieldState,
    val picturePages: List<PicturePagerItem>,
    val coverPagerState: PagerState,
    val limitLyricsInputLines: Boolean,
)

internal class EditMetadataFieldsActions(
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
                label = definition.customTagTitle,
                isModified = originalField?.let { field != it } ?: field.value.isNotEmpty(),
                onValueChange = { newValue -> actions.onCustomValueChange(key, newValue) },
                onRemove = { actions.onCustomRemove(key) },
                onRevert = { actions.onCustomRevert(key, previousField, definition.customTagTitle) },
            )
        }
        block.kind == EditFieldKind.Cover -> CoverSection(
            coverUri = uiState.coverUri,
            title = editingTagData?.title
                ?: uiState.songInfo?.tagData?.fileName?.substringBeforeLast(".") ?: "",
            artist = editingTagData?.artist ?: "",
            pages = state.picturePages,
            pagerState = state.coverPagerState,
        )
        definition.code == "rating" -> RatingField(
            rating = editingTagData?.rating,
            onRatingChange = actions.onRatingChange,
        )
        definition.code == "lyrics" -> MetadataInputField(
            label = stringResource(R.string.label_lyrics),
            state = state.lyricsState,
            isModified = !editingTagData?.lyrics.isEqualIgnoringBlank(originalTagData?.lyrics),
            onRevert = actions.onLyricsRevert,
            actionButtons = {
                if (LocalUiEngine.current == UiEngine.SALT) LyricsOptionsActionSalt(actions.onShowLyricsOptions)
                else LyricsOptionsActionMiuix(actions.onShowLyricsOptions)
            },
            isMultiline = true,
            limitMultilineLines = state.limitLyricsInputLines,
        )
        definition.code == "track_number" -> MetadataInputField(
            label = stringResource(R.string.label_track_number),
            state = state.trackNumberState,
            isModified = !editingTagData?.trackNumber.isEqualIgnoringBlank(originalTagData?.trackNumber),
            onRevert = actions.onTrackRevert,
        )
        definition.code == "disc_number" -> MetadataInputField(
            label = stringResource(R.string.label_disc_number),
            state = state.discNumberState,
            isModified = editingTagData?.discNumber != originalTagData?.discNumber,
            onRevert = actions.onDiscRevert,
        )
        definition.simpleTextInput -> block.fields.forEach { textDefinition ->
            val field = state.simpleTextFields.getValue(textDefinition.code)
            MetadataInputField(
                label = stringResource(textDefinition.titleRes),
                state = field.state,
                isModified = !editedValue(editingTagData, field)
                    .isEqualIgnoringBlank(editedValue(originalTagData, field)),
                onRevert = { actions.onSimpleRevert(textDefinition, field) },
            )
        }
    }
}
