package com.lonx.lyrico.ui.screens.settings.library

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.CustomArtistSeparator
import com.lonx.lyrico.data.settings.CustomNoSplitArtist
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.artist.visibleBuiltinSeparators
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.SaltDialogButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsViewModel
import com.lonx.lyrico.ui.screens.settings.ArtistSplitValidationError
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "artist_split_settings")
fun ArtistSplitSettingsScreen(navigator: DestinationsNavigator) {
    val viewModel: ArtistSplitSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }
    if (uiState.rebuildCompleted) {
        val message = stringResource(R.string.artist_index_rebuild_complete)
        LaunchedEffect(Unit) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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

    if (LocalUiEngine.current == UiEngine.SALT) {
        ArtistSplitSettingsSalt(
            uiState, separatorChips, navigator::popBackStack, viewModel::setEnabled, viewModel::rebuildArtistIndex,
            { addingSeparator = true }, viewModel::resetSeparators, onEditSeparator, onDeleteSeparator,
            { addingNoSplitArtist = true }, onEditNoSplitArtist, onDeleteNoSplitArtist,
        )
    } else {
        ArtistSplitSettingsMiuix(
            uiState, separatorChips, navigator::popBackStack, viewModel::setEnabled, viewModel::rebuildArtistIndex,
            { addingSeparator = true }, viewModel::resetSeparators, onEditSeparator, onDeleteSeparator,
            { addingNoSplitArtist = true }, onEditNoSplitArtist, onDeleteNoSplitArtist,
        )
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
