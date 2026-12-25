package com.lonx.lyrico.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.SearchBar
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.SearchIllustration
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.drop

@Composable
@Destination<RootGraph>(route = "settings")
fun SettingsScreen(navigator: DestinationsNavigator) {
    val uriHandler = LocalUriHandler.current
    val settingsViewModel = settingsViewModelWithEvents()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val input = rememberTextFieldState()
    val proActivated by settingsViewModel.proActivated.collectAsStateWithLifecycle(initialValue = false)
    SettingsHome(input, proActivated, onBack = { navigator.popBackStack() }) { setting, target ->
        when (setting) {
            Setting.Guide -> uriHandler.openUri("https://replica0110.github.io/Lyrico/guide/")
            Setting.Storage -> {
                val query = input.text.toString()
                settingsViewModel.prepareCache {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && input.text.toString() == query) {
                        navigator.navigate(setting.direction())
                    }
                }
            }
            else -> navigator.navigate(setting.direction(target))
        }
    }
}

@Composable
internal fun SettingsHome(
    input: TextFieldState,
    proActivated: Boolean,
    onBack: () -> Unit,
    onOpen: (Setting, String?) -> Unit,
) {
    val engine = LocalUiEngine.current
    val resources = LocalResources.current
    val query = input.text.toString()
    val list = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val search = remember(engine, LocalConfiguration.current, proActivated) {
        lazy(LazyThreadSafetyMode.NONE) {
            SettingsSearch(resources, engine, proActivated = proActivated)
        }
    }
    val groups = remember(search, query) {
        if (query.isBlank()) emptyMap() else search.value.findGrouped(query)
    }

    fun back() {
        focusManager.clearFocus()
        if (query.isNotEmpty()) input.clearText() else onBack()
    }

    fun open(setting: Setting, target: String? = null) {
        focusManager.clearFocus()
        onOpen(setting, target)
    }

    BackHandler(enabled = query.isNotEmpty(), onBack = ::back)
    LaunchedEffect(input) {
        // Keep the restored scroll position on return. Only new edits reset the results.
        snapshotFlow { input.text.toString() }.drop(1).collect { list.scrollToItem(0) }
    }
    SettingsPage(
        engine = engine,
        initialized = true,
        onBack = ::back,
        listState = list,
        searchBar = {
            SearchBar(
                state = input,
                placeholder = stringResource(R.string.search_settings),
                onSearch = { focusManager.clearFocus() },
            )
        },
    ) {
        when {
            query.isBlank() -> {
                SettingsSection.entries.filter { it.page == null }.forEach { group ->
                    section(group) {
                        Setting.entries.filter { it.section == group }.forEach { setting ->
                            Action(setting, onClick = { open(setting) })
                        }
                    }
                }
            }
            groups.isEmpty() -> item("empty") {
                IllustratedEmptyState(
                    title = stringResource(R.string.search_empty),
                    modifier = Modifier.padding(vertical = 32.dp),
                ) { SearchIllustration(it) }
            }
            else -> groups.forEach { (group, results) ->
                item("results/$group") {
                    Group {
                        results.forEach { result ->
                            key(result.setting, result.target) {
                                Action(
                                    title = result.title,
                                    summary = result.path,
                                    icon = result.icon(),
                                    tone = result.tone,
                                    onClick = { open(result.setting, result.target) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
