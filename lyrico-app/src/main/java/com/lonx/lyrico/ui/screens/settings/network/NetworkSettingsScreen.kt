package com.lonx.lyrico.ui.screens.settings.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lonx.lyrico.R
import com.lonx.lyrico.data.settings.NetworkProxyMode
import com.lonx.lyrico.data.settings.NetworkProxyType
import com.lonx.lyrico.data.settings.parseNetworkProxyAddress
import com.lonx.lyrico.ui.screens.settings.Setting
import com.lonx.lyrico.ui.screens.settings.SettingsCategoryPage
import com.lonx.lyrico.ui.screens.settings.SettingsSection
import com.lonx.lyrico.ui.screens.settings.SettingsValueDialog
import com.lonx.lyrico.ui.screens.settings.options
import com.lonx.lyrico.ui.screens.settings.settingsViewModelWithEvents
import com.lonx.lyrico.ui.screens.settings.timeoutPresets
import com.lonx.lyrico.ui.theme.LocalUiEngine
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

private enum class NetworkInput { CONNECT_TIMEOUT, READ_TIMEOUT, PROXY_ADDRESS }

@Composable
@Destination<RootGraph>(route = "settings_network")
fun NetworkSettingsScreen(navigator: DestinationsNavigator, target: String? = null) {
    val viewModel = settingsViewModelWithEvents()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val network = state.networkSettings
    val customProxyEnabled = network.proxyMode == NetworkProxyMode.CUSTOM
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateEffect by viewModel.updateEffect.collectAsStateWithLifecycle(initialValue = null)
    var input by rememberSaveable { mutableStateOf<NetworkInput?>(null) }
    val connectTitle = stringResource(Setting.ConnectTimeout.title)
    val readTitle = stringResource(Setting.ReadTimeout.title)
    val addressTitle = stringResource(Setting.ProxyAddress.title)
    val timeoutLabels = Setting.ConnectTimeout.options(LocalResources.current, LocalUiEngine.current)

    SettingsCategoryPage(Setting.Network, target, navigator, state) {
        section(SettingsSection.Connection) {
            Choice(
                Setting.Proxy,
                selectedIndex = network.proxyMode.ordinal,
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
                        Setting.ProxyType,
                        enabled = customProxyEnabled,
                        selectedIndex = network.proxyType.ordinal,
                        onSelectedIndexChange = { index ->
                            viewModel.updateNetworkSettings { it.copy(proxyType = NetworkProxyType.entries[index]) }
                        },
                    )
                    Action(
                        Setting.ProxyAddress,
                        enabled = customProxyEnabled,
                        value = network.proxyAddress,
                        onClick = { input = NetworkInput.PROXY_ADDRESS },
                    )
                }
            }
            listOf(NetworkInput.CONNECT_TIMEOUT, NetworkInput.READ_TIMEOUT).forEach { timeout ->
                val connect = timeout == NetworkInput.CONNECT_TIMEOUT
                val seconds = if (connect) network.connectTimeoutSeconds else network.readTimeoutSeconds
                val labels = if (seconds in timeoutPresets) timeoutLabels else {
                    timeoutLabels.dropLast(1) + stringResource(R.string.network_custom_seconds, seconds)
                }
                Choice(
                    if (connect) Setting.ConnectTimeout else Setting.ReadTimeout,
                    items = labels,
                    selectedIndex = timeoutPresets.indexOf(seconds).takeIf { it >= 0 } ?: timeoutPresets.size,
                    onSelectedIndexChange = { index ->
                        if (index == timeoutPresets.size) input = timeout
                        else viewModel.updateNetworkSettings {
                            if (connect) it.copy(connectTimeoutSeconds = timeoutPresets[index])
                            else it.copy(readTimeoutSeconds = timeoutPresets[index])
                        }
                    },
                )
            }
        }
        section(SettingsSection.Updates) {
            Toggle(
                Setting.AutoUpdate,
                checked = state.checkUpdateEnabled,
                onCheckedChange = viewModel::setCheckUpdateEnabled,
            )
            Action(
                Setting.CheckUpdate,
                summary = if (updateState.isChecking) {
                    stringResource(R.string.update_checking)
                } else updateEffect?.let { stringResource(it.messageRes, *it.formatArgs.toTypedArray()) },
                enabled = !updateState.isChecking,
                onClick = viewModel::checkUpdate,
            )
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
