package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.lonx.lyrico.R
import com.lonx.lyrico.data.artwork.CoverRequest
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.ItemMenuBottomSheet
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors


@Composable
internal fun BatchEditCoverMenuSheet(
    show: Boolean,
    canRevert: Boolean,
    onDismiss: () -> Unit,
    onChangeCover: () -> Unit,
    onPickFromSongs: () -> Unit,
    onSameAlbum: () -> Unit,
    onRemove: () -> Unit,
    onRevert: () -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditCoverSaltMenu(show, canRevert, onDismiss, onChangeCover, onPickFromSongs, onSameAlbum, onRemove, onRevert)
    } else {
        BatchEditCoverMiuixMenu(show, canRevert, onDismiss, onChangeCover, onPickFromSongs, onSameAlbum, onRemove, onRevert)
    }
}

@Composable
internal fun BatchEditCoverPickerSheet(
    show: Boolean,
    loading: Boolean,
    covers: List<BatchEditSelectableCover>,
    onDismiss: () -> Unit,
    onPick: (BatchEditSelectableCover) -> Unit
) {
    if (LocalUiEngine.current == UiEngine.SALT) {
        BatchEditCoverSaltPicker(show, loading, covers, onDismiss, onPick)
    } else {
        BatchEditCoverMiuixPicker(show, loading, covers, onDismiss, onPick)
    }
}
