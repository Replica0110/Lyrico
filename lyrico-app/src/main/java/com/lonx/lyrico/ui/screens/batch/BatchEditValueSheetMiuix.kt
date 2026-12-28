package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun BatchEditValueMiuixSheet(
    show: Boolean,
    title: String,
    loading: Boolean,
    options: List<BatchEditSelectableValue>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableValue) -> Unit
) {
    MiuixBottomSheet(
        show = show,
        enableNestedScroll = false,
        title = title,
        onDismissRequest = onDismiss,
        contentHandlesBottomInsets = true,
    ) {
        val padding = LocalSheetHeaderPadding.current
        Column(Modifier.fillMaxWidth().then(if (loading || options.isEmpty()) Modifier.padding(padding) else Modifier)) {
            when {
                loading -> MiuixSheetCard {
                    BasicComponent(title = stringResource(R.string.batch_edit_loading_selected_values))
                }
                options.isEmpty() -> IllustratedEmptyState(
                    illustration = { TagsIllustration(it) },
                    title = stringResource(R.string.batch_edit_no_selected_values),
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
                else -> LazyColumn(
                    contentPadding = padding,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.heightIn(max = 420.dp).scrollEndHaptic().overScrollVertical(),
                    overscrollEffect = null
                ) {
                    items(items = options, key = { it.sourceUri }) { option ->
                        MiuixSheetCard {
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                    .clickable { onPick(option) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(option.value, style = MiuixTheme.textStyles.main, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
