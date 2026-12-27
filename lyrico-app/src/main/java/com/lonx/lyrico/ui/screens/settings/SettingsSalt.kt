@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.scaffoldPageWindowInsets
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.gestures.cupertino.CupertinoOverscrollEffectFactory
import com.lonx.lyrico.ui.components.scaffold.SaltScreen as BasicScreen

@Composable
internal fun SettingsPageSalt(
    initialized: Boolean,
    onBack: () -> Unit,
    title: String,
    listState: LazyListState,
    searchBar: (@Composable () -> Unit)?,
    scope: SettingsItemsScope,
) {
    CompositionLocalProvider(
        LocalIndication provides SaltTheme.configs.indication,
        LocalOverscrollFactory provides CupertinoOverscrollEffectFactory(),
    ) {
        BasicScreen(
            contentPadding = scaffoldPageWindowInsets().asPaddingValues(),
            modifier = Modifier.background(SaltTheme.colors.background),
            title = title,
            actionButton = {
                SaltIconButton(LucideIcons.ArrowLeft, stringResource(R.string.action_back), onBack)
            },
        ) { padding ->
            if (initialized) {
                LazyColumn(
                    state = listState,
                    contentPadding = padding,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (searchBar != null) {
                        item(key = "search") {
                            Box(Modifier.padding(horizontal = SaltTheme.dimens.padding, vertical = 8.dp)) {
                                searchBar()
                            }
                        }
                    }
                    scope.items.forEach { (key, row) -> item(key = key) { row() } }
                }
            }
        }
    }
}

@Composable
internal fun SettingsItemsScope.RuleButtonsSalt(add: Setting, reset: Setting, onAdd: () -> Unit, onReset: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            text = stringResource(add.title),
            modifier = Modifier.weight(1f).then(targetModifier(add)),
            onClick = onAdd,
        )
        Button(
            text = stringResource(reset.title),
            modifier = Modifier.weight(1f).then(targetModifier(reset)),
            appearance = ButtonAppearance.Subtle,
            onClick = onReset,
        )
    }
}
