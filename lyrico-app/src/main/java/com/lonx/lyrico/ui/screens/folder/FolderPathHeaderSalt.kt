@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.folder

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.domain.folder.FolderBreadcrumb
import com.lonx.lyrico.ui.components.button.PillButton
import com.lonx.lyrico.ui.components.button.PillButtonDefaults
import com.lonx.lyrico.ui.components.button.PillButtonSize
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text


@Composable
internal fun SaltFolderPathHeader(
    breadcrumbs: List<FolderBreadcrumb>,
    folderCount: Int,
    songCount: Int,
    onBreadcrumbClick: (Long) -> Unit,
) {
    RoundedColumn {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp)
        ) {
            breadcrumbs.forEachIndexed { index, breadcrumb ->
                val isCurrent = index == breadcrumbs.lastIndex
                // 面包屑是紧凑的行内链接：Salt 原生 Plain 按钮最小 48dp，会撑高整条面包屑。
                PillButton(
                    text = breadcrumb.label,
                    style = PillButtonDefaults.style(PillButtonSize.Medium),
                    colors = PillButtonDefaults.plainColors(),
                    onClick = { if (!isCurrent) onBreadcrumbClick(breadcrumb.folderId) },
                )
                if (!isCurrent) Text(
                    "›",
                    modifier = Modifier.align(Alignment.CenterVertically),
                    color = SaltTheme.colors.subText,
                )
            }
        }
        Text(
            stringResource(R.string.folder_browser_count_format, folderCount, songCount),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            style = SaltTheme.textStyles.sub,
            color = SaltTheme.colors.subText,
        )
    }
}
