package com.lonx.lyrico.ui.screens.plugin

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.plugin.isSatisfied
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.i18n.PluginLocales
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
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
    val configuration = LocalConfiguration.current
    val requiredMessage = stringResource(R.string.source_config_required_error)

    LaunchedEffect(pluginId, configuration) {
        PluginLocales.update(configuration)
        viewModel.load(pluginId)
    }
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) {
            Toast.makeText(context, R.string.source_config_saved, Toast.LENGTH_SHORT).show()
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
