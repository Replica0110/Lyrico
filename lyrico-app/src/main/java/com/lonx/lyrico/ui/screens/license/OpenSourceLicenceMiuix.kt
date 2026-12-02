package com.lonx.lyrico.ui.screens.license

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.bar.MiuixTopAppBar
import com.lonx.lyrico.ui.components.bar.MiuixTopBarIconButton
import com.lonx.lyrico.ui.components.bar.rememberPageScrollBehavior
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.pageScroll
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme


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
        LazyColumnScrollbar(
            state = listState,
            settings = ScrollbarSettings.Default.copy(
                selectionMode = ScrollbarSelectionMode.Full,
                thumbUnselectedColor = MiuixTheme.colorScheme.onSurfaceVariantActions,
                thumbSelectedColor = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .pageScroll(topAppBarScrollBehavior)
                    .fillMaxHeight(),
                contentPadding = scaffoldContentPadding(
                    paddingValues = paddingValues,
                    bottomExtra = 12.dp
                ),
                overscrollEffect = null,
            ) {
                items(items, key = { it.uniqueId }) { item ->
                    Card(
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
        }
    }
}
