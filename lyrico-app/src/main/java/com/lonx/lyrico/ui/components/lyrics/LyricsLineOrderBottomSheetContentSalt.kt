@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsLineTrack
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.moriafly.salt.ui.Card as SaltCard
import com.moriafly.salt.ui.Icon as SaltIcon
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState

@Composable
internal fun LyricsLineOrderBottomSheetContentSalt(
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
        SaltText(
            text = stringResource(R.string.lyric_line_order_hint),
            color = SaltTheme.colors.subText,
            style = SaltTheme.textStyles.sub,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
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
                    SaltCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = dragModifier.fillMaxWidth().heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SaltText(
                                text = stringResource(track.labelRes),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            SaltIcon(
                                painter = rememberVectorPainter(LucideIcons.GripVertical),
                                contentDescription = stringResource(R.string.lyric_line_order_drag_handle),
                                tint = SaltTheme.colors.subText,
                            )
                        }
                    }
                }
            }
        }
    }
}
