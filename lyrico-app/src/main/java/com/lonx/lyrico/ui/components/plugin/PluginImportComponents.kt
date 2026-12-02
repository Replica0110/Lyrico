package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.plugin.displaySourceTypes
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.i18n.PluginStrings
import com.lonx.lyrico.plugin.install.PluginInstallCandidate
import com.lonx.lyrico.plugin.install.PluginInstallFailed
import com.lonx.lyrico.plugin.install.PluginInstallResult
import com.lonx.lyrico.plugin.install.PluginVersionConflict
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shared by local import preview, online selection and update summary. */
@Composable
internal fun PluginImportEntry(
    name: String,
    id: String,
    version: String,
    details: List<String>,
    conflict: PluginVersionConflict? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    compatible: Boolean = true,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit = {}
) {
    val status = if (!compatible) stringResource(R.string.plugin_online_incompatible) else conflict?.toImportConflictText()
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginImportEntrySalt(
            name = name,
            id = id,
            version = version,
            details = details,
            conflict = conflict,
            selected = selected,
            enabled = enabled,
            compatible = compatible,
            supportingContent = supportingContent,
            trailingContent = trailingContent,
            onCheckedChange = onCheckedChange,
            status = status,
        )
        UiEngine.MIUIX -> PluginImportEntryMiuix(
            name = name,
            id = id,
            version = version,
            details = details,
            conflict = conflict,
            selected = selected,
            enabled = enabled,
            compatible = compatible,
            supportingContent = supportingContent,
            trailingContent = trailingContent,
            onCheckedChange = onCheckedChange,
            status = status,
        )
    }
}

@Composable
internal fun PluginImportSectionTitle(text: String) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginImportSectionTitleSalt(
            text = text,
        )
        UiEngine.MIUIX -> PluginImportSectionTitleMiuix(
            text = text,
        )
    }
}

@Composable
internal fun ImportStatusBadge(text: String, color: Color) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> ImportStatusBadgeSalt(
            text = text,
            color = color,
        )
        UiEngine.MIUIX -> ImportStatusBadgeMiuix(
            text = text,
            color = color,
        )
    }
}

@Composable
internal fun PluginVersionConflict.toImportConflictText(): String = stringResource(when (this) {
    PluginVersionConflict.NONE -> R.string.plugin_import_conflict_new
    PluginVersionConflict.UPDATE -> R.string.plugin_import_conflict_update
    PluginVersionConflict.OVERWRITE -> R.string.plugin_import_conflict_overwrite
    PluginVersionConflict.DOWNGRADE -> R.string.plugin_import_conflict_downgrade
})

@Composable
internal fun PluginImportCandidateItem(
    candidate: PluginInstallCandidate,
    selected: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val localeTags = LocalConfiguration.current.locales.toLanguageTags()
    val manifest by produceState(candidate.manifest, candidate, localeTags) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                PluginStrings.load(candidate.pluginRoot, candidate.manifest)
                    .snapshot(localeTags.split(',')).localize(candidate.manifest)
            }.getOrDefault(candidate.manifest)
        }
    }
    val versionText = if (candidate.existingPlugin != null) {
        "${candidate.existingPlugin.versionName} → ${manifest.versionName}"
    } else {
        manifest.versionName
    }
    val locationText = candidate.relativeRootInArchive.ifBlank { "/" }
    val pluginTypeText = candidate.manifest.capabilities
        .displaySourceTypes()
        .map { stringResource(it.labelRes()) }
        .joinToString(" / ")

    PluginImportEntry(
        name = manifest.name,
        id = manifest.id,
        version = versionText,
        conflict = candidate.versionConflict,
        details = listOfNotNull(
            stringResource(R.string.plugin_type_with_value, pluginTypeText),
            stringResource(R.string.plugin_import_path, locationText),
            manifest.description.takeIf { it.isNotBlank() }?.let {
                stringResource(R.string.plugin_import_description, it)
            }
        ),
        selected = selected,
        enabled = enabled,
        onCheckedChange = onCheckedChange
    )
}

internal fun PluginSourceType.labelRes(): Int = when (this) {
    PluginSourceType.METADATA -> R.string.plugin_type_metadata
    PluginSourceType.LYRICS -> R.string.plugin_type_lyrics
    PluginSourceType.COVER -> R.string.plugin_type_cover
}

@Composable
internal fun PluginImportFailedItem(
    failed: PluginInstallFailed
) {
    var expanded by rememberSaveable(
        failed.rootPath,
        failed.reason,
        failed.pluginId,
        failed.versionName
    ) {
        mutableStateOf(false)
    }

    val title = failed.displayName

    val subtitle = buildString {
        failed.pluginId
            ?.takeIf { it.isNotBlank() && it != title }
            ?.let { append(it) }

        failed.versionName
            ?.takeIf { it.isNotBlank() }
            ?.let {
                if (isNotEmpty()) append("\n")
                append(stringResource(R.string.plugin_import_version))
                append(" ")
                append(it)
            }

        if (failed.rootPath.isNotBlank()) {
            if (isNotEmpty()) append("\n")
            append(failed.rootPath)
        }
    }

    val versionChange = buildString {
        val oldVersion = failed.existingVersionName
        val newVersion = failed.versionName
        if (!oldVersion.isNullOrBlank() && !newVersion.isNullOrBlank()) {
            append(oldVersion)
            append(" -> ")
            append(newVersion)
        }
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginImportFailedItemSalt(
            failed = failed,
            title = title,
            subtitle = subtitle,
            versionChange = versionChange,
            expanded = expanded,
            onToggleExpanded = { expanded = !expanded },
        )
        UiEngine.MIUIX -> PluginImportFailedItemMiuix(
            failed = failed,
            title = title,
            subtitle = subtitle,
            versionChange = versionChange,
            expanded = expanded,
            onToggleExpanded = { expanded = !expanded },
        )
    }
}

@Composable
internal fun PluginSheetError(message: String) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginSheetErrorSalt(
            message = message,
        )
        UiEngine.MIUIX -> PluginSheetErrorMiuix(
            message = message,
        )
    }
}

@Composable
internal fun PluginImportResult(result: PluginInstallResult?, error: String?) {
    error?.let { PluginSheetError(stringResource(R.string.plugin_action_failed, it)) }
    if (result == null || result.failed.isEmpty()) return
    PluginImportSectionTitle(stringResource(R.string.plugin_install_result, result.installed.size, result.failed.size))
    result.failed.forEach { failure ->
        PluginImportFailedItem(failure)
        if (LocalUiEngine.current != UiEngine.SALT) Spacer(Modifier.height(8.dp))
    }
}
