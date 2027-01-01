package com.lonx.lyrico.ui.screens.batch

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.export.ExportDestination
import com.lonx.lyrico.data.lyrics.LyricsOperation
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenu
import com.lonx.lyrico.ui.components.fab.ExpandableFabMenuStyle
import com.lonx.lyrico.ui.components.fab.FabIconColors
import com.lonx.lyrico.ui.components.fab.FabMenuItem
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.LyricsOrganizationMenu
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.sheet.ExportDestinationBottomSheet
import com.lonx.lyrico.ui.lyrics.rememberAnnotationDraft
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.navigation.BatchEditDestination
import com.lonx.lyrico.ui.navigation.BatchRenameDestination
import org.koin.androidx.compose.koinViewModel


@Composable
internal fun BoxScope.SongBatchSelectionActions(
    navigator: AppNavigator,
    songs: List<SongListRow>,
    show: Boolean,
    expanded: Boolean,
    selectedSongUris: Set<String>,
    modifier: Modifier = Modifier,
    onExpandedChange: (Boolean) -> Unit,
    onSetSelectionUris: () -> Boolean,
    onBatchDelete: (List<SongListRow>) -> Unit,
    onBatchShare: (Context, List<SongListRow>) -> Unit
) {
    val batchMatchViewModel: BatchMatchViewModel = koinViewModel()
    val batchReplayGainViewModel: BatchReplayGainViewModel = koinViewModel()
    val batchLyricsFormatViewModel: BatchLyricsFormatViewModel = koinViewModel()
    val transferViewModel: BatchFileTransferViewModel = koinViewModel()
    val batchMatchUiState by batchMatchViewModel.uiState.collectAsStateWithLifecycle()
    val batchReplayGainUiState by batchReplayGainViewModel.uiState.collectAsStateWithLifecycle()
    val batchLyricsFormatUiState by batchLyricsFormatViewModel.uiState.collectAsStateWithLifecycle()
    val transferState by transferViewModel.uiState.collectAsStateWithLifecycle()
    val matchTargets by batchMatchViewModel.visibleTargets.collectAsStateWithLifecycle()
    val batchMatchConfig by batchMatchViewModel.batchMatchConfig.collectAsStateWithLifecycle()
    val matchSources by batchMatchViewModel.sourcesByType.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    LaunchedEffect(transferState.errorMessage) {
        transferState.errorMessage?.let { error ->
            error.asString(context)?.let { messages.show(it, MessageKind.Error) }
            transferViewModel.clearErrorMessage()
        }
    }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var pendingExportTaskType by remember { mutableStateOf<BatchTaskType?>(null) }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        transferViewModel.onFolderSelected(uri) { folder, writable ->
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                if (writable) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
            try {
                context.contentResolver.takePersistableUriPermission(folder, flags)
                true
            } catch (_: SecurityException) {
                context.contentResolver.persistedUriPermissions.any {
                    it.uri == folder && it.isReadPermission && (!writable || it.isWritePermission)
                }
            }
        }
    }

    BatchLyricsImportConfigBottomSheet(
        show = showImportSheet,
        onDismissRequest = { showImportSheet = false },
        onConfirm = { selectFolder, overwrite ->
            showImportSheet = false
            transferViewModel.confirm(
                selectedSongUris,
                BatchTaskType.IMPORT_LYRICS,
                selectFolder = selectFolder,
                overwrite = overwrite,
            ) { folderPicker.launch(null) }
        }
    )

    ExportDestinationBottomSheet(
        show = pendingExportTaskType != null,
        onDismissRequest = { pendingExportTaskType = null },
        onConfirm = { destination ->
            val taskType = pendingExportTaskType ?: return@ExportDestinationBottomSheet
            pendingExportTaskType = null
            transferViewModel.confirm(
                selectedSongUris,
                taskType,
                selectFolder = destination == ExportDestination.SELECTED_DIRECTORY,
            ) { folderPicker.launch(null) }
        }
    )

    YesNoDialog(
        show = showBatchDeleteDialog,
        onDismissRequest = { showBatchDeleteDialog = false },
        summary = stringResource(
            R.string.dialog_batch_delete_content,
            selectedSongUris.size
        ),
        onConfirm = {
            showBatchDeleteDialog = false
            onBatchDelete(songs)
        }
    )

    BatchMatchConfigBottomSheet(
        show = batchMatchUiState.showBatchConfigDialog,
        matchType = batchMatchUiState.matchType,
        initialConfig = batchMatchConfig,
        visibleTargets = matchTargets,
        sources = matchSources[batchMatchUiState.matchType].orEmpty(),
        onDismissRequest = { config ->
            batchMatchViewModel.saveBatchMatchConfig(config)
            batchMatchViewModel.closeBatchMatchConfig()
        },
        onConfirm = { config ->
            batchMatchViewModel.saveBatchMatchConfig(config)
            batchMatchViewModel.batchMatch(songs, config)
        }
    )

    BatchMatchBottomSheet(
        onDismissRequest = {
            if (!batchMatchUiState.isRunning) batchMatchViewModel.closeBatchMatchDialog()
        },
        onDismissFinished = {
            if (!batchMatchUiState.isRunning) batchMatchViewModel.closeBatchMatchDialog()
        },
        enableNestedScroll = false,
        uiState = batchMatchUiState,
        onAbort = { batchMatchViewModel.abortBatchMatch() }
    )

    BatchRGConfigBottomSheet(
        show = batchReplayGainUiState.showConfigDialog,
        initialConcurrency = batchReplayGainUiState.concurrency,
        onDismissRequest = { concurrency ->
            batchReplayGainViewModel.setConcurrency(concurrency)
            batchReplayGainViewModel.closeReplayGainConfig()
        },
        onConfirm = { concurrency ->
            batchReplayGainViewModel.setConcurrency(concurrency)
            batchReplayGainViewModel.startBatchScan()
        }
    )

    BatchRGBottomSheet(
        batchReplayGainUiState = batchReplayGainUiState,
        onDismissRequest = { batchReplayGainViewModel.closeProgressDialog() },
        onAbort = { batchReplayGainViewModel.abortBatchScan() },
        onDismissFinished = {
            if (batchReplayGainUiState.isSuccess) {
                batchReplayGainViewModel.closeProgressDialog()
            }
        }
    )

    BatchLyricsFormatConfigBottomSheet(
        state = batchLyricsFormatUiState,
        annotation = rememberAnnotationDraft(
            active = batchLyricsFormatUiState.showConfigDialog &&
                batchLyricsFormatUiState.operation == LyricsOperation.ANNOTATE,
        ),
        onDismiss = batchLyricsFormatViewModel::closeConfig,
        onFormat = batchLyricsFormatViewModel::setTargetFormat,
        onConcurrency = batchLyricsFormatViewModel::setConcurrency,
        onTwoColumnMapping = batchLyricsFormatViewModel::setTwoColumnMapping,
        onThreeColumnMapping = batchLyricsFormatViewModel::setThreeColumnMapping,
        onConfirm = batchLyricsFormatViewModel::startBatchConvert
    )

    BatchLyricsFormatBottomSheet(
        batchLyricsFormatUiState = batchLyricsFormatUiState,
        onDismissRequest = {
            if (!batchLyricsFormatUiState.isRunning) {
                batchLyricsFormatViewModel.closeProgressDialog()
            }
        },
        onDismissFinished = {
            if (batchLyricsFormatUiState.isSuccess) {
                batchLyricsFormatViewModel.clearProgressDialog()
            }
        },
        onAbort = { batchLyricsFormatViewModel.abortBatchConvert() }
    )

    BatchFileTransferBottomSheet(
        state = transferState,
        onDismissRequest = transferViewModel::closeProgressDialog,
        onAbort = transferViewModel::abort
    )

