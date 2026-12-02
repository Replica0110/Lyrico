package com.lonx.lyrico.ui.screens.pro

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.settings.UiEngine
import com.lonx.lyrico.ui.components.library.*
import com.lonx.lyrico.ui.components.pro.ProDeactivationDialog
import com.lonx.lyrico.ui.components.pro.SponsorMethod
import com.lonx.lyrico.ui.components.pro.SponsorQrCodeSheet
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject

@Composable
@Destination<RootGraph>(route = "pro")
fun ProScreen(navigator: DestinationsNavigator) {
    val settings: SettingsRepository = koinInject()
    var showDisablePro by rememberSaveable { mutableStateOf(false) }
    val onDisable: () -> Unit = { showDisablePro = true }
    val activated by settings.proActivated.collectAsStateWithLifecycle(initialValue = false)
    var selectedMethod by rememberSaveable { mutableIntStateOf(0) }
    var showQrCode by rememberSaveable { mutableStateOf(false) }
    val onMethodSelected: (SponsorMethod) -> Unit = { method ->
        selectedMethod = method.ordinal
        showQrCode = true
    }

    when (LocalUiEngine.current) {
        UiEngine.SALT -> ProPageSalt(
            activated = activated,
            onBack = { navigator.popBackStack() },
            onDisable = onDisable,
            onMethodSelected = onMethodSelected,
        )

        UiEngine.MIUIX -> ProPageMiuix(
            activated = activated,
            onBack = { navigator.popBackStack() },
            onDisable = onDisable,
            onMethodSelected = onMethodSelected,
        )
    }

    ProDeactivationDialog(
        show = showDisablePro,
        onDismissRequest = { showDisablePro = false },
        onDisabled = { navigator.popBackStack() },
    )
    SponsorQrCodeSheet(
        show = activated && showQrCode,
        method = SponsorMethod.entries[selectedMethod],
        onDismissRequest = { showQrCode = false },
    )
}
