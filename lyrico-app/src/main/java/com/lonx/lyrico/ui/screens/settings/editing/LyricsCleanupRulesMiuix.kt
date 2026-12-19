package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun LyricsCleanupRulesMiuix(
    rules: List<String>,
    onBack: () -> Unit,
    onRuleClick: (String) -> Unit,
    onRuleDelete: (String) -> Unit,
    onAdd: () -> Unit,
    onReset: () -> Unit,
) {
    val topBarListState = rememberLazyListState()
    val scrollBehavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    PageScaffold(
        title = stringResource(R.string.non_lyrics_cleanup_rules_title),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = stringResource(R.string.non_lyrics_cleanup_rules_title),
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            state = topBarListState,
            modifier = Modifier.fillMaxHeight().scrollEndHaptic().pageOverscrollMiuix(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
            overscrollEffect = null,
        ) {
            item(key = "rules") {
                SmallTitle(text = stringResource(R.string.non_lyrics_cleanup_rules_section))
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    CleanupRuleChips(rules, onRuleClick, onRuleDelete)
                    Text(
                        text = stringResource(R.string.non_lyrics_cleanup_rules_hint),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(onClick = onAdd, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColorsPrimary()) {
                            Icon(LucideIcons.Plus, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_non_lyrics_cleanup_rule), color = MiuixTheme.colorScheme.onPrimary, style = MiuixTheme.textStyles.button)
                        }
                        Button(onClick = onReset, modifier = Modifier.weight(1f)) {
                            Icon(LucideIcons.RotateCcw, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.reset_to_default), color = MiuixTheme.colorScheme.onSecondaryContainer, style = MiuixTheme.textStyles.button)
                        }
                    }
                }
            }
        }
    }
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
    text: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    MiuixDialog(show = show, title = title, onDismissRequest = onDismiss) {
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
                TextButton(stringResource(R.string.confirm), { onSave(text) }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
