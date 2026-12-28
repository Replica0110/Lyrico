package com.lonx.lyrico.ui.screens.search

import android.content.ClipData
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.StandardPluginField
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.LyricsSearchResult
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.launch


internal data class SearchResultApplyOption(
    val target: MetadataFieldTarget,
    val value: String,
    val imageSize: Pair<Int, Int>? = null,
    val enabled: Boolean = true
)

internal fun LyricsUiState.forCandidate(song: SongSearchResult?, supportsLyrics: Boolean): LyricsUiState = when {
    !supportsLyrics || song == null -> LyricsUiState()
    this.song?.resultKey == song.resultKey -> this
    // The sheet can open before the first loading state reaches the UI.
    else -> LyricsUiState(song = song, isLoading = true)
}

internal fun SongSearchResult.applySelection(
    selected: Set<MetadataFieldTarget>,
    preview: LyricsUiState,
): LyricsSearchResult? {
    val includeLyrics = MetadataFieldTarget.LYRICS in selected
    if (includeLyrics && preview.isLoading) return null
    val lyrics = preview.content?.takeIf { includeLyrics && it.isNotBlank() }
    val targets = if (includeLyrics && lyrics == null) selected - MetadataFieldTarget.LYRICS else selected
    // The editor interprets an empty target set as all available fields.
    if (targets.isEmpty()) return null
    return LyricsSearchResult(
        title = title,
        artist = artist,
        album = album,
        lyrics = lyrics,
        date = date,
        trackerNumber = trackNumber,
        picUrl = picUrl,
        pluginId = pluginId,
        pluginName = pluginName,
        applyTargets = targets,
        // Inline lyrics are input to the renderer. Only its preview can reach the editor.
        fields = fields - StandardPluginField.LYRICS.key,
    )
}

