package com.lonx.lyrico.ui.screens.batch

import android.util.Log
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.CancellationException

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
internal fun BatchEditPreview.expandedChanges(): List<BatchEditPreviewChange> {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    return produceState(emptyList<BatchEditPreviewChange>(), this) {
        value = emptyList()
        try {
            value = loadChanges()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("BatchEdit", "Failed to load preview", e)
            messages.show(context.getString(R.string.load_failed), MessageKind.Error)
        }
    }.value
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
