package com.lonx.lyrico.ui.components.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.song.library.SortOrder
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon

@Composable
internal fun LibrarySortMenuMiuix(
    order: SortOrder,
    onOrderChange: (SortOrder) -> Unit,
    fields: List<DropdownItem>,
    columns: List<DropdownItem>? = null,
) {
    val directions = SortOrder.entries.map { direction ->
        DropdownItem(
            text = stringResource(direction.labelRes),
            selected = direction == order,
            onClick = { onOrderChange(direction) },
        )
    }
    MiuixMenuButton(
        entries = listOfNotNull(
            DropdownEntry(directions),
            DropdownEntry(fields),
            columns?.let { DropdownEntry(it) },
        ),
        collapseOnSelection = false,
    ) {
        Icon(LucideIcons.Sort, contentDescription = stringResource(R.string.cd_sort))
    }
}
