package com.lonx.lyrico.ui.components.bar

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopAppBarInsetsPadding
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun SongSelectionTopAppBar(
    songs: List<SongListRow>,
    selectedSongUris: Set<String>,
    scrollBehavior: PageScrollBehavior,
    color: Color = Color.Unspecified,
    applyInsets: Boolean = true,
    onSelectAll: (List<SongListRow>) -> Unit,
    onDeselectAll: () -> Unit,
    onClose: () -> Unit
) {
    val allSelected = songs.isNotEmpty() && selectedSongUris.containsAll(songs.map { it.uri })
    SelectionTopAppBar(
        selectedCount = selectedSongUris.size,
        allSelected = allSelected,
        scrollBehavior = scrollBehavior, color = color, applyInsets = applyInsets,
        onToggleAll = { if (allSelected) onDeselectAll() else onSelectAll(songs) },
        onClose = onClose
    )
}

@Composable
internal fun SelectionTopAppBar(
    selectedCount: Int,
    allSelected: Boolean,
    scrollBehavior: PageScrollBehavior,
    color: Color = Color.Unspecified,
    applyInsets: Boolean = true,
    onToggleAll: () -> Unit,
    onClose: () -> Unit
) {
    BoxWithConstraints {
        val compactTopBar = maxWidth < 360.dp

        MiuixTopAppBar(
            title = "",
            color = color,
            modifier = if (applyInsets && !LocalTopBarInsets.current) {
                Modifier.scaffoldTopAppBarInsetsPadding()
            } else {
                Modifier
            },
            scrollBehavior = scrollBehavior,
            defaultWindowInsetsPadding = false,
            navigationIcon = {
                Text(
                    text = stringResource(
                        R.string.selection_mode_selected_count,
                        selectedCount
                    )
                )
            },
            actions = {
                val closeLabel = stringResource(R.string.action_close)
                if (LocalGlassTopBar.current) {
                    if (!compactTopBar) {
                        MiuixSelectAllButton(allSelected, onToggleAll)
                    }
                    MiuixTopBarIconButton(onClick = onClose) {
                        Icon(LucideIcons.Close, closeLabel)
                    }
                } else {
                    if (!compactTopBar) {
                        TextButton(onClick = onToggleAll) {
                            Text(
                                stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all),
                                color = MiuixTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                    TextButton(onClick = onClose) {
                        Text(closeLabel, color = MiuixTheme.colorScheme.primary, maxLines = 1)
                    }
                }
            }
        )
    }
}

@Composable
internal fun MiuixSelectAllButton(allSelected: Boolean, onToggleAll: () -> Unit) {
    MiuixTopBarIconButton(
        onClick = onToggleAll,
        modifier = Modifier.semantics { selected = allSelected },
    ) {
        Icon(
            LucideIcons.ListChecks,
            stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all),
            tint = if (allSelected && LocalGlassTopBar.current) MiuixTheme.colorScheme.primary else LocalContentColor.current,
        )
    }
}
