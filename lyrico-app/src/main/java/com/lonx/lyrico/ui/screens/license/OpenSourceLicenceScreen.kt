package com.lonx.lyrico.ui.screens.license

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.scaffold.PageScaffold
import com.lonx.lyrico.ui.components.scaffold.scaffoldContentPadding
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSelectionMode
import my.nanihadesuka.compose.ScrollbarSettings


internal data class OpenSourceLicenceItem(
    val uniqueId: String,
    val name: String,
    val summary: String,
    val website: String?,
)

@Composable
@Destination<RootGraph>(route = "opensource_licence")
fun OpenSourceLicenceScreen(
    navigator: DestinationsNavigator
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
            onBack = { navigator.popBackStack() },
            onOpenWebsite = uriHandler::openUri,
        )

        UiEngine.MIUIX -> OpenSourceLicencePageMiuix(
            items = items,
            listState = listState,
            onBack = { navigator.popBackStack() },
            onOpenWebsite = uriHandler::openUri,
        )
    }
}
