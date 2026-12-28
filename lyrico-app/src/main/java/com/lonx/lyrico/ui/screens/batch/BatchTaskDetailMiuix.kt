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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.LocalGlassTopBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.icons.GlassIcons
import com.lonx.lyrico.ui.components.icons.TopBarIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.ListIllustration
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun BatchTaskDetailTopBar(
    task: BatchTaskEntity?,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onCancel: () -> Unit
) {
    MiuixTopAppBar(
        title = stringResource(R.string.batch_task_detail_title),
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(TopBarIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
            }
        },
        actions = {
            if (task != null && (task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED)) {
                MiuixTopBarIconButton(onClick = onCancel) {
                    Icon(
                        painter = if (LocalGlassTopBar.current) rememberVectorPainter(GlassIcons.Close1)
                        else painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                        contentDescription = stringResource(R.string.action_close),
                        tint = MiuixTheme.colorScheme.error
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior
    )
}

@Composable
internal fun BatchTaskDetailContentMiuix(
    task: BatchTaskEntity?,
    items: List<BatchTaskItemEntity>,
    lyricsOperation: LyricsOperation?,
    tabs: List<TaskDetailTab>,
    tabLabels: List<String>,
    paddingValues: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    onItemClick: (BatchTaskItemEntity) -> Unit
) {

    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues))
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
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)
            ) {
                BasicComponent(
                    title = stringResource(R.string.batch_task_detail_progress, it.current, it.total),
                    summary = summary
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)
        ) {
            TabRowWithContour(
                tabs = tabLabels,
                selectedTabIndex = pagerState.currentPage,
                onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
            )
        }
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
            val listState = rememberLazyListState()
            BindMiuixTopBarScrollState(scrollBehavior, active = pageIndex == pagerState.currentPage) { listState.canScrollBackward }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxHeight()
                    .scrollEndHaptic().pageOverscrollMiuix(scrollBehavior, active = pageIndex == pagerState.currentPage)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null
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
                            ArrowPreference(
                                title = item.fileName,
                                summary = item.detailSummary(LocalResources.current, lyricsOperation),
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}
