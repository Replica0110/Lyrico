package com.lonx.lyrico.ui.screens.field

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.editfield.CustomTagKeyRepository
import com.lonx.lyrico.data.editfield.EditFieldConfig
import com.lonx.lyrico.data.editfield.EditFieldConfigRepository
import com.lonx.lyrico.data.editfield.EditFieldKind
import com.lonx.lyrico.data.editfield.EditFieldRegistry
import com.lonx.lyrico.data.song.library.SongLibraryRepository
import com.lonx.lyrico.data.song.tag.AudioTagRepository
import com.lonx.lyrico.domain.metadata.isTargetBlank
import com.lonx.lyrico.ui.SharedSelectionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FieldSongsUiState(
    val allSongs: List<SongListRow> = emptyList(),
    val songsWithField: List<SongListRow> = emptyList(),
    val songsWithoutField: List<SongListRow> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
)

class FieldSongsViewModel(
    fieldCode: String,
    private val component: Boolean,
    private val customTagKeyRepository: CustomTagKeyRepository,
    private val songLibraryRepository: SongLibraryRepository,
    private val audioTagRepository: AudioTagRepository,
    private val selectionManager: SharedSelectionManager,
    configRepository: EditFieldConfigRepository,
) : ViewModel() {
    private val customKey = EditFieldRegistry.customTagKeyOf(fieldCode)
    val field = EditFieldRegistry.fieldMap[fieldCode]
        ?: customKey?.let { EditFieldConfig(customTags = listOf(it)).customFields.first() }
    val customTagTitle = configRepository.configFlow.map { config ->
        config.customFields.firstOrNull { it.code == fieldCode }?.customTagTitle ?: customKey.orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), customKey.orEmpty())
    private val state = MutableStateFlow(FieldSongsUiState())
    val uiState = state.asStateFlow()
    private var songJob: Job? = null

    private var previousSongs: List<SongListRow> = emptyList()
    private var hasLoaded = false
    // 每页只筛选一个字段，按 URI 和标签更新时间复用封面或歌词判断结果。
    private val fieldCache = mutableMapOf<String, Pair<Long, Boolean>>()

    init {
        selectionManager.exitSelectionMode()
        refresh()
    }

    // Keep one live subscription; the last result is reused when returning to this screen.
    fun refresh() {
        songJob?.cancel()
        songJob = viewModelScope.launch {
            try {
                val definition = requireNotNull(field)
                val library = songLibraryRepository.observeSongsWithTags()
                val source = if (customKey != null) {
                    combine(library, customTagKeyRepository.observeSongUrisByKey(customKey).distinctUntilChanged()) {
                        songs, uris -> songs to uris.toSet()
                    }
                } else {
                    library.map { songs -> songs to emptySet<String>() }
                }
                source.distinctUntilChanged().conflate().collect { (rows, taggedUris) ->
                    val result = withContext(Dispatchers.IO) {
                        val songs = rows.map { it.song }
                        val withField = mutableListOf<SongListRow>()
                        val withoutField = mutableListOf<SongListRow>()
                        val lyricMatches: ((String) -> Boolean)? = when {
                            definition.kind == EditFieldKind.Lyrics -> String::isNotBlank
                            definition.code == "lyrics_offset" -> OFFSET_TAG::containsMatchIn
                            else -> null
                        }
                        if (lyricMatches != null) {
                            val changed = rows.filter { row ->
                                row.hasLyrics && fieldCache[row.song.uri]?.first != row.dbUpdateTime
                            }
                            val matching = songLibraryRepository.getSongUrisWithLyrics(
                                changed.map { it.song.uri }, lyricMatches
                            )
                            changed.forEach { row ->
                                fieldCache[row.song.uri] = row.dbUpdateTime to (row.song.uri in matching)
                            }
                        }
                        var failed = false
                        for (row in rows) {
                            val song = row.song
                            ensureActive()
                            val hasValue = try {
                                when {
                                    lyricMatches != null -> row.hasLyrics && fieldCache[song.uri]?.second == true
                                    component -> EditFieldRegistry.fields
                                        .filter { it.kind == definition.kind }
                                        .any { !row.isTargetBlank(requireNotNull(it.target)) }
                                    customKey != null -> song.uri in taggedUris
                                    definition.code == "picture" -> {
                                        val cached = fieldCache[song.uri]
                                        if (cached?.first == row.dbUpdateTime) cached.second else {
                                            audioTagRepository.read(song.uri).pictures.isNotEmpty().also {
                                                fieldCache[song.uri] = row.dbUpdateTime to it
                                            }
                                        }
                                    }
                                    else -> !row.isTargetBlank(requireNotNull(definition.target))
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // Unreadable songs must not be classified as having an empty field.
                                failed = true
                                continue
                            }
                            if (hasValue) withField.add(song) else withoutField.add(song)
                        }
                        if (fieldCache.isNotEmpty()) fieldCache.keys.retainAll(songs.map { it.uri }.toSet())
                        FieldSongsUiState(allSongs = songs, songsWithField = withField, songsWithoutField = withoutField, isLoading = false, loadFailed = failed)
                    }
                    val songs = result.allSongs
                    if (hasLoaded) {
                        val selected = selectionManager.selectedUris.value
                        val reconciled = reconcileFieldSongSelection(selected, previousSongs, songs)
                        if (selected != reconciled) selectionManager.setUris(reconciled)
                    }
                    previousSongs = songs
                    hasLoaded = true
                    state.value = result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                state.value = state.value.copy(isLoading = false, loadFailed = true)
            }
        }
    }

    private companion object {
        val OFFSET_TAG = Regex("\\[offset:[+-]?\\d+\\]", RegexOption.IGNORE_CASE)
    }
}

/** Database IDs survive renames; reconcile only after a complete library emission. */
internal fun reconcileFieldSongSelection(
    selectedUris: Set<String>,
    previousSongs: List<SongListRow>,
    songs: List<SongListRow>,
): Set<String> {
    val previousByUri = previousSongs.associateBy { it.uri }
    val currentById = songs.filter { it.id != 0L }.associateBy { it.id }
    val currentUris = songs.map { it.uri }.toSet()
    return selectedUris.mapNotNull { uri ->
        val previousId = previousByUri[uri]?.id?.takeIf { it != 0L }
        if (previousId != null) currentById[previousId]?.uri
        else uri.takeIf { it in currentUris }
    }.toSet()
}
