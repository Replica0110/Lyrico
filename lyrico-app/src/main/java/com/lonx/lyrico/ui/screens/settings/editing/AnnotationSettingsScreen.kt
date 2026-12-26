package com.lonx.lyrico.ui.screens.settings.editing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationLanguage
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.AnnotationOutput
import com.lonx.lyrico.data.lyrics.AnnotationPolicy
import com.lonx.lyrico.data.lyrics.JapaneseReading
import com.lonx.lyrico.phonetics.PhoneticLanguage
import com.lonx.lyrico.ui.components.lyrics.ReadingOverrides
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsItemsScope
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.androidx.compose.koinViewModel

@Composable
@Destination<RootGraph>(route = "annotation_settings")
fun AnnotationSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: AnnotationSettingsViewModel = koinViewModel()
    val options by viewModel.options.collectAsStateWithLifecycle(initialValue = null)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val messages = LocalTopMessages.current
    val saveFailed = stringResource(R.string.annotation_save_failed)
    LaunchedEffect(viewModel, lifecycle, messages, saveFailed) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.saveFailures.collect { messages.show(saveFailed, MessageKind.Error) }
        }
    }

    SettingsCategoryPage(Setting.Annotation, target, navigator, initialized = options != null) {
        val current = options ?: return@SettingsCategoryPage
        section(SettingsSection.Annotation) {
            GenerationSettings(current, viewModel::updateOptions)
        }
        section(SettingsSection.Japanese) {
            Choice(
                Setting.JapaneseReading,
                selectedIndex = current.japanese.ordinal,
                onSelectedIndexChange = { index ->
                    viewModel.updateOptions { it.copy(japanese = JapaneseReading.entries[index]) }
                },
            )
            ReadingOverrides(
                PhoneticLanguage.JAPANESE, current.japaneseOverrides, songOnly = false,
                onChange = { readings -> viewModel.updateOptions { it.copy(japaneseOverrides = readings) } },
            ) { add -> Action(Setting.AddJapaneseReading, onClick = add) }
        }
        section(SettingsSection.Cantonese) {
            Toggle(
                Setting.JyutpingTones,
                checked = current.tones,
                onCheckedChange = { value -> viewModel.updateOptions { it.copy(tones = value) } },
            )
            ReadingOverrides(
                PhoneticLanguage.CANTONESE, current.cantoneseOverrides, songOnly = false,
                onChange = { readings -> viewModel.updateOptions { it.copy(cantoneseOverrides = readings) } },
            ) { add -> Action(Setting.AddCantoneseReading, onClick = add) }
        }
    }
}

@Composable
private fun SettingsItemsScope.GenerationSettings(
    options: AnnotationOptions,
    onUpdate: ((AnnotationOptions) -> AnnotationOptions) -> Unit,
) {
    Toggle(
        Setting.EnableAnnotation,
        checked = options.enabled,
        onCheckedChange = { value -> onUpdate { it.copy(enabled = value) } },
    )
    Choice(
        Setting.ReadingLanguage,
        selectedIndex = options.language.ordinal,
        onSelectedIndexChange = { index -> onUpdate { it.copy(language = AnnotationLanguage.entries[index]) } },
    )
    Choice(
        Setting.ReadingPolicy,
        selectedIndex = options.policy.ordinal,
        onSelectedIndexChange = { index -> onUpdate { it.copy(policy = AnnotationPolicy.entries[index]) } },
    )
    Choice(
        Setting.ReadingOutput,
        selectedIndex = options.output.ordinal,
        onSelectedIndexChange = { index -> onUpdate { it.copy(output = AnnotationOutput.entries[index]) } },
    )
    Toggle(
        Setting.FollowWords,
        checked = options.followWords,
        onCheckedChange = { value -> onUpdate { it.copy(followWords = value) } },
    )
}
