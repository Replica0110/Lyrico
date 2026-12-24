@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.EditPreviewIllustration
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun BatchEditPreviewTabSalt(
    previews: List<BatchEditPreview>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    topAppBarNestedScrollConnection: NestedScrollConnection?,
    listState: LazyListState = rememberLazyListState(),
) {
    var expandedKey by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = bottomPadding + 12.dp)) {
        if (previews.isEmpty()) item {
            IllustratedEmptyState(
                illustration = { EditPreviewIllustration(it) },
                title = stringResource(R.string.batch_edit_preview_empty),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(previews, key = { it.songUri }) { preview ->
            RoundedColumn {
                Item(
                    text = preview.fileName,
                    sub = stringResource(R.string.batch_edit_preview_change_count, preview.changeCount),
                    onClick = { expandedKey = if (expandedKey == preview.songUri) null else preview.songUri }
                )
                AnimatedVisibility(expandedKey == preview.songUri) {
                    Column(
                        Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        preview.expandedChanges().forEach { change ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SaltText(
                                    change.labelResId?.let { stringResource(it) } ?: change.customLabel.orEmpty(),
                                    color = SaltTheme.colors.highlight
                                )
                                SaltText(
                                    stringResource(R.string.batch_edit_preview_old_value, displayBatchEditPreviewValue(change.oldValue)),
                                    style = SaltTheme.textStyles.sub,
                                    color = SaltTheme.colors.subText
                                )
                                SaltText(
                                    stringResource(R.string.batch_edit_preview_new_value, displayBatchEditPreviewValue(change.newValue)),
                                    style = SaltTheme.textStyles.sub
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
