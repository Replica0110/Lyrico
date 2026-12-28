package com.lonx.lyrico.ui.screens.batch

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.audiotag.model.CustomTagField
import com.lonx.audiotag.model.frontCoverOrFallback
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchTaskRepository
import com.lonx.lyrico.data.batch.BatchTaskStatus
import com.lonx.lyrico.data.batch.BatchTaskType
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.editfield.CustomTagKey
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.editfield.EditFieldDefinition
import com.lonx.lyrico.data.editfield.EditFieldScene
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.search.SongSearchRepository
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.ui.SharedSelectionManager
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.worker.BatchTaskScheduler
import com.lonx.lyrico.worker.processor.EditTagsTaskConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json


/**
 * 可批量编辑的标签字段枚举
 */
enum class BatchEditField(val target: MetadataFieldTarget) {
    TITLE(MetadataFieldTarget.TITLE),
    ARTIST(MetadataFieldTarget.ARTIST),
    ALBUM_ARTIST(MetadataFieldTarget.ALBUM_ARTIST),
    ALBUM(MetadataFieldTarget.ALBUM),
    DATE(MetadataFieldTarget.DATE),
    LANGUAGE(MetadataFieldTarget.LANGUAGE),
    GENRE(MetadataFieldTarget.GENRE),
    TRACK_NUMBER(MetadataFieldTarget.TRACK_NUMBER),
    DISC_NUMBER(MetadataFieldTarget.DISC_NUMBER),
    COMPOSER(MetadataFieldTarget.COMPOSER),
    LYRICIST(MetadataFieldTarget.LYRICIST),
    COPYRIGHT(MetadataFieldTarget.COPYRIGHT),
    COMMENT(MetadataFieldTarget.COMMENT),
    LYRICS(MetadataFieldTarget.LYRICS),
    REPLAY_GAIN_TRACK_GAIN(MetadataFieldTarget.REPLAY_GAIN_TRACK_GAIN),
    REPLAY_GAIN_TRACK_PEAK(MetadataFieldTarget.REPLAY_GAIN_TRACK_PEAK),
    REPLAY_GAIN_ALBUM_GAIN(MetadataFieldTarget.REPLAY_GAIN_ALBUM_GAIN),
    REPLAY_GAIN_ALBUM_PEAK(MetadataFieldTarget.REPLAY_GAIN_ALBUM_PEAK),
    REPLAY_GAIN_REFERENCE_LOUDNESS(MetadataFieldTarget.REPLAY_GAIN_REFERENCE_LOUDNESS),
    COVER(MetadataFieldTarget.COVER),
    RATING(MetadataFieldTarget.RATING);

    val labelResId: Int get() = target.labelRes
}

data class BatchEditUiState(
    val songCount: Int = 0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saveProgress: Int = 0,
    val saveTotal: Int = 0,
    val saveSuccess: Boolean? = null,
    val saveResultMessage: UiMessage? = null,
    val errorMessage: UiMessage? = null,

    /** 各字段当前编辑值（"<keep>"表示不修改） */
    val title: String = "<keep>",
    val artist: String = "<keep>",
    val albumArtist: String = "<keep>",
    val album: String = "<keep>",
    val date: String = "<keep>",
    val language: String = "<keep>",
    val genre: String = "<keep>",
    val trackNumber: String = "<keep>",
    val discNumber: String = "<keep>",
    val composer: String = "<keep>",
    val lyricist: String = "<keep>",
    val copyright: String = "<keep>",
    val comment: String = "<keep>",
    val lyrics: String = "<keep>",
    val rating: Int = 0,
    val ratingModified: Boolean = false,

    /** 封面相关 */
    val coverUri: Any? = null,
    val removeCover: Boolean = false,

    /** 歌词偏移（毫秒），0 表示不偏移 */
    val lyricsOffset: Long = 0L,

    /** 回放增益（"<keep>"表示不修改，""表示清除） */
    val replayGainTrackGain: String = "<keep>",
    val replayGainTrackPeak: String = "<keep>",
    val replayGainAlbumGain: String = "<keep>",
    val replayGainAlbumPeak: String = "<keep>",
    val replayGainReferenceLoudness: String = "<keep>",

    /** 自定义标签 */
    val customFields: List<CustomTagField> = emptyList(),

    /** 保存进度显示相关字段 */
    val saveProgressBottomSheet: Boolean = false,  // 是否显示保存进度对话框
    val currentFile: String = "",  // 当前处理的文件名
    val successCount: Int = 0,  // 成功计数
    val skippedCount: Int = 0,  // 跳过计数
    val failureCount: Int = 0,  // 失败计数
    val saveTimeMillis: Long = 0,  // 保存总用时（毫秒）
    val selectedSongsVersion: Int = 0,
    val customTagPreviewVersion: Int = 0
) {
    /** 传给批处理任务的偏移值：0 表示不偏移（空串），任务配置沿用字符串以兼容历史任务。 */
    val lyricsOffsetForTask: String
        get() = lyricsOffset.takeIf { it != 0L }?.toString().orEmpty()
}

