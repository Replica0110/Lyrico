package com.lonx.lyrico.worker.processor

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogRepository
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.log.recordOperation
import com.lonx.lyrico.data.settings.ReplayGainPeakMode
import com.lonx.lyrico.data.settings.ReplayGainSettings
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsResult
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.platform.audio.AudioDecodeError
import com.lonx.lyrico.platform.audio.ReplayGainAnalysis
import com.lonx.lyrico.platform.audio.ReplayGainCalculateState
import com.lonx.lyrico.platform.audio.ReplayGainScanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.single
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ReplayGainTaskConfig(
    val concurrency: Int,
    val targetLoudness: Double? = null,
    val peakMode: ReplayGainPeakMode? = null
)

class ReplayGainProcessor(
    private val songLibraryRepository: SongLibraryRepository,
    private val saveAudioTagsUseCase: SaveAudioTagsUseCase,
    private val replayGainScanner: ReplayGainScanner,
    private val settingsRepository: SettingsRepository,
    private val audioTagRepository: AudioTagRepository,
    private val appLogRepository: AppLogRepository? = null,
    private val formatError: (AudioDecodeError) -> String,
) : BatchTaskProcessor {

    override suspend fun process(
        task: BatchTaskEntity,
        item: BatchTaskItemEntity,
        onProgress: suspend (Float) -> Unit
    ): BatchTaskProcessResult {
        val song = songLibraryRepository.getSongByUri(item.songUri)
            ?: throw BatchTaskSkippedException("Song not found")

        val config = task.configJson?.let {
            Json.decodeFromString<ReplayGainTaskConfig>(it)
        } ?: throw BatchTaskSkippedException("No config")
        val replayGainSettings = config.toReplayGainSettingsOrNull()
            ?: settingsRepository.getReplayGainSettings()

        // Library metadata can be stale after tags are removed or edited externally.
        // Only complete track ReplayGain tags for the current target loudness can skip.
        checkReplayGainTags(
            audioTagRepository,
            song.uri,
            replayGainScanner.formatReferenceLoudness(replayGainSettings.targetLoudness)
        ) { detail, skipped ->
            appLogRepository?.recordOperation(AppLogType.BATCH, "ReplayGainProcessor",
                if (skipped) "ReplayGain skipped: complete tags for current target" else "ReplayGain requires analysis",
                "task=${task.taskId}\nitem=${item.itemId}\nuri=${song.uri}\npeakMode=${replayGainSettings.peakMode}\n$detail", song.uri,
                if (skipped) AppLogLevel.INFO else AppLogLevel.DEBUG)
        }

        val analysis = replayGainScanner.analyze(item.songUri, replayGainSettings.peakMode)
            .collectAnalysis(formatError, onProgress)

        val tagData = AudioTagData(
            replayGainTrackGain = replayGainScanner.formatGain(
                analysis,
                replayGainSettings.targetLoudness
            ),
            replayGainTrackPeak = replayGainScanner.formatPeak(analysis.peak),
            replayGainReferenceLoudness = replayGainScanner.formatReferenceLoudness(
                replayGainSettings.targetLoudness
            )
        )

        val result = saveAudioTagsUseCase.patch(item.songUri, tagData)
        if (result !is SaveAudioTagsResult.Success) {
            throw Exception("Write failed")
        }

        return BatchTaskProcessResult()
    }
}

internal suspend fun Flow<ReplayGainCalculateState>.collectAnalysis(
    formatError: (AudioDecodeError) -> String,
    onProgress: suspend (Float) -> Unit,
): ReplayGainAnalysis = mapNotNull { state ->
    when (state) {
        is ReplayGainCalculateState.Progress -> {
            onProgress(state.percent)
            null
        }
        is ReplayGainCalculateState.Success -> state.analysis
        is ReplayGainCalculateState.Failed -> error(formatError(state.error))
        ReplayGainCalculateState.Cancelled -> throw CancellationException("ReplayGain scan cancelled")
    }
}.single()

internal fun ReplayGainTaskConfig.toReplayGainSettingsOrNull(): ReplayGainSettings? {
    val targetLoudness = targetLoudness ?: return null
    val peakMode = peakMode ?: return null
    return ReplayGainSettings(targetLoudness, peakMode)
}

internal suspend fun checkReplayGainTags(
    repository: AudioTagRepository,
    uri: String,
    expectedReferenceLoudness: String,
    report: suspend (String, Boolean) -> Unit = { _, _ -> }
) {
    val tag = repository.read(uri, AudioTagReadOptions(strict = true, readPictures = false))
    val hasCompleteTrackReplayGain = !tag.replayGainTrackGain.isNullOrBlank() &&
        !tag.replayGainTrackPeak.isNullOrBlank() &&
        !tag.replayGainReferenceLoudness.isNullOrBlank()
    val hasCurrentReferenceLoudness = tag.replayGainReferenceLoudness == expectedReferenceLoudness
    report("trackGainPresent=${!tag.replayGainTrackGain.isNullOrBlank()}\ntrackPeakPresent=${!tag.replayGainTrackPeak.isNullOrBlank()}\n" +
        "storedReference=${tag.replayGainReferenceLoudness}\nexpectedReference=$expectedReferenceLoudness",
        hasCompleteTrackReplayGain && hasCurrentReferenceLoudness)
    if (hasCompleteTrackReplayGain && hasCurrentReferenceLoudness) {
        throw BatchTaskSkippedException("ReplayGain already exists")
    }
}
