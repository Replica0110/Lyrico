package com.lonx.lyrico.ui.screens.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetField
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LyricsOffsetContentMiuix(
    lyricsText: String,
    currentOffset: Long,
    onOffsetChange: (Long) -> Unit,
) {
    Column(
        modifier = Modifier.padding(bottom = 32.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
        ) {
            Text(
                text = lyricsText,
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                style = MiuixTheme.textStyles.footnote1,
            )
        }
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            LyricsOffsetField(
                offset = currentOffset,
                onOffsetChange = onOffsetChange,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}
