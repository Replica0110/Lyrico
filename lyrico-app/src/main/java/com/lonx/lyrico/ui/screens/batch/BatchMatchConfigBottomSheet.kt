package com.lonx.lyrico.ui.screens.batch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.batch.BatchMatchConfig
import com.lonx.lyrico.data.metadata.MetadataFieldTarget
import com.lonx.lyrico.data.metadata.MetadataWriteMode
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.sheet.LocalSheetHeaderPadding
import com.lonx.lyrico.ui.components.sheet.MiuixSheetTabs
import com.lonx.lyrico.ui.components.sheet.YesNoBottomSheet
import com.lonx.lyrico.ui.components.tabs.AppTabs
import com.lonx.lyrico.ui.theme.LocalUiEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchMatchConfigBottomSheet(
    show: Boolean,
    matchType: BatchMatchType,
    initialConfig: BatchMatchConfig,
    visibleTargets: List<MetadataFieldTarget>,
    sources: List<BatchMatchSource>,
    onDismissRequest: (BatchMatchConfig) -> Unit,
    onConfirm: (BatchMatchConfig) -> Unit
) {
    val singleTarget = matchType.targets.singleOrNull()

    var config by remember(initialConfig, matchType) {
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
    val pageStateHolder = rememberSaveableStateHolder()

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

    val salt = LocalUiEngine.current == UiEngine.SALT
    var selectedTab by remember(matchType) { mutableIntStateOf(0) }
    val labels = listOf(
        stringResource(R.string.batch_match_options),
        stringResource(R.string.batch_match_sources),
    )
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
        confirmEnabled = config.selectSourceIds(sources.map { it.id }, matchType.sourceType).isNotEmpty(),
        tools = if (salt) null else {
            { MiuixSheetTabs(labels, selectedTab) { selectedTab = it } }
        },
        content = {
            Column(Modifier.fillMaxWidth()) {
                if (salt) {
                    AppTabs(
                        tabs = labels,
                        outerPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        selectedIndex = selectedTab,
                        onSelected = { selectedTab = it },
                    )
                }
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "batchMatchConfigTab"
                ) { tab ->
                    pageStateHolder.SaveableStateProvider(tab) {
                        if (tab == 1) {
                            Column(
                                Modifier.fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(LocalSheetHeaderPadding.current),
                            ) {
                                BatchMatchSourceOptions(config, matchType.sourceType, sources) { config = it }
                            }
                        } else when (LocalUiEngine.current) {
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
                    }
                }
            }
        },
        onDismissFinished = { selectedTab = 0 },
        onDismissRequest = { onDismissRequest(config) },
        onConfirm = {
            onConfirm(config)
            onDismissRequest(config)
        }
    )
}
