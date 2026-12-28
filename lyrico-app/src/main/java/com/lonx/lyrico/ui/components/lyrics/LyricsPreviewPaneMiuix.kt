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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.ui.UiMessage
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.library.IllustratedEmptyState
import com.lonx.lyrico.ui.components.library.illustration.LyricsIllustration
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LyricsPreviewPaneMiuix(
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
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = LocalSheetHeaderPadding.current) {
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
                            CircularProgressIndicator(size = 32.dp)
                            Text(
                                text = loadingText,
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                }

                error != null -> item("error") {
                    Text(
                        modifier = Modifier.padding(contentPadding),
                        text = error.asString() ?: failedText,
                        style = MiuixTheme.textStyles.body2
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
                    Text(
                        modifier = Modifier.padding(contentPadding),
                        text = lyricsText,
                        style = MiuixTheme.textStyles.body2,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        if (showCopyAction && !lyricsText.isNullOrBlank()) {
            IconButton(
                onClick = onCopyLyrics,
                modifier = Modifier
                    .align(Alignment.TopEnd).padding(top = LocalSheetHeaderPadding.current.calculateTopPadding())
                    .padding(8.dp)
                    .background(
                        color = MiuixTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = LucideIcons.Copy,
                    contentDescription = null
                )
            }
        }
    }
}
