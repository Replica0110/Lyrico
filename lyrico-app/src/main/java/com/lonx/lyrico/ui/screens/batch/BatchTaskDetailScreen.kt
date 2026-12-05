package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.EditMetadataDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf


enum class TaskDetailTab(val labelRes: Int) {
    SUCCEEDED(R.string.batch_task_status_succeeded),
    FAILED(R.string.batch_task_status_failed),
    SKIPPED(R.string.batch_task_status_skipped)
}

@Destination<RootGraph>(route = "batch_task_detail")
@Composable
fun BatchTaskDetailScreen(
    taskId: String,
    navigator: DestinationsNavigator
) {
    val viewModel: BatchTaskDetailViewModel = koinViewModel { parametersOf(taskId) }
    val task by viewModel.task.collectAsState()
    val items by viewModel.items.collectAsState()
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    val tabs = remember { TaskDetailTab.entries }
    val tabLabels = tabs.map { stringResource(it.labelRes) }
    val salt = LocalUiEngine.current == UiEngine.SALT
    val currentTask = task

    PageScaffold(
        title = stringResource(R.string.batch_task_detail_title),
        onBack = { navigator.popBackStack() },
        actions = {
            BatchTaskDetailActions(salt, currentTask, viewModel::cancelTask)
        },
        miuixTopBar = {
            BatchTaskDetailTopBar(
                task = currentTask,
                scrollBehavior = topAppBarScrollBehavior,
                onBack = { navigator.popBackStack() },
                onCancel = viewModel::cancelTask
            )
        }
    ) { paddingValues ->
        BatchTaskDetailContent(
            salt = salt,
            task = currentTask,
            items = items,
            tabs = tabs,
            tabLabels = tabLabels,
            paddingValues = paddingValues,
            scrollBehavior = topAppBarScrollBehavior,
            onItemClick = { navigator.navigate(EditMetadataDestination(it.songUri)) }
        )
    }
}
