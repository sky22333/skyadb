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
import androidx.compose.ui.graphics.vector.ImageVector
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
    // The connected session already owns the hero card; keep history rows for the other saved
    // devices so the same device is not listed twice with two identical badges.
    val recentDevices = remember(uiState.recentDevices, connected) {
        if (connected) {
            uiState.recentDevices.filterNot { it.connectionState == ConnectionState.Connected }
        } else {
            uiState.recentDevices
        }
    }
    AppListPage(
        title = stringResource(R.string.home_title),
        bottomPadding = bottomPadding,
        verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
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
                            onClick = onFilesClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.GridView,
                            title = stringResource(R.string.action_apps),
                            onClick = onAppsClick,
                        ),
                        QuickAction(
                            icon = AppSymbols.ScreenCapture,
                            title = stringResource(R.string.nav_screenshot),
                            onClick = onScreenshotClick,
                        ),
                        QuickAction(
                            icon = AppIcons.Terminal,
                            title = stringResource(R.string.nav_shell),
                            onClick = onShellClick,
                        ),
                    ),
                )
            }
        } else {
            item(key = "manual") {
                ManualConnectCard(
                    endpoint = uiState.endpoint,
                    endpointError = uiState.endpointError,
                    connectEnabled = uiState.connectEnabled,
                    onEndpointChanged = onEndpointChanged,
                    onConnectClick = onConnectClick,
                )
            }
            item(key = "other") {
                OtherConnectSection(
                    attachments = uiState.usbAttachments,
                    connectingDeviceName = uiState.connectingUsbDeviceName,
                    onPairingClick = onPairingClick,
                    onDiscoveryClick = onDiscoveryClick,
                    onConnectClick = onUsbConnectClick,
                )
            }
        }
        if (recentDevices.isNotEmpty()) {
            item(key = "recent") {
                RecentDevicesSection(
                    devices = recentDevices,
                    onDeviceClick = onRecentDeviceSelected,
                )
            }
        }
    }
}

/**
 * Status hero plus the one primary action of the screen: a glass capsule that sits right below
 * the card and switches between connect, connecting and disconnect with the session state. The
 * card only carries the device name; connection state is shown once by the trailing badge.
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
                // The status glyph sits directly in the card row, matching the quick-action
                // tiles and the device detail hero: no tinted tile behind the icon.
                HomeRowIcon(icon = if (connected) AppSymbols.Device else AppSymbols.Link)
                Text(
                    text = if (connected) {
                        connectedDevice?.name?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.home_hero_connected)
                    } else {
                        stringResource(R.string.home_hero_disconnected)
                    },
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (connected) AppStatusBadge(state = ConnectionState.Connected)
            }
        }
        when {
            connected -> GlassActionButton(
                onClick = onDisconnectClick,
                modifier = Modifier.fillMaxWidth(),
                colors = GlassActionButtonDefaults.tonalColors(),
            ) {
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
                Text(
                    text = stringResource(
                        if (connectEnabled) R.string.action_connect else R.string.home_connect_need_endpoint,
                    ),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
        if (operationStatus != OperationStatus.Idle) {
            OperationStatusView(
                status = operationStatus,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@Composable
private fun ManualConnectCard(
    endpoint: String,
    endpointError: String?,
    connectEnabled: Boolean,
    onEndpointChanged: (String) -> Unit,
    onConnectClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val endpointState = rememberSyncedTextFieldState(endpoint, onEndpointChanged)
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

/**
 * All secondary pairing entry points in one card: wireless pairing, LAN discovery and USB OTG
 * devices. Grouping them keeps the disconnected home to one primary action, one address field
 * and one secondary card.
 */
@Composable
private fun OtherConnectSection(
    attachments: List<UsbOtgAttachment>,
    connectingDeviceName: String?,
    onPairingClick: () -> Unit,
    onDiscoveryClick: () -> Unit,
    onConnectClick: (String) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.home_group_other))
        AppCard {
            Column {
                ArrowPreference(
                    title = stringResource(R.string.home_pair_action),
                    startAction = { HomeRowIcon(AppSymbols.QrCode) },
                    onClick = onPairingClick,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ArrowPreference(
                    title = stringResource(R.string.home_discover_action),
                    startAction = { HomeRowIcon(AppSymbols.Scan) },
                    onClick = onDiscoveryClick,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                if (attachments.isEmpty()) {
                    BasicComponent(
                        title = stringResource(R.string.usb_otg_title),
                        summary = stringResource(R.string.home_usb_no_devices),
                        startAction = { HomeRowIcon(AppSymbols.Usb) },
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
                            startAction = { HomeRowIcon(AppSymbols.Usb) },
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
                            HomeRowIcon(
                                if (device.linkKind == AdbLinkKind.Wifi) AppIcons.Wifi else AppSymbols.Usb,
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

@Composable
private fun HomeRowIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

private fun deviceSummary(device: AdbDevice): String = when (device.linkKind) {
    AdbLinkKind.Wifi -> "${device.host}:${device.port}"
    AdbLinkKind.UsbOtg -> device.linkKind.label
}

@Preview(name = "设备连接", showBackground = true, widthDp = 390)
@Composable
private fun HomeScreenPreview() {
    AdbManagerTheme {
        Column(
            modifier = Modifier.padding(AppDimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(AppDimens.SectionGap),
        ) {
            ConnectSection(
                connected = false,
                connecting = false,
                connectedDevice = null,
                connectEnabled = false,
                operationStatus = OperationStatus.Idle,
                onConnectClick = {},
                onDisconnectClick = {},
            )
            ManualConnectCard(
                endpoint = "",
                endpointError = null,
                connectEnabled = false,
                onEndpointChanged = {},
                onConnectClick = {},
            )
            OtherConnectSection(
                attachments = emptyList(),
                connectingDeviceName = null,
                onPairingClick = {},
                onDiscoveryClick = {},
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
