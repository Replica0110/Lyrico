package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.editfield.EditFieldBlock
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior

@Composable
internal fun BatchEditContent(
    salt: Boolean,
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
    if (salt) {
        BatchEditSaltContent(
            tabs, tabLabels, pagerState, fieldBlocks, collapsedFields, onFieldExpandedChange, uiState, previews, paddingValues,
            onTabSelected, onCustomValueChange, onKeepCustomField, onSelectCustomValues,
            onCoverClick, onRatingChange, onResetRating, onOffsetChange, onFieldValueChange, onSelectFieldValues
        )
    } else {
        BatchEditContentMiuix(
            tabs = tabs,
            tabLabels = tabLabels,
            pagerState = pagerState,
            fieldBlocks = fieldBlocks,
            collapsedFields = collapsedFields,
            onFieldExpandedChange = onFieldExpandedChange,
            uiState = uiState,
            previews = previews,
            paddingValues = paddingValues,
            scrollBehavior = scrollBehavior,
            onTabSelected = onTabSelected,
            onCustomValueChange = onCustomValueChange,
            onKeepCustomField = onKeepCustomField,
            onSelectCustomValues = onSelectCustomValues,
            onCoverClick = onCoverClick,
            onRatingChange = onRatingChange,
            onResetRating = onResetRating,
            onOffsetChange = onOffsetChange,
            onFieldValueChange = onFieldValueChange,
            onSelectFieldValues = onSelectFieldValues,
        )
    }
}