ExpandableFabMenu(
    visible = show,
    expanded = expanded,
    enabled = selectedSongUris.isNotEmpty(),
    modifier = modifier,
    style = ExpandableFabMenuStyle.default().copy(
        mainIcon = LucideIcons.Plus
    ),
    itemCount = 13,
    onExpandedChange = onExpandedChange
) {
    FabMenuItem(
        label = stringResource(R.string.action_batch_replay_gain),
        icon = LucideIcons.Volume2,
        iconTint = FabIconColors.emerald,
        onClick = {
            onExpandedChange(false)
            batchReplayGainViewModel.setSelectionUris(selectedSongUris.toList())
            batchReplayGainViewModel.openReplayGainConfig()
        }
    )

    FabMenuItem(
        label = stringResource(R.string.lyrics_convert),
        icon = LucideIcons.Convert,
        iconTint = FabIconColors.violet,
        onClick = {
            onExpandedChange(false)
            batchLyricsFormatViewModel.setSelectionUris(selectedSongUris.toList())
            batchLyricsFormatViewModel.openConfig(batchReplayGainUiState.concurrency)
        }
    )

    LyricsOrganizationMenu(onSelect = { operation ->
        onExpandedChange(false)
        batchLyricsFormatViewModel.setSelectionUris(selectedSongUris.toList())
        batchLyricsFormatViewModel.openConfig(batchReplayGainUiState.concurrency, operation)
    }) { open ->
        FabMenuItem(
            label = stringResource(R.string.lyrics_organize),
            icon = LucideIcons.Sort,
            iconTint = FabIconColors.amber,
            onClick = open
        )
    }

    FabMenuItem(
        label = stringResource(R.string.batch_task_import_lyrics),
        icon = LucideIcons.FileDown,
        iconTint = FabIconColors.emerald,
        onClick = {
            onExpandedChange(false)
            showImportSheet = true
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_export_lyrics),
        icon = LucideIcons.FileUp,
        iconTint = FabIconColors.cyan,
        onClick = {
            onExpandedChange(false)
            pendingExportTaskType = BatchTaskType.EXPORT_LYRICS
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_export_cover),
        icon = LucideIcons.Image,
        iconTint = FabIconColors.blue,
        onClick = {
            onExpandedChange(false)
            pendingExportTaskType = BatchTaskType.EXPORT_COVER
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_rename),
        icon = LucideIcons.Type,
        iconTint = FabIconColors.rose,
        onClick = {
            onExpandedChange(false)
            if (onSetSelectionUris()) {
                navigator.navigate(BatchRenameDestination)
            }
        }
    )

    FabMenuItem(
        label = stringResource(R.string.batch_edit_title),
        icon = LucideIcons.Pencil,
        iconTint = FabIconColors.indigo,
        onClick = {
            onExpandedChange(false)
            if (onSetSelectionUris()) {
                navigator.navigate(BatchEditDestination)
            }
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_match_cover),
        icon = LucideIcons.ImageSearch,
        iconTint = FabIconColors.emerald,
        onClick = {
            onExpandedChange(false)
            if (onSetSelectionUris()) {
                batchMatchViewModel.openBatchMatchConfig(BatchMatchType.COVER)
            }
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_match_lyrics),
        icon = LucideIcons.TextSearch,
        iconTint = FabIconColors.amber,
        onClick = {
            onExpandedChange(false)
            if (onSetSelectionUris()) {
                batchMatchViewModel.openBatchMatchConfig(BatchMatchType.LYRICS)
            }
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_batch_match_metadata),
        icon = LucideIcons.Tags,
        iconTint = FabIconColors.violet,
        onClick = {
            onExpandedChange(false)
            if (onSetSelectionUris()) {
                batchMatchViewModel.openBatchMatchConfig(BatchMatchType.METADATA)
            }
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_delete),
        icon = LucideIcons.Trash,
        iconTint = FabIconColors.red,
        onClick = {
            onExpandedChange(false)
            showBatchDeleteDialog = true
        }
    )

    FabMenuItem(
        label = stringResource(R.string.action_share),
        icon = LucideIcons.Share2,
        iconTint = FabIconColors.blue,
        onClick = {
            onExpandedChange(false)
            onBatchShare(context, songs)
        }
    )
}
}
