@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.settings.editing

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.InstalledDictionary
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.components.sheet.ItemMenuAction
import com.lonx.lyrico.ui.components.sheet.rememberSheetValue
import com.lonx.lyrico.ui.components.text.AppText
import com.lonx.lyrico.ui.components.text.AppTextTone
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.RoundedColumn
import java.text.NumberFormat
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DictionaryInfoSheet(
    dictionary: InstalledDictionary?,
    onDismiss: () -> Unit,
    onDelete: (PhoneticLanguage) -> Unit,
) {
    val displayed = rememberSheetValue(dictionary != null, dictionary)
    var showLicense by rememberSaveable(dictionary?.language) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(dictionary?.language) { mutableStateOf(false) }
    // 删除后词典会立即从列表移除，确认框退场前保留承载它的详情面板。
    var closingAfterDelete by remember { mutableStateOf(false) }
    ActionBottomSheet(
        show = dictionary != null || closingAfterDelete,
        allowDismiss = !closingAfterDelete,
        title = stringResource(R.string.annotation_dictionary_info),
        onDismissRequest = onDismiss,
    ) {
        displayed?.let { info ->
            DictionaryCards(info) {
                ItemMenuAction(
                    title = stringResource(R.string.annotation_license),
                    icon = LucideIcons.Copyright,
                    tone = PreferenceIconTone.Library,
                    onClick = { showLicense = true },
                )
                ItemMenuAction(
                    title = stringResource(R.string.annotation_remove),
                    icon = LucideIcons.Trash,
                    tone = PreferenceIconTone.Danger,
                    onClick = { confirmDelete = true },
                )
            }
            YesNoDialog(
                show = confirmDelete && dictionary != null,
                title = stringResource(R.string.annotation_delete_dictionary, stringResource(info.language.dictionarySetting.title)),
                summary = stringResource(R.string.annotation_delete_summary),
                confirmText = stringResource(R.string.common_delete),
                onDismissRequest = { confirmDelete = false },
                onDismissFinished = { closingAfterDelete = false },
                onConfirm = {
                    if (confirmDelete && dictionary != null) {
                        closingAfterDelete = true
                        confirmDelete = false
                        onDelete(info.language)
                        onDismiss()
                    }
                },
            )
        }
    }
    DictionaryLicenseSheet(
        show = showLicense && dictionary != null,
        license = displayed?.license.orEmpty(),
        onDismiss = { showLicense = false },
    )
}

@Composable
private fun DictionaryCards(info: InstalledDictionary, actions: @Composable () -> Unit) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> {
            RoundedColumn { DictionaryProperties(info) }
            RoundedColumn { actions() }
        }
        UiEngine.MIUIX -> {
            val colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
            Card(colors = colors) { DictionaryProperties(info) }
            Card(modifier = Modifier.padding(top = 12.dp), colors = colors) { actions() }
        }
    }
}

@Composable
private fun DictionaryProperties(info: InstalledDictionary) {
    val language = when (info.language) {
        PhoneticLanguage.JAPANESE -> R.string.annotation_japanese
        PhoneticLanguage.CANTONESE -> R.string.annotation_cantonese
    }
    val numberFormat = NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0])
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DictionaryRow(stringResource(R.string.annotation_version), info.version)
        DictionaryRow(stringResource(R.string.label_language), stringResource(language))
        DictionaryRow(stringResource(R.string.annotation_entries), numberFormat.format(info.entryCount))
        DictionaryRow(stringResource(R.string.annotation_format), info.format)
        DictionaryRow(stringResource(R.string.label_file_size), Formatter.formatFileSize(LocalContext.current, info.size))
    }
}

@Composable
private fun DictionaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        AppText(label, modifier = Modifier.weight(1f), tone = AppTextTone.Secondary)
        AppText(value, modifier = Modifier.weight(2f))
    }
}

@Composable
private fun DictionaryLicenseSheet(show: Boolean, license: String, onDismiss: () -> Unit) {
    ActionBottomSheet(
        show = show,
        title = stringResource(R.string.annotation_license),
        onDismissRequest = onDismiss,
    ) {
        SelectionContainer {
            AppText(license, modifier = Modifier.fillMaxWidth().padding(16.dp))
        }
    }
}
