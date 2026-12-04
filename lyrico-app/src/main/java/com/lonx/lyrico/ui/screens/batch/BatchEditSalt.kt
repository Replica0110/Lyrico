@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.dialog.SaltConfirmDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.scaffoldBottomPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.ItemOuterTitle


@Composable
internal fun BatchEditSaltAction(enabled: Boolean, onSave: () -> Unit) {
    SaltIconButton(
        LucideIcons.Check, stringResource(R.string.confirm), onSave, enabled = enabled
    )
}

@Composable
internal fun BatchEditSaltContent(
    tabs: List<BatchEditTab>,
    tabLabels: List<String>,
    pagerState: PagerState,
    fieldBlocks: List<EditFieldBlock>,
    collapsedFields: Set<String>,
    onFieldExpandedChange: (String, Boolean) -> Unit,
    uiState: BatchEditUiState,
    previews: List<BatchEditPreview>,
    paddingValues: PaddingValues,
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
    Column(modifier = Modifier.fillMaxSize().padding(com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding(paddingValues))) {
        AppTabs(tabLabels, pagerState.currentPage, onTabSelected)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { index -> tabs[index].name }
        ) { page ->
            when (tabs[page]) {
                BatchEditTab.Config -> LazyColumn(
                    contentPadding = PaddingValues(bottom = scaffoldBottomPadding(paddingValues, bottomExtra = 80.dp))
                ) {
                    item(key = "song_count") {
                        ItemOuterTitle(stringResource(R.string.batch_edit_song_count, uiState.songCount))
                    }
                    BatchEditFieldBlocks(
                        fieldBlocks, collapsedFields, onFieldExpandedChange, uiState, onCustomValueChange, onKeepCustomField,
                        onSelectCustomValues, onCoverClick, onRatingChange, onResetRating,
                        onOffsetChange, onFieldValueChange, onSelectFieldValues
                    )
                }
                BatchEditTab.Preview -> BatchEditPreviewTab(
                    previews = previews,
                    bottomPadding = scaffoldBottomPadding(paddingValues),
                    topAppBarScrollBehavior = null
                )
            }
        }
    }
}

@Composable
internal fun BatchEditSaltInfoDialog(show: Boolean, onDismiss: () -> Unit) {
    SaltConfirmDialog(
        show,
        stringResource(R.string.batch_edit_info_summary),
        onDismiss,
        onDismiss,
        stringResource(R.string.cancel),
        stringResource(R.string.confirm),
        summary = stringResource(R.string.batch_edit_info_content)
    )
}
