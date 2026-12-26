package com.lonx.lyrico.worker.processor

import com.lonx.audiotag.model.AudioTagData
import com.lonx.lyrico.data.db.entity.BatchTaskEntity
import com.lonx.lyrico.data.db.entity.BatchTaskItemEntity
import com.lonx.lyrico.data.log.AppLog
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.lyrics.LyricsCandidateResult
import com.lonx.lyrico.data.lyrics.LyricsReadingProvider
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.data.plugin.PluginCapability
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.plugin.SourceRuntimeConfig
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.data.song.tag.AudioTagReadOptions
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.domain.lyrics.LyricsRenderer
import com.lonx.lyrico.domain.match.MusicMatchUtils
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsResult
import com.lonx.lyrico.domain.song.usecase.SaveAudioTagsUseCase
import com.lonx.lyrico.plugin.source.SearchSourceProvider
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException

class MatchLyricsProcessor(
    private val audioTagRepository: AudioTagRepository,
    private val saveAudioTagsUseCase: SaveAudioTagsUseCase,
    private val songLibraryRepository: SongLibraryRepository,
    private val searchSourceProvider: SearchSourceProvider,
    private val readings: LyricsReadingProvider
) : BatchTaskProcessor {
    override suspend fun process(
        task: BatchTaskEntity,
        item: BatchTaskItemEntity,
        onProgress: suspend (Float) -> Unit
    ): BatchTaskProcessResult {
        val config = task.configJson?.let { Json.decodeFromString<MatchMetadataTaskConfig>(it) }
            ?: throw BatchTaskSkippedException("No config")
        val mode = config.matchConfig.targetModes[MetadataFieldTarget.LYRICS]
            ?: MetadataWriteMode.DISABLED
        if (mode == MetadataWriteMode.DISABLED) {
            throw BatchTaskSkippedException("Lyrics matching is disabled")
        }

        val song = songLibraryRepository.getSongByUri(item.songUri)
            ?: throw BatchTaskSkippedException("Song not found")
        val current = if (mode == MetadataWriteMode.SUPPLEMENT || config.lyricRenderConfig?.annotation?.enabled == true) {
            audioTagRepository.read(song.uri, AudioTagReadOptions(strict = true, readPictures = false))
        } else null
        if (mode == MetadataWriteMode.SUPPLEMENT && !current?.lyrics.isNullOrBlank()) {
            throw BatchTaskSkippedException("Lyrics already exist")
        }

        val sources = config.resolveSources(
            searchSourceProvider.getSources(PluginSourceType.LYRICS),
            PluginSourceType.LYRICS
        )
        if (sources.isEmpty()) throw BatchTaskSkippedException("No enabled lyrics source")
        sources.forEach { source ->
            source.applyConfig(SourceRuntimeConfig(config.sourceSettings[source.id].orEmpty()))
        }

        val requestSong = SongSearchResult(
            id = song.uri,
            pluginId = "",
            pluginName = "",
            title = song.title.orEmpty(),
            artist = song.artist.orEmpty(),
            album = song.album.orEmpty(),
            duration = song.durationMilliseconds.toLong(),
            date = song.date.orEmpty()
        )
        val queries = MusicMatchUtils.buildSearchQueries(song, config.matchConfig.preferFileName)
        var best: ScoredLyricsCandidate? = null

        sources.forEachIndexed { sourceIndex, source ->
            val candidate = try {
                source.withSession {
                    if (PluginCapability.SEARCH_SONGS in source.capabilities) {
                        val searchResults = mutableListOf<SongSearchResult>()
                        for (query in queries) {
                            searchResults += source.searchSongs(
                                keyword = query,
                                separator = config.separator,
                                pageSize = 3
                            )
                        }
                        val songCandidate = searchResults
                            .mapIndexed { index, result ->
                                result to MusicMatchUtils.calculateMatchScore(
                                    result = result,
                                    song = song,
                                    preferFileName = config.matchConfig.preferFileName,
                                    rankIndex = index
                                )
                            }
                            .maxByOrNull { it.second }
                        songCandidate?.let { (result, score) ->
                            source.getLyricsCandidates(result).firstOrNull()?.let { loaded ->
                                ScoredLyricsCandidate(loaded, source.id, score)
                            }
                        }
                    } else {
                        source.getLyricsCandidates(requestSong, pageSize = 5)
                            .mapIndexed { index, candidate ->
                                ScoredLyricsCandidate(
                                    candidate = candidate,
                                    sourceId = source.id,
                                    score = MusicMatchUtils.calculateMatchScore(
                                        result = candidate.song,
                                        song = song,
                                        preferFileName = config.matchConfig.preferFileName,
                                        rankIndex = index
                                    )
                                )
                            }
                            .maxByOrNull { it.score }
                    }
                }
            } catch (throwable: Exception) {
                if (throwable is CancellationException) throw throwable
                AppLog.record(AppLogType.BATCH, "LyricsMatch", "Lyrics source unusable",
                    "task=${task.taskId}\nitem=${item.itemId}\nuri=${song.uri}\nsource=${source.id}\nreason=${throwable.message}", relatedId = song.uri)
                null
            }
            AppLog.record(AppLogType.BATCH, "LyricsMatch", "Lyrics source candidate evaluated",
                "uri=${song.uri}\nsource=${source.id}\ncandidate=${candidate?.candidate?.song?.id}\nscore=${candidate?.score}\nthreshold=$MIN_MATCH_SCORE",
                relatedId = song.uri)
            if (candidate != null && candidate.score > (best?.score ?: Double.NEGATIVE_INFINITY)) {
                best = candidate
            }
            onProgress(0.1f + 0.6f * (sourceIndex + 1) / sources.size)
        }

        AppLog.record(AppLogType.BATCH, "LyricsMatch", "Lyrics match decision",
            "uri=${song.uri}\nsource=${best?.sourceId}\ncandidate=${best?.candidate?.song?.id}\nscore=${best?.score}\nthreshold=$MIN_MATCH_SCORE\n" +
                "accepted=${best?.let { it.score >= MIN_MATCH_SCORE } == true}", relatedId = song.uri,
            level = if (best?.let { it.score >= MIN_MATCH_SCORE } == true) AppLogLevel.DEBUG else AppLogLevel.INFO)
        val selected = best?.takeIf { it.score >= MIN_MATCH_SCORE }
            ?: throw BatchTaskSkippedException("No reliable lyrics match")
        val renderConfig = requireNotNull(config.lyricRenderConfig) { "Lyrics task snapshot was not prepared" }
        val encoded = LyricsRenderer.render(selected.candidate.lyrics, renderConfig,
            readings = readings, songLanguage = current?.language?.takeIf { it.isNotBlank() }
                ?: selected.candidate.song.fields["language"])
        if (encoded.isBlank()) throw BatchTaskSkippedException("Lyrics are empty")

        onProgress(0.85f)
        val result = saveAudioTagsUseCase.patch(song.uri, AudioTagData(lyrics = encoded))
        if (result !is SaveAudioTagsResult.Success) throw Exception("Write failed")
        onProgress(1f)
        return BatchTaskProcessResult()
    }

    private data class ScoredLyricsCandidate(
        val candidate: LyricsCandidateResult,
        val sourceId: String,
        val score: Double
    )

    private companion object {
        const val MIN_MATCH_SCORE = 0.72
    }
}
