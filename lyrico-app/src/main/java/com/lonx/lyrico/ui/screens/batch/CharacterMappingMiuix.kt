package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.rename.CharacterMappingRule
import com.lonx.lyrico.data.rename.ReplacementCharOption
import com.lonx.lyrico.data.rename.toReplacementOption
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CharacterMappingTopBar(
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit
) {
    MiuixTopAppBar(
        color = Color.Transparent,
        defaultWindowInsetsPadding = false,
        title = stringResource(R.string.configure_character_mapping),
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
            }
        },
        scrollBehavior = scrollBehavior
    )
}

@Composable
internal fun CharacterMappingContentMiuix(
    rules: List<CharacterMappingRule>,
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    onCharacterMappingChanged: (String, String, String?) -> Unit
) {

    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().pageScroll(scrollBehavior),
        contentPadding = contentPadding,
        overscrollEffect = null
    ) {
        items(items = rules, key = { it.id }) { rule ->
            CharacterMappingMiuixRule(rule) { character, replacement ->
                onCharacterMappingChanged(rule.id, character, replacement)
            }
        }
    }
}

@Composable
private fun CharacterMappingMiuixRule(
    rule: CharacterMappingRule,
    onCharacterMappingChanged: (String, String?) -> Unit
) {
    if (rule.charMappings.isEmpty()) {
        MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = stringResource(R.string.no_character_mappings),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        return
    }
    val optionLabels = listOf(stringResource(R.string.replacement_not_selected)) +
        ReplacementCharOption.entries.map { stringResource(it.labelRes) }
    MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp).padding(top = 12.dp)) {
        rule.charMappings.entries.forEach { (character, currentReplacement) ->
            val selectedIndex = currentReplacement.toReplacementOption()?.let {
                ReplacementCharOption.entries.indexOf(it) + 1
            } ?: 0
            MiuixDropdownPreference(
                title = stringResource(R.string.character_to_replace, character),
                summary = stringResource(R.string.character_replacement_selector_subtitle),
                items = optionLabels,
                selectedIndex = selectedIndex,
                onSelectedIndexChange = { index ->
                    onCharacterMappingChanged(
                        character,
                        if (index == 0) null else ReplacementCharOption.entries[index - 1].value
                    )
                }
            )
        }
    }
}
