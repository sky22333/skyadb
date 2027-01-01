package com.sky22333.skyadb.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sky22333.skyadb.R
import com.sky22333.skyadb.model.AdbDevice
import com.sky22333.skyadb.model.AdbLinkKind
import com.sky22333.skyadb.model.ConnectionState
import com.sky22333.skyadb.model.OperationStatus
import com.sky22333.skyadb.ui.components.AppCard
import com.sky22333.skyadb.ui.components.AppIcons
import com.sky22333.skyadb.ui.components.AppListPage
import com.sky22333.skyadb.ui.components.AppStatusBadge
import com.sky22333.skyadb.ui.components.AppSymbols
import com.sky22333.skyadb.ui.components.GlassActionButton
import com.sky22333.skyadb.ui.components.GlassActionButtonDefaults
import com.sky22333.skyadb.ui.components.OperationStatusView
import com.sky22333.skyadb.ui.components.QuickAction
import com.sky22333.skyadb.ui.components.QuickActionSection
import com.sky22333.skyadb.ui.components.SectionHeader
import com.sky22333.skyadb.ui.components.TopBarAction
import com.sky22333.skyadb.ui.components.rememberLocalNetworkPermissionGate
import com.sky22333.skyadb.ui.components.rememberSyncedTextFieldState
import com.sky22333.skyadb.ui.discovery.DiscoverySheet
import com.sky22333.skyadb.ui.pairing.PairingSheet
import com.sky22333.skyadb.ui.theme.AdbManagerTheme
import com.sky22333.skyadb.ui.theme.AppDimens
import com.sky22333.skyadb.usb.UsbOtgAttachment
import com.sky22333.skyadb.usb.UsbOtgMode
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.TextFieldPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(
    bottomPadding: Dp = 0.dp,
    onFilesClick: () -> Unit = {},
    onAppsClick: () -> Unit = {},
    onScreenshotClick: () -> Unit = {},
    onShellClick: () -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val runWithLocalNetwork = rememberLocalNetworkPermissionGate()

    // Pairing and discovery are glass bottom sheets over the home page instead of separate
    // pages. `mounted` keeps each sheet composed until its exit animation finishes; the view
    // models stay in the home entry's store so reopening starts from a reset draft without
    // recreating the owner.
    var pairingShow by rememberSaveable { mutableStateOf(false) }
    var pairingMounted by rememberSaveable { mutableStateOf(false) }
    var discoveryShow by rememberSaveable { mutableStateOf(false) }
    var discoveryMounted by rememberSaveable { mutableStateOf(false) }
    var pairingHost by rememberSaveable { mutableStateOf("") }
    var pairingPort by rememberSaveable { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeContent(
            uiState = uiState,
            bottomPadding = bottomPadding,
            onFilesClick = onFilesClick,
            onAppsClick = onAppsClick,
            onScreenshotClick = onScreenshotClick,
            onShellClick = onShellClick,
            onConnectClick = { runWithLocalNetwork(viewModel::onConnectClicked) },
            onDisconnectClick = viewModel::onDisconnectClicked,
            onPairingClick = {
                runWithLocalNetwork {
                    pairingMounted = true
                    pairingShow = true
                }
            },
            onDiscoveryClick = {
                runWithLocalNetwork {
                    discoveryMounted = true
                    discoveryShow = true
                }
            },
            onRefreshUsbDevices = viewModel::refreshUsbDevices,
            onEndpointChanged = viewModel::onEndpointChanged,
            onUsbConnectClick = viewModel::onUsbConnectClicked,
            onRecentDeviceSelected = viewModel::onRecentDeviceSelected,
        )

        if (pairingMounted) {
            PairingSheet(
                show = pairingShow,
                onDismissRequest = { pairingShow = false },
                onDismissFinished = {
                    if (!pairingShow) {
                        pairingMounted = false
                        pairingHost = ""
                        pairingPort = ""
                    }
                },
                onContinueToConnect = { host, port ->
                    if (port != null) {
                        viewModel.onDiscoveredEndpointSelected(host, port)
                    } else {
                        viewModel.onPairedHostPrepared(host)
                    }
                    pairingShow = false
                },
                discoveredHost = pairingHost,
                discoveredPort = pairingPort,
                onDiscoveredEndpointConsumed = {
                    pairingHost = ""
                    pairingPort = ""
                },
            )
        }
        if (discoveryMounted) {
            DiscoverySheet(
                show = discoveryShow,
                onDismissRequest = { discoveryShow = false },
                onDismissFinished = { if (!discoveryShow) discoveryMounted = false },
                onUseEndpoint = { host, port ->
                    viewModel.onDiscoveredEndpointSelected(host, port)
                    discoveryShow = false
                },
                onPairEndpoint = { host, port ->
                    pairingHost = host
                    pairingPort = port.toString()
                    discoveryShow = false
                    pairingMounted = true
                    pairingShow = true
                },
            )
        }
    }
}

/**
 * Home page body driven purely by [HomeUiState]. Kept separate from [HomeScreen] so the
 * connected and disconnected layouts can be rendered and exercised without a live ADB session.
 */
