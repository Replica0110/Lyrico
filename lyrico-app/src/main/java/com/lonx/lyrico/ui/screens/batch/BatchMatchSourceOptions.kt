@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.plugin.PluginSourceType
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.MiuixDropdownPreference
import com.lonx.lyrico.ui.components.input.SaltDropdownRow
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.RoundedColumn
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BatchMatchSourceOptions(
    config: BatchMatchConfig,
    sourceType: PluginSourceType,
    sources: List<BatchMatchSource>,
    onChange: (BatchMatchConfig) -> Unit
) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val selectedIds = config.selectedSourceIds[sourceType]
    val availableIds = sources.map { it.id }.toSet()
    val modeLabels = listOf(
        stringResource(R.string.batch_match_sources_priority),
        stringResource(R.string.batch_match_sources_selected)
    )
    val limits = (1..sources.size).toList()
    val limitLabels = limits.map { it.toString() }
    val selectedLimit = (config.maxSearchSources ?: sources.size).coerceAtMost(sources.size)
    val onModeChange: (Int) -> Unit = { index ->
        onChange(config.copy(selectedSourceIds = if (index == 0) {
            config.selectedSourceIds - sourceType
        } else {
            config.selectedSourceIds + (sourceType to config.selectSourceIds(sources.map { it.id }, sourceType).toSet())
        }))
    }
    val onSourceChange: (String, Boolean) -> Unit = { id, checked ->
        val current = selectedIds.orEmpty()
        if (selectedIds != null) {
            if (!checked && !canToggleBatchMatchSource(id, current, availableIds)) {
                messages.hint(context.getString(R.string.batch_match_sources_empty), durationMillis = 2800L)
            } else {
                onChange(config.copy(selectedSourceIds = config.selectedSourceIds +
                    (sourceType to if (checked) current + id else current - id)))
            }
        }
    }
    val content: @Composable () -> Unit = {
        val salt = LocalUiEngine.current == UiEngine.SALT
        if (salt) {
            SaltDropdownRow(
                title = stringResource(R.string.batch_match_sources),
                icon = LucideIcons.Plug,
                labels = modeLabels,
                selectedIndex = if (selectedIds == null) 0 else 1,
                onSelectedIndexChange = onModeChange
            )
        } else {
            MiuixDropdownPreference(
                title = stringResource(R.string.batch_match_sources),
                startAction = { PreferenceIcon(LucideIcons.Plug) },
                items = modeLabels,
                selectedIndex = if (selectedIds == null) 0 else 1,
                onSelectedIndexChange = onModeChange
            )
        }
        AnimatedContent(
            targetState = selectedIds,
            contentKey = { it != null },
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "batchMatchSourceMode"
        ) { displayedSelection ->
            if (displayedSelection == null) {
                if (salt) {
                    SaltDropdownRow(
                        title = stringResource(R.string.batch_match_sources_max),
                        icon = LucideIcons.ListFilter,
                        tone = PreferenceIconTone.Library,
                        labels = limitLabels,
                        selectedIndex = limits.indexOf(selectedLimit),
                        enabled = sources.isNotEmpty(),
                        onSelectedIndexChange = { onChange(config.copy(maxSearchSources = limits[it])) }
                    )
                } else {
                    MiuixDropdownPreference(
                        title = stringResource(R.string.batch_match_sources_max),
                        startAction = { PreferenceIcon(LucideIcons.ListFilter, PreferenceIconTone.Library) },
                        items = limitLabels,
                        selectedIndex = limits.indexOf(selectedLimit),
                        enabled = sources.isNotEmpty(),
                        onSelectedIndexChange = { onChange(config.copy(maxSearchSources = limits[it])) }
                    )
                }
            } else {
                LazyColumn(Modifier.heightIn(max = 200.dp)) {
                    items(sources, key = { it.id }) { source ->
                        if (salt) {
                            ItemCheck(
                                text = source.name,
                                state = source.id in displayedSelection,
                                onChange = { onSourceChange(source.id, it) }
                            )
                        } else {
                            CheckboxPreference(
                                title = source.name,
                                checked = source.id in displayedSelection,
                                onCheckedChange = { onSourceChange(source.id, it) },
                                insideMargin = PaddingValues(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    if (LocalUiEngine.current == UiEngine.SALT) {
        RoundedColumn { content() }
    } else {
        Card(
            modifier = Modifier.padding(top = 12.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
        ) { content() }
    }
}

internal fun canToggleBatchMatchSource(
    sourceId: String,
    selectedIds: Set<String>,
    availableIds: Set<String>
): Boolean = sourceId in availableIds &&
    (sourceId !in selectedIds || selectedIds.count { it in availableIds } > 1)
