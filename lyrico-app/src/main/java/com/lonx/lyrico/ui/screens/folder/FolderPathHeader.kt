package com.lonx.lyrico.ui.screens.folder

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.domain.folder.FolderBreadcrumb
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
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
