package com.lonx.lyrico.ui.screens.batch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.EditPreviewIllustration
import com.lonx.lyrico.ui.components.scaffold.pageScrollMiuix
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun BatchEditPreviewTabMiuix(
    previews: List<BatchEditPreview>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    topAppBarScrollBehavior: PageScrollBehavior?,
    listState: LazyListState = rememberLazyListState(),
    active: Boolean = true,
) {
    var expandedPreviewKey by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        state = listState,
        modifier = (if (topAppBarScrollBehavior != null) {
            Modifier.pageScrollMiuix(topAppBarScrollBehavior, active)
        } else {
            Modifier.scrollEndHaptic().overScrollVertical()
        }).fillMaxHeight(),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = null,
    ) {
        if (previews.isEmpty()) {
            item {
                IllustratedEmptyState(
                    illustration = { EditPreviewIllustration(it) },
                    title = stringResource(R.string.batch_edit_preview_empty),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            items(
                items = previews,
                key = { it.songUri }
            ) { preview ->
                MiuixListCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .animateContentSize()
                ) {
                    BasicComponent(
                        onClick = {
                            expandedPreviewKey =
                                if (expandedPreviewKey == preview.songUri) null else preview.songUri
                        }
                    ) {
                        Text(
                            text = preview.fileName,
                            style = MiuixTheme.textStyles.body1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.batch_edit_preview_change_count, preview.changeCount),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                        )

                        AnimatedVisibility(visible = expandedPreviewKey == preview.songUri) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                preview.expandedChanges().forEach { change ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = change.labelResId?.let { stringResource(it) } ?: change.customLabel.orEmpty(),
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.batch_edit_preview_old_value,
                                                displayBatchEditPreviewValue(change.oldValue)
                                            ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.batch_edit_preview_new_value,
                                                displayBatchEditPreviewValue(change.newValue)
                                            ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}
