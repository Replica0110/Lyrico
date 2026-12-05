package com.lonx.lyrico.ui.screens.edit


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.lyrics.LyricsOffsetField
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

@Composable
internal fun LyricsOffsetContentSalt(
    lyricsText: String,
    currentOffset: Long,
    onOffsetChange: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        RoundedColumn {
            SelectionContainer {
                Text(
                    text = lyricsText,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()).padding(16.dp),
                    style = SaltTheme.textStyles.sub,
                )
            }
        }
        RoundedColumn {
            LyricsOffsetField(
                offset = currentOffset,
                onOffsetChange = onOffsetChange,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}
