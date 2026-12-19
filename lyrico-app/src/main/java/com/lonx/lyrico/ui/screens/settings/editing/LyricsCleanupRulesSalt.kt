@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun LyricsCleanupRulesSalt(
    rules: List<String>,
    onBack: () -> Unit,
    onRuleClick: (String) -> Unit,
    onRuleDelete: (String) -> Unit,
    onAdd: () -> Unit,
    onReset: () -> Unit,
) {
    PageScaffold(title = stringResource(R.string.non_lyrics_cleanup_rules_title), onBack = onBack) { paddingValues ->
        LyricsCleanupRulesSaltList(paddingValues, rules, onRuleClick, onRuleDelete, onAdd, onReset)
    }
}

@Composable
private fun LyricsCleanupRulesSaltList(
    paddingValues: PaddingValues,
    rules: List<String>,
    onRuleClick: (String) -> Unit,
    onRuleDelete: (String) -> Unit,
    onAdd: () -> Unit,
    onReset: () -> Unit,
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier.fillMaxHeight(),
        contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
        overscrollEffect = rememberOverscrollEffect(),
    ) {
        item(key = "rules") {
            ItemOuterTitle(text = stringResource(R.string.non_lyrics_cleanup_rules_section))
            ScreenCard {
                CleanupRuleChips(rules, onRuleClick, onRuleDelete)
                Text(
                    text = stringResource(R.string.non_lyrics_cleanup_rules_hint),
                    color = SaltTheme.colors.subText,
                    style = SaltTheme.textStyles.sub,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(onClick = onAdd, text = stringResource(R.string.add_non_lyrics_cleanup_rule), modifier = Modifier.weight(1f))
                    Button(onClick = onReset, text = stringResource(R.string.reset_to_default), modifier = Modifier.weight(1f), appearance = ButtonAppearance.Subtle)
                }
            }
        }
    }
}

@Composable
internal fun CleanupRuleInputDialogSalt(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    text: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    SaltConfirmDialog(
        show = show, title = title, onDismissRequest = onDismiss, onConfirm = { onSave(text) },
        cancelText = stringResource(R.string.cancel), confirmText = stringResource(R.string.confirm),
        dismissOnConfirm = false,
    ) {
        RoundedColumn(paddingValues = PaddingValues(0.dp)) {
            SaltTextInput(
                state = inputState,
                modifier = dialogInputFocusModifier(inputState, show),
                hint = stringResource(R.string.non_lyrics_cleanup_rule_input_hint),
                hintMaxLines = 3,
                error = errorMessage,
            )
        }
    }
}
