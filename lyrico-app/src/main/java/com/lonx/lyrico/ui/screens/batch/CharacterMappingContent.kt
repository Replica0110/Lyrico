package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.rename.CharacterMappingRule
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior

@Composable
internal fun CharacterMappingContent(
    salt: Boolean,
    rules: List<CharacterMappingRule>,
    contentPadding: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    onCharacterMappingChanged: (String, String, String?) -> Unit
) {
    if (salt) {
        CharacterMappingSaltContent(rules, contentPadding, onCharacterMappingChanged)
    } else {
        CharacterMappingContentMiuix(
            rules = rules,
            contentPadding = contentPadding,
            scrollBehavior = scrollBehavior,
            onCharacterMappingChanged = onCharacterMappingChanged,
        )
    }
}
