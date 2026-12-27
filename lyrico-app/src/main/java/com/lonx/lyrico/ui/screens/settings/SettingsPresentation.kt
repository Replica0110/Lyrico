package com.lonx.lyrico.ui.screens.settings

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.preference.SettingsItemsMiuix
import com.lonx.lyrico.ui.components.preference.SettingsItemsSalt
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun SettingsCategoryPage(
    page: Setting,
    target: String?,
    navigator: AppNavigator,
    state: SettingsUiState? = null,
    initialized: Boolean = state?.isInitialized ?: true,
    content: SettingsItemsScope.() -> Unit,
) {
    val engine = LocalUiEngine.current
    var visited by rememberSaveable(target) { mutableStateOf(false) }
    // Resolve once after loading so changing a switch never scrolls the page again.
    val focus = remember(target, initialized) {
        if (!initialized || visited) null else page.resolveTarget(target, state, engine)
    }
    SettingsPage(
        engine = engine,
        initialized = initialized,
        onBack = { navigator.back() },
        title = stringResource(page.title),
        focus = focus,
        onFocused = { visited = true },
        content = content,
    )
}

@Composable
internal fun SettingsPage(
    engine: UiEngine,
    initialized: Boolean,
    onBack: () -> Unit,
    title: String = stringResource(R.string.settings_title),
    focus: SettingFocus? = null,
    onFocused: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    searchBar: (@Composable () -> Unit)? = null,
    content: SettingsItemsScope.() -> Unit,
) {
    val presentation = when (engine) {
        UiEngine.SALT -> SettingsItemsSalt
        UiEngine.MIUIX -> SettingsItemsMiuix
    }
    val scope = SettingsItemsScope(presentation, focus, animateChanges = searchBar != null).apply(content)
    focus?.ShowPrerequisiteHint()
    LaunchedEffect(focus) {
        if (focus != null) {
            val index = scope.items.keys.indexOf(focus.setting.section.name)
            if (index >= 0) focus.show(listState, index, onFocused)
        }
    }
    when (engine) {
        UiEngine.SALT -> SettingsPageSalt(initialized, onBack, title, listState, searchBar, scope)
        UiEngine.MIUIX -> SettingsPageMiuix(initialized, onBack, title, listState, searchBar, scope)
    }
}
