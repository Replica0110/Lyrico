package com.lonx.lyrico.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import com.lonx.lyrico.ui.components.message.TopMessage
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import org.koin.androidx.compose.koinViewModel

/** Only the visible settings destination consumes its operation messages. */
@Composable
internal fun settingsViewModelWithEvents(): SettingsViewModel {
    val viewModel: SettingsViewModel = koinViewModel()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, context, lifecycleOwner, messages) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                val text = context.getString(event.message.resId, *event.message.args)
                when (event.message.resId) {
                    R.string.storage_cache_cleared, R.string.export_success, R.string.import_success ->
                        messages.show(text, MessageKind.Success)
                    R.string.settings_export_downloads_success ->
                        messages.show(TopMessage(text, MessageKind.Success, icon = LucideIcons.FileDown, durationMillis = 4500L))
                    R.string.import_failed_format, R.string.all_files_access_settings_unavailable ->
                        messages.show(text, MessageKind.Error)
                    else -> messages.show(diagnosticMessage(text))
                }
            }
        }
    }
    return viewModel
}