@Composable
internal fun HomeContent(
    uiState: HomeUiState,
    bottomPadding: Dp = 0.dp,
    onFilesClick: () -> Unit = {},
    onAppsClick: () -> Unit = {},
    onScreenshotClick: () -> Unit = {},
    onShellClick: () -> Unit = {},
    onConnectClick: () -> Unit = {},
    onDisconnectClick: () -> Unit = {},
    onPairingClick: () -> Unit = {},
    onDiscoveryClick: () -> Unit = {},
    onRefreshUsbDevices: () -> Unit = {},
    onEndpointChanged: (String) -> Unit = {},
    onUsbConnectClick: (String) -> Unit = {},
    onRecentDeviceSelected: (AdbDevice) -> Unit = {},
) {
    val connected = uiState.canDisconnect
    val connecting = !connected && uiState.operationStatus is OperationStatus.Running
    val connectedDevice = remember(uiState.recentDevices, connected) {
        if (connected) uiState.recentDevices.firstOrNull { it.connectionState == ConnectionState.Connected } else null
    }
    AppListPage(
        title = stringResource(R.string.home_title),
        bottomPadding = bottomPadding,
        actions = {
            TopBarAction(
                icon = AppSymbols.Refresh,
                contentDescription = stringResource(R.string.home_refresh_usb_desc),
                onClick = onRefreshUsbDevices,
            )
        },
    ) {
        item(key = "connect") {
            ConnectSection(
                connected = connected,
                connecting = connecting,
                connectedDevice = connectedDevice,
                connectEnabled = uiState.connectEnabled,
                operationStatus = uiState.operationStatus,
                onConnectClick = onConnectClick,
                onDisconnectClick = onDisconnectClick,
            )
        }
        if (connected) {
            item(key = "quick") {
                QuickActionSection(
                    title = stringResource(R.string.home_group_quick),
                    actions = listOf(
                        QuickAction(
                            icon = AppSymbols.Folder,
                            title = stringResource(R.string.action_file_manage),
                            summary = stringResource(R.string.home_quick_files_summary),
                            onClick = onFilesClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.GridView,
                            title = stringResource(R.string.action_apps),
                            summary = stringResource(R.string.home_quick_apps_summary),
                            onClick = onAppsClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.ScreenCapture,
                            title = stringResource(R.string.nav_screenshot),
                            summary = stringResource(R.string.home_quick_screenshot_summary),
                            onClick = onScreenshotClick,
                        ),
                        QuickAction(
                            icon = AppIcons.Terminal,
                            title = stringResource(R.string.nav_shell),
                            summary = stringResource(R.string.home_quick_shell_summary),
                            onClick = onShellClick,
                        ),
                    ),
                )
            }
        } else {
            item(key = "manual") {
                ManualConnectSection(
                    endpoint = uiState.endpoint,
                    endpointError = uiState.endpointError,
                    connectEnabled = uiState.connectEnabled,
                    onEndpointChanged = onEndpointChanged,
                    onConnectClick = onConnectClick,
                )
            }
            item(key = "other") {
                OtherConnectSection(
                    onPairingClick = onPairingClick,
                    onDiscoveryClick = onDiscoveryClick,
                )
            }
            item(key = "usb") {
                UsbOtgConnectSection(
                    attachments = uiState.usbAttachments,
                    connectingDeviceName = uiState.connectingUsbDeviceName,
                    onConnectClick = onUsbConnectClick,
                )
            }
        }
        if (uiState.recentDevices.isNotEmpty()) {
            item(key = "recent") {
                RecentDevicesSection(
                    devices = uiState.recentDevices,
                    onDeviceClick = onRecentDeviceSelected,
                )
            }
        }
    }
}

/**
 * Status hero plus the one primary action of the screen: a glass capsule that sits right below
 * the card and switches between connect, connecting and disconnect with the session state.
 */
