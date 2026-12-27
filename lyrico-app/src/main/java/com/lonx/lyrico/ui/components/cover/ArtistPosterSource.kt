package com.lonx.lyrico.ui.components.cover

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.data.settings.ArtistPosterSettings
import com.lonx.lyrico.data.settings.SettingsRepository
import org.koin.compose.koinInject

@Composable
internal fun rememberArtistPosterSource(enabled: Boolean = true): ArtistPosterSettings? {
    if (!enabled) return null
    val settings: SettingsRepository = koinInject()
    return settings.artistPosterSettings.collectAsStateWithLifecycle().value
}
