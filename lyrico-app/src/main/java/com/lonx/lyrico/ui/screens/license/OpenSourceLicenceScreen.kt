package com.lonx.lyrico.ui.screens.license

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.navigation.AppNavigator
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries


internal data class OpenSourceLicenceItem(
    val uniqueId: String,
    val name: String,
    val summary: String,
    val website: String?,
)

@Composable
internal fun OpenSourceLicenceScreen(
    navigator: AppNavigator
) {
    val libsState = produceLibraries(R.raw.aboutlibraries)
    val libs = libsState.value
    val listState = rememberLazyListState()
    val uriHandler = LocalUriHandler.current
    val items = remember(libs) {
        libs?.libraries.orEmpty().map { library ->
            val summary = buildString {
                append(library.artifactVersion)
                val licenseNames = library.licenses.map { it.name }.filter { it.isNotBlank() }
                if (licenseNames.isNotEmpty()) {
                    append("\n")
                    append(licenseNames.joinToString(", "))
                }
            }
            OpenSourceLicenceItem(
                uniqueId = library.uniqueId,
                name = library.name,
                summary = summary,
                website = library.website,
            )
        }
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> OpenSourceLicencePageSalt(
            loading = libs == null,
            items = items,
            listState = listState,
            onBack = { navigator.back() },
            onOpenWebsite = uriHandler::openUri,
        )

        UiEngine.MIUIX -> OpenSourceLicencePageMiuix(
            items = items,
            listState = listState,
            onBack = { navigator.back() },
            onOpenWebsite = uriHandler::openUri,
        )
    }
}
