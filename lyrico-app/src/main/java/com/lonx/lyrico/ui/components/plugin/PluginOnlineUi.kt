package com.lonx.lyrico.ui.components.plugin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.entity.SourcePluginEntity
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.plugin.distribution.PluginUpdateOption
import com.lonx.lyrico.plugin.distribution.PluginUpdateState
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import okhttp3.HttpUrl.Companion.toHttpUrl

@Composable
internal fun PluginImportMenu(
    enabled: Boolean,
    onLocal: () -> Unit,
    onOnline: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    when (LocalUiEngine.current) {
        UiEngine.SALT -> PluginImportMenuSalt(enabled, onLocal, onOnline, onCheckUpdates)
        UiEngine.MIUIX -> PluginImportMenuMiuix(enabled, onLocal, onOnline, onCheckUpdates)
    }
}

@Composable
internal fun PluginUpdateSheet(
    show: Boolean,
    candidate: PluginUpdateState?,
    installed: SourcePluginEntity?,
    error: String?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onConfirm: (PluginUpdateState) -> Unit,
) {
    val options = candidate?.let {
        it.alternatives.ifEmpty { listOf(PluginUpdateOption(it.release, it.sourceUrls, it.cached)) }
    }.orEmpty()
    var selectedHash by remember(candidate) {
        mutableStateOf(candidate?.takeIf { it.alternatives.isEmpty() }?.release?.sha256)
    }
    val selected = options.singleOrNull { it.release.sha256 == selectedHash }
    YesNoBottomSheet(
        show = show,
        title = stringResource(R.string.plugin_update),
        enableNestedScroll = false,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        confirmText = stringResource(R.string.plugin_update),
        confirmEnabled = selected?.release?.compatible == true && candidate != null && installed?.pluginDir == candidate.installedDir,
        onConfirm = {
            if (candidate != null && selected != null) {
                onConfirm(
                    candidate.copy(
                        release = selected.release,
                        sourceUrls = selected.sourceUrls,
                        alternatives = emptyList(),
                        cached = selected.cached,
                    ),
                )
            }
        },
    ) {
        if (options.size > 1) {
            PluginSheetError(stringResource(R.string.plugin_update_source_conflict))
            val entries = options.map { option ->
                val title = option.sourceUrls.firstOrNull()?.let {
                    runCatching { it.toHttpUrl().host }.getOrDefault(it)
                }.orEmpty()
                PluginUpdateSourceEntry(
                    title = title,
                    summary = option.sourceUrls.joinToString("\n"),
                    selected = selectedHash == option.release.sha256,
                    onSelect = { selectedHash = option.release.sha256 },
                )
            }
            when (LocalUiEngine.current) {
                UiEngine.SALT -> PluginUpdateSourceListSalt(entries)
                UiEngine.MIUIX -> PluginUpdateSourceListMiuix(entries)
            }
            Spacer(Modifier.height(12.dp))
        }
        if (selected?.cached == true) PluginSheetError(stringResource(R.string.plugin_update_using_cache))
        (selected?.release ?: candidate?.release)?.let { release ->
            error?.let { PluginSheetError(stringResource(R.string.plugin_action_failed, it)) }
            val version = installed?.let { "${it.versionName} → ${release.versionName}" } ?: release.versionName
            PluginImportEntry(
                name = release.name,
                id = release.id,
                version = version,
                details = listOf(
                    stringResource(
                        R.string.plugin_download_size,
                        android.text.format.Formatter.formatShortFileSize(
                            androidx.compose.ui.platform.LocalContext.current,
                            release.size,
                        ),
                    ),
                ) + selected?.sourceUrls.orEmpty().map {
                    stringResource(R.string.plugin_update_source_with_value, it)
                },
                compatible = release.compatible,
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
