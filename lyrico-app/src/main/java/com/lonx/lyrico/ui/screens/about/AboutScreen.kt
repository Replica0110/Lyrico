package com.lonx.lyrico.ui.screens.about

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lonx.lyrico.App.Companion.OWNER_ID
import com.lonx.lyrico.App.Companion.REPO_NAME
import com.lonx.lyrico.App.Companion.TELEGRAM_GROUP_LINK
import com.lonx.lyrico.BuildConfig
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.pro.ProDeactivationDialog
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.update.UpdatePromptEffect
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OpensourceLicenceDestination
import com.ramcosta.composedestinations.generated.destinations.ProDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.io.IOException
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


@Composable
@Destination<RootGraph>(route = "about")
fun AboutScreen(
    navigator: DestinationsNavigator
) {
    val viewModel: AboutViewModel = koinViewModel()
    val checkUpdateEnabled by viewModel.checkUpdateEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proActivated by viewModel.proActivated.collectAsStateWithLifecycle()
    var showDisablePro by rememberSaveable { mutableStateOf(false) }
    val version = "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})"
    val onVersionClick: () -> Unit = {
        scope.launch {
            try {
                when (viewModel.onVersionTap()) {
                    ProVersionTapResult.ACTIVATED -> navigator.navigate(ProDestination())
                    ProVersionTapResult.CONFIRM_DEACTIVATION -> showDisablePro = true
                    ProVersionTapResult.NONE -> Unit
                }
            } catch (_: IOException) {
                Toast.makeText(context, R.string.pro_activation_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val updateEffect by viewModel.updateEffect.collectAsStateWithLifecycle(
        initialValue = UpdatePromptEffect(R.string.about_check_update_default)
    )
    val contributors by viewModel.contributors.collectAsStateWithLifecycle()
    val loading by viewModel.loadingContributors.collectAsStateWithLifecycle()
    val error by viewModel.contributorsError.collectAsStateWithLifecycle()

    val errorText = when (val e = error) {
        null -> null
        UiError.LoadFailed -> stringResource(R.string.load_failed)
        is UiError.Message -> e.text
    }
    val updateSummary = stringResource(
        updateEffect.messageRes,
        *updateEffect.formatArgs.toTypedArray()
    )
    val projectUrl = "https://github.com/$OWNER_ID/$REPO_NAME"

    when (LocalUiEngine.current) {
        UiEngine.SALT -> AboutPageSalt(
            proActivated = proActivated,
            version = version,
            checkUpdateEnabled = checkUpdateEnabled,
            updateSummary = updateSummary,
            contributors = contributors,
            loading = loading,
            errorText = errorText,
            onBack = { navigator.popBackStack() },
            onPro = { navigator.navigate(ProDestination()) },
            onVersionClick = onVersionClick,
            onProject = { viewModel.openBrowser(context, projectUrl) },
            onTelegram = { viewModel.openBrowser(context, TELEGRAM_GROUP_LINK) },
            onLicences = { navigator.navigate(OpensourceLicenceDestination()) },
            onContributor = { viewModel.openBrowser(context, it) },
            onCheckUpdateEnabled = viewModel::setCheckUpdateEnabled,
            onCheckUpdate = viewModel::checkUpdate,
            onRefreshContributors = viewModel::loadContributors,
        )

        UiEngine.MIUIX -> AboutPageMiuix(
            proActivated = proActivated,
            version = version,
            checkUpdateEnabled = checkUpdateEnabled,
            updateSummary = updateSummary,
            contributors = contributors,
            loading = loading,
            errorText = errorText,
            onBack = { navigator.popBackStack() },
            onPro = { navigator.navigate(ProDestination()) },
            onVersionClick = onVersionClick,
            onProject = { viewModel.openBrowser(context, projectUrl) },
            onTelegram = { viewModel.openBrowser(context, TELEGRAM_GROUP_LINK) },
            onLicences = { navigator.navigate(OpensourceLicenceDestination()) },
            onContributor = { viewModel.openBrowser(context, it) },
            onCheckUpdateEnabled = viewModel::setCheckUpdateEnabled,
            onCheckUpdate = viewModel::checkUpdate,
            onRefreshContributors = viewModel::loadContributors,
        )
    }
    ProDeactivationDialog(
        show = showDisablePro,
        onDismissRequest = { showDisablePro = false },
    )
}
