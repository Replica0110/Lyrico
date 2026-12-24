@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.components.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.button.SaltIconButton
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.illustration.LyricsIllustration
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun LyricsPreviewPaneSalt(
    lyricsText: String?,
    isLoading: Boolean,
    error: UiMessage?,
    loadingText: String,
    failedText: String,
    emptyText: String,
    onCopyLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    showCopyAction: Boolean = true,
    /**
     * 正文自带的内边距。放进 RoundedColumn / groupContent 卡片时由调用方指定与相邻 Item
     * 对齐的值，避免和外壳的内边距叠加。
     */
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            when {
                isLoading -> item("loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = SaltTheme.colors.highlight,
                                trackColor = SaltTheme.colors.stroke,
                            )
                            SaltText(
                                text = loadingText,
                                style = SaltTheme.textStyles.sub,
                                color = SaltTheme.colors.subText
                            )
                        }
                    }
                }

                error != null -> item("error") {
                    SaltText(
                        modifier = Modifier.padding(contentPadding),
                        text = error.asString() ?: failedText,
                        style = SaltTheme.textStyles.main,
                        color = SaltTheme.colors.text,
                    )
                }

                lyricsText.isNullOrBlank() -> item("empty") {
                    IllustratedEmptyState(
                        illustration = { LyricsIllustration(it) },
                        title = emptyText,
                        modifier = Modifier.fillParentMaxSize(),
                    )
                }

                else -> item("lyrics") {
                    SaltText(
                        modifier = Modifier.padding(contentPadding),
                        text = lyricsText,
                        style = saltLyricsReadingStyle(),
                        color = SaltTheme.colors.text,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        if (showCopyAction && !lyricsText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(
                        color = SaltTheme.colors.subBackground.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
            ) {
                SaltIconButton(
                    icon = LucideIcons.Copy,
                    label = "",
                    onClick = onCopyLyrics,
                    size = 36.dp,
                    iconSize = 20.dp
                )
            }
        }
    }
}
