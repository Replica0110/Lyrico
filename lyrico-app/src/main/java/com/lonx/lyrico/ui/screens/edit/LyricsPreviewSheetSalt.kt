package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.lyrics.saltLyricsReadingStyle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.Text


@Composable
internal fun LyricsCopyActionSalt(onClick: () -> Unit) {
    SaltIconButton(LucideIcons.Copy, stringResource(R.string.action_copy_lyrics), onClick)
}

@Composable
internal fun LyricsPreviewContentSalt(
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
                modifier = Modifier.weight(1f, fill = false).heightIn(min = 30.dp, max = 420.dp)
                    .fillMaxWidth().verticalScroll(plainLyricsScrollState),
            ) {
                SelectionContainer(modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth()) {
                    Text(
                        text = plainLyrics ?: stringResource(R.string.lyrics_empty),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        style = saltLyricsReadingStyle(),
                    )
                }
            }
        }
        RoundedColumn { lyricsBody() }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlainLyricsToggleChipSalt(stringResource(R.string.roma), showRomanization) {
                onShowRomanizationChange(!showRomanization)
            }
            PlainLyricsToggleChipSalt(stringResource(R.string.translation), showTranslation) {
                onShowTranslationChange(!showTranslation)
            }
        }
    }
}

@Composable
private fun PlainLyricsToggleChipSalt(text: String, selected: Boolean, onClick: () -> Unit) {
    PillButton(
        text = text,
        selected = selected,
        onClick = onClick,
        style = PillButtonDefaults.style(PillButtonSize.Medium),
    )
}
