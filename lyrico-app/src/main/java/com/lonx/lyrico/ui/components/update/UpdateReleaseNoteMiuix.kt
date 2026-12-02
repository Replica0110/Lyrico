package com.lonx.lyrico.ui.components.update

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.jeziellago.compose.markdowntext.MarkdownText
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun UpdateReleaseNoteMiuix(releaseNote: String, scrollState: ScrollState) {
    Card(
        modifier = Modifier.padding(bottom = 12.dp),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.secondaryContainer,
        ),
    ) {
        MarkdownText(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .heightIn(max = 300.dp)
                .verticalScroll(scrollState),
            markdown = releaseNote,
        )
    }
}
