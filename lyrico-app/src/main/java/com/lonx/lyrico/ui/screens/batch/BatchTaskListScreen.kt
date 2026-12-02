package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.BatchTaskDetailDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.koin.androidx.compose.koinViewModel


@Destination<RootGraph>(route = "batch_task_list")
@Composable
fun BatchTaskListScreen(
    navigator: DestinationsNavigator
) {
    val viewModel: BatchTaskListViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var selectedTaskIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteTaskIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val deletableFilteredTaskIds = remember(uiState.filteredTasks) {
        uiState.filteredTasks
            .filterNot { it.status == BatchTaskStatus.RUNNING || it.status == BatchTaskStatus.QUEUED }
            .map { it.taskId }
    }

    LaunchedEffect(uiState.filteredTasks) {
        val visibleIds = uiState.filteredTasks.mapTo(mutableSetOf()) { it.taskId }
        selectedTaskIds = selectedTaskIds.intersect(visibleIds)
    }

    val deleteMessage = if (pendingDeleteTaskIds.size > 1) {
        stringResource(R.string.batch_task_delete_selected_message, pendingDeleteTaskIds.size)
    } else {
        stringResource(R.string.batch_task_delete_message)
    }
    val canClearFinishedTasks = deletableFilteredTaskIds.isNotEmpty()
    val salt = LocalUiEngine.current == UiEngine.SALT
    val topAppBarScrollBehavior = rememberPageScrollBehavior()
    YesNoDialog(
        show = showDeleteDialog,
        title = stringResource(R.string.batch_task_delete_title),
        summary = deleteMessage,
        onDismissRequest = { showDeleteDialog = false },
        onDismissFinished = {
            if (!showDeleteDialog) {
                selectedTaskId = null
                pendingDeleteTaskIds = emptyList()
            }
        },
        onConfirm = {
            if (pendingDeleteTaskIds.isNotEmpty()) {
                viewModel.deleteTasks(pendingDeleteTaskIds)
            } else {
                selectedTaskId?.let(viewModel::deleteTask)
            }
            selectedTaskIds = emptySet()
            showDeleteDialog = false
        },
    )
    YesNoDialog(
        show = showClearDialog,
        title = stringResource(R.string.batch_task_clear_title),
        summary = stringResource(R.string.batch_task_clear_message),
        onDismissRequest = { showClearDialog = false },
        onConfirm = {
            viewModel.deleteTasks(deletableFilteredTaskIds)
            selectedTaskIds = emptySet()
            showClearDialog = false
        },
    )

    PageScaffold(
        title = stringResource(R.string.batch_task_list_title),
        onBack = { navigator.popBackStack() },
        actions = {
            BatchTaskListActions(
                salt = salt,
                enabled = canClearFinishedTasks,
                onClear = { showClearDialog = true }
            )
        },
        miuixTopBar = {
            BatchTaskListTopBar(
                enabled = canClearFinishedTasks,
                scrollBehavior = topAppBarScrollBehavior,
                onBack = { navigator.popBackStack() },
                onClear = { if (canClearFinishedTasks) showClearDialog = true }
            )
        }
    ) { paddingValues ->
        BatchTaskListContent(
            scrollBehavior = topAppBarScrollBehavior,
            salt = salt,
            tasks = uiState.filteredTasks,
            contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
            topAppBarNestedScrollConnection = topAppBarScrollBehavior.nestedScrollConnection,
            selectedTypeIndex = uiState.filterType?.let { type ->
                com.lonx.lyrico.data.batch.BatchTaskType.entries.indexOf(type) + 1
            } ?: 0,
            selectedStatusIndex = uiState.filterStatus?.let { status ->
                BatchTaskStatus.entries.indexOf(status) + 1
            } ?: 0,
            onFilterType = { index ->
                viewModel.setFilterType(
                    if (index == 0) null else com.lonx.lyrico.data.batch.BatchTaskType.entries[index - 1]
                )
            },
            onFilterStatus = { index ->
                viewModel.setFilterStatus(
                    if (index == 0) null else BatchTaskStatus.entries[index - 1]
                )
            },
            onTaskClick = { navigator.navigate(com.ramcosta.composedestinations.generated.destinations.BatchTaskDetailDestination(it.taskId)) },
            onDelete = {
                selectedTaskId = it.taskId
                pendingDeleteTaskIds = emptyList()
                showDeleteDialog = true
            },
            onCancel = { viewModel.cancelTask(it.taskId) }
        )
    }
}
