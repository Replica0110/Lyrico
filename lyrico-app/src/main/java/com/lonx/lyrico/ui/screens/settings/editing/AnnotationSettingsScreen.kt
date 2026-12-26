package com.lonx.lyrico.ui.screens.settings.editing

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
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
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.TopMessageHandle
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsItemsScope
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.koin.androidx.compose.koinViewModel

@Composable
private fun DictionaryMessages(viewModel: AnnotationSettingsViewModel) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val messages = LocalTopMessages.current
    LaunchedEffect(viewModel, context, lifecycle, messages) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var progress: TopMessageHandle? = null
            launch {
                viewModel.dictionaryState.map { it.progressMessage }.distinctUntilChanged().collectLatest { resource ->
                    if (resource == null) return@collectLatest
                    // Fast local operations only need the result.
                    delay(250)
                    if (viewModel.dictionaryState.value.progressMessage != resource) return@collectLatest
                    progress = messages.show(context.getString(resource), MessageKind.Progress)
                }
            }
            try {
                viewModel.events.collect { event ->
                    val result = event.toMessage(context)
                    if (event is DictionaryEvent.Failure && event.message == R.string.annotation_save_failed) {
                        // Editing settings can fail independently of an active import.
                        messages.show(result)
                    } else {
                        if (progress?.update(result) != true) messages.show(result)
                        progress = null
                    }
                }
            } finally {
                progress?.dismiss()
            }
        }
    }
}

private fun DictionaryEvent.toMessage(context: Context): TopMessage = when (this) {
    is DictionaryEvent.Installed -> TopMessage(
        text = context.getString(R.string.annotation_installed),
        kind = MessageKind.Success,
        detail = dictionary.version,
    )
    DictionaryEvent.Deleted -> TopMessage(context.getString(R.string.annotation_deleted), MessageKind.Success)
    is DictionaryEvent.Failure -> {
        val hint = when (message) {
            R.string.annotation_import_failed -> R.string.annotation_import_hint
            R.string.annotation_download_failed -> R.string.annotation_download_hint
            else -> null
        }
        TopMessage(context.getString(message), MessageKind.Error, detail = hint?.let(context::getString))
    }
}

@Composable
@Destination<RootGraph>(route = "annotation_settings")
fun AnnotationSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel: AnnotationSettingsViewModel = koinViewModel()
    val options by viewModel.options.collectAsStateWithLifecycle(initialValue = null)
    val dictionaries by viewModel.dictionaryState.collectAsStateWithLifecycle()
    DictionaryMessages(viewModel)
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importDictionary)
    }
    var downloading by rememberSaveable { mutableStateOf(false) }
    var details by rememberSaveable { mutableStateOf<PhoneticLanguage?>(null) }

    SettingsCategoryPage(Setting.Annotation, target, navigator, initialized = options != null) {
        val current = options ?: return@SettingsCategoryPage
        section(SettingsSection.Annotation) {
            GenerationSettings(current, viewModel::updateOptions)
        }
        section(SettingsSection.Dictionaries) {
            for (language in PhoneticLanguage.entries) {
                val dictionary = dictionaries.installed.find { it.language == language }
                Action(
                    language.dictionarySetting,
                    summary = dictionary?.version ?: stringResource(R.string.annotation_not_installed),
                    enabled = dictionary != null && !dictionaries.busy,
                    onClick = { details = language },
                )
            }
            Action(Setting.ImportDictionary, enabled = !dictionaries.busy) { openFile.launch(arrayOf("*/*")) }
            Action(Setting.DownloadDictionary, enabled = !dictionaries.busy) { downloading = true }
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

    if (downloading) {
        SettingsValueDialog(
            title = stringResource(Setting.DownloadDictionary.title),
            initialValue = "",
            hint = stringResource(R.string.annotation_url),
            invalidMessage = stringResource(R.string.annotation_invalid_url),
            keyboardType = KeyboardType.Uri,
            parseValue = { input -> input.takeIf { it.toHttpUrlOrNull()?.isHttps == true } },
            onDismiss = { downloading = false },
            onSave = { url ->
                downloading = false
                viewModel.downloadDictionary(url)
            },
        )
    }
    DictionaryInfoSheet(
        dictionary = dictionaries.installed.find { it.language == details },
        onDismiss = { details = null },
        onDelete = viewModel::deleteDictionary,
    )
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

internal val PhoneticLanguage.dictionarySetting
    get() = when (this) {
        PhoneticLanguage.JAPANESE -> Setting.JapaneseDictionary
        PhoneticLanguage.CANTONESE -> Setting.CantoneseDictionary
    }
