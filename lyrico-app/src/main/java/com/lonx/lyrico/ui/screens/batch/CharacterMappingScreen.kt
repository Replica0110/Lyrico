package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.rename.CharacterMappingRule
import com.lonx.lyrico.data.rename.ReplacementCharOption
import com.lonx.lyrico.data.rename.toReplacementOption
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "character_mapping")
fun CharacterMappingScreen(
    navigator: DestinationsNavigator
) {
    val viewModel: CharacterMappingViewModel = koinViewModel()
    val characterMappingConfig by viewModel.characterMappingConfig.collectAsState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val salt = LocalUiEngine.current == UiEngine.SALT
    val config = characterMappingConfig

    PageScaffold(
        title = stringResource(R.string.configure_character_mapping),
        onBack = { navigator.popBackStack() },
        miuixTopBar = {
            CharacterMappingTopBar(
                scrollBehavior = topAppBarScrollBehavior,
                onBack = { navigator.popBackStack() }
            )
        }
    ) { paddingValues ->
        CharacterMappingContent(
            salt = salt,
            rules = config?.rules.orEmpty(),
            contentPadding = com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding(
                paddingValues, bottomExtra = 12.dp
            ),
            scrollBehavior = topAppBarScrollBehavior,
            onCharacterMappingChanged = viewModel::updateCharacterMappingInRule
        )
    }
}
