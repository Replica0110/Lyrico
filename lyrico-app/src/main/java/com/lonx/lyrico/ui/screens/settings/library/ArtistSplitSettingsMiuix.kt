package com.lonx.lyrico.ui.screens.settings.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.ChipGrid
import com.lonx.lyrico.ui.components.ManagedChip
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.dialog.MiuixDialog
import com.lonx.lyrico.ui.components.dialog.dialogInputFocusModifier
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.screens.settings.ArtistSplitSettingsUiState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun ArtistSplitSettingsMiuix(
    uiState: ArtistSplitSettingsUiState,
    separatorChips: List<ArtistSplitChipItem>,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onRebuild: () -> Unit,
    onAddSeparator: () -> Unit,
    onResetSeparators: () -> Unit,
    onEditSeparator: (String) -> Unit,
    onDeleteSeparator: (ArtistSplitChipItem) -> Unit,
    onAddNoSplitArtist: () -> Unit,
    onEditNoSplitArtist: (String) -> Unit,
    onDeleteNoSplitArtist: (String, String) -> Unit,
) {
    val topBarListState = rememberLazyListState()
    val scrollBehavior = rememberPageScrollBehavior { topBarListState.canScrollBackward }
    PageScaffold(
        title = stringResource(R.string.artist_split_settings_title),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = stringResource(R.string.artist_split_settings_title),
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            state = topBarListState,
            modifier = Modifier.pageScroll(scrollBehavior).fillMaxHeight(),
            contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp),
            overscrollEffect = null,
        ) {
            item(key = "config") {
                SmallTitle(text = stringResource(R.string.artist_split_general_section))
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    SwitchPreference(
                        startAction = { PreferenceIcon(LucideIcons.Split, PreferenceIconTone.Appearance) },
                        title = stringResource(R.string.artist_split_enabled),
                        summary = stringResource(R.string.artist_split_enabled_summary),
                        checked = uiState.config.enabled,
                        onCheckedChange = onEnabledChange,
                    )
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.RefreshCw, PreferenceIconTone.Tools) },
                        title = stringResource(if (uiState.hasPendingIndexRebuild) R.string.rebuild_artist_index_now else R.string.rebuild_artist_index),
                        onClick = onRebuild,
                        summary = when {
                            uiState.isRebuildingIndex -> stringResource(R.string.artist_index_rebuilding)
                            uiState.hasPendingIndexRebuild -> stringResource(R.string.artist_index_rebuild_pending)
                            else -> stringResource(R.string.artist_index_current)
                        },
                    )
                }
            }
            item(key = "separators") {
                SmallTitle(text = stringResource(R.string.section_artist_separators))
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    ArtistSplitSeparatorChips(separatorChips, onEditSeparator, onDeleteSeparator)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(onClick = onAddSeparator, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColorsPrimary()) {
                            Icon(LucideIcons.Plus, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_custom_separator), color = MiuixTheme.colorScheme.onPrimary, style = MiuixTheme.textStyles.button)
                        }
                        Button(onClick = onResetSeparators, modifier = Modifier.weight(1f)) {
                            Icon(LucideIcons.RotateCcw, null, Modifier.size(18.dp), tint = MiuixTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.reset_to_default), color = MiuixTheme.colorScheme.onSecondaryContainer, style = MiuixTheme.textStyles.button)
                        }
                    }
                }
            }
            item(key = "custom_no_split") {
                SmallTitle(text = stringResource(R.string.section_no_split_artists))
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    ArtistNoSplitChips(uiState, onEditNoSplitArtist, onDeleteNoSplitArtist)
                    ArrowPreference(
                        startAction = { PreferenceIcon(LucideIcons.UserPlus, PreferenceIconTone.Library) },
                        title = stringResource(R.string.add_no_split_artist),
                        onClick = onAddNoSplitArtist,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ArtistSplitSeparatorChips(
    chips: List<ArtistSplitChipItem>,
    onEdit: (String) -> Unit,
    onDelete: (ArtistSplitChipItem) -> Unit,
) {
    ChipGrid(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        chips.forEach { chip ->
            ManagedChip(
                text = chip.text,
                onDelete = { onDelete(chip) },
                onClick = if (chip.isBuiltin) null else { { onEdit(chip.id) } },
            )
        }
    }
}

@Composable
internal fun ArtistNoSplitChips(
    uiState: ArtistSplitSettingsUiState,
    onEdit: (String) -> Unit,
    onDelete: (String, String) -> Unit,
) {
    if (uiState.config.customNoSplitArtists.isNotEmpty()) {
        ChipGrid(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            uiState.config.customNoSplitArtists.forEach { artist ->
                ManagedChip(text = artist.name, onDelete = { onDelete(artist.id, artist.name) }, onClick = { onEdit(artist.id) })
            }
        }
    }
}

@Composable
internal fun ArtistSplitRuleDialogMiuix(
    show: Boolean,
    title: String,
    inputState: TextFieldState,
    text: String,
    hint: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    MiuixDialog(show = show, title = title, onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = inputState,
                modifier = dialogInputFocusModifier(inputState, show),
                label = hint,
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                if (onDelete != null) {
                    TextButton(stringResource(R.string.common_delete), onDelete, Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                }
                TextButton(stringResource(R.string.cancel), onDismiss, Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                TextButton(stringResource(R.string.confirm), { onSave(text) }, Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