data class BatchEditPreview(
    val songUri: String,
    val fileName: String,
    val changeCount: Int,
    val loadChanges: suspend () -> List<BatchEditPreviewChange>
)

data class BatchEditPreviewChange(
    val labelResId: Int?,
    val customLabel: String?,
    val oldValue: String,
    val newValue: String
)

data class BatchEditSelectableValue(
    val value: String,
    val sourceUri: String
)

data class BatchEditSelectableCover(
    val title: String,
    val summary: String,
    val sourceUri: String,
    val previewUri: String,
    val fileLastModified: Long
)

class BatchEditViewModel(
    private val songLibraryRepository: SongLibraryRepository,
    private val songSearchRepository: SongSearchRepository,
    private val audioTagRepository: AudioTagRepository,
    selectionManager: SharedSelectionManager,
    private val batchTaskRepository: BatchTaskRepository,
    private val batchTaskScheduler: BatchTaskScheduler,
    private val editFieldConfigRepository: EditFieldConfigRepository,
) : ViewModel() {

    private val TAG = "BatchEditVM"
    private var saveJob: Job? = null
    private var observeJob: Job? = null
    private var currentTaskId: String? = null
    private var customTagPreviewValues: Map<String, Map<String, String>> = emptyMap()

    private val _uiState = MutableStateFlow(BatchEditUiState())
    val uiState: StateFlow<BatchEditUiState> = _uiState.asStateFlow()

    /** 批量编辑页按配置排序后的可见字段。 */
    val collapsedFields = editFieldConfigRepository.configFlow.map { it.collapsedFields }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun setFieldExpanded(code: String, expanded: Boolean) {
        viewModelScope.launch { editFieldConfigRepository.setExpanded(code, expanded) }
    }

    val visibleFields: StateFlow<List<EditFieldDefinition>> =
        editFieldConfigRepository.configFlow
            .map { config ->
                config.visibleFieldsForScene(EditFieldScene.BatchEdit)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    private val selectedUris = selectionManager.selectedUris.value.toList()
    private var selectedSongs: List<SongMetadataRow> = emptyList()
    private val loadSelectionJob = viewModelScope.launch {
        selectedSongs = songLibraryRepository.getSongsWithTags(selectedUris)
        _uiState.update { it.copy(selectedSongsVersion = it.selectedSongsVersion + 1) }
    }

    init {
        _uiState.update { it.copy(songCount = selectedUris.size) }
        viewModelScope.launch {
            val runningTask = batchTaskRepository.getRunningTaskByType(BatchTaskType.EDIT_TAGS)
            if (runningTask != null) {
                startSaving(runningTask.total)
                resumeObservingTask(runningTask.taskId)
            }
        }
    }

    // ── 标签值更新 ──────────────────────────────────────────

    /** 文本字段统一入口；字段与草稿属性的对应关系见 [withDraftValue]。 */
    fun updateField(field: BatchEditField, value: String) {
        _uiState.update { it.withDraftValue(field, value) }
    }

    fun updateRating(value: Int) {
        _uiState.update { it.copy(rating = value, ratingModified = true) }
    }

    fun resetRating() {
        _uiState.update { it.copy(rating = 0, ratingModified = false) }
    }

    fun updateLyricsOffset(offsetMs: Long) {
        _uiState.update { it.withLyricsOffset(offsetMs) }
    }

    // ── 自定义标签 ──────────────────────────────────────────

    fun setCustomFieldValue(key: String, value: String) {
        val normalizedKey = normalizeCustomTagKey(key) ?: return

        _uiState.update { state ->
            val nextFields = state.customFields
                .filterNot { it.key.equals(normalizedKey, ignoreCase = true) }
                .toMutableList()

            nextFields += CustomTagField(normalizedKey, value)

            state.copy(
                customFields = nextFields,
            )
        }
    }

    fun keepCustomField(key: String) {
        val normalizedKey = normalizeCustomTagKey(key) ?: return

        _uiState.update { state ->
            state.copy(
                customFields = state.customFields
                    .filterNot { it.key.equals(normalizedKey, ignoreCase = true) },
            )
        }
    }

    fun addCustomFieldAndShow(key: String, value: String, name: String) {
        val normalizedKey = normalizeCustomTagKey(key) ?: return

        viewModelScope.launch {
            editFieldConfigRepository.addCustomTag(normalizedKey, name)
        }

        setCustomFieldValue(normalizedKey, value)
    }

    private fun normalizeCustomTagKey(input: String): String? = CustomTagKey.normalize(input)

    // ── 封面管理 ──────────────────────────────────────────

    fun updateCover(uri: Uri) {
        _uiState.update { it.copy(coverUri = uri, removeCover = false) }
    }

    fun removeCover() {
        _uiState.update { it.copy(coverUri = null, removeCover = true) }
    }

    fun revertCover() {
        _uiState.update { it.copy(coverUri = null, removeCover = false) }
    }

    suspend fun getSelectedSongFieldValues(field: BatchEditField): List<BatchEditSelectableValue> =
        withContext(Dispatchers.IO) {
            loadSelectionJob.join()
            if (field == BatchEditField.LYRICS) {
                songSearchRepository.getDistinctLyricPreviews(selectedSongs.map { it.song.uri })
                    .map { BatchEditSelectableValue(it.preview, it.sourceUri) }
            } else {
                selectedSongs.mapNotNull { row ->
                    val value = field.readSongValue(row).trim(' ')
                    if (value.isEmpty()) null else BatchEditSelectableValue(value, row.song.uri)
                }.distinctBy { it.value }
            }
        }

    suspend fun getSelectedSongLyrics(uri: String): String? =
        songLibraryRepository.getLyrics(uri)?.trim(' ')?.takeIf { it.isNotEmpty() }

    suspend fun getSelectedSongCustomTagValues(key: String): List<BatchEditSelectableValue> =
        withContext(Dispatchers.IO) {
            val normalizedKey = normalizeCustomTagKey(key) ?: return@withContext emptyList()
            loadSelectionJob.join()

            selectedSongs.mapNotNull { (song) ->
                val value = try {
                    audioTagRepository.read(song.uri, AudioTagReadOptions(readPictures = false))
                        .customFields
                        .firstOrNull { field ->
                            normalizeCustomTagKey(field.key) == normalizedKey
                        }
                        ?.value
                } catch (e: Exception) {
                    Log.e(TAG, "读取已选歌曲自定义标签失败: ${song.uri}", e)
                    null
                }?.takeIf { it.isNotBlank() } ?: return@mapNotNull null

                BatchEditSelectableValue(value, song.uri)
            }.distinctBy { it.value }
        }

    suspend fun getSelectedSongCovers(): List<BatchEditSelectableCover> =
        withContext(Dispatchers.IO) {
            loadSelectionJob.join()
            selectedSongs.map { (song) ->
                BatchEditSelectableCover(
                    title = song.title?.takeIf { title -> title.isNotBlank() } ?: song.fileName,
                    summary = song.artist.orEmpty(),
                    sourceUri = song.uri,
                    previewUri = song.uri,
                    fileLastModified = song.fileLastModified
                )
            }
        }

    suspend fun getSelectedSongCover(uri: String): Any? =
        withContext(Dispatchers.IO) {
            try {
                val tagData = audioTagRepository.read(uri)
                tagData.pictures.frontCoverOrFallback()?.data
            } catch (e: Exception) {
                Log.e(TAG, "读取已选歌曲封面失败: $uri", e)
                null
            }
        }

    fun loadCustomTagPreviewValues(keys: List<String>) {
        val normalizedKeys = keys.mapNotNull { normalizeCustomTagKey(it) }.toSet()
        if (normalizedKeys.isEmpty() || selectedUris.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            loadSelectionJob.join()
            val values = selectedSongs.associate { (song) ->
                val customValues = try {
                    audioTagRepository.read(song.uri, AudioTagReadOptions(readPictures = false))
                        .customFields
                        .mapNotNull { field ->
                            val key = normalizeCustomTagKey(field.key) ?: return@mapNotNull null
                            if (key in normalizedKeys) key to field.value else null
                        }
                        .toMap()
                } catch (e: Exception) {
                    Log.e(TAG, "读取自定义标签预览失败: ${song.uri}", e)
                    emptyMap()
                }
                song.uri to customValues
            }

            customTagPreviewValues = values
            _uiState.update {
                it.copy(customTagPreviewVersion = it.customTagPreviewVersion + 1)
            }
        }
    }

    internal fun buildEditPreviews(edits: BatchEditChanges): List<BatchEditPreview> {
        if (selectedSongs.isEmpty()) return emptyList()
        return selectedSongs.mapNotNull { row ->
            val song = row.song
            val count = edits.previewChangeCount(row.hasLyrics)
            if (count == 0) return@mapNotNull null
            val customValues = customTagPreviewValues[song.uri].orEmpty()
            BatchEditPreview(song.uri, song.fileName, count) {
                if (edits.needsLyrics) {
                    withContext(Dispatchers.IO) {
                        val lyrics = if (row.hasLyrics) songLibraryRepository.getLyrics(song.uri) else null
                        edits.previewChanges(row, customValues, lyrics)
                    }
                } else {
                    edits.previewChanges(row, customValues)
                }
            }
        }
    }

    // ── 批量保存 ──────────────────────────────────────────

    fun saveBatchEdit() {
        if (_uiState.value.isSaving || saveJob?.isActive == true || selectedUris.isEmpty()) return

        // 读取字段配置可能挂起，先固定本次提交的草稿并停止长按步进。
        val draft = startSaving(selectedUris.size)
        saveJob = viewModelScope.launch {
            try {
                val visibleFieldCodes = editFieldConfigRepository.configFlow.first()
                    .visibleFieldCodesForScene(EditFieldScene.BatchEdit)
                val songs = songLibraryRepository.getBatchTaskSongs(selectedUris)
                if (songs.isEmpty()) {
                    saveFailed(UiMessage.StringResource(R.string.no_song_selected))
                    return@launch
                }

                val config = BatchEditChanges(draft, visibleFieldCodes).taskConfig
                val taskId = batchTaskScheduler.schedule(
                    type = BatchTaskType.EDIT_TAGS,
                    songs = songs,
                    configJson = Json.encodeToString(EditTagsTaskConfig.serializer(), config)
                )
                resumeObservingTask(taskId)
            } catch (e: CancellationException) {
                if (isActive) closeSaveBottomSheet()
                throw e
            } catch (e: Exception) {
                if (!isActive) return@launch
                Log.e(TAG, "Failed to schedule batch edit", e)
                saveFailed(e.localizedMessage?.let {
                    UiMessage.StringResource(R.string.msg_save_failed_with_reason, it)
                } ?: UiMessage.StringResource(R.string.batch_task_status_failed))
            }
        }
    }

    private fun startSaving(total: Int): BatchEditUiState =
        _uiState.updateAndGet {
            it.copy(
                isSaving = true,
                saveProgressBottomSheet = true,
                saveProgress = 0,
                saveTotal = total,
                currentFile = "",
                successCount = 0,
                skippedCount = 0,
                failureCount = 0,
                saveTimeMillis = 0,
                saveSuccess = null,
                saveResultMessage = null,
                errorMessage = null
            )
        }

    private fun saveFailed(message: UiMessage) {
        _uiState.update {
            it.copy(isSaving = false, saveProgressBottomSheet = false, errorMessage = message)
        }
    }

    private fun resumeObservingTask(taskId: String) {
        observeJob?.cancel()
        currentTaskId = taskId
        observeJob = viewModelScope.launch {
            batchTaskRepository.observeTask(taskId).collect { task ->
                if (task == null) return@collect
                val isRunning = task.status == BatchTaskStatus.RUNNING ||
                        task.status == BatchTaskStatus.QUEUED
                val duration = if (!isRunning && task.startedAt != null && task.finishedAt != null) {
                    task.finishedAt - task.startedAt
                } else {
                    0L
                }
                _uiState.update {
                    it.copy(
                        isSaving = isRunning,
                        saveProgressBottomSheet = true,
                        saveProgress = task.current,
                        saveTotal = task.total,
                        currentFile = task.currentFile ?: "",
                        successCount = task.successCount,
                        skippedCount = task.skippedCount,
                        failureCount = task.failureCount,
                        saveTimeMillis = duration,
                        saveSuccess = if (isRunning) null else task.status == BatchTaskStatus.SUCCEEDED && task.failureCount == 0,
                        saveResultMessage = if (isRunning) {
                            null
                        } else {
                            UiMessage.StringResource(
                                R.string.batch_edit_result_summary,
                                task.successCount,
                                task.total,
                                task.skippedCount,
                                task.failureCount
                            )
                        }
                    )
                }
                if (!isRunning) {
                    currentTaskId = null
                    observeJob?.cancel()
                }
            }
        }
    }

    // ── 状态清理 ──────────────────────────────────────────

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * 关闭保存进度对话框
     */
    fun closeSaveBottomSheet() {
        _uiState.update {
            it.copy(
                saveProgressBottomSheet = false,
                currentFile = "",
                isSaving = false,
                saveTimeMillis = 0,
                successCount = 0,
                skippedCount = 0,
                failureCount = 0
            )
        }
    }

    /**
     * 中止保存
     */
    fun abortSave() {
        val taskId = currentTaskId
        currentTaskId = null
        observeJob?.cancel()
        if (taskId != null) {
            batchTaskScheduler.cancel(taskId)
            viewModelScope.launch {
                batchTaskRepository.markCancelled(taskId)
            }
        }
        saveJob?.cancel()
        saveJob = null
        closeSaveBottomSheet()
    }

    /** 获取同专辑歌曲封面，优先同专辑且同歌手的结果。 */
    suspend fun getSameAlbumCovers(): List<Pair<String, Any?>> {
        val uiState = _uiState.value
        val editedAlbum = uiState.album
        val editedArtist = uiState.artist

        val targetAlbum: String
        val targetArtist: String

        if (editedAlbum != "<keep>" && editedAlbum.isNotBlank()) {
            targetAlbum = editedAlbum
            targetArtist =
                if (editedArtist != "<keep>" && editedArtist.isNotBlank()) editedArtist else ""
        } else {
            loadSelectionJob.join()
            var commonAlbum: String? = null
            var commonArtist: String? = null
            var hasMismatch = false

            for ((song) in selectedSongs) {
                val album = song.album
                val artist = song.artist

                if (commonAlbum == null && commonArtist == null) {
                    commonAlbum = album
                    commonArtist = artist
                } else {
                    if (album != commonAlbum || artist != commonArtist) {
                        hasMismatch = true
                        break
                    }
                }
            }

            if (hasMismatch || commonAlbum.isNullOrBlank()) {
                _uiState.update {
                    it.copy(errorMessage = UiMessage.StringResource(R.string.batch_edit_cover_mismatch))
                }
                return emptyList()
            }

            targetAlbum = commonAlbum
            targetArtist =
                if (editedArtist != "<keep>" && editedArtist.isNotBlank()) editedArtist else (commonArtist
                    ?: "")
        }

        _uiState.update { it.copy(errorMessage = null) }

        val sameAlbumSongs = songLibraryRepository.getSongsByAlbum(targetAlbum, targetArtist)
        for (song in sameAlbumSongs) {
            try {
                val tagData = audioTagRepository.read(song.uri)
                val cover = tagData.pictures.frontCoverOrFallback()?.data
                if (cover != null) {
                    val title = "${song.title} - ${song.artist}"
                    return listOf(title to cover)
                }
            } catch (e: Exception) {
                Log.e(TAG, "读取同专辑歌曲封面失败: ${song.uri}", e)
            }
        }

        return emptyList()
    }

    override fun onCleared() {
        saveJob?.cancel()
        super.onCleared()
    }
}
