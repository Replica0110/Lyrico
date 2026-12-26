package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.SettingsViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "lyrics_cleanup_rules")
fun LyricsCleanupRulesScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: SettingsViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var addingRule by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<String?>(null) }
    var deletingRule by remember { mutableStateOf<String?>(null) }
    val onAdd = { addingRule = true }
    val onRuleClick: (String) -> Unit = { editingRule = it }
    val onRuleDelete: (String) -> Unit = { deletingRule = it }

    SettingsCategoryPage(Setting.Cleanup, target, navigator, uiState) {
        section(SettingsSection.Rules) {
            CleanupRuleChips(uiState.lyricsTagLineKeywords, onRuleClick, onRuleDelete)
            if (LocalUiEngine.current == UiEngine.SALT) CleanupHintSalt() else CleanupHintMiuix()
            RuleButtons(Setting.AddRule, Setting.ResetRules, onAdd, viewModel::resetNonLyricsContentRules)
        }
    }

    CleanupRuleInputDialog(
        show = addingRule,
        title = stringResource(R.string.add_non_lyrics_cleanup_rule),
        initialValue = "",
        onDismiss = { addingRule = false },
        onSave = viewModel::addNonLyricsContentRule,
    )
    CleanupRuleInputDialog(
        show = editingRule != null,
        title = stringResource(R.string.edit_non_lyrics_cleanup_rule),
        initialValue = editingRule.orEmpty(),
        onDismiss = { editingRule = null },
        onSave = { value -> editingRule?.let { viewModel.updateNonLyricsContentRule(it, value) } == true },
    )
    YesNoDialog(
        show = deletingRule != null,
        title = stringResource(R.string.non_lyrics_cleanup_delete_rule_title),
        summary = stringResource(R.string.non_lyrics_cleanup_delete_rule_message, deletingRule.orEmpty()),
        confirmText = stringResource(R.string.common_delete),
        onDismissRequest = { deletingRule = null },
        onConfirm = { deletingRule?.let(viewModel::removeNonLyricsContentRule); deletingRule = null },
    )
}
