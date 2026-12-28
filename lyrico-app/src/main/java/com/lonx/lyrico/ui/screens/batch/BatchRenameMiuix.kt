package com.lonx.lyrico.ui.screens.batch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.BindMiuixTopBarScrollState
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.card.MiuixPageCard
import com.lonx.lyrico.ui.components.dialog.MiuixDialogButton
import com.lonx.lyrico.ui.components.editor.rememberEditorTextFieldState
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixListPopup
import com.lonx.lyrico.ui.components.input.miuixPageTextFieldColors
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.EditPreviewIllustration
import com.lonx.lyrico.ui.components.scaffold.pageOverscrollMiuix
import com.lonx.lyrico.ui.components.sheet.MiuixBottomSheet
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.components.tabs.AppTabsMiuix
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic


@Composable
internal fun BatchRenameMiuixActions(enabled: Boolean, onCharacterMapping: () -> Unit) {
    BatchRenameMiuixAction(enabled, onCharacterMapping)
}

@Composable
internal fun BatchRenameTopBar(
    enabled: Boolean,
    scrollBehavior: PageScrollBehavior,
    onBack: () -> Unit,
    onCharacterMapping: () -> Unit
) {
    MiuixTopAppBar(
        title = stringResource(R.string.batch_rename_title),
        navigationIcon = {
            MiuixTopBarIconButton(onClick = onBack) {
                Icon(LucideIcons.ArrowLeft, contentDescription = stringResource(R.string.action_back))
            }
        },
        actions = { BatchRenameMiuixAction(enabled, onCharacterMapping) },
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun BatchRenameMiuixAction(enabled: Boolean, onClick: () -> Unit) {
    MiuixTopBarIconButton(onClick = onClick, enabled = enabled) {
        Icon(LucideIcons.List, contentDescription = null)
    }
}

@Composable
internal fun BatchRenameMiuixTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit
) {
    AppTabsMiuix(
        tabs = labels,
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
    )
}

@Composable
internal fun BatchRenameConfigTab(
    bottomPadding: androidx.compose.ui.unit.Dp,
    scrollBehavior: PageScrollBehavior,
    renameFormat: String,
    uiState: BatchRenameUiState,
    showDropdowns: Boolean,
    onDropdownVisibleChange: (Boolean) -> Unit,
    showPlaceholderInfo: Boolean,
    onShowPlaceholderInfoChange: (Boolean) -> Unit,
    onFormatChange: (String) -> Unit,
    onExecuteRename: () -> Unit,
    errorMessage: String?,
    active: Boolean = true,
) {
    val formatState = rememberEditorTextFieldState(renameFormat, onFormatChange)
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior, active) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxHeight()
            .scrollEndHaptic().pageOverscrollMiuix(scrollBehavior, active)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = null
    ) {
        item {
            SmallTitle(text = stringResource(R.string.rename_format))
            MiuixPageCard(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                GlassTextField(
                    modifier = Modifier.padding(12.dp),
                    state = formatState,
                    colors = miuixPageTextFieldColors(),
                    trailingIcon = {
                        Box {
                            IconButton(
                                modifier = Modifier.padding(end = 12.dp),
                                onClick = { onDropdownVisibleChange(true) }
                            ) {
                                Icon(LucideIcons.FileMusic, contentDescription = stringResource(R.string.rename_format))
                            }
                            MiuixListPopup(
                                show = showDropdowns,
                                onDismissRequest = { onDropdownVisibleChange(false) },
                                alignment = PopupPositionProvider.Align.TopEnd,
                                items = uiState.presetFormats.map { format ->
                                    DropdownItem(
                                        text = format,
                                        selected = renameFormat == format,
                                        onClick = { onFormatChange(format) }
                                    )
                                }
                            )
                        }
                    },
                    lineLimits = TextFieldLineLimits.MultiLine()
                )
                Text(
                    modifier = Modifier.padding(12.dp),
                    text = stringResource(R.string.format_hint),
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
                SwitchPreference(
                    title = stringResource(R.string.format_preset_show_placeholders),
                    checked = showPlaceholderInfo,
                    onCheckedChange = onShowPlaceholderInfoChange
                )
                AnimatedVisibility(visible = showPlaceholderInfo) {
                    BatchRenameMiuixPlaceholderInfo()
                }
                TextButton(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    onClick = onExecuteRename,
                    text = stringResource(R.string.action_rename),
                    enabled = uiState.previews.isNotEmpty() && !uiState.isRenamingInProgress,
                    colors = ButtonDefaults.textButtonColorsPrimary()
                )
            }
        }
        errorMessage?.let { text ->
            item {
                MiuixPageCard(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth()
                ) {
                    Text(
                        text = text,
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BatchRenamePreviewTab(
    bottomPadding: androidx.compose.ui.unit.Dp,
    scrollBehavior: PageScrollBehavior,
    uiState: BatchRenameUiState,
    active: Boolean = true,
) {
    var expandedPreviewKey by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    BindMiuixTopBarScrollState(scrollBehavior, active) { listState.canScrollBackward }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxHeight()
            .scrollEndHaptic().pageOverscrollMiuix(scrollBehavior, active)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(bottom = bottomPadding + 12.dp),
        overscrollEffect = null
    ) {
        item {
            SmallTitle(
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
                MiuixListCard(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .animateContentSize()
                ) {
                    BasicComponent(
                        onClick = {
                            expandedPreviewKey = if (expandedPreviewKey == preview.renameKey) null else preview.renameKey
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.label_old_name, preview.originalPath.substringAfterLast('/')),
                            style = MiuixTheme.textStyles.body1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.label_new_name, preview.newPath.substringAfterLast('/')),
                            style = MiuixTheme.textStyles.body1.copy(
                                if (preview.conflict) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (preview.conflict) {
                            Text(
                                text = stringResource(R.string.rename_conflict_warning),
                                fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.error,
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
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                                )
                                Text(
                                    text = stringResource(R.string.label_new_path, preview.newPath),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (preview.conflict) MiuixTheme.colorScheme.error
                                    else MiuixTheme.colorScheme.onSurfaceVariantActions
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
internal fun BatchRenameProgressSheet(
    uiState: BatchRenameUiState,
    onDismiss: () -> Unit,
    onAbort: () -> Unit
) {
    val show = uiState.renameProgress != null
    val state by rememberUpdatedState(rememberSheetValue(show, uiState))
    val action by rememberUpdatedState(if (uiState.isRenamingInProgress) onAbort else onDismiss)
    MiuixBottomSheet(
        show = show,
        onDismissRequest = { if (!uiState.isRenamingInProgress) onDismiss() },
        allowDismiss = !uiState.isRenamingInProgress,
        title = stringResource(R.string.batch_rename_title),
        footer = {
            MiuixDialogButton(
                text = stringResource(if (state.isRenamingInProgress) R.string.action_abort else R.string.confirm),
                onClick = { action() },
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        ) {
            BatchRenameMiuixProgressContent(state)
        }
    }
}

@Composable
private fun BatchRenameMiuixProgressContent(uiState: BatchRenameUiState) {
    Column(
        modifier = Modifier.padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        uiState.renameProgress?.let { (current, total) ->
            val progress = if (total > 0) current.toFloat() / total.toFloat() else 0f
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (uiState.isRenamingInProgress) uiState.currentFile
                    else stringResource(R.string.batch_matching_total_time, uiState.renameTimeMillis / 1000.0),
                    style = MiuixTheme.textStyles.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$current / $total",
                    style = MiuixTheme.textStyles.main,
                    textAlign = TextAlign.End
                )
            }
            LinearProgressIndicator(progress = progress)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.batch_matching_success, uiState.successCount), style = MiuixTheme.textStyles.main)
            Text(stringResource(R.string.batch_replay_gain_skipped, uiState.skippedCount), style = MiuixTheme.textStyles.main)
            Text(stringResource(R.string.batch_matching_failure, uiState.failureCount), style = MiuixTheme.textStyles.main)
        }
    }
}

@Composable
internal fun BatchRenameMiuixPlaceholderInfo() {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        com.lonx.lyrico.domain.rename.TagField.entries.forEach {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "@${it.index}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(it.description),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
            }
        }
    }
}
