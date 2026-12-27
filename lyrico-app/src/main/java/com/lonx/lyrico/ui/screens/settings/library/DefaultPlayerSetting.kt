package com.lonx.lyrico.ui.screens.settings.library

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.platform.player.AudioPlayerApp
import com.lonx.lyrico.platform.player.AudioPlayerApps
import com.lonx.lyrico.ui.components.message.LocalTopMessages
import com.lonx.lyrico.ui.components.message.diagnosticMessage
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsItemsScope
import com.lonx.lyrico.ui.screens.settings.SettingsViewModel
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
internal fun SettingsItemsScope.DefaultPlayerSetting(
    player: SettingsViewModel.DefaultPlayerState?,
    onSelect: (String?) -> Unit,
) {
    val context = LocalContext.current
    val messages = LocalTopMessages.current
    val scope = rememberCoroutineScope()
    var players by remember { mutableStateOf<List<AudioPlayerApp>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val salt = LocalUiEngine.current == UiEngine.SALT

    fun report(error: Exception) {
        if (error is CancellationException) throw error
        messages.show(diagnosticMessage(context.getString(R.string.unknown_error, error.message ?: error.javaClass.simpleName)))
    }
    fun openPicker() {
        if (loading) return
        loading = true
        scope.launch {
            try {
                players = withContext(Dispatchers.IO) { AudioPlayerApps.query(context) }
                showPicker = true
            } catch (error: Exception) {
                report(error)
            } finally {
                loading = false
            }
        }
    }
    fun save(component: String?) {
        onSelect(component)
        showPicker = false
    }

    val selected = player?.component
    val summary = when {
        player == null -> null
        selected == null -> stringResource(R.string.default_player_not_selected)
        else -> player.label ?: stringResource(
            R.string.default_player_unavailable, ComponentName.unflattenFromString(selected)?.packageName.orEmpty()
        )
    }
    Action(Setting.DefaultPlayer, summary = summary, onClick = ::openPicker)

    val maxListHeight = minOf(420.dp, LocalWindowInfo.current.containerDpSize.height * 0.6f)
    ActionBottomSheet(
        show = showPicker,
        title = stringResource(R.string.choose_player),
        onDismissRequest = { showPicker = false },
        groupContent = false,
        scrollContent = false,
        content = {
            if (salt) DefaultPlayerPickerSalt(players, selected, maxListHeight, ::save)
            else DefaultPlayerPickerMiuix(players, selected, maxListHeight, ::save)
        },
    )
}
