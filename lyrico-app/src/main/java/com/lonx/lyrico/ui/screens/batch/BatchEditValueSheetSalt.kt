@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.TagsIllustration
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.Text


@Composable
internal fun BatchEditValueSaltSheet(
    show: Boolean,
    title: String,
    loading: Boolean,
    options: List<BatchEditSelectableValue>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableValue) -> Unit
) {
    SaltBottomSheet(show, onDismiss, title = title) {
        when {
            loading -> RoundedColumn {
                Text(stringResource(R.string.batch_edit_loading_selected_values), modifier = Modifier.padding(16.dp))
            }
            options.isEmpty() -> IllustratedEmptyState(
                illustration = { TagsIllustration(it) },
                title = stringResource(R.string.batch_edit_no_selected_values),
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(options, key = { it.sourceUri }) { option ->
                    Card(Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .clickable { onPick(option) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(option.value, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
