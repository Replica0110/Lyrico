package com.lonx.lyrico.ui.screens.folder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.card.MiuixListCard
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.input.MiuixMenuButton
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme


@Composable
internal fun MiuixFolderItemRow(content: FolderItemContent) {
    MiuixListCard(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
        BasicComponent(
            endActions = {
                MiuixMenuButton(
                    entry = DropdownEntry(
                        items = content.actions.map { action ->
                            DropdownItem(
                                text = action.label,
                                onClick = action.onClick,
                            )
                        },
                    ),
                    enabled = content.enabled,
                ) {
                    Icon(LucideIcons.EllipsisVertical, stringResource(R.string.cd_more_actions))
                }
            },
            bottomAction = {
                AnimatedVisibility(visible = content.isLoading) { LinearProgressIndicator() }
            },
            enabled = content.enabled,
            onClick = content.onClick,
        ) {
            Text(content.name, color = MiuixTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text(
                text = content.path,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = content.status,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
            )
        }
    }
}
