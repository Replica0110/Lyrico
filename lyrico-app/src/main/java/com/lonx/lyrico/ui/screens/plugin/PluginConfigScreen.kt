package com.lonx.lyrico.ui.screens.plugin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.isSatisfied
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.i18n.PluginLocales
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "plugin_config")
fun PluginConfigScreen(pluginId: String, navigator: DestinationsNavigator) {
    val viewModel: SearchSourceConfigViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val configuration = LocalConfiguration.current
    val requiredMessage = stringResource(R.string.source_config_required_error)

    LaunchedEffect(pluginId, configuration) {
        PluginLocales.update(configuration)
        viewModel.load(pluginId)
    }
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) {
            messages.show(context.getString(R.string.source_config_saved), MessageKind.Success)
            viewModel.consumeSaved()
        }
    }
    val title = uiState.title.ifBlank { stringResource(R.string.plugin_config_title) }
    val hasConfigContent by remember {
        derivedStateOf {
            uiState.errorMessage == null && !uiState.isLoading &&
                uiState.configFields.any { it.dependency.isSatisfied(uiState.values) }
        }
    }
    val onSave: () -> Unit = { viewModel.save(requiredMessage); Unit }
    val onBack: () -> Unit = { navigator.navigateUp(); Unit }
    if (LocalUiEngine.current == UiEngine.SALT) {
        PluginConfigSalt(
            title = title,
            uiState = uiState,
            hasConfigContent = hasConfigContent,
            onSave = onSave,
            onBack = onBack,
            onValueChange = viewModel::updateValue
        )
    } else {
        PluginConfigMiuix(
            title = title,
            uiState = uiState,
            hasConfigContent = hasConfigContent,
            onSave = onSave,
            onBack = onBack,
            onValueChange = viewModel::updateValue
        )
    }
}
