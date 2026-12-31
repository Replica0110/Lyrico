package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsViewModel
import com.lonx.lyrico.ui.screens.settings.RuleGroup
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.ruleSection
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun ArtistSplitSettingsScreen(navigator: AppNavigator, target: String? = null) {
    val viewModel: ArtistSplitSettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages = LocalTopMessages.current

    if (uiState.rebuildFailed) {
        val message = stringResource(R.string.artist_index_rebuild_failed)
        LaunchedEffect(Unit) {
            messages.show(message, MessageKind.Error)
            viewModel.clearRebuildFailed()
        }
    }
    if (uiState.rebuildCompleted) {
        val message = stringResource(R.string.artist_index_rebuild_complete)
        LaunchedEffect(Unit) {
            messages.show(message, MessageKind.Success)
            viewModel.clearRebuildCompleted()
        }
    }

    SettingsCategoryPage(Setting.ArtistSplit, target, navigator, initialized = uiState.initialized) {
        section(SettingsSection.ArtistGrouping) {
            Toggle(Setting.EnableArtistSplit, checked = uiState.config.enabled, onCheckedChange = viewModel::setEnabled)
            Action(
                Setting.RebuildArtistIndex,
                title = stringResource(
                    if (uiState.hasPendingIndexRebuild) R.string.rebuild_artist_index_now else Setting.RebuildArtistIndex.title
                ),
                summary = when {
                    uiState.isRebuildingIndex -> stringResource(R.string.artist_index_rebuilding)
                    uiState.hasPendingIndexRebuild -> stringResource(R.string.artist_index_rebuild_pending)
                    else -> null
                },
                value = if (!uiState.isRebuildingIndex && !uiState.hasPendingIndexRebuild) {
                    stringResource(R.string.artist_index_current)
                } else null,
                enabled = !uiState.isRebuildingIndex,
                onClick = viewModel::rebuildArtistIndex,
            )
        }
        ruleSection(RuleGroup.Separators, uiState.config.separators, viewModel::updateSeparators)
        ruleSection(RuleGroup.NoSplitArtists, uiState.config.noSplitArtists, viewModel::updateNoSplitArtists)
    }
}
