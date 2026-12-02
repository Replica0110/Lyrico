package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.theme.LocalUiEngine

/**
 * 预览页：每首歌列出将被改写的字段。两套主题各自展开同一份 [BatchEditPreview]。
 */
@Composable
internal fun BatchEditPreviewTab(
    previews: List<BatchEditPreview>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    topAppBarScrollBehavior: PageScrollBehavior?,
    listState: LazyListState = rememberLazyListState(),
    active: Boolean = true,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> BatchEditPreviewTabSalt(
            previews = previews,
            bottomPadding = bottomPadding,
            topAppBarNestedScrollConnection = topAppBarScrollBehavior?.nestedScrollConnection,
            listState = listState,
        )
        UiEngine.MIUIX -> BatchEditPreviewTabMiuix(
            previews = previews,
            bottomPadding = bottomPadding,
            topAppBarScrollBehavior = topAppBarScrollBehavior,
            listState = listState,
            active = active,
        )
    }
}

@Composable
internal fun displayBatchEditPreviewValue(value: String): String {
    return when (value) {
        "<current_cover>" -> stringResource(R.string.batch_edit_preview_current_cover)
        "<remove_cover>" -> stringResource(R.string.batch_edit_preview_remove_cover)
        "" -> stringResource(R.string.batch_edit_preview_empty_value)
        else -> value
    }
}
