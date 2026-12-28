package com.lonx.lyrico.ui.screens.license

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.PageScrollBar
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.preference.ArrowPreference


@Composable
internal fun OpenSourceLicencePageMiuix(
    items: List<OpenSourceLicenceItem>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenWebsite: (String) -> Unit,
) {
    val topAppBarScrollBehavior = rememberPageScrollBehavior { listState.canScrollBackward }
    PageScaffold(
        title = stringResource(R.string.title_opensource_licence),
        onBack = onBack,
        miuixTopBar = {
            MiuixTopAppBar(
                color = Color.Transparent,
                defaultWindowInsetsPadding = false,
                title = stringResource(id = R.string.title_opensource_licence),
                navigationIcon = {
                    MiuixTopBarIconButton(onClick = onBack) {
                        Icon(
                            imageVector = LucideIcons.ArrowLeft,
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = topAppBarScrollBehavior
            )
        }
    ) { paddingValues ->
        val contentPadding = scaffoldContentPadding(paddingValues, bottomExtra = 12.dp)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .pageScroll(topAppBarScrollBehavior)
                    .fillMaxSize(),
                contentPadding = contentPadding,
                overscrollEffect = null,
            ) {
                items(items, key = { it.uniqueId }) { item ->
                    MiuixListCard(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .padding(top = 12.dp),
                    ) {
                        ArrowPreference(
                            title = item.name,
                            summary = item.summary,
                            onClick = {
                                item.website?.let(onOpenWebsite)
                            }
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            PageScrollBar(
                state = listState,
                contentPadding = contentPadding,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}
