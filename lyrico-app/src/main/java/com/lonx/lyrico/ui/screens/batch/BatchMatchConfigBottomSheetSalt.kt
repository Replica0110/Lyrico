@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.lonx.lyrico.ui.screens.batch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.input.ConcurrencyDropdown
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Switcher
import com.moriafly.salt.ui.enabledAlpha
import com.moriafly.salt.ui.icons.Check
import com.moriafly.salt.ui.icons.SaltIcons
import com.moriafly.salt.ui.icons.Uncheck
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.Text as SaltText

@Composable
internal fun BatchMatchConfigContentSalt(
    singleTarget: MetadataFieldTarget?,
    targets: List<MetadataFieldTarget>,
    config: BatchMatchConfig,
    onPreferFileNameChange: (Boolean) -> Unit,
    onConcurrencyChange: (Int) -> Unit,
    updateTarget: (MetadataFieldTarget, Boolean, MetadataWriteMode) -> Unit,
) {
    // 配置整体滚动；字段列表在分组中限高后独立滚动。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        if (singleTarget == null) {
            RoundedColumn {
                LazyColumn(Modifier.heightIn(max = 250.dp)) {
                    items(targets, key = { it.name }) { target ->
                        val mode = config.targetModes[target] ?: MetadataWriteMode.DISABLED
                        val isSelected = mode != MetadataWriteMode.DISABLED
                        val effectiveMode = if (isSelected) mode else MetadataWriteMode.SUPPLEMENT
                        BatchMatchTargetItemSalt(
                            target = target,
                            isSelected,
                            mode = effectiveMode,
                            onCheckedChange = { checked -> updateTarget(target, checked, effectiveMode) },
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
        RoundedColumn {
            if (singleTarget != null) {
                ItemSwitcher(
                    state = config.targetModes[singleTarget] == MetadataWriteMode.OVERWRITE,
                    onChange = { checked ->
                        val mode = if (checked) MetadataWriteMode.OVERWRITE else MetadataWriteMode.SUPPLEMENT
                        updateTarget(singleTarget, true, mode)
                    },
                    text = stringResource(R.string.batch_overwrite_mode),
                    sub = stringResource(
                        if (singleTarget == MetadataFieldTarget.COVER) R.string.batch_cover_overwrite_summary
                        else R.string.batch_lyrics_overwrite_summary
                    ),
                    iconPainter = rememberVectorPainter(LucideIcons.Replace),
                    iconColor = PreferenceIconTone.Orange.color(),
                )
            }
            ItemSwitcher(
                state = config.preferFileName,
                onChange = onPreferFileNameChange,
                text = stringResource(R.string.batch_match_prefer_filename),
                sub = stringResource(R.string.batch_match_prefer_filename_summary),
                iconPainter = rememberVectorPainter(LucideIcons.FileMusic),
                iconColor = PreferenceIconTone.Library.color(),
            )
        }
        RoundedColumn {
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
private fun BatchMatchTargetItemSalt(
    target: MetadataFieldTarget,
    isSelected: Boolean,
    mode: MetadataWriteMode,
    onCheckedChange: (Boolean) -> Unit,
    onModeToggle: () -> Unit
) {
    // SaltUI 没有「带尾部开关的勾选行」，用官方勾选图标 + Switcher 组合出同一语义。
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SaltTheme.dimens.item)
            .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = onCheckedChange)
            .innerPadding(vertical = false)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = rememberVectorPainter(
                if (isSelected) SaltIcons.Check
                else SaltIcons.Uncheck
            ),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = SaltTheme.colors.highlight
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            SaltText(
                text = stringResource(target.labelRes),
                style = SaltTheme.textStyles.main,
                color = if (isSelected) SaltTheme.colors.text
                else SaltTheme.colors.subText,
                maxLines = 1
            )
            if (isSelected) {
                SaltText(
                    text = stringResource(mode.labelRes),
                    style = SaltTheme.textStyles.sub,
                    color = SaltTheme.colors.subText,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier.size(48.dp).toggleable(
                value = mode == MetadataWriteMode.OVERWRITE,
                enabled = isSelected, role = Role.Switch,
                onValueChange = { onModeToggle() },
            ), contentAlignment = Alignment.Center,
        ) {
            Switcher(
                state = mode == MetadataWriteMode.OVERWRITE,
                modifier = Modifier.enabledAlpha(isSelected)
            )
        }
    }
}
