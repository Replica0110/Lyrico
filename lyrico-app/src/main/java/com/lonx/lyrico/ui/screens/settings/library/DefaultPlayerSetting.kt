package com.lonx.lyrico.ui.screens.settings.library

import android.content.ComponentName
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.platform.player.AudioPlayerApp
import com.lonx.lyrico.platform.player.AudioPlayerApps
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.components.sheet.ActionBottomSheet
import com.lonx.lyrico.ui.screens.settings.MiuixSettingsItems
import com.lonx.lyrico.ui.screens.settings.SaltSettingsItems
import com.lonx.lyrico.ui.screens.settings.SettingsItemPresentation
import com.lonx.lyrico.ui.theme.LocalUiEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
internal fun DefaultPlayerSetting(
    selected: String?,
    selectedLabel: String?,
    onSelect: (String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var players by remember { mutableStateOf<List<AudioPlayerApp>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val salt = LocalUiEngine.current == UiEngine.SALT

    fun report(error: Exception) {
        if (error is CancellationException) throw error
        Toast.makeText(context, context.getString(R.string.unknown_error, error.message), Toast.LENGTH_SHORT).show()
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

    val title = stringResource(R.string.default_player)
    val summary = if (selected == null) stringResource(R.string.default_player_not_selected)
        else selectedLabel ?: stringResource(R.string.default_player_unavailable, ComponentName.unflattenFromString(selected)?.packageName.orEmpty())
    val presentation = if (salt) SaltSettingsItems else MiuixSettingsItems
    with(presentation) {
        Action(title = title, summary = summary, icon = LucideIcons.Play, tone = PreferenceIconTone.Tools, onClick = ::openPicker)
    }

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
