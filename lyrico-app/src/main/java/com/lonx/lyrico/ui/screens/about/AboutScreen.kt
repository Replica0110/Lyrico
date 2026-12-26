package com.lonx.lyrico.ui.screens.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.App.Companion.OWNER_ID
import com.lonx.lyrico.App.Companion.REPO_NAME
import com.lonx.lyrico.App.Companion.TELEGRAM_GROUP_LINK
import com.lonx.lyrico.BuildConfig
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OpensourceLicenceDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.io.IOException
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "about")
fun AboutScreen(
    navigator: DestinationsNavigator,
    target: String? = null,
) {
    val viewModel: AboutViewModel = koinViewModel()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val scope = rememberCoroutineScope()
    val proActivated by viewModel.proActivated.collectAsStateWithLifecycle()
    val version = "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})"
    val onVersionClick: () -> Unit = {
        scope.launch {
            try {
                when (viewModel.onVersionTap()) {
                    ProVersionTapResult.ACTIVATED -> navigator.navigate(Setting.Pro.direction())
                    ProVersionTapResult.CONFIRM_DEACTIVATION,ProVersionTapResult.NONE -> Unit
                }
            } catch (_: IOException) {
                messages.show(context.getString(R.string.pro_activation_failed), MessageKind.Error)
            }
        }
    }
    val contributors by viewModel.contributors.collectAsStateWithLifecycle()
    val loading by viewModel.loadingContributors.collectAsStateWithLifecycle()
    val error by viewModel.contributorsError.collectAsStateWithLifecycle()

    val errorText = when (val e = error) {
        null -> null
        UiError.LoadFailed -> stringResource(R.string.load_failed)
        is UiError.Message -> e.text
    }
    val projectUrl = "https://github.com/$OWNER_ID/$REPO_NAME"

    when (LocalUiEngine.current) {
        UiEngine.SALT -> AboutPageSalt(
            target = target,
            proActivated = proActivated,
            version = version,
            contributors = contributors,
            loading = loading,
            errorText = errorText,
            onBack = { navigator.popBackStack() },
            onPro = { navigator.navigate(Setting.Pro.direction()) },
            onVersionClick = onVersionClick,
            onProject = { viewModel.openBrowser(context, projectUrl) },
            onTelegram = { viewModel.openBrowser(context, TELEGRAM_GROUP_LINK) },
            onLicences = { navigator.navigate(Setting.Licences.direction()) },
            onContributor = { viewModel.openBrowser(context, it) },
            onRefreshContributors = viewModel::loadContributors,
        )

        UiEngine.MIUIX -> AboutPageMiuix(
            target = target,
            proActivated = proActivated,
            version = version,
            contributors = contributors,
            loading = loading,
            errorText = errorText,
            onBack = { navigator.popBackStack() },
            onPro = { navigator.navigate(Setting.Pro.direction()) },
            onVersionClick = onVersionClick,
            onProject = { viewModel.openBrowser(context, projectUrl) },
            onTelegram = { viewModel.openBrowser(context, TELEGRAM_GROUP_LINK) },
            onLicences = { navigator.navigate(OpensourceLicenceDestination()) },
            onContributor = { viewModel.openBrowser(context, it) },
            onRefreshContributors = viewModel::loadContributors,
        )
    }
}
