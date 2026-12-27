package com.lonx.lyrico.platform.player

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.lonx.lyrico.R
import com.lonx.lyrico.data.log.AppLog
import com.lonx.lyrico.data.log.AppLogLevel
import com.lonx.lyrico.data.log.AppLogType
import com.lonx.lyrico.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first


// 组件名必须含有斜线，保留一个非组件值表示用户明确选择每次询问。未设置时使用内置试听。
internal const val ASK_FOR_PLAYER = "ask"

class ExternalPlayerLauncher(
    private val settingsRepository: SettingsRepository,
) {

    suspend fun launch(context: Context, uri: Uri, onBuiltIn: suspend () -> Unit, onFailure: (String) -> Unit) {
        val selected = readDefaultPlayerComponent()
        if (selected == null) {
            onBuiltIn()
            return
        }
        launchExternal(context, uri, selected, onFailure)
    }

    private fun launchExternal(context: Context, uri: Uri, selected: String, onFailure: (String) -> Unit) {
        val component = ComponentName.unflattenFromString(selected)
        if (component != null) {
            val intent = PlayerIntentFactory.buildPlayIntent(uri).setComponent(component)
            if (startSafely(context, intent) == null) return
        }
        val chooser = PlayerIntentFactory.buildChooserIntent(uri, context.getString(R.string.choose_player))
        val error = startSafely(context, chooser)
        if (error != null) {
            val message = when (error) {
                is ActivityNotFoundException, is SecurityException -> context.getString(R.string.no_player_found)
                else -> context.getString(R.string.unknown_error, error.message ?: error.javaClass.simpleName)
            }
            onFailure(message)
        } else if (component != null) {
            // The chooser is already in front of Lyrico, so an in-app message would be hidden.
            Toast.makeText(context, R.string.player_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun readDefaultPlayerComponent(): String? {
        return try {
            settingsRepository.defaultPlayerComponent.first()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            AppLog.record(
                AppLogType.APP, "Playback", "Unable to read default player",
                detail = error.message.orEmpty(), level = AppLogLevel.WARNING, error = error
            )
            ASK_FOR_PLAYER
        }
    }

    private fun startSafely(context: Context, intent: Intent): Exception? {
        return try {
            context.startActivity(intent)
            AppLog.record(
                AppLogType.APP, "Playback", "Player launch requested",
                "uri=${intent.data}\naction=${intent.action}\ncomponent=${intent.component}\nflags=${intent.flags}",
                intent.data?.toString()
            )
            null
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            recordFailure(intent, error)
            error
        }
    }

    private fun recordFailure(intent: Intent, error: Exception) = AppLog.record(
        AppLogType.APP, "Playback", "Unable to launch player",
        "uri=${intent.data}\naction=${intent.action}\ncomponent=${intent.component}\nflags=${intent.flags}",
        intent.data?.toString(), AppLogLevel.WARNING, error
    )
}
