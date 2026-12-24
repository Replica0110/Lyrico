@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ListIllustration
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.screen.ScreenCard
import kotlinx.coroutines.launch


@Composable
internal fun BatchTaskDetailActions(
    salt: Boolean,
    task: BatchTaskEntity?,
    onCancel: () -> Unit
) {
    if (!salt) return
    if (task != null && (task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED)) {
        SaltIconButton(
            icon = LucideIcons.Close,
            label = stringResource(R.string.action_close),
            onClick = onCancel,
            tint = SaltTheme.colors.error
        )
    }
}

@Composable
internal fun BatchTaskDetailSaltContent(
    task: BatchTaskEntity?,
    items: List<BatchTaskItemEntity>,
    lyricsOperation: LyricsOperation?,
    tabs: List<TaskDetailTab>,
    tabLabels: List<String>,
    paddingValues: PaddingValues,
    onItemClick: (BatchTaskItemEntity) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier.fillMaxSize().padding(scaffoldContentPadding(paddingValues))
    ) {
        task?.let {
            val summary = buildString {
                append("${stringResource(it.type.labelRes)} / ${stringResource(it.status.labelRes)}")
                append("\n")
                append(stringResource(R.string.batch_match_stat_format, it.successCount, it.failureCount, it.skippedCount))
                if (it.startedAt != null && it.finishedAt != null) {
                    append("\n")
                    append(stringResource(R.string.batch_match_duration_format, (it.finishedAt - it.startedAt) / 1000.0))
                }
            }
            ScreenCard(modifier = Modifier.padding(bottom = 12.dp)) {
                ItemValue(
                    text = stringResource(R.string.batch_task_detail_progress, it.current, it.total),
                    sub = summary
                )
            }
        }
        AppTabs(
            tabs = tabLabels,
            selectedIndex = pagerState.currentPage,
            onSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
        )
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
            key = { index -> tabs[index].name }
        ) { pageIndex ->
            val currentTab = tabs[pageIndex]
            val filteredItems = remember(items, currentTab) {
                when (currentTab) {
                    TaskDetailTab.SUCCEEDED -> items.filter { it.status == BatchTaskStatus.SUCCEEDED }
                    TaskDetailTab.FAILED -> items.filter { it.status == BatchTaskStatus.FAILED }
                    TaskDetailTab.SKIPPED -> items.filter { it.status == BatchTaskStatus.SKIPPED }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = rememberOverscrollEffect()
            ) {
                if (filteredItems.isEmpty()) {
                    item {
                        IllustratedEmptyState(
                            illustration = { ListIllustration(it) },
                            title = stringResource(R.string.batch_task_detail_no_records),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    items(items = filteredItems, key = { it.itemId }) { item ->
                        Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                            Item(
                                onClick = { onItemClick(item) },
                                text = item.fileName,
                                sub = item.detailSummary(LocalResources.current, lyricsOperation)
                            )
                        }
                    }
                }
            }
        }
    }
}
