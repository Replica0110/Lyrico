package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior

@Composable
internal fun BatchTaskDetailContent(
    salt: Boolean,
    task: BatchTaskEntity?,
    items: List<BatchTaskItemEntity>,
    tabs: List<TaskDetailTab>,
    tabLabels: List<String>,
    paddingValues: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    onItemClick: (BatchTaskItemEntity) -> Unit
) {
    if (salt) {
        BatchTaskDetailSaltContent(task, items, tabs, tabLabels, paddingValues, onItemClick)
    } else {
        BatchTaskDetailContentMiuix(
            task = task,
            items = items,
            tabs = tabs,
            tabLabels = tabLabels,
            paddingValues = paddingValues,
            scrollBehavior = scrollBehavior,
            onItemClick = onItemClick,
        )
    }
}
