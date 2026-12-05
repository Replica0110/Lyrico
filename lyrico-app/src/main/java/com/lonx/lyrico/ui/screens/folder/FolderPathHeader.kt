package com.lonx.lyrico.ui.screens.folder

import androidx.compose.runtime.Composable
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.folder.FolderBreadcrumb
import com.lonx.lyrico.ui.theme.LocalUiEngine


/** 目录页顶部：从顶层到当前目录的路径，以及当前目录的子目录数与歌曲数。 */
@Composable
internal fun FolderPathHeader(
    breadcrumbs: List<FolderBreadcrumb>,
    folderCount: Int,
    songCount: Int,
    onBreadcrumbClick: (Long) -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> SaltFolderPathHeader(breadcrumbs, folderCount, songCount, onBreadcrumbClick)
        UiEngine.MIUIX -> MiuixFolderPathHeader(breadcrumbs, folderCount, songCount, onBreadcrumbClick)
    }
}
