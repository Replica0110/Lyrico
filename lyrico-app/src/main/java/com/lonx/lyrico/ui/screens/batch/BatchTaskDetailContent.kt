package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsFormatConfig
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import kotlinx.serialization.json.Json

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
    // 历史任务的歌词整理操作共用同一条“内容未变”记录，按任务配置区分具体原因。
    val lyricsOperation = remember(task?.type, task?.configJson) {
        if (task?.type == BatchTaskType.CONVERT_LYRICS_FORMAT) {
            task.configJson?.let { raw ->
                runCatching { Json.decodeFromString<LyricsFormatConfig>(raw).operation }.getOrNull()
            }
        } else null
    }
    if (salt) {
        BatchTaskDetailSaltContent(task, items, lyricsOperation, tabs, tabLabels, paddingValues, onItemClick)
    } else {
        BatchTaskDetailContentMiuix(
            task = task,
            items = items,
            lyricsOperation = lyricsOperation,
            tabs = tabs,
            tabLabels = tabLabels,
            paddingValues = paddingValues,
            scrollBehavior = scrollBehavior,
            onItemClick = onItemClick,
        )
    }
}
