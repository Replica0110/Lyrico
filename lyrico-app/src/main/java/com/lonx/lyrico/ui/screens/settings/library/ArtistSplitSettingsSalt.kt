@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.SaltDialogButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsUiState
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.ButtonIntent
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun ArtistSplitSettingsSalt(
    uiState: ArtistSplitSettingsUiState,
    separatorChips: List<ArtistSplitChipItem>,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onRebuild: () -> Unit,
    onAddSeparator: () -> Unit,
    onResetSeparators: () -> Unit,
    onEditSeparator: (String) -> Unit,
    onDeleteSeparator: (ArtistSplitChipItem) -> Unit,
    onAddNoSplitArtist: () -> Unit,
    onEditNoSplitArtist: (String) -> Unit,
    onDeleteNoSplitArtist: (String, String) -> Unit,
) {
    PageScaffold(title = stringResource(R.string.artist_split_settings_title), onBack = onBack) { paddingValues ->
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxHeight(),
            contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
            overscrollEffect = rememberOverscrollEffect(),
        ) {
            item(key = "config") {
                ItemOuterTitle(stringResource(R.string.artist_split_general_section))
                ScreenCard {
                    ItemSwitcher(
                        text = stringResource(R.string.artist_split_enabled),
                        sub = stringResource(R.string.artist_split_enabled_summary),
                        state = uiState.config.enabled,
                        onChange = onEnabledChange,
                        iconPainter = rememberVectorPainter(LucideIcons.Split),
                        iconColor = PreferenceIconTone.Appearance.color(),
                    )
                    Item(
                        text = stringResource(if (uiState.hasPendingIndexRebuild) R.string.rebuild_artist_index_now else R.string.rebuild_artist_index),
                        sub = when {
                            uiState.isRebuildingIndex -> stringResource(R.string.artist_index_rebuilding)
                            uiState.hasPendingIndexRebuild -> stringResource(R.string.artist_index_rebuild_pending)
                            else -> stringResource(R.string.artist_index_current)
                        },
                        iconPainter = rememberVectorPainter(LucideIcons.RefreshCw),
                        iconColor = PreferenceIconTone.Tools.color(),
                        onClick = onRebuild,
                    )
                }
            }
            item(key = "separators") {
                ItemOuterTitle(stringResource(R.string.section_artist_separators))
                ScreenCard {
                    ArtistSplitSeparatorChips(separatorChips, onEditSeparator, onDeleteSeparator)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(text = stringResource(R.string.add_custom_separator), modifier = Modifier.weight(1f), onClick = onAddSeparator)
                        Button(text = stringResource(R.string.reset_to_default), modifier = Modifier.weight(1f), appearance = ButtonAppearance.Subtle, onClick = onResetSeparators)
                    }
                }
            }
            item(key = "custom_no_split") {
                ItemOuterTitle(stringResource(R.string.section_no_split_artists))
                ScreenCard {
                    ArtistNoSplitChips(uiState, onEditNoSplitArtist, onDeleteNoSplitArtist)
                    Item(
                        text = stringResource(R.string.add_no_split_artist),
                        iconPainter = rememberVectorPainter(LucideIcons.UserPlus),
                        iconColor = PreferenceIconTone.Library.color(),
                        onClick = onAddNoSplitArtist,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ArtistSplitRuleDialogSalt(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    text: String,
    hint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    if (show) SaltConfirmDialog(
        title = title,
        onDismissRequest = onDismiss,
        onConfirm = { onSave(text) },
        cancelText = stringResource(R.string.cancel),
        confirmText = stringResource(R.string.confirm),
        dismissOnConfirm = false,
        leadingAction = if (onDelete != null) {
            {
                SaltDialogButton(
                    text = stringResource(R.string.common_delete),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    appearance = ButtonAppearance.Plain,
                    intent = ButtonIntent.Destructive,
                )
            }
        } else null,
    ) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(state = inputState, hint = hint, modifier = Modifier.focusRequester(focusRequester))
        }
    }
}
