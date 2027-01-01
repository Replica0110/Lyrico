@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.sheet.SheetItemGroup
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.ItemSwitcher
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
internal fun BatchLyricsImportConfigBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (selectFolder: Boolean, overwrite: Boolean) -> Unit,
) {
    var selectFolder by remember { mutableStateOf(false) }
    var overwrite by remember { mutableStateOf(false) }
    YesNoBottomSheet(
        show = show,
        title = stringResource(R.string.batch_task_import_lyrics),
        onDismissRequest = onDismissRequest,
        onDismissFinished = {
            selectFolder = false
            overwrite = false
        },
        confirmText = stringResource(
            if (selectFolder) R.string.batch_import_choose_folder else R.string.action_import_lyrics
        ),
        onConfirm = { onConfirm(selectFolder, overwrite) },
    ) {
        SheetItemGroup {
            val folders = listOf(
                stringResource(R.string.export_destination_audio_folder),
                stringResource(R.string.export_destination_selected_folder),
            )
            val title = stringResource(R.string.batch_import_folder)
            val summary = stringResource(R.string.batch_import_folder_summary)
            val selectedIndex = if (selectFolder) 1 else 0
            val onSelect: (Int) -> Unit = { selectFolder = it == 1 }
            val overwriteTitle = stringResource(R.string.batch_overwrite_mode)
            val overwriteSummary = stringResource(R.string.batch_lyrics_overwrite_summary)
            if (LocalUiEngine.current == UiEngine.SALT) {
                SaltDropdownRow(
                    title = title, sub = summary, labels = folders, selectedIndex = selectedIndex,
                    icon = LucideIcons.Folder, onSelectedIndexChange = onSelect,
                )
                ItemSwitcher(
                    text = overwriteTitle, sub = overwriteSummary,
                    iconPainter = rememberVectorPainter(LucideIcons.Replace),
                    iconColor = PreferenceIconTone.Orange.color(),
                    state = overwrite, onChange = { overwrite = it },
                )
            } else {
                MiuixDropdownPreference(
                    title = title, summary = summary, items = folders, selectedIndex = selectedIndex,
                    startAction = { PreferenceIcon(LucideIcons.Folder, PreferenceIconTone.Tools) },
                    onSelectedIndexChange = onSelect,
                )
                SwitchPreference(
                    title = overwriteTitle, summary = overwriteSummary,
                    startAction = { PreferenceIcon(LucideIcons.Replace, PreferenceIconTone.Orange) },
                    checked = overwrite, onCheckedChange = { overwrite = it },
                )
            }
        }
    }
}
