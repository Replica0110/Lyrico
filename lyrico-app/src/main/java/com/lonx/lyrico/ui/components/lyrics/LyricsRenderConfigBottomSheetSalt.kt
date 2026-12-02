@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.LyricsFormat
import com.lonx.lyrico.data.lyrics.LyricsRenderConfig
import com.lonx.lyrico.data.text.ConversionMode
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.sheet.SaltBottomSheet
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.RoundedColumn

@Composable
internal fun LyricsRenderConfigBottomSheetSalt(
    show: Boolean,
    config: LyricsRenderConfig?,
    onDismissRequest: () -> Unit,
    onLyricFormatChange: (LyricsFormat) -> Unit,
    onRomaEnabledChange: (Boolean) -> Unit,
    onTranslationEnabledChange: (Boolean) -> Unit,
    onOnlyTranslationIfAvailableChange: (Boolean) -> Unit,
    onRemoveEmptyLinesChange: (Boolean) -> Unit,
    onConversionModeChange: (ConversionMode) -> Unit,
    lineOrderSummary: String,
    showLineOrder: Boolean,
    onShowLineOrder: () -> Unit,
) {
    SaltBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        onDismissFinished = {},
        // 配置行自身不滚动，由弹层统一滚动。
        scrollContent = true,
    ) {
        config?.let { lyricConfig ->
            val lyricFormatItems = LyricsFormat.entries.map {
                stringResource(it.labelRes)
            }
            val selectedLyricFormatIndex = LyricsFormat.entries
                .indexOf(lyricConfig.format)
                .coerceAtLeast(0)
            val conversionModeItems = ConversionMode.entries.map {
                stringResource(it.labelRes)
            }
            val selectedConversionModeIndex = ConversionMode.entries
                .indexOf(lyricConfig.conversionMode)
                .coerceAtLeast(0)

            RoundedColumn {
                SaltDropdownRow(
                    title = stringResource(R.string.lyric_mode),
                    labels = lyricFormatItems,
                    selectedIndex = selectedLyricFormatIndex,
                ) { index ->
                    onLyricFormatChange(LyricsFormat.entries[index])
                }
                ItemSwitcher(
                    text = stringResource(R.string.roma),
                    sub = stringResource(R.string.roma_hint),
                    state = lyricConfig.showRomanization,
                    onChange = onRomaEnabledChange,
                )
                ItemSwitcher(
                    text = stringResource(R.string.translation),
                    sub = stringResource(R.string.translation_hint),
                    state = lyricConfig.showTranslation,
                    onChange = onTranslationEnabledChange,
                )
                AnimatedVisibility(visible = lyricConfig.showTranslation) {
                    ItemSwitcher(
                        text = stringResource(R.string.only_translation_if_available),
                        sub = stringResource(R.string.only_translation_if_available_hint),
                        state = lyricConfig.onlyTranslationIfAvailable,
                        enabled = lyricConfig.showTranslation,
                        onChange = onOnlyTranslationIfAvailableChange,
                    )
                }
                ItemSwitcher(
                    text = stringResource(R.string.remove_empty_lines),
                    sub = stringResource(R.string.remove_empty_lines_hint),
                    state = lyricConfig.removeEmptyLines,
                    onChange = onRemoveEmptyLinesChange,
                )
                SaltDropdownRow(
                    title = stringResource(R.string.conversion_mode),
                    labels = conversionModeItems,
                    selectedIndex = selectedConversionModeIndex,
                ) { index ->
                    onConversionModeChange(ConversionMode.entries[index])
                }
                Item(
                    text = stringResource(R.string.lyric_line_order),
                    sub = lineOrderSummary,
                    onClick = onShowLineOrder,
                )
            }
        }
    }
}
