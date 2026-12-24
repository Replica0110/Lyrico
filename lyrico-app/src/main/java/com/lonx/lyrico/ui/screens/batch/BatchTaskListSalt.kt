@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.library.illustration.TasksIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.screen.ScreenCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@Composable
internal fun BatchTaskListActions(
    salt: Boolean,
    enabled: Boolean,
    onClear: () -> Unit
) {
    if (!salt) return
    SaltIconButton(
        icon = LucideIcons.Trash,
        label = stringResource(R.string.batch_task_clear_title),
        enabled = enabled,
        tint = if (enabled) SaltTheme.colors.error else SaltTheme.colors.subText,
        onClick = onClear
    )
}

@Composable
internal fun BatchTaskListSaltContent(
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
    LazyColumn(
        modifier = Modifier.fillMaxHeight(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        overscrollEffect = rememberOverscrollEffect()
    ) {
        item {
            val typeLabels = listOf(stringResource(R.string.batch_task_filter_all)) +
                typeItems.map { stringResource(it) }
            val statusLabels = listOf(stringResource(R.string.batch_task_filter_all)) +
                statusItems.map { stringResource(it) }
            ScreenCard {
                SaltDropdownRow(
                    title = stringResource(R.string.batch_task_filter_type),
                    icon = LucideIcons.ListFilter, tone = PreferenceIconTone.Appearance,
                    labels = typeLabels, selectedIndex = selectedTypeIndex, onSelectedIndexChange = onFilterType
                )
                SaltDropdownRow(
                    title = stringResource(R.string.batch_task_filter_status),
                    icon = LucideIcons.ListChecks, tone = PreferenceIconTone.Tools,
                    labels = statusLabels, selectedIndex = selectedStatusIndex, onSelectedIndexChange = onFilterStatus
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
                BatchTaskSaltCard(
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
private fun BatchTaskSaltCard(
    modifier: Modifier,
    task: BatchTaskEntity,
    formattedDate: String,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val isRunning = task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED
    Card(modifier = modifier.padding(horizontal = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(formattedDate, style = SaltTheme.textStyles.main, fontWeight = FontWeight.Medium, color = SaltTheme.colors.text)
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.batch_task_type_label) + stringResource(task.type.labelRes), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                Text(stringResource(R.string.batch_task_status_label) + stringResource(task.status.labelRes), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                if (task.status == BatchTaskStatus.SUCCEEDED || task.status == BatchTaskStatus.FAILED || task.status == BatchTaskStatus.CANCELLED) {
                    Text(stringResource(R.string.batch_match_stat_format, task.successCount, task.failureCount, task.skippedCount), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                } else if (isRunning) {
                    Text("${task.current}/${task.total}", style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                }
                if (task.startedAt != null && task.finishedAt != null) {
                    Text(stringResource(R.string.batch_match_duration_format, (task.finishedAt - task.startedAt) / 1000.0), style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText)
                }
            }
            SaltIconButton(
                icon = if (isRunning) LucideIcons.Close else LucideIcons.Trash,
                label = stringResource(if (isRunning) R.string.action_close else R.string.common_delete),
                onClick = if (isRunning) onCancelClick else onDeleteClick,
                tint = SaltTheme.colors.error, size = 36.dp, iconSize = 20.dp
            )
        }
    }
}
