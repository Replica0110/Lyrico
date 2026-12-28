package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun LyricsCopyActionMiuix(onClick: () -> Unit) {
    MiuixTopBarIconButton(onClick = onClick) {
        Icon(imageVector = LucideIcons.Copy, contentDescription = stringResource(R.string.action_copy_lyrics))
    }
}

@Composable
internal fun LyricsPreviewContentMiuix(
    plainLyrics: String?,
    showRomanization: Boolean,
    onShowRomanizationChange: (Boolean) -> Unit,
    showTranslation: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val plainLyricsScrollState = rememberScrollState()
        val lyricsBody: @Composable ColumnScope.() -> Unit = {
            Box(
                modifier = Modifier.heightIn(min = 30.dp, max = 420.dp).fillMaxWidth()
                    .verticalScroll(plainLyricsScrollState).padding(LocalSheetHeaderPadding.current),
            ) {
                SelectionContainer(modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth()) {
                    Text(
                        style = MiuixTheme.textStyles.body2,
                        text = plainLyrics ?: stringResource(R.string.lyrics_empty),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        lyricsBody()
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlainLyricsToggleChipMiuix(stringResource(R.string.roma), showRomanization) {
                onShowRomanizationChange(!showRomanization)
            }
            PlainLyricsToggleChipMiuix(stringResource(R.string.translation), showTranslation) {
                onShowTranslationChange(!showTranslation)
            }
        }
    }
}

@Composable
private fun PlainLyricsToggleChipMiuix(text: String, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer
    val contentColor = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantActions
    Button(
        onClick = onClick,
        modifier = Modifier.height(30.dp),
        cornerRadius = 15.dp,
        minWidth = 0.dp,
        minHeight = 30.dp,
        insideMargin = PaddingValues(horizontal = 10.dp),
        colors = ButtonDefaults.buttonColors(color = background, contentColor = contentColor),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
