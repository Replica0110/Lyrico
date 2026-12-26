package com.lonx.lyrico.ui.components.pro

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.ui.components.dialog.YesNoDialog
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.MessageKind
import java.io.IOException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject


/** Both entry points share confirmation, persistence and failure handling. */
@Composable
internal fun ProDeactivationDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDisabled: () -> Unit = {},
) {
    val settings: SettingsRepository = koinInject()
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    YesNoDialog(
        show = show,
        title = stringResource(R.string.pro_disable),
        summary = stringResource(R.string.pro_disable_confirmation),
        confirmText = stringResource(R.string.pro_disable),
        confirmEnabled = !saving,
        onDismissRequest = { if (!saving) onDismissRequest() },
        onConfirm = {
            if (!saving) {
                saving = true
                scope.launch {
                    try {
                        settings.deactivatePro()
                        onDismissRequest()
                        onDisabled()
                    } catch (_: IOException) {
                        messages.show(context.getString(R.string.pro_deactivation_failed), MessageKind.Error)
                    } finally {
                        saving = false
                    }
                }
            }
        },
    )
}
