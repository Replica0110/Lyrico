package com.lonx.lyrico.ui.screens.log

import android.content.ClipData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.AppLogEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.LogFileReference
import com.lonx.lyrico.data.log.LogRetentionOption
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.options
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
@Destination<RootGraph>(route = "app_logs")
fun AppLogScreen(
    navigator: DestinationsNavigator,
    target: String? = null,
) {
    val viewModel: AppLogViewModel = koinViewModel()
    val clipboardManager = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = LocalTopMessages.current
    var selectedLevel by remember { mutableStateOf<AppLogLevel?>(null) }
    var selectedType by remember { mutableStateOf<AppLogType?>(null) }
    var selectedLog by remember { mutableStateOf<AppLogEntity?>(null) }
    var selectedLogIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDetailSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var pendingDeleteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var pendingExportIds by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    val copiedMessage = stringResource(R.string.msg_copied_to_clipboard)
    val logRetentionOption by viewModel.logRetentionOption.collectAsState()
    val resources = LocalResources.current
    val engine = LocalUiEngine.current
    val logRetentionItems = Setting.LogRetention.options(resources, engine)
    val selectedLogRetentionIndex = LogRetentionOption.entries.indexOf(logRetentionOption).coerceAtLeast(0)
    val filteredLogs by remember(viewModel, selectedLevel, selectedType) {
        viewModel.observeLogs(selectedLevel, selectedType)
    }.collectAsState(initial = emptyList())
    var preparingDelete by remember { mutableStateOf(false) }
    val prepareDelete: () -> Unit = {
        if (!preparingDelete) {
            preparingDelete = true
            val level = selectedLevel
            val type = selectedType
            scope.launch {
                try {
                    pendingDeleteIds = viewModel.getMatchingIds(level, type)
                    showDeleteConfirmDialog = pendingDeleteIds.isNotEmpty()
                } finally {
                    preparingDelete = false
                }
            }
        }
    }

    val levelLabels = Setting.LogLevel.options(resources, engine)
    val typeLabels = Setting.LogType.options(resources, engine)
    val selectedLevelIndex = remember(selectedLevel) {
        selectedLevel?.let { level -> AppLogLevel.entries.indexOf(level) + 1 } ?: 0
    }
    val selectedTypeIndex = remember(selectedType) {
        selectedType?.let { type -> AppLogType.entries.indexOf(type) + 1 } ?: 0
    }

    LaunchedEffect(filteredLogs) {
        val visibleIds = filteredLogs.mapTo(mutableSetOf()) { it.id }
        selectedLogIds = selectedLogIds.intersect(visibleIds)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { viewModel.exportLogs(context, it, pendingExportIds) }
        pendingExportIds = null
    }
    val onExport = {
        pendingExportIds = filteredLogs.map { it.id }
        exportLauncher.launch("lyrico_log_${System.currentTimeMillis()}.log")
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AppLogEvent.ShowMessage -> {
                    event.message.asString(context)?.let { text ->
                        if ((event.message as? UiMessage.StringResource)?.resId == R.string.app_log_export_success) {
                            messages.show(text, MessageKind.Success)
                        } else {
                            messages.show(diagnosticMessage(text))
                        }
                    }
                }
            }
        }
    }

    when (engine) {
        UiEngine.SALT -> AppLogPageSalt(
            target = target,
            logs = filteredLogs,
            levelLabels = levelLabels,
            typeLabels = typeLabels,
            selectedLevelIndex = selectedLevelIndex,
            selectedTypeIndex = selectedTypeIndex,
            logRetentionItems = logRetentionItems,
            selectedLogRetentionIndex = selectedLogRetentionIndex,
            selectedLog = selectedLog,
            showDetailSheet = showDetailSheet,
            onBack = { navigator.popBackStack() },
            onExport = onExport,
            onDelete = prepareDelete,
            onLevelSelected = { index ->
                selectedLevel = if (index == 0) null else AppLogLevel.entries[index - 1]
            },
            onTypeSelected = { index ->
                selectedType = if (index == 0) null else AppLogType.entries[index - 1]
            },
            onRetentionSelected = { index ->
                viewModel.setLogRetentionOption(LogRetentionOption.entries[index])
            },
            onLogClick = {
                selectedLog = it
                showDetailSheet = true
            },
            onDismissDetail = { showDetailSheet = false },
            onDismissDetailFinished = {
                showDetailSheet = false
                selectedLog = null
            },
            onCopyLog = { log ->
                scope.launch {
                    val clipData = ClipData.newPlainText("copy log", log.formatForCopy())
                    clipboardManager.setClipEntry(ClipEntry(clipData))
                    messages.copied(copiedMessage)
                }
                showDetailSheet = false
            },
        )

        UiEngine.MIUIX -> AppLogPageMiuix(
            target = target,
            logs = filteredLogs,
            levelLabels = levelLabels,
            typeLabels = typeLabels,
            selectedLevelIndex = selectedLevelIndex,
            selectedTypeIndex = selectedTypeIndex,
            logRetentionItems = logRetentionItems,
            selectedLogRetentionIndex = selectedLogRetentionIndex,
            selectedLog = selectedLog,
            showDetailSheet = showDetailSheet,
            onBack = { navigator.popBackStack() },
            onExport = onExport,
            onDelete = prepareDelete,
            onLevelSelected = { index ->
                selectedLevel = if (index == 0) null else AppLogLevel.entries[index - 1]
            },
            onTypeSelected = { index ->
                selectedType = if (index == 0) null else AppLogType.entries[index - 1]
            },
            onRetentionSelected = { index ->
                viewModel.setLogRetentionOption(LogRetentionOption.entries[index])
            },
            onLogClick = {
                selectedLog = it
                showDetailSheet = true
            },
            onDismissDetail = { showDetailSheet = false },
            onDismissDetailFinished = {
                showDetailSheet = false
                selectedLog = null
            },
            onCopyLog = { log ->
                scope.launch {
                    val clipData = ClipData.newPlainText("copy log", log.formatForCopy())
                    clipboardManager.setClipEntry(ClipEntry(clipData))
                    messages.copied(copiedMessage)
                }
                showDetailSheet = false
            },
        )
    }

    YesNoDialog(
        show = showDeleteConfirmDialog,
        title = stringResource(R.string.app_log_delete_title),
        summary = stringResource(R.string.app_log_delete_message, pendingDeleteIds.size),
        onDismissRequest = { showDeleteConfirmDialog = false },
        onDismissFinished = {
            if (!showDeleteConfirmDialog) pendingDeleteIds = emptyList()
        },
        onConfirm = {
            viewModel.deleteLogs(pendingDeleteIds)
            selectedLogIds = emptySet()
            showDeleteConfirmDialog = false
        },
    )
}

internal val AppLogEntity.displayRelatedId: String?
    get() = relatedId?.let {
        if (level <= AppLogLevel.INFO) LogFileReference.compact(it) else it
    }

internal fun AppLogEntity.formatForCopy(): String = buildString {
    appendLine("${formatDateTime(createdAt)} [$level/$type] $tag")
    appendLine(message)
    displayRelatedId?.let { appendLine("Related: $it") }
    detail?.takeIf { it.isNotBlank() }?.let {
        appendLine()
        appendLine(it)
    }
}

internal fun formatTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

internal fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
