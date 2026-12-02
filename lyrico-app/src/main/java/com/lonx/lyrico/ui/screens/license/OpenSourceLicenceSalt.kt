@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.license

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.screen.ScreenCard
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings


@Composable
internal fun OpenSourceLicencePageSalt(
    loading: Boolean,
    items: List<OpenSourceLicenceItem>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenWebsite: (String) -> Unit,
) {
    PageScaffold(
        title = stringResource(R.string.title_opensource_licence),
        onBack = onBack,
    ) { paddingValues ->
        LazyColumnScrollbar(
            state = listState,
            settings = ScrollbarSettings.Default.copy(
                selectionMode = ScrollbarSelectionMode.Full,
                thumbUnselectedColor = SaltTheme.colors.subText,
                thumbSelectedColor = SaltTheme.colors.highlight,
            )
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxHeight(),
                contentPadding = scaffoldContentPadding(
                    paddingValues = paddingValues,
                    bottomExtra = 12.dp
                ),
                overscrollEffect = rememberOverscrollEffect(),
            ) {
                if (loading) {
                    item("loading") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = SaltTheme.colors.highlight,
                                trackColor = SaltTheme.colors.stroke
                            )
                        }
                    }
                }
                items(items, key = { it.uniqueId }) { item ->
                    ScreenCard {
                        val website = item.website
                        if (website != null) {
                            Item(
                                text = item.name,
                                sub = item.summary,
                                onClick = { onOpenWebsite(website) }
                            )
                        } else {
                            ItemValue(text = item.name, sub = item.summary)
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
