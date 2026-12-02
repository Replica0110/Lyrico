package com.lonx.lyrico.ui.screens.batch

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchMatchConfigBottomSheet(
    show: Boolean,
    matchType: BatchMatchType,
    initialConfig: BatchMatchConfig,
    visibleTargets: List<MetadataFieldTarget>,
    onDismissRequest: (BatchMatchConfig) -> Unit,
    onConfirm: (BatchMatchConfig) -> Unit
) {
    val singleTarget = matchType.targets.singleOrNull()

    var config by remember(show, initialConfig, singleTarget) {
        mutableStateOf(
            if (singleTarget != null &&
                (initialConfig.targetModes[singleTarget] ?: MetadataWriteMode.DISABLED) ==
                MetadataWriteMode.DISABLED
            ) {
                initialConfig.copy(
                    targetModes = initialConfig.targetModes +
                        (singleTarget to MetadataWriteMode.SUPPLEMENT)
                )
            } else {
                initialConfig
            }
        )
    }

    val targets = visibleTargets.filter { it in matchType.targets }

    fun updateTarget(
        target: MetadataFieldTarget,
        isSelected: Boolean,
        mode: MetadataWriteMode
    ) {
        val currentMap = config.targetModes.toMutableMap()
        currentMap[target] = if (isSelected) {
            mode.takeIf { it != MetadataWriteMode.DISABLED }
                ?: MetadataWriteMode.SUPPLEMENT
        } else {
            MetadataWriteMode.DISABLED
        }
        config = config.copy(targetModes = currentMap)
    }

    fun updatePreferFileName(checked: Boolean) {
        val updatedTargetModes = config.targetModes.toMutableMap()
        if (checked) {
            if (updatedTargetModes[MetadataFieldTarget.TITLE] != MetadataWriteMode.DISABLED) {
                updatedTargetModes[MetadataFieldTarget.TITLE] = MetadataWriteMode.OVERWRITE
            }
            if (updatedTargetModes[MetadataFieldTarget.ARTIST] != MetadataWriteMode.DISABLED) {
                updatedTargetModes[MetadataFieldTarget.ARTIST] = MetadataWriteMode.OVERWRITE
            }
        }
        config = config.copy(preferFileName = checked, targetModes = updatedTargetModes)
    }

    YesNoBottomSheet(
        show = show,
        title = stringResource(
            when (matchType) {
                BatchMatchType.METADATA -> R.string.batch_match_metadata_config_title
                BatchMatchType.LYRICS -> R.string.batch_match_lyrics_config_title
                BatchMatchType.COVER -> R.string.batch_match_cover_config_title
            }
        ),
        enableNestedScroll = false,
        scrollContent = false,
        content = {
            when (LocalUiEngine.current) {
                UiEngine.SALT -> BatchMatchConfigContentSalt(
                    singleTarget = singleTarget,
                    targets = targets,
                    config = config,
                    onPreferFileNameChange = ::updatePreferFileName,
                    onConcurrencyChange = { config = config.copy(concurrency = it) },
                    updateTarget = ::updateTarget,
                )
                UiEngine.MIUIX -> BatchMatchConfigContentMiuix(
                    singleTarget = singleTarget,
                    targets = targets,
                    config = config,
                    onPreferFileNameChange = ::updatePreferFileName,
                    onConcurrencyChange = { config = config.copy(concurrency = it) },
                    updateTarget = ::updateTarget,
                )
            }
        },
        onDismissRequest = { onDismissRequest(config) },
        onConfirm = {
            onConfirm(config)
            onDismissRequest(config)
        }
    )
}
