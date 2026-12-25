@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.SaltTextInput
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.EditPreviewIllustration
import com.lonx.lyrico.ui.components.progress.AppLinearProgressIndicator
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetProgressAction
import com.lonx.lyrico.ui.components.sheet.SheetStatisticsRow
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.moriafly.salt.ui.Button
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.ItemOuterTitle
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import com.moriafly.salt.ui.screen.ScreenCard


@Composable
internal fun BatchRenameSaltActions(enabled: Boolean, onCharacterMapping: () -> Unit) {
    SaltIconButton(
        icon = LucideIcons.List,
        label = stringResource(R.string.batch_rename_title),
        enabled = enabled,
        onClick = onCharacterMapping
    )
}

@Composable
internal fun BatchRenameSaltTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    AppTabs(tabs = labels, selectedIndex = selectedIndex, onSelected = onSelected)
}

@Composable
internal fun BatchRenameSaltConfigTab(
    bottomPadding: androidx.compose.ui.unit.Dp,
    renameFormat: String,
    uiState: BatchRenameUiState,
    showDropdowns: Boolean,
    onDropdownVisibleChange: (Boolean) -> Unit,
    showPlaceholderInfo: Boolean,
    onShowPlaceholderInfoChange: (Boolean) -> Unit,
    onFormatChange: (String) -> Unit,
    onExecuteRename: () -> Unit,
    errorMessage: String?
) {
    val formatState = rememberEditorTextFieldState(renameFormat, onFormatChange)
    LazyColumn(
        modifier = Modifier.fillMaxHeight(),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = rememberOverscrollEffect()
    ) {
        item {
            ItemOuterTitle(text = stringResource(R.string.rename_format))
            ScreenCard(modifier = Modifier.padding(bottom = 6.dp)) {
                Box(Modifier.fillMaxWidth()) {
                    SaltTextInput(
                        state = formatState,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        backgroundColor = SaltTheme.colors.background,
                        actionContent = {
                            SaltIconButton(
                                icon = LucideIcons.FileMusic,
                                label = stringResource(R.string.rename_format),
                                onClick = { onDropdownVisibleChange(true) },
                                size = 32.dp,
                                iconSize = 18.dp
                            )
                        }
                    )
                    PopupMenu(
                        expanded = showDropdowns,
                        onDismissRequest = { onDropdownVisibleChange(false) }
                    ) {
                        uiState.presetFormats.forEach { format ->
                            PopupMenuItem(
                                text = format,
                                selected = renameFormat == format,
                                onClick = {
                                    onFormatChange(format)
                                    onDropdownVisibleChange(false)
                                }
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.format_hint),
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    modifier = Modifier.innerPadding(vertical = false)
                )
                ItemSwitcher(
                    state = showPlaceholderInfo,
                    onChange = onShowPlaceholderInfoChange,
                    text = stringResource(R.string.format_preset_show_placeholders)
                )
                AnimatedVisibility(visible = showPlaceholderInfo) {
                    BatchRenameSaltPlaceholderInfo()
                }
                Button(
                    onClick = onExecuteRename,
                    text = stringResource(R.string.action_rename),
                    modifier = Modifier.fillMaxWidth().innerPadding(vertical = false).padding(bottom = 12.dp),
                    enabled = uiState.previews.isNotEmpty() && !uiState.isRenamingInProgress
                )
            }
        }
        errorMessage?.let { text ->
            item {
                ScreenCard(modifier = Modifier.padding(bottom = 6.dp)) {
                    Text(
                        text = text,
                        style = SaltTheme.textStyles.sub,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.innerPadding(vertical = false)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BatchRenameSaltPreviewTab(
    bottomPadding: androidx.compose.ui.unit.Dp,
    uiState: BatchRenameUiState
) {
    var expandedPreviewKey by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxHeight(),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = rememberOverscrollEffect()
    ) {
        item {
            ItemOuterTitle(
                text = stringResource(
                    if (uiState.isGeneratingPreview) R.string.preview_title_generating else R.string.preview_title,
                    uiState.previews.size
                )
            )
        }
        if (uiState.previews.isEmpty()) {
            item {
                IllustratedEmptyState(
                    illustration = { EditPreviewIllustration(it) },
                    title = stringResource(R.string.preview_empty_tip),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            itemsIndexed(items = uiState.previews, key = { _, preview -> preview.renameKey }) { _, preview ->
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .animateContentSize()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    expandedPreviewKey = if (expandedPreviewKey == preview.renameKey) null else preview.renameKey
                                }
                            )
                            .innerPadding()
                    ) {
                        Text(
                            text = stringResource(R.string.label_old_name, preview.originalPath.substringAfterLast('/')),
                            style = SaltTheme.textStyles.main,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.label_new_name, preview.newPath.substringAfterLast('/')),
                            style = SaltTheme.textStyles.main,
                            color = if (preview.conflict) SaltTheme.colors.error else SaltTheme.colors.highlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preview.conflict) {
                            Text(
                                text = stringResource(R.string.rename_conflict_warning),
                                style = SaltTheme.textStyles.sub,
                                color = SaltTheme.colors.error,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        AnimatedVisibility(visible = expandedPreviewKey == preview.renameKey) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.label_old_path, preview.originalPath),
                                    style = SaltTheme.textStyles.sub,
                                    color = SaltTheme.colors.subText
                                )
                                Text(
                                    text = stringResource(R.string.label_new_path, preview.newPath),
                                    style = SaltTheme.textStyles.sub,
                                    color = if (preview.conflict) SaltTheme.colors.error else SaltTheme.colors.subText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchRenameSaltProgressSheet(
    uiState: BatchRenameUiState,
    onDismiss: () -> Unit,
    onAbort: () -> Unit
) {
    SaltBottomSheet(
        show = uiState.renameProgress != null,
        groupContent = true,
        scrollContent = true,
        allowDismiss = !uiState.isRenamingInProgress,
        onDismissRequest = onDismiss,
        onDismissFinished = {},
        title = stringResource(R.string.batch_rename_title),
        footer = {
            SheetProgressAction(
                running = uiState.isRenamingInProgress,
                onAbort = onAbort,
                onClose = onDismiss,
                label = stringResource(if (uiState.isRenamingInProgress) R.string.action_abort else R.string.confirm)
            )
        }
    ) {
        val display = rememberSheetValue(uiState.renameProgress != null, uiState)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            display.renameProgress?.let { (current, total) ->
                val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (display.isRenamingInProgress) display.currentFile
                        else stringResource(R.string.batch_matching_total_time, display.renameTimeMillis / 1000.0),
                        style = SaltTheme.textStyles.sub,
                        color = SaltTheme.colors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$current / $total",
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.text
                    )
                }
                AppLinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
            }
            SheetStatisticsRow {
                Text(stringResource(R.string.batch_matching_success, display.successCount), style = SaltTheme.textStyles.main)
                Text(stringResource(R.string.batch_replay_gain_skipped, display.skippedCount), style = SaltTheme.textStyles.main)
                Text(stringResource(R.string.batch_matching_failure, display.failureCount), style = SaltTheme.textStyles.main)
            }
        }
    }
}

@Composable
internal fun BatchRenameSaltPlaceholderInfo() {
    Column(modifier = Modifier.innerPadding(vertical = false)) {
        com.lonx.lyrico.domain.rename.TagField.entries.forEach {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "@${it.index}",
                    style = SaltTheme.textStyles.sub,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.highlight
                )
                Text(
                    text = stringResource(it.description),
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText
                )
            }
        }
    }
}
