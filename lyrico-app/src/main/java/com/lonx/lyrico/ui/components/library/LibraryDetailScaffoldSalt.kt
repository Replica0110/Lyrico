package com.lonx.lyrico.ui.components.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.lonx.lyrico.ui.components.scaffold.PageScaffoldSalt
import com.lonx.lyrico.ui.components.scaffold.scaffoldTopHorizontalPadding
import com.lonx.lyrico.ui.components.tabs.AppTabs
import kotlinx.coroutines.launch

@Composable
internal fun LibraryDetailScaffoldSalt(
    detail: LibraryDetailLayout,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    header: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    PageScaffoldSalt(
        title = detail.name,
        onBack = onBack,
        selection = detail.selection,
        actions = actions,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(scaffoldTopHorizontalPadding(padding))) {
            header()
            AppTabs(
                tabs = detail.tabs,
                selectedIndex = detail.pager.currentPage,
                onSelected = { index ->
                    detail.closeSelectionIfLeavingSongs(index)
                    scope.launch { detail.pager.animateScrollToPage(index) }
                },
            )
            detail.Pages(
                padding = PaddingValues(bottom = padding.calculateBottomPadding()),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
