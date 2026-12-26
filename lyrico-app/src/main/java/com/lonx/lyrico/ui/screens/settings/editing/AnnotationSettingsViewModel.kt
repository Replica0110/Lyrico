package com.lonx.lyrico.ui.screens.settings.editing

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.R
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.lyrics.InstalledDictionary
import com.lonx.lyrico.data.lyrics.PhoneticDictionaries
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.phonetics.PhoneticLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class DictionaryUiState(
    val installed: List<InstalledDictionary> = emptyList(),
    val busy: Boolean = false,
    @param:StringRes val progressMessage: Int? = null,
)

internal sealed interface DictionaryEvent {
    data class Installed(val dictionary: InstalledDictionary) : DictionaryEvent
    data object Deleted : DictionaryEvent
    data class Failure(@param:StringRes val message: Int) : DictionaryEvent
}

internal class AnnotationSettingsViewModel(
    private val settings: SettingsRepository,
    private val dictionaries: PhoneticDictionaries,
) : ViewModel() {
    val options = settings.annotationOptions
    private val state = MutableStateFlow(DictionaryUiState())
    val dictionaryState = state.asStateFlow()
    private val messages = Channel<DictionaryEvent>(Channel.BUFFERED)
    val events = messages.receiveAsFlow()

    init {
        runDictionaryTask(R.string.annotation_read_failed)
    }

    fun updateOptions(transform: (AnnotationOptions) -> AnnotationOptions) {
        viewModelScope.launch {
            try {
                settings.updateAnnotationOptions(transform)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(DictionaryEvent.Failure(R.string.annotation_save_failed))
            }
        }
    }

    fun importDictionary(uri: Uri) = runDictionaryTask(
        R.string.annotation_import_failed, R.string.annotation_importing,
    ) {
        DictionaryEvent.Installed(dictionaries.importFile(uri))
    }

    fun downloadDictionary(url: String) = runDictionaryTask(
        R.string.annotation_download_failed, R.string.annotation_downloading,
    ) {
        DictionaryEvent.Installed(dictionaries.download(url))
    }

    fun deleteDictionary(language: PhoneticLanguage) = runDictionaryTask(
        R.string.annotation_delete_failed, R.string.annotation_deleting,
    ) {
        dictionaries.delete(language)
        DictionaryEvent.Deleted
    }

    private fun runDictionaryTask(
        @StringRes failure: Int,
        @StringRes progressMessage: Int? = null,
        task: (suspend () -> DictionaryEvent)? = null,
    ) {
        if (state.value.busy) return
        state.update { it.copy(busy = true, progressMessage = progressMessage) }
        viewModelScope.launch {
            try {
                val success = task?.invoke()
                val installed = dictionaries.installed()
                state.update { it.copy(installed = installed) }
                success?.let { messages.send(it) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                messages.send(DictionaryEvent.Failure(failure))
            } finally {
                state.update { it.copy(busy = false, progressMessage = null) }
            }
        }
    }
}
