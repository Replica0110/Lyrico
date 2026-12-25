package com.lonx.lyrico.ui.screens.settings.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.data.song.search.SearchSourceTabStyle
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.roundToInt


@Composable
@Destination<RootGraph>(route = "settings_search")
fun SearchSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val settingsViewModel = settingsViewModelWithEvents()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val searchSourceTabStyle = settingsUiState.searchSourceTabStyle
    val selectedSearchSourceTabStyleIndex = SearchSourceTabStyle.entries.indexOf(searchSourceTabStyle).coerceAtLeast(0)
    val showAllSearchResultFields = settingsUiState.showAllSearchResultFields
    val searchPageSize = settingsUiState.searchPageSize
    val minSearchSize = 1
    val maxSearchSize = 20
    val tempSearchPageSize = remember(searchPageSize) { mutableIntStateOf(searchPageSize) }

    SettingsCategoryPage(Setting.Search, target, navigator, settingsUiState) {
        section(SettingsSection.Sources) {
            Link(Setting.Plugins, navigator)
            Choice(
                Setting.SourceTabs,
                selectedIndex = selectedSearchSourceTabStyleIndex,
                onSelectedIndexChange = { index ->
                    settingsViewModel.setSearchSourceTabStyle(
                        SearchSourceTabStyle.entries[index]
                    )
                }
            )
        }
        section(SettingsSection.Results) {
            Range(
                Setting.SearchLimit,
                valueText = tempSearchPageSize.intValue.toString(),
                valueRange = minSearchSize.toFloat()..maxSearchSize.toFloat(),
                steps = maxSearchSize - minSearchSize - 1,
                value = tempSearchPageSize.intValue.toFloat(),
                onValueChange = { tempSearchPageSize.intValue = it.roundToInt() },
                onValueChangeFinished = {
                    settingsViewModel.setSearchPageSize(tempSearchPageSize.intValue)
                }
            )
            Toggle(
                Setting.AllFields,
                checked = showAllSearchResultFields,
                onCheckedChange = settingsViewModel::setShowAllSearchResultFields
            )
        }
    }
}
