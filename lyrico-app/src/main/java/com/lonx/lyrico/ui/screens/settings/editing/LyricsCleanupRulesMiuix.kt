package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun CleanupHintMiuix() {
    Text(
        text = stringResource(R.string.non_lyrics_cleanup_rules_hint),
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
internal fun CleanupRuleChips(
    rules: List<String>,
    onRuleClick: (String) -> Unit,
    onRuleDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChipGrid(modifier = modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        rules.forEach { rule -> ManagedChip(text = rule, onClick = { onRuleClick(rule) }, onDelete = { onRuleDelete(rule) }) }
    }
}

@Composable
internal fun CleanupRuleInputDialogMiuix(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: () -> Unit,
) {
    MiuixDialog(show = show, title = title, onDismissRequest = onDismiss, onDismissFinished = onDismissFinished) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = inputState,
                label = stringResource(R.string.non_lyrics_cleanup_rule_input_hint),
                useLabelAsPlaceholder = true,
                modifier = Modifier.fillMaxWidth().then(dialogInputFocusModifier(inputState, show)),
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            if (errorMessage != null) {
                Spacer(Modifier.height(6.dp))
                Text(errorMessage, color = MiuixTheme.colorScheme.error, fontSize = MiuixTheme.textStyles.footnote1.fontSize)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                TextButton(stringResource(R.string.confirm), onSave, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