@Composable
private fun ConnectSection(
    connected: Boolean,
    connecting: Boolean,
    connectedDevice: AdbDevice?,
    connectEnabled: Boolean,
    operationStatus: OperationStatus,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap)) {
        AppCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tileTint = if (connected) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                }
                val tileColor = if (connected) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHigh
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .squircleBackground(color = tileColor, cornerRadius = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (connected) AppSymbols.Device else AppSymbols.Link,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = tileTint,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (connected) {
                            connectedDevice?.name?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.home_hero_connected)
                        } else {
                            stringResource(R.string.home_hero_disconnected)
                        },
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            connected && connectedDevice != null -> deviceSummary(connectedDevice)
                            connected -> stringResource(R.string.connection_state_connected)
                            else -> stringResource(R.string.home_hero_hint)
                        },
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.footnote1,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (connected) AppStatusBadge(state = ConnectionState.Connected)
            }
        }
        when {
            connected -> GlassActionButton(
                onClick = onDisconnectClick,
                modifier = Modifier.fillMaxWidth(),
                colors = GlassActionButtonDefaults.tonalColors(),
            ) {
                Icon(
                    imageVector = AppSymbols.Disconnect,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_disconnect),
                    style = MiuixTheme.textStyles.button,
                )
            }
            connecting -> GlassActionButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                colors = GlassActionButtonDefaults.pendingColors(),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_connecting),
                    style = MiuixTheme.textStyles.button,
                )
            }
            else -> GlassActionButton(
                onClick = onConnectClick,
                enabled = connectEnabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = AppSymbols.Link,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_connect),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
        OperationStatusView(
            status = operationStatus,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun ManualConnectSection(
    endpoint: String,
    endpointError: String?,
    connectEnabled: Boolean,
    onEndpointChanged: (String) -> Unit,
    onConnectClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val endpointState = rememberSyncedTextFieldState(endpoint, onEndpointChanged)
    Column {
        SectionHeader(title = stringResource(R.string.home_group_manual))
        AppCard {
            Column {
                TextFieldPreference(
                    state = endpointState,
                    title = stringResource(R.string.home_endpoint_title),
                    placeholder = stringResource(R.string.home_endpoint_label),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    onKeyboardAction = KeyboardActionHandler { performDefaultAction ->
                        if (connectEnabled) {
                            keyboard?.hide()
                            focusManager.clearFocus()
                            onConnectClick()
                        } else {
                            performDefaultAction()
                        }
                    },
                )
                if (endpointError != null) {
                    Text(
                        text = endpointError,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        color = MiuixTheme.colorScheme.error,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtherConnectSection(
    onPairingClick: () -> Unit,
    onDiscoveryClick: () -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.home_group_other))
        AppCard {
            Column {
                ArrowPreference(
                    title = stringResource(R.string.home_pair_action),
                    summary = stringResource(R.string.home_pair_summary),
                    startAction = {
                        Icon(
                            imageVector = AppSymbols.QrCode,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.primary,
                        )
                    },
                    onClick = onPairingClick,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ArrowPreference(
                    title = stringResource(R.string.home_discover_action),
                    summary = stringResource(R.string.home_discover_summary),
                    startAction = {
                        Icon(
                            imageVector = AppSymbols.Scan,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MiuixTheme.colorScheme.primary,
                        )
                    },
                    onClick = onDiscoveryClick,
                )
            }
        }
    }
}

@Composable
private fun UsbOtgConnectSection(
    attachments: List<UsbOtgAttachment>,
    connectingDeviceName: String?,
    onConnectClick: (String) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.usb_otg_title))
        AppCard {
            Column {
                if (attachments.isEmpty()) {
                    BasicComponent(
                        summary = stringResource(R.string.home_usb_no_devices),
                        startAction = {
                            Icon(
                                imageVector = AppSymbols.Usb,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                } else {
                    attachments.forEachIndexed { index, attachment ->
                        val connecting = attachment.deviceName == connectingDeviceName
                        val modeLabel = when (attachment.mode) {
                            UsbOtgMode.Adb -> "ADB"
                            UsbOtgMode.Fastboot -> "Fastboot"
                        }
                        ArrowPreference(
                            title = modeLabel,
                            summary = stringResource(
                                if (attachment.hasPermission) R.string.device_authorized else R.string.device_unauthorized,
                            ),
                            startAction = {
                                Icon(
                                    imageVector = AppSymbols.Usb,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            },
                            endActions = {
                                if (connecting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                            },
                            enabled = !connecting,
                            onClick = { onConnectClick(attachment.deviceName) },
                        )
                        if (index != attachments.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentDevicesSection(
    devices: List<AdbDevice>,
    onDeviceClick: (AdbDevice) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.home_recent_devices_title))
        AppCard {
            Column {
                devices.forEachIndexed { index, device ->
                    ArrowPreference(
                        title = device.name,
                        summary = deviceSummary(device),
                        startAction = {
                            Icon(
                                imageVector = if (device.linkKind == AdbLinkKind.Wifi) AppIcons.Wifi else AppSymbols.Usb,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        },
                        endActions = { AppStatusBadge(state = device.connectionState) },
                        onClick = { onDeviceClick(device) },
                    )
                    if (index != devices.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

private fun deviceSummary(device: AdbDevice): String = when (device.linkKind) {
    AdbLinkKind.Wifi -> "${device.host}:${device.port}"
    AdbLinkKind.UsbOtg -> device.linkKind.label
}

@Preview(name = "设备连接", showBackground = true, widthDp = 390)
@Composable
private fun HomeScreenPreview() {
    AdbManagerTheme {
        Column {
            ConnectSection(
                connected = false,
                connecting = false,
                connectedDevice = null,
                connectEnabled = false,
                operationStatus = OperationStatus.Idle,
                onConnectClick = {},
                onDisconnectClick = {},
            )
            ManualConnectSection(
                endpoint = "",
                endpointError = null,
                connectEnabled = false,
                onEndpointChanged = {},
                onConnectClick = {},
            )
            RecentDevicesSection(
                devices = listOf(
                    AdbDevice(
                        id = "preview-tv",
                        name = "客厅电视",
                        host = "192.168.1.86",
                        port = 5555,
                        connectionState = ConnectionState.Connected,
                    ),
                ),
                onDeviceClick = {},
            )
        }
    }
}
