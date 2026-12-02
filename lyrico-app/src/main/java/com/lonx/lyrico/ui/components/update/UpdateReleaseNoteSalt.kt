@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.update

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moriafly.salt.ui.Card
import com.moriafly.salt.ui.SaltTheme
import dev.jeziellago.compose.markdowntext.MarkdownText

@Composable
internal fun UpdateReleaseNoteSalt(releaseNote: String, scrollState: ScrollState) {
    Card {
        MarkdownText(
            modifier = Modifier
                .padding(12.dp)
                .heightIn(max = 300.dp)
                .verticalScroll(scrollState),
            markdown = releaseNote,
            style = SaltTheme.textStyles.main.copy(color = SaltTheme.colors.text),
            linkColor = SaltTheme.colors.highlight,
        )
    }
}
