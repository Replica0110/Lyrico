package com.lonx.lyrico.ui.screens.settings.editing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.lyrics.AnnotationOptions
import com.lonx.lyrico.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

internal class AnnotationSettingsViewModel(
    private val settings: SettingsRepository,
) : ViewModel() {
    val options = settings.annotationOptions
    private val failures = Channel<Unit>(Channel.BUFFERED)
    val saveFailures = failures.receiveAsFlow()

    fun updateOptions(transform: (AnnotationOptions) -> AnnotationOptions) {
        viewModelScope.launch {
            try {
                settings.updateAnnotationOptions(transform)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failures.send(Unit)
            }
        }
    }
}
