package com.lonx.lyrico.ui.screens.search

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator as MaterialCircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.StandardPluginField
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.data.song.search.SongSearchResult
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.EmptyStateKind
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.lyrics.LyricsPreviewPane
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.SheetActionBar
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import kotlinx.coroutines.launch


internal data class SearchResultApplyOption(
    val target: MetadataFieldTarget,
    val value: String,
    val imageSize: Pair<Int, Int>? = null,
    val enabled: Boolean = true
)

/** 页面持有歌词状态与回调；面板持有勾选、页签与封面尺寸，主题只分发布局。 */
@Composable
internal fun SearchResultApplyBottomSheet(
    show: Boolean,
    song: SongSearchResult?,
    supportsLyrics: Boolean,
    lyricsState: LyricsUiState,
    showAllFields: Boolean,
    onLoadLyrics: (SongSearchResult) -> Unit,
    onOpenLyricsConfig: () -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
    onApply: (song: SongSearchResult, lyrics: String?, targets: Set<MetadataFieldTarget>) -> Unit
) {
    val salt = LocalUiEngine.current == UiEngine.SALT
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val applyPagerState = rememberPagerState { if (supportsLyrics) 2 else 1 }
    val imageSize by rememberArtworkDimensions(song?.picUrl.orEmpty(), enabled = show)
    var selectedTargets by remember(song?.id, song?.pluginId) { mutableStateOf(emptySet<MetadataFieldTarget>()) }
    var knownTargets by remember(song?.id, song?.pluginId) { mutableStateOf(emptySet<MetadataFieldTarget>()) }
    LaunchedEffect(song?.id, song?.pluginId, supportsLyrics) {
        val targetSong = song ?: return@LaunchedEffect
        applyPagerState.scrollToPage(0)
        if (supportsLyrics) onLoadLyrics(targetSong)
    }
    val lyricsText = if (lyricsState.song?.id == song?.id && lyricsState.song?.pluginId == song?.pluginId) {
        lyricsState.content?.takeIf { it.isNotBlank() }
    } else null
    val lyricsLoadingText = stringResource(R.string.lyrics_loading)
    val lyricsLoadFailedText = stringResource(R.string.fetch_lyrics_failed)
    val lyricsEmptyText = stringResource(R.string.lyrics_empty)
    val emptyFieldText = stringResource(R.string.search_result_empty_value)
    val lyricsStatusText = when {
        lyricsState.isLoading -> lyricsLoadingText
        lyricsState.error != null -> lyricsState.error.asString()?.ifBlank { lyricsLoadFailedText } ?: lyricsLoadFailedText
        else -> lyricsEmptyText
    }
    val options = remember(song, lyricsText, lyricsState.isLoading, lyricsState.error, lyricsStatusText, imageSize, showAllFields, emptyFieldText, supportsLyrics) {
        val targetSong = song ?: return@remember emptyList()
        val fields = targetSong.normalizedFields().toMutableMap()
        lyricsText?.let { fields["lyrics"] = it }
        val fieldOptions = StandardPluginField.entries.asSequence()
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
        if (supportsLyrics && lyricsText != null) {
            fieldOptions += SearchResultApplyOption(MetadataFieldTarget.LYRICS, lyricsText)
        } else if (supportsLyrics && (showAllFields || lyricsState.isLoading || lyricsState.error != null || lyricsState.song != null)) {
            fieldOptions += SearchResultApplyOption(
                MetadataFieldTarget.LYRICS,
                if (showAllFields && lyricsState.song == null) emptyFieldText else lyricsStatusText
            )
        }
        fieldOptions.sortedBy { if (it.target == MetadataFieldTarget.COVER) 0 else 1 }
    }
    LaunchedEffect(options) {
        val targets = options.filter { it.enabled }.map { it.target }.toSet()
        val newTargets = targets - knownTargets
        selectedTargets = if (knownTargets.isEmpty()) targets else (selectedTargets intersect targets) + newTargets
        knownTargets = targets
    }
    val enabledTargets = options.filter { it.enabled }.map { it.target }.toSet()
    val allSelected = enabledTargets.isNotEmpty() && selectedTargets.containsAll(enabledTargets)
    val dataOptions = options.filter { it.target != MetadataFieldTarget.LYRICS }
    val lyricsOption = options.firstOrNull { it.target == MetadataFieldTarget.LYRICS }
    val toggleAll = { selectedTargets = if (allSelected) emptySet() else enabledTargets }
    val applySelection = {
        song?.let { onApply(it, lyricsText?.takeIf { MetadataFieldTarget.LYRICS in selectedTargets }, selectedTargets) }
        Unit
    }
    val applyLyricsOnly = {
        song?.let {
            selectedTargets = setOf(MetadataFieldTarget.LYRICS)
            if (lyricsText.isNullOrBlank()) onLoadLyrics(it) else onApply(it, lyricsText, setOf(MetadataFieldTarget.LYRICS))
        }
        Unit
    }
    val copyLyrics: () -> Unit = {
        scope.launch {
            clipboardManager.setClipEntry(ClipEntry(ClipData.newPlainText("copy lyrics", lyricsText)))
        }
    }
    ActionBottomSheet(
        show = show,
        title = song?.title,
        scrollContent = false,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        enableNestedScroll = false,
        tools = {
            if (salt) {
                SearchResultApplyActionsSalt(allSelected, supportsLyrics, lyricsState.isLoading, song != null,
                    selectedTargets.isNotEmpty(), toggleAll, applyLyricsOnly, applySelection)
            } else {
                SearchResultApplyActionsMiuix(allSelected, supportsLyrics, lyricsState.isLoading, song != null,
                    selectedTargets.isNotEmpty(), toggleAll, applyLyricsOnly, applySelection)
            }
        },
        content = {
            Column(Modifier.fillMaxWidth()) {
                if (supportsLyrics) {
                    Box(if (salt) Modifier.padding(horizontal = 16.dp, vertical = 8.dp) else Modifier) {
                        if (salt) ApplySheetPillTabsSalt(applyPagerState.targetPage) { index ->
                            scope.launch { applyPagerState.animateScrollToPage(index) }
                        } else ApplySheetPillTabsMiuix(applyPagerState.targetPage) { index ->
                            scope.launch { applyPagerState.animateScrollToPage(index) }
                        }
                    }
                }
                HorizontalPager(
                    state = applyPagerState,
                    modifier = Modifier.fillMaxWidth().then(
                        if (salt) Modifier.weight(1f, fill = false).heightIn(max = 420.dp) else Modifier.height(420.dp)
                    )
                ) { page ->
                    when (page) {
                        0 -> if (salt) SearchResultApplyDataPageSalt(dataOptions, selectedTargets) { selectedTargets = it }
                        else SearchResultApplyDataPageMiuix(dataOptions, selectedTargets) { selectedTargets = it }
                        1 -> {
                            val onSelectedChange: (Boolean) -> Unit = { selected ->
                                if (lyricsOption?.enabled == true) {
                                    selectedTargets = if (selected) selectedTargets + MetadataFieldTarget.LYRICS
                                    else selectedTargets - MetadataFieldTarget.LYRICS
                                }
                            }
                            if (salt) SearchResultApplyLyricsPageSalt(
                                lyricsOption, MetadataFieldTarget.LYRICS in selectedTargets, lyricsText,
                                lyricsState, lyricsLoadingText, lyricsLoadFailedText, onSelectedChange,
                                onOpenLyricsConfig, copyLyrics
                            ) else SearchResultApplyLyricsPageMiuix(
                                lyricsOption, MetadataFieldTarget.LYRICS in selectedTargets, lyricsText,
                                lyricsState, lyricsLoadingText, lyricsLoadFailedText, onSelectedChange,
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