/** 页面持有歌词与字段选择状态；面板持有页签与封面尺寸，主题只分发布局。 */
@Composable
internal fun SearchResultApplyBottomSheet(
    show: Boolean,
    listening: Boolean,
    onListen: (() -> Unit)?,
    song: SongSearchResult?,
    supportsLyrics: Boolean,
    preview: LyricsUiState,
    showAllFields: Boolean,
    visibleTargets: Set<MetadataFieldTarget>,
    uncheckedTargets: Set<MetadataFieldTarget>?,
    onSelectionChange: (selected: Set<MetadataFieldTarget>) -> Unit,
    onLoadLyrics: (SongSearchResult) -> Unit,
    onOpenLyricsConfig: () -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onApply: (LyricsSearchResult) -> Unit
) {
    val salt = LocalUiEngine.current == UiEngine.SALT
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val applyPagerState = rememberPagerState { if (supportsLyrics) 2 else 1 }
    val imageSize = if (MetadataFieldTarget.COVER in visibleTargets) {
        rememberArtworkDimensions(song?.picUrl.orEmpty(), enabled = show).value
    } else null
    LaunchedEffect(show, song?.resultKey, supportsLyrics) {
        if (!show || listening) return@LaunchedEffect
        val targetSong = song ?: return@LaunchedEffect
        applyPagerState.scrollToPage(0)
        if (supportsLyrics) onLoadLyrics(targetSong)
    }
    val lyricsText = preview.content?.takeIf { it.isNotBlank() }
    val lyricsLoadingText = stringResource(R.string.lyrics_loading)
    val lyricsLoadFailedText = stringResource(R.string.fetch_lyrics_failed)
    val lyricsEmptyText = stringResource(R.string.lyrics_empty)
    val emptyFieldText = stringResource(R.string.search_result_empty_value)
    val lyricsStatusText = when {
        preview.isLoading -> lyricsLoadingText
        preview.error != null -> preview.error.asString()?.ifBlank { lyricsLoadFailedText } ?: lyricsLoadFailedText
        else -> lyricsEmptyText
    }
    val options = remember(song, lyricsText, lyricsStatusText, imageSize, showAllFields, emptyFieldText, supportsLyrics, visibleTargets) {
        val targetSong = song ?: return@remember emptyList()
        val fields = targetSong.normalizedFields()
        val fieldOptions = StandardPluginField.entries.asSequence()
            .filter { it.target in visibleTargets }
            .filter { it.target != MetadataFieldTarget.LYRICS }
            .sortedBy { if (it.target == MetadataFieldTarget.COVER) 0 else 1 }
            .mapNotNull { field ->
                val value = fields[field.key].orEmpty()
                when {
                    value.isNotBlank() -> SearchResultApplyOption(field.target, value,
                        if (field.target == MetadataFieldTarget.COVER) imageSize else null)
                    showAllFields -> SearchResultApplyOption(field.target, emptyFieldText)
                    else -> null
                }
            }.distinctBy { it.target }.toMutableList()
        if (supportsLyrics) {
            fieldOptions += SearchResultApplyOption(MetadataFieldTarget.LYRICS, lyricsText ?: lyricsStatusText)
        }
        fieldOptions.sortedBy { if (it.target == MetadataFieldTarget.COVER) 0 else 1 }
    }
    val enabledTargets = options.filter { it.enabled }.map { it.target }.toSet()
    val selectedTargets = enabledTargets - uncheckedTargets.orEmpty()
    val allSelected = enabledTargets.isNotEmpty() && selectedTargets.containsAll(enabledTargets)
    val dataOptions = options.filter { it.target != MetadataFieldTarget.LYRICS }
    val lyricsOption = options.firstOrNull { it.target == MetadataFieldTarget.LYRICS }
    val toggleAll = { onSelectionChange(if (allSelected) emptySet() else enabledTargets) }
    val result = song?.applySelection(selectedTargets, preview)
    val applySelection: () -> Unit = {
        if (result != null) {
            onSelectionChange(selectedTargets)
            onApply(result)
        }
    }
    val applyLyricsOnly: () -> Unit = {
        if (song != null) {
            val lyricsOnly = setOf(MetadataFieldTarget.LYRICS)
            val lyricsResult = song.applySelection(lyricsOnly, preview)
            if (lyricsResult == null) {
                onLoadLyrics(song)
            } else {
                onSelectionChange(lyricsOnly)
                onApply(lyricsResult)
            }
        }
    }
    val copyLyrics: () -> Unit = {
        scope.launch {
            clipboardManager.setClipEntry(ClipEntry(ClipData.newPlainText("copy lyrics", lyricsText)))
        }
    }
    ActionBottomSheet(
        show = show && !listening && uncheckedTargets != null,
        title = song?.title,
        scrollContent = false,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        enableNestedScroll = false,
        tools = {
            if (salt) {
                SearchResultApplyActionsSalt(
                    allSelected = allSelected,
                    supportsLyrics = supportsLyrics,
                    loading = preview.isLoading,
                    hasSong = song != null,
                    canApply = result != null,
                    onToggleAll = toggleAll,
                    onApplyLyrics = applyLyricsOnly,
                    onApply = applySelection
                )
            } else {
                SearchResultApplyActionsMiuix(
                    allSelected = allSelected,
                    supportsLyrics = supportsLyrics,
                    loading = preview.isLoading,
                    hasSong = song != null,
                    canApply = result != null,
                    onToggleAll = toggleAll,
                    onApplyLyrics = applyLyricsOnly,
                    onApply = applySelection
                )
            }
        },
        content = {
            Column(Modifier.fillMaxWidth()) {
                if (supportsLyrics) {
                    Row(
                        Modifier.fillMaxWidth().then(if (salt) Modifier.padding(horizontal = 16.dp, vertical = 8.dp) else Modifier),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ApplySheetPillTabs(
                            selectedTabIndex = applyPagerState.targetPage,
                            onTabSelected = { index -> scope.launch { applyPagerState.animateScrollToPage(index) } },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val colors = PillButtonDefaults.plainColors()
                        PillButton(
                            text = stringResource(R.string.audition_listen),
                            onClick = { onListen?.invoke() },
                            enabled = onListen != null,
                            colors = colors,
                            leading = {
                                Image(
                                    LucideIcons.Play, null, Modifier.size(16.dp),
                                    colorFilter = ColorFilter.tint(colors.contentColor(false, onListen != null)),
                                )
                            },
                        )
                    }
                }
                HorizontalPager(
                    state = applyPagerState,
                    modifier = Modifier.fillMaxWidth().then(
                        if (salt) Modifier.weight(1f, fill = false).heightIn(max = 420.dp) else Modifier.height(420.dp)
                    )
                ) { page ->
                    when (page) {
                        0 -> if (salt) SearchResultApplyDataPageSalt(dataOptions, selectedTargets, onSelectionChange)
                        else SearchResultApplyDataPageMiuix(dataOptions, selectedTargets, onSelectionChange)
                        1 -> {
                            val onSelectedChange: (Boolean) -> Unit = { selected ->
                                if (lyricsOption?.enabled == true) {
                                    onSelectionChange(
                                        if (selected) selectedTargets + MetadataFieldTarget.LYRICS
                                        else selectedTargets - MetadataFieldTarget.LYRICS
                                    )
                                }
                            }
                            if (salt) SearchResultApplyLyricsPageSalt(
                                lyricsOption, MetadataFieldTarget.LYRICS in selectedTargets, lyricsText,
                                preview, lyricsLoadingText, lyricsLoadFailedText, onSelectedChange,
                                onOpenLyricsConfig, copyLyrics
                            ) else SearchResultApplyLyricsPageMiuix(
                                lyricsOption, MetadataFieldTarget.LYRICS in selectedTargets, lyricsText,
                                preview, lyricsLoadingText, lyricsLoadFailedText, onSelectedChange,
                                onOpenLyricsConfig, copyLyrics
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(vertical = 12.dp))
                }
            }
        }
    )
}

@Composable
private fun ApplySheetPillTabs(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(stringResource(R.string.search_apply_tab_metadata), stringResource(R.string.label_lyrics))
    Row(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tabs.forEachIndexed { index, label ->
            val isSelected = index == selectedTabIndex
            PillButton(
                text = label,
                onClick = { onTabSelected(index) },
                selected = isSelected,
                modifier = Modifier.semantics {
                    role = Role.Tab
                    selected = isSelected
                },
            )
        }
    }
}
