package com.lonx.lyrico.ui.screens.folder

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.domain.folder.FolderBreadcrumb
import top.yukonga.miuix.kmp.basic.BreadcrumbBar
import top.yukonga.miuix.kmp.basic.BreadcrumbItem

@Composable
internal fun MiuixFolderPathHeader(
    breadcrumbs: List<FolderBreadcrumb>,
    onBreadcrumbClick: (Long) -> Unit,
) {
    BreadcrumbBar(
        items = breadcrumbs.map { BreadcrumbItem(path = it.folderId.toString(), text = it.label) },
        onItemClick = { index ->
            if (index != breadcrumbs.lastIndex) onBreadcrumbClick(breadcrumbs[index].folderId)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        insideMargin = PaddingValues(vertical = 4.dp),
    )
}
