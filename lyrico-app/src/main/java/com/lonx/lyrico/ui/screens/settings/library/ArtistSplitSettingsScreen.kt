package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.CustomArtistSeparator
import com.lonx.lyrico.data.settings.CustomNoSplitArtist
import com.lonx.lyrico.domain.artist.visibleBuiltinSeparators
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsViewModel
import com.lonx.lyrico.ui.screens.settings.ArtistSplitValidationError
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "artist_split_settings")
fun ArtistSplitSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: ArtistSplitSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages = LocalTopMessages.current
    var editingSeparator by remember { mutableStateOf<CustomArtistSeparator?>(null) }
    var addingSeparator by remember { mutableStateOf(false) }
    var editingNoSplitArtist by remember { mutableStateOf<CustomNoSplitArtist?>(null) }
    var addingNoSplitArtist by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<PendingRuleDelete?>(null) }

    uiState.error?.let { error ->
        val message = when (error) {
            ArtistSplitValidationError.EMPTY -> stringResource(R.string.invalid_empty_input)
            ArtistSplitValidationError.DUPLICATE -> stringResource(R.string.duplicate_item)
            ArtistSplitValidationError.DUPLICATE_BUILTIN -> stringResource(R.string.duplicate_builtin_item)
            ArtistSplitValidationError.REBUILD_FAILED -> stringResource(R.string.artist_index_rebuild_failed)
        }
        LaunchedEffect(error) {
            if (error == ArtistSplitValidationError.REBUILD_FAILED) messages.show(message, MessageKind.Error)
            else messages.hint(message, durationMillis = 2800L)
            viewModel.clearError()
        }
    }
    if (uiState.rebuildCompleted) {
        val message = stringResource(R.string.artist_index_rebuild_complete)
        LaunchedEffect(Unit) {
            messages.show(message, MessageKind.Success)
            viewModel.clearRebuildCompleted()
        }
    }

    val separatorChips = uiState.config.visibleBuiltinSeparators().map { separator ->
        ArtistSplitChipItem(separator.id, separator.displayName, isBuiltin = true)
    } + uiState.config.customSeparators.map { separator ->
        ArtistSplitChipItem(separator.id, separator.value, isBuiltin = false)
    }
    val onEditSeparator: (String) -> Unit = { id ->
        editingSeparator = uiState.config.customSeparators.firstOrNull { it.id == id }
    }
    val onDeleteSeparator: (ArtistSplitChipItem) -> Unit = {
        pendingDelete = PendingRuleDelete.Separator(it.id, it.text, it.isBuiltin)
    }
    val onEditNoSplitArtist: (String) -> Unit = { id ->
        editingNoSplitArtist = uiState.config.customNoSplitArtists.firstOrNull { it.id == id }
    }
    val onDeleteNoSplitArtist: (String, String) -> Unit = { id, name ->
        pendingDelete = PendingRuleDelete.NoSplitArtist(id, name)
    }

    SettingsCategoryPage(Setting.ArtistSplit, target, navigator, initialized = uiState.initialized) {
        section(SettingsSection.ArtistGrouping) {
            Toggle(Setting.EnableArtistSplit, checked = uiState.config.enabled, onCheckedChange = viewModel::setEnabled)
            Action(
                Setting.RebuildArtistIndex,
                title = stringResource(
                    if (uiState.hasPendingIndexRebuild) R.string.rebuild_artist_index_now else Setting.RebuildArtistIndex.title
                ),
                summary = stringResource(
                    when {
                        uiState.isRebuildingIndex -> R.string.artist_index_rebuilding
                        uiState.hasPendingIndexRebuild -> R.string.artist_index_rebuild_pending
                        else -> R.string.artist_index_current
                    }
                ),
                onClick = viewModel::rebuildArtistIndex,
            )
        }
        section(SettingsSection.Separators) {
            ArtistSplitSeparatorChips(separatorChips, onEditSeparator, onDeleteSeparator)
            RuleButtons(
                Setting.AddSeparator, Setting.ResetSeparators,
                onAdd = { addingSeparator = true }, onReset = viewModel::resetSeparators,
            )
        }
        section(SettingsSection.NoSplit) {
            ArtistNoSplitChips(uiState, onEditNoSplitArtist, onDeleteNoSplitArtist)
            Action(Setting.AddNoSplitArtist, onClick = { addingNoSplitArtist = true })
        }
    }

    ArtistSplitRuleDialog(
        show = addingSeparator,
        title = stringResource(R.string.add_custom_separator),
        initialValue = "",
        hint = stringResource(R.string.separator_input_hint),
        onDismiss = { addingSeparator = false },
        onSave = { if (viewModel.addCustomSeparator(it)) addingSeparator = false },
    )
    ArtistSplitRuleDialog(
        show = editingSeparator != null,
        title = stringResource(R.string.edit_custom_separator),
        initialValue = editingSeparator?.value.orEmpty(),
        hint = stringResource(R.string.separator_input_hint),
        onDismiss = { editingSeparator = null },
        onDelete = { editingSeparator?.let { viewModel.removeCustomSeparator(it.id) }; editingSeparator = null },
        onSave = { value ->
            val separator = editingSeparator ?: return@ArtistSplitRuleDialog
            if (viewModel.updateCustomSeparator(separator.id, value)) editingSeparator = null
        },
    )
    ArtistSplitRuleDialog(
        show = addingNoSplitArtist,
        title = stringResource(R.string.add_no_split_artist),
        initialValue = "",
        hint = stringResource(R.string.artist_name_input_hint),
        onDismiss = { addingNoSplitArtist = false },
        onSave = { if (viewModel.addCustomNoSplitArtist(it)) addingNoSplitArtist = false },
    )
    ArtistSplitRuleDialog(
        show = editingNoSplitArtist != null,
        title = stringResource(R.string.edit_no_split_artist),
        initialValue = editingNoSplitArtist?.name.orEmpty(),
        hint = stringResource(R.string.artist_name_input_hint),
        onDismiss = { editingNoSplitArtist = null },
        onDelete = { editingNoSplitArtist?.let { viewModel.removeCustomNoSplitArtist(it.id) }; editingNoSplitArtist = null },
        onSave = { name ->
            val artist = editingNoSplitArtist ?: return@ArtistSplitRuleDialog
            if (viewModel.updateCustomNoSplitArtist(artist.id, name)) editingNoSplitArtist = null
        },
    )
    YesNoDialog(
        show = pendingDelete != null,
        title = stringResource(R.string.artist_split_delete_rule_title),
        summary = stringResource(R.string.artist_split_delete_rule_message, pendingDelete?.label.orEmpty()),
        confirmText = stringResource(R.string.common_delete),
        onDismissRequest = { pendingDelete = null },
        onConfirm = {
            when (val delete = pendingDelete) {
                is PendingRuleDelete.Separator -> {
                    if (delete.isBuiltin) viewModel.removeBuiltinSeparator(delete.id)
                    else viewModel.removeCustomSeparator(delete.id)
                }
                is PendingRuleDelete.NoSplitArtist -> viewModel.removeCustomNoSplitArtist(delete.id)
                null -> Unit
            }
            pendingDelete = null
        },
    )
}
