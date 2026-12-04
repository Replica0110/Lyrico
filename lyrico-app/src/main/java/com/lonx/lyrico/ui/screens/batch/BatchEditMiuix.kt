package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldBottomPadding
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BatchEditTopBar(
    enabled: Boolean,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onSave: () -> Unit
) {
    MiuixTopAppBar(
        title = stringResource(R.string.batch_edit_title),
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
            }
        },
        actions = { BatchEditMiuixAction(enabled, onSave) },
        scrollBehavior = scrollBehavior
    )
}

@Composable
internal fun BatchEditMiuixAction(enabled: Boolean, onSave: () -> Unit) {
    MiuixTopBarIconButton(onClick = onSave, enabled = enabled) {
        Icon(LucideIcons.Check, contentDescription = null)
    }
}

@Composable
internal fun BatchEditContentMiuix(
    tabs: List<BatchEditTab>,
    tabLabels: List<String>,
    pagerState: PagerState,
    fieldBlocks: List<EditFieldBlock>,
    collapsedFields: Set<String>,
    onFieldExpandedChange: (String, Boolean) -> Unit,
    uiState: BatchEditUiState,
    previews: List<BatchEditPreview>,
    paddingValues: PaddingValues,
    scrollBehavior: PageScrollBehavior,
    onTabSelected: (Int) -> Unit,
    onCustomValueChange: (String, String) -> Unit,
    onKeepCustomField: (String) -> Unit,
    onSelectCustomValues: (String) -> Unit,
    onCoverClick: () -> Unit,
    onRatingChange: (Int) -> Unit,
    onResetRating: () -> Unit,
    onOffsetChange: (Long) -> Unit,
    onFieldValueChange: (BatchEditField, String) -> Unit,
    onSelectFieldValues: (BatchEditField) -> Unit
) {

    Column(
        modifier = Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(paddingValues))
    ) {
        AppTabs(tabLabels, pagerState.currentPage, onTabSelected)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { index -> tabs[index].name }
        ) { page ->
            val listState = rememberLazyListState()
            BindMiuixTopBarScrollState(scrollBehavior, active = page == pagerState.currentPage) { listState.canScrollBackward }
            when (tabs[page]) {
                BatchEditTab.Config -> LazyColumn(
                    state = listState,
                    modifier = Modifier.pageScroll(scrollBehavior, active = page == pagerState.currentPage)
                        .fillMaxHeight()
                        .imePadding(),
                    contentPadding = PaddingValues(bottom = scaffoldBottomPadding(paddingValues, bottomExtra = 80.dp))
                ) {
                    item(key = "song_count") {
                        SmallTitle(stringResource(R.string.batch_edit_song_count, uiState.songCount))
                    }
                    BatchEditFieldBlocks(
                        fieldBlocks, collapsedFields, onFieldExpandedChange, uiState, onCustomValueChange, onKeepCustomField,
                        onSelectCustomValues, onCoverClick, onRatingChange, onResetRating,
                        onOffsetChange, onFieldValueChange, onSelectFieldValues
                    )
                }
                BatchEditTab.Preview -> BatchEditPreviewTab(
                    listState = listState,
                    previews = previews,
                    bottomPadding = scaffoldBottomPadding(paddingValues),
                    topAppBarScrollBehavior = scrollBehavior,
                    active = page == pagerState.currentPage,
                )
            }
        }
    }
}

@Composable
internal fun BatchEditMiuixInfoDialog(show: Boolean, onDismiss: () -> Unit) {
    MiuixDialog(
        show = show,
        title = stringResource(R.string.batch_edit_info_summary),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.batch_edit_info_content),
                style = MiuixTheme.textStyles.body2,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.confirm),
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColorsPrimary()
            )
        }
    }
}
