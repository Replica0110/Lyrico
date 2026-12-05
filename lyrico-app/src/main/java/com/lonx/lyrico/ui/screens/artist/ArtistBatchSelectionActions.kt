package com.lonx.lyrico.ui.screens.artist

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenu
import com.lonx.lyrico.ui.components.fab.FabIconColors
import com.lonx.lyrico.ui.components.fab.FabMenuItem
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterEditViewModel
import com.lonx.lyrico.ui.screens.artist.poster.ArtistPosterRemovalHost


@Composable
fun BoxScope.ArtistBatchSelectionActions(
    selection: ArtistSelectionViewModel,
    editor: ArtistPosterEditViewModel,
    visible: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onExpandedChange: (Boolean) -> Unit
) {
    val selectedIds by selection.selectedIds.collectAsStateWithLifecycle()
    val selecting by selection.isSelectionMode.collectAsStateWithLifecycle()
    val operation by editor.state.collectAsStateWithLifecycle()
    var pendingRemoval by remember { mutableStateOf<Set<Long>>(emptySet()) }
    ExpandableFabMenu(
        visible = visible && selecting, expanded = expanded,
        enabled = selectedIds.isNotEmpty() && !operation.isRunning,
        itemCount = 1, modifier = modifier, onExpandedChange = onExpandedChange
    ) {
        FabMenuItem(
            label = stringResource(R.string.poster_remove_artwork),
            icon = LucideIcons.Trash,
            iconTint = FabIconColors.red,
            onClick = {
                onExpandedChange(false)
                pendingRemoval = selectedIds.map { it.toLong() }.toSet()
            }
        )
    }
    ArtistPosterRemovalHost(editor, pendingRemoval, { pendingRemoval = emptySet() })
}
