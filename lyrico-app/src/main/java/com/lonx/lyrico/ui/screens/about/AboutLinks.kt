package com.lonx.lyrico.ui.screens.about

import androidx.compose.runtime.Composable
import com.lonx.lyrico.App.Companion.TELEGRAM_GROUP_LINK
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.preference.SettingsItemsMiuix
import com.lonx.lyrico.ui.components.preference.SettingsItemsSalt
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingFocus
import com.lonx.lyrico.ui.screens.settings.SettingsItemsScope
import com.lonx.lyrico.ui.theme.LocalUiEngine

@Composable
internal fun AboutLinks(
    focus: SettingFocus?,
    proActivated: Boolean,
    onPro: () -> Unit,
    onProject: () -> Unit,
    onTelegram: () -> Unit,
    onLicences: () -> Unit,
) {
    val presentation = if (LocalUiEngine.current == UiEngine.SALT) SettingsItemsSalt else SettingsItemsMiuix
    with(SettingsItemsScope(presentation, focus, animateChanges = false)) {
        if (proActivated) Action(Setting.Pro, onClick = onPro)
        Action(Setting.GitHub, onClick = onProject)
        Action(Setting.Telegram, summary = TELEGRAM_GROUP_LINK, onClick = onTelegram)
        Action(Setting.Licences, onClick = onLicences)
    }
}
