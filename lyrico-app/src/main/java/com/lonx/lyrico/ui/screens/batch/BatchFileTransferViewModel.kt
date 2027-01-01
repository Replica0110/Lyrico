package com.lonx.lyrico.ui.screens.batch

import android.net.Uri
import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.export.ExportDestination
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.worker.BatchTaskScheduler
import com.lonx.lyrico.worker.processor.BatchExportTaskConfig
import com.lonx.lyrico.worker.processor.LyricsImportTaskConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.json.Json

internal data class BatchFileTransferUiState(
    val isRunning: Boolean = false,
    val progress: Pair<Int, Int>? = null,
    val successCount: Int = 0,
    val failureCount: Int = 0,
    val skippedCount: Int = 0,
    val totalTimeMillis: Long = 0,
    val showProgressDialog: Boolean = false,
    val errorMessage: UiMessage? = null,
    val taskStatus: BatchTaskStatus? = null,
    val taskError: String? = null,
    val currentTaskId: String? = null,
    val taskType: BatchTaskType = BatchTaskType.EXPORT_LYRICS,
)

internal class BatchFileTransferViewModel(
    private val songLibraryRepository: SongLibraryRepository,
    private val batchTaskRepository: BatchTaskRepository,
    private val batchTaskScheduler: BatchTaskScheduler,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BatchFileTransferUiState())
    val uiState: StateFlow<BatchFileTransferUiState> = _uiState.asStateFlow()

    private var pendingFolder = savedStateHandle.get<Transfer>("pendingFolder")
    private var taskJob = viewModelScope.launch {
        if (pendingFolder != null) return@launch
        val active = batchTaskRepository.getActiveTasks().filter {
            it.type == BatchTaskType.IMPORT_LYRICS || it.type == BatchTaskType.EXPORT_LYRICS ||
                it.type == BatchTaskType.EXPORT_COVER
        }.maxByOrNull { it.createdAt } ?: return@launch
        observeTask(active.taskId, active.type)
    }

    fun confirm(
        uris: Set<String>,
        taskType: BatchTaskType,
        selectFolder: Boolean,
        overwrite: Boolean = false,
        openFolderPicker: () -> Unit,
    ) {
        if (uris.isEmpty() || _uiState.value.isRunning || pendingFolder != null) return
        taskJob.cancel()
        val transfer = Transfer(uris.toList(), taskType, overwrite)
        if (selectFolder) {
            pendingFolder = transfer
            // 大批量选择留在内存，避免把整座曲库的 URI 放入 Activity 的保存状态。
            if (transfer.uris.sumOf { it.length + 4 } <= 32 * 1024) {
                savedStateHandle["pendingFolder"] = transfer
            }
            openFolderPicker()
        } else {
            start(transfer, null)
        }
    }

    fun onFolderSelected(uri: Uri?, persistPermission: (folder: Uri, writable: Boolean) -> Boolean) {
        val transfer = pendingFolder
        pendingFolder = null
        savedStateHandle.remove<Transfer>("pendingFolder")
        if (uri == null) return
        if (transfer == null) {
            _uiState.update { it.copy(errorMessage = UiMessage.StringResource(R.string.batch_selection_expired)) }
            return
        }
        if (!persistPermission(uri, transfer.type != BatchTaskType.IMPORT_LYRICS)) {
            _uiState.update { it.copy(errorMessage = UiMessage.StringResource(R.string.batch_folder_permission_failed)) }
            return
        }
        start(transfer, uri)
    }

    private fun start(transfer: Transfer, treeUri: Uri?) {
        val configJson = when (transfer.type) {
            BatchTaskType.IMPORT_LYRICS -> Json.encodeToString(
                LyricsImportTaskConfig(sourceTreeUri = treeUri?.toString(), overwrite = transfer.overwrite)
            )
            BatchTaskType.EXPORT_LYRICS, BatchTaskType.EXPORT_COVER -> Json.encodeToString(
                BatchExportTaskConfig(
                    destinationTreeUri = treeUri?.toString(),
                    destination = if (treeUri == null) {
                        ExportDestination.AUDIO_DIRECTORY
                    } else {
                        ExportDestination.SELECTED_DIRECTORY
                    },
                )
            )
            else -> error("Unsupported file transfer: ${transfer.type}")
        }
        _uiState.value = BatchFileTransferUiState(
            showProgressDialog = true,
            isRunning = true,
            progress = 0 to transfer.uris.size,
            taskType = transfer.type,
        )
        taskJob = viewModelScope.launch {
            val taskId = try {
                val songs = songLibraryRepository.getBatchTaskSongs(transfer.uris)
                if (songs.isEmpty()) {
                    _uiState.value = BatchFileTransferUiState(
                        errorMessage = UiMessage.StringResource(R.string.no_song_selected)
                    )
                    return@launch
                }
                batchTaskScheduler.schedule(transfer.type, songs, configJson)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val message = error.localizedMessage?.let {
                    UiMessage.StringResource(R.string.msg_save_failed_with_reason, it)
                } ?: UiMessage.StringResource(R.string.batch_task_status_failed)
                _uiState.value = BatchFileTransferUiState(errorMessage = message)
                return@launch
            }
            observeTask(taskId, transfer.type)
        }
    }

    fun abort() {
        val taskId = _uiState.value.currentTaskId
        if (taskId == null) {
            taskJob.cancel()
            _uiState.update { it.copy(isRunning = false, showProgressDialog = false) }
        } else {
            batchTaskScheduler.cancel(taskId)
            viewModelScope.launch {
                batchTaskRepository.markCancelled(taskId)
            }
        }
    }

    fun closeProgressDialog() {
        _uiState.update { if (it.isRunning) it else it.copy(showProgressDialog = false) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun observeTask(taskId: String, taskType: BatchTaskType) {
        _uiState.update {
            it.copy(
                currentTaskId = taskId,
                taskType = taskType,
                showProgressDialog = true,
                isRunning = true,
            )
        }
        batchTaskRepository.observeTask(taskId).first { task ->
            if (task == null) {
                _uiState.value = BatchFileTransferUiState()
                return@first true
            }
            val running = task.status == BatchTaskStatus.RUNNING || task.status == BatchTaskStatus.QUEUED
            _uiState.update {
                it.copy(
                    progress = task.current to task.total,
                    successCount = task.successCount,
                    failureCount = task.failureCount,
                    skippedCount = task.skippedCount,
                    isRunning = running,
                    taskStatus = task.status,
                    taskError = task.errorMessage?.takeIf { message -> message.isNotBlank() },
                    totalTimeMillis = if (task.startedAt != null && task.finishedAt != null) {
                        task.finishedAt - task.startedAt
                    } else 0L
                )
            }
            !running
        }
    }

    @Parcelize
    private data class Transfer(val uris: List<String>, val type: BatchTaskType, val overwrite: Boolean) : Parcelable
}
