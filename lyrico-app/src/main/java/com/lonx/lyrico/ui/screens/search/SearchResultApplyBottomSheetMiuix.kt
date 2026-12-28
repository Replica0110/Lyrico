package com.lonx.lyrico.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.effect.LocalMiuixBackdrop
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.image.PreviewableImage
import com.lonx.lyrico.ui.components.image.rememberTintedPainter
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.TagsIllustration
import com.lonx.lyrico.ui.components.lyrics.LyricsPreviewPane
import com.lonx.lyrico.ui.components.sheet.MiuixSheetIconButton
import com.lonx.lyrico.ui.components.sheet.SheetActionBar
import com.lonx.lyrico.ui.components.tabs.AppTabsMiuix
import com.lonx.lyrico.ui.theme.LyricoColors
import com.lonx.lyrico.ui.theme.isDarkTheme
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun SearchResultApplyActionsMiuix(
    allSelected: Boolean,
    supportsLyrics: Boolean,
    loading: Boolean,
    hasSong: Boolean,
    canApply: Boolean,
    onToggleAll: () -> Unit,
    onApplyLyrics: () -> Unit,
    onApply: () -> Unit
) {
    val style = PillButtonDefaults.style(PillButtonSize.Large)
    SheetActionBar(
        leading = {
            PillButton(stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all),
                onClick = onToggleAll, style = style)
        },
        trailing = {
            if (supportsLyrics) PillButton(
                text = stringResource(R.string.apply_lyrics_only_action),
                enabled = !loading && hasSong,
                leading = if (loading) {
                    {
                        androidx.compose.material3.CircularProgressIndicator(
                            Modifier.size(14.dp), color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f), strokeWidth = 2.dp
                        )
                    }
                } else null,
                onClick = onApplyLyrics, style = style
            )
            PillButton(stringResource(R.string.apply_action), enabled = canApply,
                onClick = onApply, style = style)
        }
    )
}

@Composable
internal fun ApplySheetTabsMiuix(selectedTabIndex: Int, onTabSelected: (Int) -> Unit, modifier: Modifier) {
    val tabs = listOf(stringResource(R.string.search_apply_tab_metadata), stringResource(R.string.label_lyrics))
    if (LocalMiuixBackdrop.current != null) {
        AppTabsMiuix(tabs, selectedTabIndex, onTabSelected, modifier.padding(end = 8.dp))
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { index, label ->
            PillButton(
                text = label, selected = index == selectedTabIndex, onClick = { onTabSelected(index) },
                style = PillButtonDefaults.style(PillButtonSize.Medium).copy(
                    textStyle = MiuixTheme.textStyles.body2.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    selectedTextStyle = MiuixTheme.textStyles.body2.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            )
        }
    }
}

@Composable
internal fun SearchResultApplyDataPageMiuix(
    options: List<SearchResultApplyOption>,
    selectedTargets: Set<MetadataFieldTarget>,
    onSelectedTargetsChange: (Set<MetadataFieldTarget>) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (options.isEmpty()) item("empty") {
            IllustratedEmptyState(
                illustration = { TagsIllustration(it) },
                title = stringResource(R.string.search_no_results),
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
        } else items(options, key = { it.target.name }) { option ->
            SearchResultApplyOptionItemMiuix(option, option.enabled && option.target in selectedTargets) { selected ->
                if (option.enabled) onSelectedTargetsChange(
                    if (selected) selectedTargets + option.target else selectedTargets - option.target
                )
            }
        }
    }
}

@Composable
internal fun SearchResultApplyLyricsPageMiuix(
    option: SearchResultApplyOption?, selected: Boolean, lyricsText: String?, lyricsState: LyricsUiState,
    loadingText: String, failedText: String, onSelectedChange: (Boolean) -> Unit,
    onOpenLyricsConfig: () -> Unit, onCopyLyrics: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.label_lyrics), style = MiuixTheme.textStyles.main,
                    fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceContainer)
                Text(option?.value ?: stringResource(R.string.lyrics_empty), style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MiuixSheetIconButton(onClick = onOpenLyricsConfig) {
                Icon(LucideIcons.Settings, stringResource(R.string.search_settings))
            }
            Checkbox(state = if (selected && option?.enabled == true) ToggleableState.On else ToggleableState.Off,
                onClick = { if (option?.enabled == true) onSelectedChange(!selected) })
        }
        LyricsPreviewPane(lyricsText, lyricsState.isLoading, lyricsState.error, loadingText, failedText,
            stringResource(R.string.lyrics_empty), onCopyLyrics, Modifier.weight(1f))
    }
}

@Composable
private fun SearchResultApplyOptionItemMiuix(
    option: SearchResultApplyOption, selected: Boolean, onSelectedChange: (Boolean) -> Unit
) {
    val isCover = option.target == MetadataFieldTarget.COVER
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .clickable { if (option.enabled) onSelectedChange(!selected) }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isCover) Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(LyricoColors.coverPlaceholder)) {
            PreviewableImage(
                model = option.value, onClick = { if (option.enabled) onSelectedChange(!selected) },
                contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                placeholder = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon),
                error = rememberTintedPainter(painterResource(R.drawable.ic_album_24dp), LyricoColors.coverPlaceholderIcon)
            )
            option.imageSize?.let { size ->
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                    Brush.verticalGradient(listOf(Color.Transparent, MiuixTheme.colorScheme.onSecondaryContainer))
                )) {
                    Text("${size.first}×${size.second}", color = if (isDarkTheme) Color.Black else Color.White,
                        fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center).padding(bottom = 2.dp))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(option.target.labelRes), style = MiuixTheme.textStyles.main,
                fontWeight = FontWeight.SemiBold,
                color = if (option.enabled) MiuixTheme.colorScheme.onSurfaceContainer else MiuixTheme.colorScheme.onSurfaceContainerVariant)
            Text(option.value, style = MiuixTheme.textStyles.footnote2, color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = if (option.target == MetadataFieldTarget.LYRICS) 4 else 2, overflow = TextOverflow.Ellipsis)
        }
        Checkbox(state = if (selected) ToggleableState.On else ToggleableState.Off,
            onClick = { if (option.enabled) onSelectedChange(!selected) })
    }
}
