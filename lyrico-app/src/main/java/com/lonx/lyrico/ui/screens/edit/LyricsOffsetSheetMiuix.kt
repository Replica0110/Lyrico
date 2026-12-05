package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        Card(colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)) {
            Box(
                modifier = Modifier.heightIn(max = 300.dp).padding(horizontal = 8.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = lyricsText, style = MiuixTheme.textStyles.footnote1)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
            modifier = Modifier.padding(top = 12.dp),
        ) {
            LyricsOffsetField(
                offset = currentOffset,
                onOffsetChange = onOffsetChange,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}
