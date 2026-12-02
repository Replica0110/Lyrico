package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsColumnMapping
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.ConcurrencyDropdown
import com.lonx.lyrico.ui.components.input.MiuixListPopup
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LyricsActionButtonMiuix(
    text: String,
    enabled: Boolean = true,
    primary: Boolean = false,
    onCard: Boolean = false,
    onClick: () -> Unit,
) {

    PillButton(text = text, enabled = enabled, selected = primary, onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().semantics { role = Role.Button },
        style = PillButtonDefaults.style(PillButtonSize.Large),
        colors = PillButtonDefaults.colors(containerColor = if (onCard)
            MiuixTheme.colorScheme.surface else MiuixTheme.colorScheme.secondaryContainer))
}

@Composable
internal fun LyricsHintMiuix(text: String, modifier: Modifier = Modifier) {

    Text(text, modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
internal fun LyricsOrganizationMenuMiuix(
    onSelect: (LyricsOperation) -> Unit,
    anchor: @Composable (() -> Unit) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {

    Box {
        anchor { onExpandedChange(true) }
        MiuixListPopup(
            show = expanded,
            onDismissRequest = { onExpandedChange(false) },
            items = listOf(LyricsOperation.SORT, LyricsOperation.REMOVE_EMPTY, LyricsOperation.REMOVE_TAGS)
                .map { action ->
                    DropdownItem(
                        text = stringResource(action.titleRes),
                        onClick = { onSelect(action) },
                    )
                },
        )
    }
}

@Composable
internal fun LyricsChoiceMiuix(
    label: String,
    items: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {

    Box(modifier) {
        PillButton(text = label, onClick = { onExpandedChange(true) },
            modifier = Modifier.widthIn(max = 240.dp).minimumInteractiveComponentSize().semantics { role = Role.Button },
            style = PillButtonDefaults.style(PillButtonSize.Large),
            trailing = { Icon(LucideIcons.ArrowDownUp, null, Modifier.size(16.dp)) })
        MiuixListPopup(
            show = expanded,
            onDismissRequest = { onExpandedChange(false) },
            items = items.mapIndexed { index, item ->
                DropdownItem(text = item, selected = index == selected, onClick = { onSelect(index) })
            },
        )
    }
}

@Composable
internal fun LyricsColumnCountSettingsMiuix(
    count: Int, mapping: LyricsColumnMapping, onMapping: (LyricsColumnMapping) -> Unit
) {

    Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
        Text(
            text = stringResource(if (count == 2) R.string.lyrics_two_columns else R.string.lyrics_three_columns),
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            style = MiuixTheme.textStyles.subtitle,
        )
        LyricsHint(stringResource(R.string.lyrics_column_hint))
        repeat(count) { source ->
            val destination = mapping.order.indexOf(source)
            val kept = destination >= 0
            val outputCount = mapping.order.size + if (kept) 0 else 1
            val positions = (1..outputCount).map { stringResource(R.string.lyrics_output_line, it) }
            val choices = positions + stringResource(R.string.lyrics_column_remove)
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.lyrics_input_line, source + 1),
                    modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.body2)
                LyricsChoice(
                    label = if (kept) positions[destination] else stringResource(R.string.lyrics_column_remove),
                    items = choices, selected = if (kept) destination else positions.size,
                ) { selected -> onMapping(mapping.place(source, selected.takeIf { it < positions.size })) }
            }
        }
    }
}

@Composable
internal fun LyricsConcurrencyMiuix(value: Int, onChange: (Int) -> Unit, header: (@Composable () -> Unit)? = null) {
    val field: @Composable () -> Unit = {
        header?.invoke()
        ConcurrencyDropdown(
            title = stringResource(R.string.batch_replay_gain_concurrency),
            value = value,
            onChange = onChange,
        )
    }
    Card(
        modifier = Modifier.padding(top = 12.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
    ) { field() }
}

@Composable
internal fun LyricsOperationContentMiuix(
    operation: LyricsOperation,
    targetFormat: LyricsFormat,
    onFormat: (LyricsFormat) -> Unit,
) {

    when (operation) {
        LyricsOperation.CONVERT -> Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
            LyricsFormat.entries.forEach { format ->
                RadioButtonPreference(title = stringResource(format.labelRes), selected = format == targetFormat,
                    onClick = { onFormat(format) })
            }
        }
        LyricsOperation.REMOVE_EMPTY -> LyricsHint(stringResource(R.string.lyrics_remove_empty_lines_manual_hint))
        LyricsOperation.REMOVE_TAGS -> LyricsHint(stringResource(R.string.lyrics_remove_tag_lines_settings_hint))
        LyricsOperation.SORT -> Unit
    }
}
