@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsColumnMapping
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.input.ConcurrencyDropdown
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.ButtonAppearance
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.outerPadding
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.popup.rememberPopupState

@Composable
internal fun LyricsActionButtonSalt(
    text: String,
    enabled: Boolean = true,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        text = text,
        enabled = enabled,
        appearance = if (primary) ButtonAppearance.Filled else ButtonAppearance.Plain,
    )}

@Composable
internal fun LyricsHintSalt(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = SaltTheme.textStyles.sub,
        color = SaltTheme.colors.subText,
        modifier = modifier.outerPadding(),
    )}

@Composable
internal fun LyricsOrganizationMenuSalt(
    onSelect: (LyricsOperation) -> Unit,
    anchor: @Composable (() -> Unit) -> Unit,
) {
    val popup = rememberPopupState()
    Box {
        anchor { popup.expend() }
        PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
            listOf(LyricsOperation.SORT, LyricsOperation.REMOVE_EMPTY, LyricsOperation.REMOVE_TAGS).forEach { action ->
                PopupMenuItem(
                    text = stringResource(action.titleRes),
                    onClick = {
                        popup.dismiss()
                        onSelect(action)
                    }
                )
            }
        }
    }
}

@Composable
internal fun LyricsChoiceSalt(
    label: String,
    items: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    val popup = rememberPopupState()
    Box(modifier) {
        Button(
            onClick = { popup.expend() },
            text = label,
            appearance = ButtonAppearance.Subtle,
        )
        PopupMenu(expanded = popup.expend, onDismissRequest = popup::dismiss) {
            items.forEachIndexed { index, item ->
                PopupMenuItem(
                    text = item,
                    selected = index == selected,
                    onClick = {
                        popup.dismiss()
                        onSelect(index)
                    }
                )
            }
        }
    }
}

@Composable
internal fun LyricsColumnCountSettingsSalt(
    count: Int, mapping: LyricsColumnMapping, onMapping: (LyricsColumnMapping) -> Unit
) {
    RoundedColumn {
        ItemValue(
            text = stringResource(if (count == 2) R.string.lyrics_two_columns else R.string.lyrics_three_columns),
            sub = stringResource(R.string.lyrics_column_hint),
        )
        repeat(count) { source ->
            val destination = mapping.order.indexOf(source)
            val kept = destination >= 0
            val outputCount = mapping.order.size + if (kept) 0 else 1
            val positions = (1..outputCount).map { stringResource(R.string.lyrics_output_line, it) }
            SaltDropdownRow(
                title = stringResource(R.string.lyrics_input_line, source + 1),
                labels = positions + stringResource(R.string.lyrics_column_remove),
                selectedIndex = if (kept) destination else positions.size,
            ) { selected -> onMapping(mapping.place(source, selected.takeIf { it < positions.size })) }
        }
    }
}

@Composable
internal fun LyricsConcurrencySalt(value: Int, onChange: (Int) -> Unit, header: (@Composable () -> Unit)? = null) {
    val field: @Composable () -> Unit = {
        header?.invoke()
        ConcurrencyDropdown(
            title = stringResource(R.string.batch_replay_gain_concurrency),
            value = value,
            onChange = onChange,
        )
    }
    RoundedColumn(Modifier.padding(top = 12.dp)) { field() }
}

@Composable
internal fun LyricsOperationContentSalt(
    operation: LyricsOperation,
    targetFormat: LyricsFormat,
    onFormat: (LyricsFormat) -> Unit,
) {
    when (operation) {
        LyricsOperation.CONVERT -> RoundedColumn {
            LyricsFormat.entries.forEach { format ->
            ItemCheck(
                state = format == targetFormat,
                onChange = { checked -> if (checked) onFormat(format) },
                text = stringResource(format.labelRes),
            )
        }
        }
        LyricsOperation.REMOVE_EMPTY -> LyricsHint(stringResource(R.string.lyrics_remove_empty_lines_manual_hint))
        LyricsOperation.REMOVE_TAGS -> LyricsHint(stringResource(R.string.lyrics_remove_tag_lines_settings_hint))
        LyricsOperation.SORT -> Unit
    }
}
