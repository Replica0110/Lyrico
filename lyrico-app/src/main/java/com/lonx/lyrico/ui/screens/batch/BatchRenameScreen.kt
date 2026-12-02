package com.lonx.lyrico.ui.screens.batch

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.rename.RenamePreview
import com.lonx.lyrico.domain.rename.TagField
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldBottomPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.lonx.lyrico.ui.components.sheet.SheetStatisticsRow
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.CharacterMappingDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


private enum class BatchRenameTab(val labelRes: Int) {
    Config(R.string.batch_rename_tab_config),
    Preview(R.string.batch_rename_tab_preview)
}

@Composable
@Destination<RootGraph>(route = "batch_rename")
fun BatchRenameScreen(
    navigator: DestinationsNavigator
) {
    val viewModel: BatchRenameViewModel = koinViewModel()
    val renameFormat by viewModel.renameFormat.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val showDropdowns = remember { mutableStateOf(false) }
    val tabs = remember { BatchRenameTab.entries }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val salt = LocalUiEngine.current == UiEngine.SALT
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    var showPlaceholderInfo by remember { mutableStateOf(false) }
    val tabLabels = tabs.map { tab ->
        when (tab) {
            BatchRenameTab.Config -> stringResource(tab.labelRes)
            BatchRenameTab.Preview -> stringResource(tab.labelRes, uiState.previews.size)
        }
    }

    PageScaffold(
        title = stringResource(R.string.batch_rename_title),
        onBack = { if (!uiState.isRenamingInProgress) navigator.popBackStack() },
        actions = {
            if (salt) BatchRenameSaltActions(
                enabled = !uiState.isRenamingInProgress,
                onCharacterMapping = { navigator.navigate(CharacterMappingDestination) }
            ) else BatchRenameMiuixActions(
                enabled = !uiState.isRenamingInProgress,
                onCharacterMapping = { navigator.navigate(CharacterMappingDestination) }
            )
        },
        miuixTopBar = {
            BatchRenameTopBar(
                enabled = !uiState.isRenamingInProgress,
                scrollBehavior = topAppBarScrollBehavior,
                onBack = { if (!uiState.isRenamingInProgress) navigator.popBackStack() },
                onCharacterMapping = {
                    if (!uiState.isRenamingInProgress) navigator.navigate(CharacterMappingDestination)
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues))
        ) {
                if (salt) BatchRenameSaltTabs(
                    labels = tabLabels,
                    selectedIndex = pagerState.currentPage,
                    onSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
                ) else BatchRenameMiuixTabs(
                    labels = tabLabels,
                    selectedIndex = pagerState.currentPage,
                    onSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { index -> tabs[index].name }
                ) { page ->
                    when (tabs[page]) {
                        BatchRenameTab.Config -> if (salt) BatchRenameSaltConfigTab(
                            bottomPadding = scaffoldBottomPadding(paddingValues),
                            renameFormat = renameFormat,
                            uiState = uiState,
                            showDropdowns = showDropdowns.value,
                            onDropdownVisibleChange = { showDropdowns.value = it },
                            showPlaceholderInfo = showPlaceholderInfo,
                            onShowPlaceholderInfoChange = { showPlaceholderInfo = it },
                            onFormatChange = viewModel::saveFormat,
                            onExecuteRename = viewModel::executeRename,
                            errorMessage = uiState.errorMessage?.asString(context)
                        ) else BatchRenameConfigTab(
                            active = page == pagerState.currentPage,
                            bottomPadding = scaffoldBottomPadding(paddingValues),
                            scrollBehavior = topAppBarScrollBehavior,
                            renameFormat = renameFormat,
                            uiState = uiState,
                            showDropdowns = showDropdowns.value,
                            onDropdownVisibleChange = { showDropdowns.value = it },
                            showPlaceholderInfo = showPlaceholderInfo,
                            onShowPlaceholderInfoChange = { showPlaceholderInfo = it },
                            onFormatChange = viewModel::saveFormat,
                            onExecuteRename = viewModel::executeRename,
                            errorMessage = uiState.errorMessage?.asString(context)
                        )
                        BatchRenameTab.Preview -> if (salt) BatchRenameSaltPreviewTab(
                            bottomPadding = scaffoldBottomPadding(paddingValues),
                            uiState = uiState
                        ) else BatchRenamePreviewTab(
                            active = page == pagerState.currentPage,
                            bottomPadding = scaffoldBottomPadding(paddingValues),
                            scrollBehavior = topAppBarScrollBehavior,
                            uiState = uiState
                        )
                    }
                }
        }
    }
    if (salt) {
        BatchRenameSaltProgressSheet(uiState, viewModel::closeRenameDialog, viewModel::abortRename)
    } else {
        BatchRenameProgressSheet(uiState, viewModel::closeRenameDialog, viewModel::abortRename)
    }
}

internal val com.lonx.lyrico.domain.rename.RenamePreview.renameKey: String
    get() = "$originalPath\n$newPath"
