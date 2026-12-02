@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.rename.CharacterMappingRule
import com.lonx.lyrico.data.rename.ReplacementCharOption
import com.lonx.lyrico.data.rename.toReplacementOption
import com.moriafly.salt.ui.ItemDropdown
import com.moriafly.salt.ui.ItemTip
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun CharacterMappingSaltContent(
    rules: List<CharacterMappingRule>,
    contentPadding: PaddingValues,
    onCharacterMappingChanged: (String, String, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        overscrollEffect = rememberOverscrollEffect()
    ) {
        items(items = rules, key = { it.id }) { rule ->
            val optionLabels = listOf(stringResource(R.string.replacement_not_selected)) +
                ReplacementCharOption.entries.map { stringResource(it.labelRes) }
            if (rule.charMappings.isEmpty()) {
                ScreenCard { ItemTip(stringResource(R.string.no_character_mappings)) }
            } else {
                ScreenCard {
                    rule.charMappings.entries.forEach { (character, currentReplacement) ->
                        val selectedIndex = currentReplacement.toReplacementOption()?.let {
                            ReplacementCharOption.entries.indexOf(it) + 1
                        } ?: 0
                        ItemDropdown(
                            text = stringResource(R.string.character_to_replace, character),
                            sub = stringResource(R.string.character_replacement_selector_subtitle),
                            value = optionLabels[selectedIndex]
                        ) {
                            optionLabels.forEachIndexed { index, label ->
                                PopupMenuItem(text = label, selected = index == selectedIndex, onClick = {
                                    state.dismiss()
                                    onCharacterMappingChanged(
                                        rule.id, character,
                                        if (index == 0) null else ReplacementCharOption.entries[index - 1].value
                                    )
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
