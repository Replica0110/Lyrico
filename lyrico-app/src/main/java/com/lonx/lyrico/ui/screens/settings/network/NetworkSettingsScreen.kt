package com.lonx.lyrico.ui.screens.settings.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkProxyType
import com.lonx.lyrico.data.settings.parseNetworkProxyAddress
import com.lonx.lyrico.ui.components.icons.LucideIcons
import com.lonx.lyrico.ui.components.icons.PreferenceIconTone
import com.lonx.lyrico.ui.screens.settings.SettingsPage
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

private val timeoutPresets = listOf(5, 10, 15, 30, 60, 120)
private enum class NetworkInput { CONNECT_TIMEOUT, READ_TIMEOUT, PROXY_ADDRESS }

@Composable
@Destination<RootGraph>(route = "settings_network")
fun NetworkSettingsScreen(navigator: DestinationsNavigator) {
    val viewModel = settingsViewModelWithEvents()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val network = state.networkSettings
    val customProxyEnabled = network.proxyMode == NetworkProxyMode.CUSTOM
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateEffect by viewModel.updateEffect.collectAsStateWithLifecycle(initialValue = null)
    var input by rememberSaveable { mutableStateOf<NetworkInput?>(null) }
    val connectTitle = stringResource(R.string.network_connect_timeout)
    val readTitle = stringResource(R.string.network_read_timeout)
    val addressTitle = stringResource(R.string.network_proxy_address)
    val timeoutTitles = timeoutPresets.map { stringResource(R.string.network_seconds, it) }
    val modes = listOf(
        stringResource(R.string.network_proxy_system),
        stringResource(R.string.network_proxy_direct),
        stringResource(R.string.network_proxy_custom),
    )

    SettingsPage(
        engine = LocalUiEngine.current,
        initialized = state.isInitialized,
        title = stringResource(R.string.settings_category_network),
        onBack = { navigator.popBackStack() },
    ) {
        item(key = "connection") {
            SectionTitle(stringResource(R.string.network_connection))
            Group {
                Choice(
                    title = stringResource(R.string.network_proxy),
                    summary = stringResource(R.string.network_restart_required),
                    items = modes,
                    selectedIndex = network.proxyMode.ordinal,
                    icon = LucideIcons.Route,
                    tone = PreferenceIconTone.Teal,
                    onSelectedIndexChange = { index ->
                        val mode = NetworkProxyMode.entries[index]
                        if (mode == NetworkProxyMode.CUSTOM && parseNetworkProxyAddress(network.proxyAddress) == null) {
                            input = NetworkInput.PROXY_ADDRESS
                        } else viewModel.updateNetworkSettings { it.copy(proxyMode = mode) }
                    },
                )
                AnimatedVisibility(visible = customProxyEnabled) {
                    Column {
                        Choice(
                            title = stringResource(R.string.network_proxy_type),
                            enabled = customProxyEnabled,
                            items = listOf("HTTP", "SOCKS5"),
                            selectedIndex = network.proxyType.ordinal,
                            onSelectedIndexChange = { index ->
                                viewModel.updateNetworkSettings { it.copy(proxyType = NetworkProxyType.entries[index]) }
                            },
                            icon = LucideIcons.Plug,
                            tone = PreferenceIconTone.Pink,
                        )
                        Action(
                            title = addressTitle,
                            enabled = customProxyEnabled,
                            value = network.proxyAddress,
                            icon = LucideIcons.Link,
                            tone = PreferenceIconTone.Tools,
                            onClick = { input = NetworkInput.PROXY_ADDRESS },
                        )
                    }
                }
                listOf(NetworkInput.CONNECT_TIMEOUT, NetworkInput.READ_TIMEOUT).forEach { target ->
                    val connect = target == NetworkInput.CONNECT_TIMEOUT
                    val seconds = if (connect) network.connectTimeoutSeconds else network.readTimeoutSeconds
                    Choice(
                        title = if (connect) connectTitle else readTitle,
                        items = timeoutTitles + if (seconds in timeoutPresets) {
                            stringResource(R.string.network_custom)
                        } else stringResource(R.string.network_custom_seconds, seconds),
                        selectedIndex = timeoutPresets.indexOf(seconds).takeIf { it >= 0 } ?: timeoutPresets.size,
                        onSelectedIndexChange = { index ->
                            if (index == timeoutPresets.size) input = target
                            else viewModel.updateNetworkSettings {
                                if (connect) it.copy(connectTimeoutSeconds = timeoutPresets[index])
                                else it.copy(readTimeoutSeconds = timeoutPresets[index])
                            }
                        },
                        icon = LucideIcons.Timing,
                        tone = if (connect) PreferenceIconTone.Library else PreferenceIconTone.Appearance,
                    )
                }
            }
        }
        item(key = "updates") {
            SectionTitle(stringResource(R.string.network_updates))
            Group {
                Toggle(
                    title = stringResource(R.string.about_auto_check_update),
                    checked = state.checkUpdateEnabled,
                    onCheckedChange = viewModel::setCheckUpdateEnabled,
                    icon = LucideIcons.CloudDownload,
                    tone = PreferenceIconTone.Teal,
                )
                Action(
                    title = stringResource(R.string.about_check_update),
                    summary = if (updateState.isChecking) {
                        stringResource(R.string.update_checking)
                    } else updateEffect?.let { stringResource(it.messageRes, *it.formatArgs.toTypedArray()) },
                    enabled = !updateState.isChecking,
                    icon = LucideIcons.Download,
                    tone = PreferenceIconTone.Orange,
                    onClick = viewModel::checkUpdate,
                )
            }
        }
    }

    when (input) {
        NetworkInput.PROXY_ADDRESS -> SettingsValueDialog(
            title = addressTitle,
            initialValue = network.proxyAddress,
            hint = stringResource(R.string.network_proxy_address_hint),
            invalidMessage = stringResource(R.string.network_proxy_address_invalid),
            keyboardType = KeyboardType.Uri,
            parseValue = { value -> value.takeIf { parseNetworkProxyAddress(it) != null } },
            onDismiss = { input = null },
            onSave = { address ->
                viewModel.updateNetworkSettings {
                    it.copy(proxyAddress = address, proxyMode = NetworkProxyMode.CUSTOM)
                }
                input = null
            },
        )
        NetworkInput.CONNECT_TIMEOUT, NetworkInput.READ_TIMEOUT -> {
            val connect = input == NetworkInput.CONNECT_TIMEOUT
            val hint = stringResource(R.string.network_timeout_hint)
            SettingsValueDialog(
                title = if (connect) connectTitle else readTitle,
                initialValue = (if (connect) network.connectTimeoutSeconds else network.readTimeoutSeconds).toString(),
                hint = hint,
                invalidMessage = hint,
                keyboardType = KeyboardType.Number,
                parseValue = { value -> value.toIntOrNull()?.takeIf { it in 1..120 } },
                onDismiss = { input = null },
                onSave = { seconds ->
                    viewModel.updateNetworkSettings {
                        if (connect) it.copy(connectTimeoutSeconds = seconds) else it.copy(readTimeoutSeconds = seconds)
                    }
                    input = null
                },
            )
        }
        null -> Unit
    }
}
