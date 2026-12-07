package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIcon
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.ConcurrencyDropdown
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BatchMatchConfigContentMiuix(
    singleTarget: MetadataFieldTarget?,
    targets: List<MetadataFieldTarget>,
    config: BatchMatchConfig,
    onPreferFileNameChange: (Boolean) -> Unit,
    onConcurrencyChange: (Int) -> Unit,
    updateTarget: (MetadataFieldTarget, Boolean, MetadataWriteMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        if (singleTarget == null) {
            Card(
                modifier = Modifier.padding(bottom = 12.dp),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.secondaryContainer,
                )
            ) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 250.dp)
                ) {
                    items(targets, key = { it.name }) { target ->
                        val mode = config.targetModes[target] ?: MetadataWriteMode.DISABLED
                        val isSelected = mode != MetadataWriteMode.DISABLED
                        val effectiveMode = if (isSelected) {
                            mode
                        } else {
                            MetadataWriteMode.SUPPLEMENT
                        }

                        BatchMatchTargetItemMiuix(
                            target = target,
                            isSelected,
                            mode = effectiveMode,
                            onCheckedChange = { checked ->
                                updateTarget(target, checked, effectiveMode)
                            },
                            onModeToggle = {
                                updateTarget(
                                    target,
                                    isSelected,
                                    if (effectiveMode == MetadataWriteMode.OVERWRITE) {
                                        MetadataWriteMode.SUPPLEMENT
                                    } else {
                                        MetadataWriteMode.OVERWRITE
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
        Card(
            colors = CardDefaults.defaultColors(
                color = MiuixTheme.colorScheme.secondaryContainer,
            )
        ) {
            if (singleTarget != null) {
                // 单字段的匹配类型（如歌词 / 封面）打开即匹配，不需要勾选字段，
                // 这一项只负责切换「覆盖」还是「补充」
                CheckboxPreference(
                    title = stringResource(R.string.batch_match_overwrite_mode),
                    summary = stringResource(R.string.batch_match_overwrite_mode_summary),
                    checked = config.targetModes[singleTarget] == MetadataWriteMode.OVERWRITE,
                    onCheckedChange = { checked ->
                        updateTarget(
                            singleTarget,
                            true,
                            if (checked) {
                                MetadataWriteMode.OVERWRITE
                            } else {
                                MetadataWriteMode.SUPPLEMENT
                            }
                        )
                    },
                    insideMargin = PaddingValues(12.dp)
                )
            }
            SwitchPreference(
                title = stringResource(R.string.batch_match_prefer_filename),
                summary = stringResource(R.string.batch_match_prefer_filename_summary),
                checked = config.preferFileName,
                onCheckedChange = onPreferFileNameChange,
                startAction = { PreferenceIcon(LucideIcons.FileMusic, PreferenceIconTone.Library) },
                insideMargin = PaddingValues(12.dp)
            )
        }
        Card(
            modifier = Modifier.padding(top = 12.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
        ) {
            ConcurrencyDropdown(
                title = stringResource(R.string.batch_match_config_concurrency),
                summary = stringResource(R.string.batch_match_config_concurrency_summary),
                value = config.concurrency,
                onChange = onConcurrencyChange,
            )
        }
    }
}

@Composable
private fun BatchMatchTargetItemMiuix(
    target: MetadataFieldTarget,
    isSelected: Boolean,
    mode: MetadataWriteMode,
    onCheckedChange: (Boolean) -> Unit,
    onModeToggle: () -> Unit
) {
    BasicComponent(
        insideMargin = PaddingValues(horizontal = 12.dp),
        modifier = Modifier.fillMaxWidth(),
        startAction = {
            Checkbox(
                state = if (isSelected) ToggleableState.On else ToggleableState.Off,
                onClick = { onCheckedChange(!isSelected) }
            )
        },
        onClick = {
            onCheckedChange(!isSelected)
        },
        endActions = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isSelected) {
                    Text(
                        text = stringResource(mode.labelRes),
                        style = MiuixTheme.textStyles.footnote2
                    )
                }

                Switch(
                    checked = mode == MetadataWriteMode.OVERWRITE,
                    onCheckedChange = { onModeToggle() },
                    enabled = isSelected
                )
            }
        }
    ) {
        Text(
            text = stringResource(target.labelRes),
            style = MiuixTheme.textStyles.main,
            color = if (isSelected) {
                MiuixTheme.colorScheme.onSurfaceContainer
            } else {
                MiuixTheme.colorScheme.onSecondaryContainer
            }
        )
    }
}
