package com.lonx.lyrico.ui.components.update

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.components.sheet.MiuixSheetCard
import dev.jeziellago.compose.markdowntext.MarkdownText

@Composable
internal fun UpdateReleaseNoteMiuix(releaseNote: String, scrollState: ScrollState) {
    MiuixSheetCard(modifier = Modifier.padding(bottom = 12.dp)) {
        MarkdownText(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .heightIn(max = 300.dp)
                .verticalScroll(scrollState),
            markdown = releaseNote,
        )
    }
}
