@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.TagsIllustration
import com.lonx.lyrico.ui.components.lyrics.LyricsPreviewPane
import com.lonx.lyrico.ui.components.sheet.SheetActionBar
import com.lonx.lyrico.ui.theme.LyricoColors
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck


@Composable
internal fun SearchResultApplyActionsSalt(
    allSelected: Boolean,
    supportsLyrics: Boolean,
    loading: Boolean,
    hasSong: Boolean,
    hasSelection: Boolean,
    onToggleAll: () -> Unit,
    onApplyLyrics: () -> Unit,
    onApply: () -> Unit
) {
    val style = PillButtonDefaults.style(PillButtonSize.Medium)
    SheetActionBar(
        leading = {
            PillButton(stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all),
                onClick = onToggleAll, style = style)
        },
        trailing = {
            if (supportsLyrics) PillButton(
                text = stringResource(R.string.apply_lyrics_only_action), enabled = !loading && hasSong,
                leading = if (loading) {
                    {
                        androidx.compose.material3.CircularProgressIndicator(
                            Modifier.size(14.dp), color = SaltTheme.colors.highlight, strokeWidth = 2.dp
                        )
                    }
                } else null,
                onClick = onApplyLyrics, style = style
            )
            PillButton(stringResource(R.string.apply_action), enabled = hasSong && hasSelection, onClick = onApply, style = style)
        }
    )
}

@Composable
internal fun ApplySheetPillTabsSalt(selectedTabIndex: Int, onTabSelected: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(stringResource(R.string.search_apply_tab_metadata), stringResource(R.string.label_lyrics))
            .forEachIndexed { index, label ->
                PillButton(label, selected = index == selectedTabIndex, onClick = { onTabSelected(index) },
                    style = PillButtonDefaults.style(PillButtonSize.Medium))
            }
    }
}

@Composable
internal fun SearchResultApplyDataPageSalt(
    options: List<SearchResultApplyOption>,
    selectedTargets: Set<MetadataFieldTarget>,
    onSelectedTargetsChange: (Set<MetadataFieldTarget>) -> Unit
) {
    RoundedColumn(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp)) {
            if (options.isEmpty()) item("empty") {
                IllustratedEmptyState(
                    illustration = { TagsIllustration(it) },
                    title = stringResource(R.string.search_no_results),
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else items(options, key = { it.target.name }) { option ->
                SearchResultApplyOptionItemSalt(option, option.enabled && option.target in selectedTargets) { selected ->
                    if (option.enabled) onSelectedTargetsChange(
                        if (selected) selectedTargets + option.target else selectedTargets - option.target
                    )
                }
            }
        }
    }
}

@Composable
internal fun SearchResultApplyLyricsPageSalt(
    option: SearchResultApplyOption?, selected: Boolean, lyricsText: String?, lyricsState: LyricsUiState,
    loadingText: String, failedText: String, onSelectedChange: (Boolean) -> Unit,
    onOpenLyricsConfig: () -> Unit, onCopyLyrics: () -> Unit
) {
    // 歌词选中行和歌词正文是同一个 Item：同一个 RoundedColumn，不再拆成两块。
    RoundedColumn(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ItemCheck(text = stringResource(R.string.label_lyrics), state = selected && option?.enabled == true,
                enabled = option?.enabled == true, onChange = onSelectedChange, modifier = Modifier.weight(1f))
            SaltIconButton(LucideIcons.Copy, stringResource(R.string.action_copy_lyrics),
                onClick = onCopyLyrics, enabled = !lyricsText.isNullOrBlank(), size = 32.dp, iconSize = 18.dp)
            Box(Modifier.padding(end = 8.dp)) {
                SaltIconButton(LucideIcons.Settings, stringResource(R.string.search_settings),
                    onClick = onOpenLyricsConfig, size = 32.dp, iconSize = 18.dp)
            }
        }
        LyricsPreviewPane(
            lyricsText = lyricsText, isLoading = lyricsState.isLoading, error = lyricsState.error,
            loadingText = loadingText, failedText = failedText, emptyText = stringResource(R.string.lyrics_empty),
            onCopyLyrics = onCopyLyrics,
            // 与上方 ItemCheck 的文字左缘对齐；RoundedColumn 不提供内容内边距。
            modifier = Modifier.weight(1f).fillMaxWidth(), showCopyAction = false,
            contentPadding = PaddingValues(horizontal = 16.dp)
        )
    }
}

@Composable
private fun SearchResultApplyOptionItemSalt(
    option: SearchResultApplyOption, selected: Boolean, onSelectedChange: (Boolean) -> Unit
) {
    val isCover = option.target == MetadataFieldTarget.COVER
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .toggleable(value = selected, enabled = option.enabled, role = Role.Checkbox, onValueChange = onSelectedChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCover) PreviewableImage(
            model = option.value, contentDescription = stringResource(R.string.cd_cover),
            onClick = { if (option.enabled) onSelectedChange(!selected) },
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(LyricoColors.coverPlaceholder),
            contentScale = ContentScale.Crop,
            placeholder = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon),
            error = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(option.target.labelRes), style = SaltTheme.textStyles.main,
                color = if (option.enabled) SaltTheme.colors.text else SaltTheme.colors.subText,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            val valueText = if (isCover && option.imageSize != null) "${option.imageSize.first}×${option.imageSize.second}" else option.value
            Text(valueText, style = SaltTheme.textStyles.sub, color = SaltTheme.colors.subText,
                maxLines = if (isCover) 1 else 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(painter = rememberVectorPainter(if (selected) SaltIcons.Check else SaltIcons.Uncheck),
            contentDescription = null, modifier = Modifier.size(20.dp),
            tint = if (option.enabled) SaltTheme.colors.highlight else SaltTheme.colors.subText)
    }
}
