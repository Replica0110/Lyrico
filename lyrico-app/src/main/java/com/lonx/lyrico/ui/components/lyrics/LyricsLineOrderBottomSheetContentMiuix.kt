package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.ui.components.icons.LucideIcons
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LyricsLineOrderBottomSheetContentMiuix(
    lineOrder: List<LyricsLineTrack>,
    listState: LazyListState,
    reorderableState: ReorderableLazyListState,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.lyric_line_order_hint),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.footnote1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
            contentPadding = PaddingValues(horizontal = 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            overscrollEffect = null,
        ) {
            items(
                items = lineOrder,
                key = { track -> track.name },
            ) { track ->
                ReorderableItem(
                    state = reorderableState,
                    key = track.name
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val dragModifier = Modifier.longPressDraggableHandle(
                        onDragStarted = {
                            onDragStarted()
                        },
                        onDragStopped = onDragStopped,
                        interactionSource = interactionSource,
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
                    ) {
                        BasicComponent(
                            modifier = dragModifier,
                            title = stringResource(track.labelRes),
                            endActions = {
                                Icon(
                                    imageVector = LucideIcons.GripVertical,
                                    contentDescription = stringResource(R.string.lyric_line_order_drag_handle),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
