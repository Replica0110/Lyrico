package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.library.illustration.TasksIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun BatchTaskListTopBar(
    enabled: Boolean,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    MiuixTopAppBar(
        color = Color.Transparent,
        defaultWindowInsetsPadding = false,
        title = stringResource(R.string.batch_task_list_title),
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
            }
        },
        actions = {
            MiuixTopBarIconButton(enabled = enabled, onClick = onClear) {
                Icon(
                    LucideIcons.Trash,
                    contentDescription = stringResource(R.string.batch_task_clear_title),
                    tint = if (enabled) MiuixTheme.colorScheme.error
                    else MiuixTheme.colorScheme.onSurfaceVariantActions
                )
            }
        },
        scrollBehavior = scrollBehavior
    )
}

@Composable
internal fun BatchTaskListContentMiuix(
    scrollBehavior: PageScrollBehavior,
    tasks: List<BatchTaskEntity>,
    contentPadding: PaddingValues,
    topAppBarNestedScrollConnection: NestedScrollConnection,
    selectedTypeIndex: Int,
    selectedStatusIndex: Int,
    onFilterType: (Int) -> Unit,
    onFilterStatus: (Int) -> Unit,
    onTaskClick: (BatchTaskEntity) -> Unit,
    onDelete: (BatchTaskEntity) -> Unit,
    onCancel: (BatchTaskEntity) -> Unit
) {

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val typeItems = remember { BatchTaskType.entries.map { it.labelRes } }
    val statusItems = remember { BatchTaskStatus.entries.map { it.labelRes } }
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxHeight()
            .scrollEndHaptic()
            .pageOverscrollMiuix(scrollBehavior)
            .nestedScroll(topAppBarNestedScrollConnection),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        overscrollEffect = null
    ) {
        item {
            val typeLabels = listOf(stringResource(R.string.batch_task_filter_all)) +
                typeItems.map { stringResource(it) }
            val statusLabels = listOf(stringResource(R.string.batch_task_filter_all)) +
                statusItems.map { stringResource(it) }
            MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                MiuixDropdownPreference(
                    startAction = { PreferenceIcon(LucideIcons.ListFilter, PreferenceIconTone.Appearance) },
                    title = stringResource(R.string.batch_task_filter_type),
                    items = typeLabels,
                    selectedIndex = selectedTypeIndex,
                    onSelectedIndexChange = onFilterType
                )
                MiuixDropdownPreference(
                    startAction = { PreferenceIcon(LucideIcons.ListChecks, PreferenceIconTone.Tools) },
                    title = stringResource(R.string.batch_task_filter_status),
                    items = statusLabels,
                    selectedIndex = selectedStatusIndex,
                    onSelectedIndexChange = onFilterStatus
                )
            }
        }
        if (tasks.isEmpty()) {
            item {
                IllustratedEmptyState(
                    illustration = { TasksIllustration(it) },
                    title = stringResource(R.string.batch_task_no_tasks),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(items = tasks, key = { it.taskId }) { task ->
                BatchTaskMiuixCard(
                    modifier = Modifier.animateItem(),
                    task = task,
                    formattedDate = dateFormat.format(Date(task.createdAt)),
                    onClick = { onTaskClick(task) },
                    onDeleteClick = { onDelete(task) },
                    onCancelClick = { onCancel(task) }
                )
            }
        }
    }
}

@Composable
private fun BatchTaskMiuixCard(
    modifier: Modifier,
    task: BatchTaskEntity,
    formattedDate: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val isRunning = task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED
    MiuixListCard(modifier = modifier.padding(horizontal = 12.dp)) {
        BasicComponent(
            onClick = onClick,
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            endActions = {
                MiuixTopBarIconButton(onClick = if (isRunning) onCancelClick else onDeleteClick) {
                    if (isRunning) {
                        Icon(
                            painter = painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                            contentDescription = stringResource(R.string.action_close),
                            tint = MiuixTheme.colorScheme.error
                        )
                    } else {
                        Icon(
                            LucideIcons.Trash,
                            contentDescription = stringResource(R.string.common_delete),
                            tint = MiuixTheme.colorScheme.error
                        )
                    }
                }
            }
        ) {
            Text(formattedDate, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.batch_task_type_label) + stringResource(task.type.labelRes), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.batch_task_status_label) + stringResource(task.status.labelRes), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
            if (task.status == BatchTaskStatus.SUCCEEDED || task.status == BatchTaskStatus.FAILED || task.status == BatchTaskStatus.CANCELLED) {
                Text(stringResource(R.string.batch_match_stat_format, task.successCount, task.failureCount, task.skippedCount), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            } else if (isRunning) {
                Text("${task.current}/${task.total}", style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            }
            if (task.startedAt != null && task.finishedAt != null) {
                androidx.compose.foundation.layout.Spacer(Modifier.height(2.dp))
                Text(stringResource(R.string.batch_match_duration_format, (task.finishedAt - task.startedAt) / 1000.0), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            }
        }
    }
}
