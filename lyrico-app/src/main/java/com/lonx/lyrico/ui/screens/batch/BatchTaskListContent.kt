package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior

@Composable
internal fun BatchTaskListContent(
    salt: Boolean,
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
    if (salt) {
        BatchTaskListSaltContent(
            tasks, contentPadding, topAppBarNestedScrollConnection, selectedTypeIndex, selectedStatusIndex,
            onFilterType, onFilterStatus, onTaskClick, onDelete, onCancel
        )
    } else {
        BatchTaskListContentMiuix(
            scrollBehavior = scrollBehavior,
            tasks = tasks,
            contentPadding = contentPadding,
            topAppBarNestedScrollConnection = topAppBarNestedScrollConnection,
            selectedTypeIndex = selectedTypeIndex,
            selectedStatusIndex = selectedStatusIndex,
            onFilterType = onFilterType,
            onFilterStatus = onFilterStatus,
            onTaskClick = onTaskClick,
            onDelete = onDelete,
            onCancel = onCancel,
        )
    }
}
